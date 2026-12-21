# Plano técnico — 001 Despesas

| Campo | Valor |
| --- | --- |
| Status | Back-end e Flutter implementados; aceite integrado pendente |
| Data | 2026-12-20 |
| Base | [Especificação](spec.md), [contrato](contracts/openapi.yaml) e [tarefas](tasks.md) |

## 1. Base existente e limites

Foram inspecionados [AGENTS.md](../../AGENTS.md), [PRD](../../docs/prd.md),
[índice de ADRs](../../docs/adr/README.md), README e os fontes das aplicações.
A tabela registra a base anterior à implementação, preservando seu contexto.

| Área | Evidência existente | Consequência para o plano |
| --- | --- | --- |
| Back-end | [pom.xml](../../backend/pom.xml): Java 21, Spring Boot 4.2.1, Web MVC, JPA, PostgreSQL, Actuator e dependências de teste. [Maven Wrapper](../../backend/.mvn/wrapper/maven-wrapper.properties) fixa Maven 3.10.2. | Estender o projeto; não regenerar o bootstrap nem trocar versões ou ferramenta de build. |
| Banco/configuração | [application.properties](../../backend/src/main/resources/application.properties): variáveis POSTGRES_*, ddl-auto=none e somente saúde exposta pelo Actuator, sem detalhes. | Introduzir migração versionada; manter credenciais externas e proteção dos detalhes de saúde. |
| Testes do serviço | [FintrackApplicationTests](../../backend/src/test/java/dev/fintrack/FintrackApplicationTests.java) usa RestTestClient e verifica banco/saúde. [TestcontainersConfiguration](../../backend/src/test/java/dev/fintrack/TestcontainersConfiguration.java) usa PostgreSQL 18 isolado via ServiceConnection. | Reutilizar a infraestrutura e conservar a verificação existente. Nenhum teste automatizado usa o banco do Compose. |
| Flutter | [main.dart](../../frontend/lib/main.dart) contém tema Material 3 e tela estática. [pubspec.yaml](../../frontend/pubspec.yaml) não contém cliente HTTP; [teste](../../frontend/test/widget_test.dart) cobre a tela de desenvolvimento. | Manter identidade visual e ponto de entrada; substituir a tela estática pelo fluxo aprovado e atualizar seu teste intencionalmente. |
| Execução local | [Compose](../../compose.yaml) usa PostgreSQL 18, volume persistente e porta local. [README](../../README.md) e AGENTS descrevem web em 3000 e API em 8080. | Preservar volume, .env, comandos e portas. Não reinicializar dados para instalar a funcionalidade. |

Na base inicial, somente ADR-0001 (stack) e ADR-0004 (Maven) estavam aceitos.
Em 2026-12-20 foram aprovados e registrados ADR-0005 (dinheiro), ADR-0006
(migrações) e ADR-0007 (API). ADR-0002/0003 continuam propostos. A revisão atual inclui Flutter e testes, preservando volume local e credenciais.

## 2. Decisões técnicas e registro arquitetural

As escolhas de persistência e contrato foram aprovadas e registradas nos
[ADRs 0005](../../docs/adr/0005-representacao-monetaria.md),
[0006](../../docs/adr/0006-migracoes-com-flyway.md) e
[0007](../../docs/adr/0007-contrato-http-de-despesas.md).
O responsável solicitou explicitamente ddl-auto=validate após configurar
Flyway, substituindo o none da proposta inicial. A abordagem Flutter abaixo está implementada. O aceite integrado continua pendente, conforme validation.md.

| Tema | Abordagem e justificativa | Alternativa e consequência |
| --- | --- | --- |
| Dinheiro | BigDecimal no Java, NUMERIC(11,2) no PostgreSQL, strings no JSON e centavos inteiros no Dart. Cobrir 9 dígitos inteiros e 2 decimais com exatidão. | double/float não preservam a representação decimal; centavos inteiros no banco também seriam viáveis, mas mudariam o modelo sugerido pelo domínio. |
| Migrações | Flyway com migrações SQL versionadas, integração compatível com o Spring Boot existente e módulo PostgreSQL. Usar versões gerenciadas pelo projeto quando disponíveis. | Scripts manuais dependem da ordem de execução do operador; ddl-auto=update não fornece histórico de migrações revisável. |
| Identificador/ordem | UUID gerado pela aplicação via JPA e consulta expense_date DESC, id ASC. A chave de desempate é única e imutável. | Data de criação exigiria outro campo e ainda precisaria de desempate único. Não é um requisito deste recorte. |
| Contrato | OpenAPI 3.1.1 mantido como documento revisável; objetos de entrada/saída separados da entidade JPA. Erros Problem Details com códigos estáveis. | Expor diretamente a entidade acoplaria o contrato à persistência. Geração de SDK e portal Swagger não são necessários nesta entrega. |
| Listagem | Uma consulta sem paginação, retornando items, inclusive vazio. | Paginação ajudará quando houver volume; exige especificar navegação, consistência e limites. Essa necessidade permanece vinculada a PD-005. |
| Flutter | Cliente HTTP injetável, modelos simples e estado local explícito de formulário/lista, usando recursos do Flutter. | Biblioteca adicional de gerenciamento de estado, geração de modelos e roteamento dedicado não têm necessidade demonstrada neste recorte. |

## 3. Back-end e persistência

### Organização mínima

Criar um pacote de funcionalidade dev.fintrack.expenses com controlador,
DTOs, serviço de aplicação, entidade, enum de categoria e repositório Spring
Data JPA. Separar a tradução de erros HTTP e a configuração do relógio/CORS
somente conforme necessário. Não introduzir múltiplos módulos ou camadas
genéricas de repositório sem uso concreto.

O controlador trata HTTP; o serviço aplica normalização, validação de negócio
e transação; o repositório executa persistência e consulta ordenada. O cliente
nunca acessa o PostgreSQL. Adicionar suporte de validação compatível com o
Spring Boot somente para as validações realmente usadas.

### Modelo da tabela expenses

| Coluna | Tipo | Restrições |
| --- | --- | --- |
| id | UUID | Chave primária, não nulo, gerado pela aplicação via JPA. |
| description | VARCHAR(120) | Não nulo; CHECK de comprimento entre 1 e 120. Normalização e não vazio após trim também são verificados pelo serviço. |
| category | VARCHAR(16) | Não nulo; CHECK com os sete códigos exatos. |
| amount | NUMERIC(11,2) | Não nulo; CHECK maior que zero e menor ou igual a 999999999.99. |
| expense_date | DATE | Não nulo; CHECK de ano entre 0001 e 9999. Faixa/calendário e data futura também verificados pelo serviço. |

Criar índice composto em expense_date DESC, id ASC para acompanhar a consulta.
Não há coluna de usuário, moeda, total mensal ou data de criação nesta
modelo: o contexto único e BRL são invariantes deste recorte. Não há índice
único sobre os campos de conteúdo, pois despesas iguais são permitidas.

A primeira migração é V1__create_expenses.sql e cria somente a estrutura da
funcionalidade, sem apagar dados, recriar volume ou inserir registros. Usa
spring-boot-starter-flyway e flyway-database-postgresql, nas versões gerenciadas
pelo Boot. Verificar banco vazio e nova inicialização sem reaplicar a migração.
Usar **ddl-auto=validate** após Flyway; não delegar criação/alteração ao Hibernate.
Manter clean-disabled=true e baseline-on-migrate=false para não limpar dados
ou adotar silenciosamente um schema preexistente sem histórico.

NUMERIC com escala declarada pode arredondar valores durante a atribuição.
Por isso, rejeitar excesso de casas **antes** da persistência; a coluna não é
o mecanismo de validação da escala da entrada. Essa propriedade está
documentada em [PostgreSQL 18 — tipos numéricos](https://www.postgresql.org/docs/18/datatype-numeric.html).
Testar que a API rejeita "1.230" sem chamar a gravação. Escrita direta no banco
não é uma interface suportada pela funcionalidade.

### Entrada, dinheiro e datas

Receber amount como string, validar sua gramática e só então construir
BigDecimal a partir da string. Não habilitar coerção de JSON number para
string, nem de números para descrição/categoria. Para a resposta, garantir
escala 2 com arredondamento proibido e usar representação decimal sem expoente.
Os casos de limite e formato estão em AC-DES-004/005/018.

Aplicar trim exatamente sobre o conjunto de caracteres de spec.md. Usar
contagem de pontos de código, não String.length() para o limite de descrição.
Validar estrutura antes do domínio: ausente, nulo, tipo incorreto ou propriedade
extra geram 400; strings presentes com conteúdo inválido geram 422.
Não confiar apenas nos defaults do desserializador para esses comportamentos.
O DTO de entrada usa uma fábrica Jackson que verifica exatamente as quatro
propriedades textuais antes da criação do record. JSON duplicado ou com
conteúdo adicional após o objeto também é rejeitado. A validação de domínio
é explícita no serviço, sem adicionar dependência de validação desnecessária.

Representar expenseDate como LocalDate depois de parsing estrito do formato
e calendário, sem aceitar timestamps ou completar componentes. Usar Clock
injetável e ZoneId America/Sao_Paulo; capturar a referência uma vez por comando.
Não usar CURRENT_DATE do PostgreSQL nem o fuso padrão da JVM para a regra.
Evitar CHECK dinâmico de data futura no banco, que dependeria do relógio e do
fuso da sessão; a regra pertence ao serviço testado com Clock fixo.

### Transação, consulta e falhas

O cadastro é transacional. Só construir/enviar a confirmação 201 após a
transação do serviço terminar com commit bem-sucedido; falha no commit não
retorna sucesso. A consulta usa ordenação explícita no banco e devolve DTOs,
sem depender da ordem física da tabela ou da memória do cliente.

Não há repetição automática de POST, chave de idempotência ou deduplicação.
Testar separadamente rejeição antes de gravação, falha com rollback e perda
de resposta depois de commit. As duas últimas situações não devem ser
confundidas na apresentação ao usuário.

Centralizar Problem Details segundo o [contrato](contracts/openapi.yaml).
Mapear também os erros de parsing e negociação HTTP; devolver mensagens
seguras e erros por campo, sem SQL ou conteúdo sensível. Para 400, 406, 415,
500 e 503, errors é vazio; em 422, contém ao menos uma violação de domínio.
Rejeitar query não suportada e corpo no GET. Manter Cache-Control: no-store.

O contrato não exige Location sem um recurso consultável por id. CORS OPTIONS
é infraestrutura do navegador, não um terceiro endpoint funcional. Não criar
rotas de edição, exclusão, filtros, resumo ou consulta individual por engano.

## 4. Flutter e integração local

Adicionar o pacote http para comunicação compartilhada em Android/web,
registrando a versão resolvida em pubspec.lock. Manter o restante das
dependências existentes. Configurar a URL-base por parâmetro de execução
(por exemplo, API_BASE_URL via dart-define), sem credenciais no aplicativo.

Organizar os arquivos da funcionalidade em frontend/lib/features/expenses/,
com modelo, cliente da API, tela de listagem e formulário. Injetar o cliente
HTTP para permitir testes sem rede. Manter o tema e o nome FinTrack.

Tratar dinheiro usando strings e centavos inteiros; o limite equivale a
99.999.999.999 centavos e cabe na representação inteira exata do alvo web.
Não converter via double.parse, num.parse ou formatação de ponto flutuante.
Produzir a string decimal da API por operações de texto/inteiros. Exibir reais
com duas casas e rótulos de categorias em português. Datas são componentes
civis; evitar toUtc()/conversão de fuso na serialização da data da despesa.

O formulário não presume a data de hoje a partir do aparelho. Valida formato
e calendário localmente e apresenta a rejeição autoritativa de data futura
do servidor. Não é necessário incluir biblioteca de fuso ou um endpoint de
relógio para este recorte.

Estados da interface devem distinguir envio, rejeição por campo, resultado
incerto, cadastro confirmado e consulta posterior falha. Desabilitar o botão
durante envio, preservar campos em falhas e não repetir POST automaticamente.
Testar os ciclos de vida para que uma resposta atrasada não substitua o
resultado de uma consulta mais recente ou atualize uma tela já encerrada.

### Execução controlada

- Web em http://localhost:3000; API em http://localhost:8080.
- Usar bind local 127.0.0.1 do back-end na execução de demonstração, sem expor o
  serviço publicamente. CORS permite a origem exata http://localhost:3000,
  métodos GET/POST e preflight necessário, com Content-Type/Accept e sem
  credenciais. Não usar origem universal como substituto de configuração.
- Android via emulador ou dispositivo conectado com encaminhamento local
  adb reverse tcp:8080 tcp:8080; registrar o caminho utilizado na evidência.
  A URL da API no aplicativo pode então continuar em localhost:8080.
- Verificar INTERNET e permissão de HTTP local na configuração Android de
  debug. O manifesto debug existente já contém INTERNET; não ampliar uma
  configuração de produção para viabilizar a demonstração.
- Registrar versões de um emulador/dispositivo Android e um navegador
  Chromium disponíveis. Essa é uma matriz de demonstração proposta, sem
  resolver PD-002 ou declarar suporte a iOS/outros navegadores.

## 5. Estratégia de testes

A etapa atual executa os testes de regras, persistência e API. Testes Flutter
e aceitação manual Android/web permanecem pendentes; resultados e cobertura
por critério são registrados em tasks.md após verificação.

| Camada | Casos que precisam comprovar comportamento | Critérios |
| --- | --- | --- |
| Unidade Java | Trim Unicode/contagem de caracteres, categorias, dinheiro (formato, escala, limites), calendário e virada do dia com Clock fixo. | AC-DES-002 a AC-DES-006, AC-DES-018 |
| Persistência PostgreSQL/Testcontainers | Migração em banco vazio, segunda inicialização, restrições, preservação decimal e consulta com data/UUID empatados. Testar rollback e permanência após recriar o contexto sem destruir o container. | AC-DES-001/004/008/012 |
| HTTP com porta aleatória | POST 201 + GET, strings monetárias, formato de data, 400/406/415/422/500/503, propriedades extras/tipos, corpos e queries não suportados, validação sem gravação e sanitização. | AC-DES-001/005/007/009/017 |
| Contrato | Validar OpenAPI, referências e exemplos; comparar corpos reais, cabeçalhos e status com os schemas. Testar explicitamente as regras semânticas que o schema não prova. | AC-DES-001 a AC-DES-009, AC-DES-017 |
| Unidade Dart/cliente HTTP falso | Parsing sem ponto flutuante, normalização de vírgula/ponto, datas civis, categorias, URLs, respostas válidas, inválidas e timeout sem retry de POST. | AC-DES-004/005/007/010/018 |
| Widgets Flutter | Formulário, erros por campo, botão durante envio, lista ordenada pelo servidor, estados vazio/erro/carregamento, cadastro seguido de GET falho e respostas fora de ordem. | AC-DES-001/003/009/010/011/014 |
| Aceitação local | Cadastro nos dois sentidos Android/web; reinício preservando histórico; responsividade, rótulos e teclado. Usar somente dados fictícios. | AC-DES-012/013/015/016 |
| Regressão | Teste de saúde/banco existente; inicialização Flutter com a nova tela; Compose e documentação quando afetados na implementação. | AC-DES-017; bootstrap preservado |

Usar PostgreSQL isolado por Testcontainers para **todos** os testes
automatizados com banco, reutilizando @ServiceConnection nos testes Spring.
No teste de reinício, JUnit mantém o container vivo entre dois contextos;
as propriedades de conexão vêm exclusivamente desse container e sobrepõem
os valores locais por argumentos da aplicação. Não configurar
testes para ler .env, usar o PostgreSQL de desenvolvimento ou substituí-lo
por H2. Cada teste controla seus dados e limpa apenas seu banco isolado.

Para indisponibilidade e falha inesperada no HTTP, usar substituição controlada
da dependência em testes próprios, mantendo o teste de sucesso ligado ao
PostgreSQL real isolado. Para perda de resposta após commit, combinar o teste
de persistência com simulação no cliente/transporte; não deduzir esse caso
apenas de um mock que nunca gravou.

Não utilizar o dia de execução como dado esperado. Casos de fuso fixam
2026-12-20T02:59:59Z e 2026-12-20T03:00:00Z. Casos monetários incluem mínimo,
máximo e frações de centavo; verificam cada valor, sem introduzir resumo mensal.

## 6. Comandos e evidências futuras

Usar os comandos de [AGENTS.md](../../AGENTS.md): selecionar JDK 21, executar
backend/mvnw.cmd verify com Docker ativo e, em frontend/, executar flutter pub
get, dart format --output=none --set-exit-if-changed lib test, flutter analyze,
flutter test e flutter build web. Manter testes de integração descobertos por
verify; se nomes/execução adicionais forem introduzidos, configurar sua inclusão
explicitamente e conferir os relatórios para evitar testes não executados.

Para a aceitação manual, usar o Compose apenas como ambiente de demonstração
e as instruções de variáveis locais do README. Não executar limpeza destrutiva
do volume. A reinicialização deve preservar os dados fictícios cadastrados.

Registrar resultados vinculados a cada AC-DES: comando/cenário, ambiente,
resultado, data e eventual impedimento. Um build web não comprova a execução
Android, o teste do bootstrap não comprova despesas e uma lista de critérios
não comprova aceite. Falta de Docker, dispositivo ou navegador deixa os
respectivos critérios pendentes, com motivo explícito.

Na revisão documental, verificar links locais, coerência dos arquivos,
estrutura OpenAPI, referências e exemplos. A etapa atual exige Maven verify;
builds Flutter não se aplicam, pois o front-end não é alterado. Conservar
RF-003/RF-004 e as parcelas pendentes dos critérios compostos conforme a
tabela de rastreabilidade de spec.md.

## 7. Referências do contrato

- [OpenAPI 3.1.1](https://spec.openapis.org/oas/v3.1.1.html): descrição dos endpoints e schemas.
- [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457.html): estrutura de Problem Details e extensões.
- [PostgreSQL 18 — tipos numéricos](https://www.postgresql.org/docs/18/datatype-numeric.html): precisão, escala e comportamento de atribuição a NUMERIC.

## 8. Execução da etapa Flutter

Implementada a abordagem de estado local e HTTP injetável. Comandos web e
Android, incluindo API_BASE_URL e adb reverse, estão em [frontend/README.md](../../frontend/README.md).
As evidências e pendências foram registradas na seção 7 de tasks.md.
