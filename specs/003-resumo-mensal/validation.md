# Validação — 003 Resumo mensal de despesas

## Conferência final das evidências — 2026-12-24

Na retomada, conferi os registros da execução de 23/12/2026. O Maven
registrou 214 testes aprovados e o Flutter registrou 69. Os logs confirmam
análise estática sem problemas e geração do build web. A verificação final
dos 269 links relativos encontrou todos os destinos e `git diff --check`
terminou com código 0.

| Plataforma | Resultado e alcance |
| --- | --- |
| Web | Chrome com API e PostgreSQL reais confirmou cadastro, listagem, filtros, resumo, recarga, persistência após reinício, validações e recuperação de falhas de comunicação. O banco preservou o registro anterior e os sete cadastros fictícios da sessão. |
| Android | Execução bloqueada pela ausência de aparelho ou emulador. T15, intercâmbio nos dois sentidos e aceite multiplataforma de CA-007, CA-008 e CA-010 continuam abertos. |

As evidências de integração vêm do tráfego HTTP, da interface e das consultas
ao PostgreSQL. Os testes de widget cobrem a inversão da ordem das respostas
de AC-RM-12. A reprodução dessa corrida com a API real e a auditoria completa
com tecnologia assistiva seguem pendentes.

## Retomada com integração real — 2026-12-23

Revisão de [spec](spec.md), [plano](plan.md), [tarefas](tasks.md),
[OpenAPI](contracts/openapi.yaml) e [ADR-0009](../../docs/adr/0009-resumo-mensal-de-despesas.md).
**Back-end, testes Flutter, build web e fluxo web real aprovados nesta retomada.**
Android e aceite multiplataforma permanecem pendentes. Este registro atualiza
a situação histórica da seção final, em que o Docker estava indisponível.

### Ambiente e verificações repetidas

- Windows 10 build 19045.6466, JDK Temurin 21.0.13.1, Maven Wrapper 3.10.2,
  Flutter 3.47.9 e Dart 3.13.7. WslService `Running`, Docker Engine 29.10.2
  e PostgreSQL `postgres:18` (18.7 nos testes).
- Git em `main`, HEAD `e8e8fb7`, alterações anteriores preservadas. A revisão
  confrontou validação lexical, limites `YearMonth`, agregação escalar,
  `BigDecimal`, DTOs, Problem Details, CORS, contrato anterior, modelo Flutter
  de string decimal, período aplicado independente e gerações de consulta.
  Nenhuma divergência funcional exigiu alteração de código.
- `docker compose config --quiet` passou e `docker compose up -d --wait`
  iniciou a instância existente saudável. Testes automatizados Java usaram
  bancos PostgreSQL isolados por Testcontainers. O Compose foi utilizado
  somente na demonstração manual.

| Verificação | Resultado observado |
| --- | --- |
| `mvnw.cmd -B -Dlogging.level.org.hibernate.SQL=DEBUG verify` | **BUILD SUCCESS**, 214 testes, zero falhas, erros ou ignorados. 74 API HTTP, 3 falhas, 1 persistência/reinício, 55 período, 75 cadastro, 5 MVC e 1 saúde. |
| SQL executado na integração | `select sum(e1_0.amount) from expenses e1_0 where e1_0.expense_date between ? and ?` observado no Hibernate/PostgreSQL. A consulta retorna um escalar decimal. |
| `flutter pub get` | Passou, lockfile e dependências preservados. |
| `dart format --output=none --set-exit-if-changed lib test` | Passou, 9 arquivos e zero alterações. |
| `flutter analyze` | Passou, sem problemas. |
| `flutter test --concurrency=1 --reporter expanded` | **69 testes aprovados**, incluindo os 45 anteriores e os 24 novos. |
| `flutter build web --dart-define=API_BASE_URL=http://localhost:8080` | Passou em 44,6 s, `build/web` gerado e usado na integração. |
| `flutter devices` / `flutter emulators` | Chrome 159.0.8154.113 e Edge 159.0.4402.78 encontrados, além do desktop Windows. Nenhum Android/AVD disponível. |
| Revisão documental e contratual | Três contratos OpenAPI lidos como YAML, 69 referências internas resolvidas e 20 exemplos conferidos. Links relativos, critérios e `git diff --check` conferidos. |

A primeira repetição Flutter encontrou `PathExistsException` no cache de
compilação de testes e ficou travada. Foi encerrado apenas o runner
identificado e removido o diretório gerado `frontend/build/test_cache` após
conferir o caminho. A suíte sequencial passou integralmente. Uma primeira
tentativa do build foi interrompida pelo PowerShell ao tratar um aviso nativo
em stderr como erro terminante. O build repetido com tratamento normal de
avisos passou. Os avisos de Wasm e CupertinoIcons ausente continuam
não bloqueantes, com MaterialIcons utilizado pelo aplicativo.

### Web real — aprovada nos cenários executados

Chrome 159.0.8154.113, em contexto headless isolado de Playwright, servindo
o build Flutter recém-gerado no JDK `jwebserver` em `http://localhost:3000`,
API Spring Boot em `http://localhost:8080` e PostgreSQL Compose real. A
automação do navegador interativo estava indisponível, por isso foi usado
um executor de testes de navegador dedicado. Acessibilidade foi habilitada
por foco/Enter no controle do Flutter. Foram observados os rótulos, a árvore
de acessibilidade, capturas visuais e as respostas HTTP efetivas. Nenhuma
resposta da API foi substituída por mock ou payload simulado.

Estado inicial observado pela API e navegador: um registro fictício anterior
de 19/12/2026, R$ 35,90. Novembro/outubro estavam vazios. Na primeira
execução foram cadastradas pela interface, com cinco respostas 201 reais,
as despesas fictícias abaixo.
Os registros ficam identificados no banco de demonstração.

| Descrição | Data | Valor (`amount`) | ID persistido |
| --- | --- | --- | --- |
| Validacao 003 web 2245 A | 01/11/2026 | `0.10` | `64260b10-d09b-442f-b96d-b18cf1a23ec3` |
| Validacao 003 web 2245 B | 30/11/2026 | `0.20` | `a824f884-a70d-4725-88cc-7e3eb4fa5863` |
| Validacao 003 web 2245 Grande 1 | 01/10/2026 | `999999999.99` | `b7bcf1f9-5403-4a99-a8cf-14cdf765d636` |
| Validacao 003 web 2245 Grande 2 | 31/10/2026 | `999999999.99` | `07d1bfa2-a76d-4cb1-94ba-82b5968d89bb` |
| Validacao 003 web 2245 Pos-201 | 01/09/2026 | `0.01` | `8650e025-84b6-4d13-8d77-a0435f6103d2` |

Fluxos observados:

1. Abertura com Dezembro de 2026, R$ 35,90 e lista completa. Ano `0000` e
   intervalo invertido produziram mensagens locais sem novo GET. Editar mês
   conservou período e valor aplicados até Consultar resumo. Novembro vazio
   exibiu R$ 0,00 após HTTP 200 real.
2. Filtro de 01/11/2026 a 01/11/2026 vazio. Formulário vazio mostrou validações.
   Data 01/01/2099 foi rejeitada no POST real com 422/`FUTURE_DATE`, com
   formulário e dados preservados. Corrigir para 01/11 permitiu 201 de A,
   confirmação, item visível e total de novembro R$ 0,10.
3. Consultar dezembro preservou filtro de dia único. Cadastrar B em 30/11,
   fora de ambos os períodos então aplicados, manteve confirmação, total
   de dezembro e apenas A na lista filtrada. Consultar novembro produziu
   exatamente R$ 0,30. Limpar trouxe todos os registros. Intervalo 01/11 a
   30/11 incluiu ambas as datas-limite e excluiu outubro/dezembro.
4. Duas despesas máximas em outubro resultaram em `1999999999.98` na API
   e R$ 1999999999,98 na UI, inclusive viewport de 360 × 800. Em desktop
   (1280 × 900) e largura estreita, os campos, valor e ações ficaram legíveis.
   A navegação Ano → Tab → Enter consultou outubro de 2099 via GET real.
   Com latência de rede do Chrome temporariamente aumentada (sem alteração
   do conteúdo das respostas), foi observado carregamento, seguido de
   R$ 0,00. Outubro de 0001 e dezembro de 9999 foram aceitos. O filtro futuro
   de janeiro de 2099 exibiu vazio, e Tab/Enter aplicaram e limparam o filtro.
5. Recarregar a página em desktop disparou novos GETs reais, restaurou o
   período inicial de dezembro/lista completa e conservou os quatro registros
   cadastrados até aquele momento. A confirmação transitória desapareceu.
6. Após selecionar setembro, o quinto cadastro foi confirmado por 201 e
   apareceu na lista real. O Chrome bloqueou somente a requisição ao resumo
   para provocar falha de conexão, sem resposta HTTP simulada. A confirmação
   persistiu, o resumo apresentou erro sem total antigo e o retry, após
   desbloquear a URL, recuperou R$ 0,01 sem repetir o POST. O mesmo erro/retry
   do resumo foi exercitado no viewport estreito.
7. Cancelar um cadastro preservou resumo de novembro e filtro de dezembro.
   Interromper apenas o processo Spring Boot da validação, mantendo o banco
   saudável, gerou `ERR_CONNECTION_REFUSED` real. Atualizar resumo mostrou
   erro mantendo a lista. Atualizar lista mostrou erro próprio e retry, sem
   falso vazio nem total zero. Uma tentativa de cadastro sem API manteve
   dados/formulário, informou resultado não confirmado e não mostrou sucesso.
   Consultar histórico ainda indisponível manteve o formulário e os campos.
8. Reiniciar a API com o mesmo banco restaurou health UP. A consulta real
   de recuperação de histórico limpou o filtro após sucesso e retornou à
   lista completa, preservando a seleção de resumo. O retry do resumo
   restaurou novembro R$ 0,30 e a consulta de outubro retornou o total exato
   anterior. Nenhum POST automático foi registrado.

Na conferência após reinício, GET completo e SELECT direto no PostgreSQL
confirmaram seis registros (um preexistente e os cinco acima), zero registros
da tentativa `Validacao 003 web 2245 Falha`, totais de setembro `0.01`, outubro
`1999999999.98`, novembro `0.30` e dezembro `35.90`. Flyway validou uma única
migração, versão 1, `V1__create_expenses.sql` aplicada com sucesso. O hash
SHA-256 de V1 permaneceu `8B32411926C327CDD4608A63479DAB920B7337169481887683BF85C2410ACA31`.

O registro de tráfego do navegador contém 41 respostas HTTP reais (35 GET
200, cinco POST 201, um POST 422) e seis falhas de rede (duas requisições
ao resumo bloqueadas pelo navegador para testar recuperação, três GETs e
um POST com conexão recusada durante a parada real da API). As consultas
diretas adicionais à API confirmaram anos extremos/futuro 200/`0.00` e
400/`INVALID_REQUEST` para ano zero, mês `01`, ausente, repetido ou parâmetro
extra, com `instance` e `Cache-Control: no-store` corretos.

### Web real — cenários complementares de comunicação

Uma segunda execução no Chrome isolado completou dois cenários manuais
herdados de 001/002, com o mesmo build, API e PostgreSQL do fluxo anterior.

| Cenário | Evidência observada |
| --- | --- |
| Cadastro confirmado seguido de falha da listagem | Com resumo de novembro R$ 0,30 e filtro de 01/08/2026, o navegador bloqueou somente o GET filtrado. O POST real de `Validacao 003 web 2245 Lista-pos-201` retornou 201. A confirmação foi preservada, o resumo atualizado manteve R$ 0,30 e a lista mostrou sua mensagem de falha. Após desbloquear a URL, Tentar novamente recuperou o registro pelo GET filtrado, sem outro POST. |
| Perda da resposta após gravação | O POST de `Validacao 003 web 2245 Resposta-perdida` foi encaminhado uma única vez à API real. O executor recebeu o 201 com o ID persistido e descartou a resposta na conexão com o navegador, produzindo `ERR_CONNECTION_RESET`. A interface preservou os campos e informou cadastro sem confirmação. Consultar histórico recuperou o mesmo ID e valor `0.02` pelo GET real, limpou o filtro e preservou o resumo de novembro. Sem reenvio automático, consultar agosto exibiu R$ 0,03. |

Os dois registros adicionais foram confirmados também por SELECT direto:

| Descrição | Data | Valor (`amount`) | ID persistido |
| --- | --- | --- | --- |
| Validacao 003 web 2245 Lista-pos-201 | 01/08/2026 | `0.01` | `a33cbf79-9c68-4bb4-9d10-157797d661f6` |
| Validacao 003 web 2245 Resposta-perdida | 02/08/2026 | `0.02` | `4da8a13e-9205-41c4-858e-ca3087ff6051` |

O tráfego complementar registrou oito GET 200 e um POST 201 recebidos pelo
navegador, mais o 201 real capturado antes da interrupção da resposta, um
GET bloqueado e o POST com conexão interrompida. A consulta final ao banco
confirmou oito registros, sete criados nesta validação e um preexistente,
e zero registros da tentativa de cadastro com a API parada. Agosto somou
`0.03`, setembro `0.01`, outubro `1999999999.98`, novembro `0.30` e dezembro
`35.90`. Flyway continua com V1 aplicada com sucesso. Ao encerrar a
validação, os servidores temporários de API e web foram parados, as portas
8080 e 3000 ficaram livres e o PostgreSQL Compose permaneceu healthy com
os dados preservados.

Evidências complementares em `frontend/.dart_tool/summary-browser-supplemental.log`,
`summary-browser-supplemental-evidence.json`, `summary-browser-list-post201-error.png`,
`summary-browser-response-lost.png` e `summary-browser-lost-recovered.png`,
no mesmo diretório ignorado pelo Git.

Observação de acessibilidade: após limpar o filtro por teclado, o snapshot
AX do Chrome conservou temporariamente os valores anteriores dos dois
campos até receberem foco. A captura visual mostrou ambos vazios, o valor
dos inputs focados foi conferido vazio e novo snapshot confirmou a limpeza.
O fluxo real por teclado, o GET sem query e o resumo independente passaram.
Uma auditoria completa com tecnologia assistiva permanece pendente.

Evidências locais ignoradas pelo Git: `backend/target/summary-acceptance-verify.log`,
`backend/target/summary-acceptance-api.log`, `backend/target/summary-acceptance-api-restarted.log`,
`frontend/.dart_tool/summary-acceptance-flutter.log`, `summary-acceptance-flutter-retry.log`,
`summary-acceptance-build.log`, `summary-browser-evidence.json` e as capturas
`summary-browser-centavos.png`, `summary-browser-narrow.png`,
`summary-browser-post201-error.png`, `summary-browser-api-off.png`,
`summary-browser-recovery-down.png`, `summary-browser-reloaded.png` e
`summary-browser-recovered.png` no mesmo diretório `.dart_tool`.

### Android — pendente

`flutter devices` e `flutter emulators` foram repetidos e não encontraram
dispositivo Android ou AVD. A interface Android, a consulta cruzada nos dois
sentidos e a persistência observada pelo dispositivo não foram executadas.
Widgets e build web constituem evidências automatizadas próprias. T15 dos
recortes 002/003, RF-005 e as parcelas multiplataforma de CA-007/008/010
permanecem abertas, assim como tarefas de aceite de 001 ligadas ao Android.
PD-002/PD-005 e identidade futura de PD-001 continuam abertas.

### Rastreabilidade após a retomada

| Critério | Resultado e camada verificada |
| --- | --- |
| AC-RM-01 | Web real abriu/recarregou com dezembro local e lista completa. Virada de mês também coberta em widget. |
| AC-RM-02/03 | PostgreSQL Testcontainers: soma R$ 100,00 do cenário CA-005, limites inclusivos, meses/anos adjacentes, fevereiro e faixa extrema. Web real: meses distintos, datas-limite e totais conferidos. |
| AC-RM-04 | PostgreSQL real e web: meses vazios/futuros 200/zero, POST futuro 422, erro separado. |
| AC-RM-05 | PostgreSQL isolado: centavos, duas despesas máximas, duplicatas e muitos registros. Web real: R$ 0,30 e R$ 1999999999,98, inclusive largura estreita. Valor acima da faixa inteira exata do JavaScript coberto no cliente/widget controlado, sem alegar execução real desse valor extremo. |
| AC-RM-06/07/08 | HTTP com Testcontainers e unidade: obrigatoriedade, formato/ordem, query e corpo rejeitados, resposta/headers e validação anterior ao repo. Amostra reproduzida na API de desenvolvimento. |
| AC-RM-09/10 | Web real: edição, validação, aplicação explícita, atualização, filtro e resumo independentes, limites/limpeza/futuro. |
| AC-RM-11 | Web real: carregamento com latência, falha e recuperação, sem falso zero. Demais formatos/status e timeout exercitados por testes de cliente controlados. |
| AC-RM-12 | Gerações, A–B–A, resposta antiga e descarte verificados em widgets com ordem controlada; a corrida induzida não foi reproduzida na integração real. |
| AC-RM-13/14 | Web real: cadastros dentro/fora dos períodos, atualização após 201, falhas isoladas de resumo e lista após 201, retry, cancelamento, rejeição 422, serviço indisponível e perda de resposta após gravação, com recuperação pelo histórico real. Falha conjunta das consultas após 201 coberta por widgets. |
| AC-RM-15 | HTTP/Testcontainers e teste de falhas: contrato, 400/406/500/503, instance, headers e CORS. As exceções 500/503 são injetadas no repositório de teste, com contexto HTTP real. Web real comunicou com ambos endpoints e tratou perda de conexão. |
| AC-RM-16 | Web real, GET após recarga/reinício e SELECT preservaram registros e totais. Teste isolado de persistência passou. **Parcial:** Android/intercâmbio ainda pendentes. |
| AC-RM-17 | Web real nas larguras 1280 × 900 e 360 × 800, rótulos, teclado, carregamento, erro/retry e total longo. **Parcial:** Android e auditoria assistiva completa pendentes. |
| AC-RM-18 | SQL escalar SUM/BETWEEN executado no PostgreSQL, schema/V1 preservados, 214 testes e regressões aprovados. Dados exclusivamente fictícios. |

CA-005, parcela do resumo de CA-006 e CA-011 possuem evidências de agregação
real e apresentação web. A validação da web retomou os cenários pendentes
do filtro 002, incluindo aplicação/limpeza por teclado, cadastro com filtro,
limites, futuro/vazio, recuperação, recarga e layout, e os cenários herdados
de 001 de falha da lista após confirmação e perda de resposta após gravação.
T14 de 002/003 concluídas para a web. O aceite integrado do MVP e RF-005
continua parcial por Android.
Nenhuma tarefa dependente de Android ou de cenário manual não executado
foi encerrada por inferência. Os resultados dos recortes anteriores são
preservados em [001](../001-despesas/validation.md) e [002](../002-filtro-periodo/validation.md).

---

# Histórico — validação anterior com Docker indisponível

Data: 2026-12-23. [Spec](spec.md), [plano](plan.md), [tarefas](tasks.md),
[contrato](contracts/openapi.yaml) e [ADR-0009](../../docs/adr/0009-resumo-mensal-de-despesas.md).
Regras aprovadas em 2026-12-22, back-end e Flutter implementados. A validação
automatizada do Flutter está aprovada; a integração PostgreSQL do back-end e
o aceite multiplataforma dependem das execuções pendentes descritas abaixo.

## Ambiente e preservação

- Windows 10 build 19045.6466, JDK Temurin 21.0.13.1, Maven Wrapper 3.10.2,
  Flutter stable 3.47.9 e Dart 3.13.7.
- `flutter devices` encontrou Windows, Chrome 159.0.8154.108 e Edge
  159.0.4402.72. Nenhum Android conectado e `flutter emulators` informou
  ausência de fontes de AVD. PD-002 (matriz oficial) continua aberta.
- WslService permaneceu em `STOP_PENDING`; `docker info` falhou porque o
  pipe `dockerDesktopLinuxEngine` estava indisponível. A tentativa anterior
  de iniciar o serviço Windows foi recusada por falta de acesso.
- Git em `main`, com trabalho anterior de 001/002/003 preservado. V1,
  schema, dependências, `pubspec.lock` e banco de desenvolvimento preservados.
  Os testes PostgreSQL estão configurados por Testcontainers isolado e
  não leem o `.env` de desenvolvimento. Não houve commit ou push.

## Verificações automatizadas

| Comando | Resultado observado |
| --- | --- |
| `mvnw.cmd -B -Dtest=ExpensePeriodTests,ExpenseValidatorTests,ExpenseSummaryWebTests verify` em 2026-12-22 | **Passou**: BUILD SUCCESS, 135 testes sem falhas/erros/ignorados. |
| `mvnw.cmd -B -Dlogging.level.org.hibernate.SQL=DEBUG verify` em 2026-12-23 | **Falhou por ambiente**: 214 casos reportados, 135 passaram, 79 erros e 0 falhas de asserção/ignorados. Os contextos Testcontainers não inicializaram por Docker indisponível. A compilação de código e testes passou. |
| `flutter pub get` | **Passou**, sem alteração de dependências/lockfile. Quatro pacotes têm versões mais novas fora das restrições atuais. |
| `dart format lib test` e `dart format --output=none --set-exit-if-changed lib test` | **Passaram**, 9 arquivos, 0 alterações na verificação final. |
| `flutter analyze` | **Passou**, sem problemas. |
| `flutter test --reporter expanded` | **Passou**, 69 testes (45 anteriores e 24 novos). |
| `flutter build web --dart-define=API_BASE_URL=http://localhost:8080` | **Passou**, build em 88,6 s, `build/web` gerado. |
| `flutter test --platform chrome --reporter expanded test/expenses_api_test.dart test/summary_widget_test.dart` (verificação adicional) | **Interrompido** após cerca de 4 minutos sem avançar do carregamento da suíte. O Chrome headless iniciou, mas nenhum teste de navegador foi executado; ao encerrar o runner, as suítes reportaram conexão encerrada antes de carregar. |

Na verificação Java completa, os 55 testes de período, 75 de cadastro e 5
de MVC passaram. Os 74 casos de API, 3 de falhas, 1 de persistência/reinício
e 1 de saúde ficaram com erro de inicialização da infraestrutura. Testcontainers
reportou `Could not find a valid Docker environment`. A revisão de código
confirma a consulta JPQL `SUM` com `BETWEEN`, `YearMonth`, `BigDecimal` e
transação somente leitura. A execução da consulta em PostgreSQL será
comprovada depois da recuperação do Docker.

Nos primeiros testes Flutter, o novo cartão deslocou os controles da lista
para fora do viewport em alguns cenários. As interações dos testes foram
ajustadas para realizar a rolagem e renderização antes de tocar os controles.
Os mocks dos testes anteriores passaram a responder ao GET inicial de resumo
sem alterar as expectativas de cadastro/listagem/filtro. A suíte final passou.
O build web emitiu os avisos de recomendação de Wasm e fonte CupertinoIcons
ausente (o projeto utiliza MaterialIcons), sem impedir a geração.

Logs ignorados pelo Git em `backend/target/summary-maven-reverify.log`,
`backend/target/summary-unit-verify.log`,
`frontend/.dart_tool/summary-flutter-test.log` e
`frontend/.dart_tool/summary-flutter-build.log`. A tentativa adicional de
Chrome está em `frontend/.dart_tool/summary-flutter-chrome.log`.

## Cobertura e rastreabilidade

| Critério | Evidência e alcance |
| --- | --- |
| AC-RM-01 | Widget com relógio local injetável testa dezembro/janeiro, abertura, reabertura e lista completa. A confirmação em dispositivos reais permanece pendente. |
| AC-RM-02 | Caso PostgreSQL com primeiro/último dia e meses/ano adjacentes escrito e compilado. Widget apresenta R$ 100,00 com resposta controlada. Soma real e CA-005 ainda dependem de Testcontainers/API real. |
| AC-RM-03 | Unidade/MVC verificam limites inclusivos, fevereiro comum/bissexto e anos 0001/9999. Fixtures PostgreSQL de viradas e mês inteiro compiladas; execução pendente. |
| AC-RM-04 | MVC e widgets verificam `0.00` como sucesso e erro separado; cliente aceita consultas futuras. Mês vazio no banco real pendente. |
| AC-RM-05 | Cliente/widget preservam `0.30`, `1999999999.98`, `90071992547409.93` e strings longas, sem conversão monetária numérica. O build web passou, mas a tentativa adicional de teste no Chrome ficou bloqueada no carregamento. A prova de `0.10 + 0.20`, duplicatas e agregado grande no PostgreSQL continua pendente (CA-011). |
| AC-RM-06 | Cliente verifica URI com ano de quatro dígitos, mês canônico e resposta estrita; MVC confirma DTO/headers. Ordem invertida e consulta nas extremidades via HTTP/PostgreSQL dependem da integração Java. |
| AC-RM-07/08 | Unidade e MVC com repo simulado validam formatos, obrigatoriedade, duplicatas, 400 antes do repo; baterias HTTP com codificação, corpo e demais parâmetros compiladas, porém bloqueadas pelo Docker. |
| AC-RM-09 | Widget valida ano localmente, edita sem consulta, aplica 0001/9999 e usa período aplicado em Atualizar resumo/Tentar novamente. |
| AC-RM-10 | Widget comprova independência de GETs/estado ao filtrar, alterar resumo e limpar a lista com resumo em carregamento. |
| AC-RM-11 | Cliente testa status 400/406/500/503 e inesperados, JSON/resposta incompatível, timeout e desconexão. Widgets verificam erro, ausência de valor antigo, nova tentativa e zero válido. |
| AC-RM-12 | Widgets controlam respostas atrasadas, A–B–A, repetição do mês, erro/sucesso fora de ordem, atualização pós-cadastro e descarte da tela. |
| AC-RM-13/14 | Widgets atualizam lista e resumo após 201 com períodos distintos, falha isolada ou conjunta, confirmação preservada e retry sem POST. Cancelamento e recuperação de cadastro incerto mantêm a seleção do resumo e o fluxo anterior da lista. |
| AC-RM-15 | MVC verifica 400/406/500/503, instance correspondente, no-store, CORS e rotas anteriores; API HTTP com Testcontainers e regressão completa ainda bloqueadas. |
| AC-RM-16 | Reabertura no widget; teste Java de reinício/total compilado. Persistência e intercâmbio real Android/web não executados nesta etapa. |
| AC-RM-17 | Widgets em viewport desktop e 360 × 800 exercitam rótulos, valores longos, erros e interação por teclado. Aceite real nas duas plataformas pendente. |
| AC-RM-18 | Revisão da consulta escalar e teste MVC verificam chamada exclusiva do agregado/inclusão das datas. V1 hash idêntico, sem migração. Testes Java de banco e validação completa permanecem bloqueados. |

## Pendências de aceite

1. Recuperar Docker/WSL e reexecutar `mvnw.cmd verify` completo com
   PostgreSQL Testcontainers. Verificar execução SQL do agregado e todos
   os testes de integração, incluindo regressões e reinício. T04–T07 e
   a parcela Java de T13 continuam abertas.
2. Realizar os fluxos web com API/PostgreSQL reais e dispositivo/emulador
   Android, inclusive intercâmbio e persistência. T14/T15 e aceite de
   RF-004/RF-005 continuam pendentes. O build e os testes com MockClient
   comprovam somente seus respectivos ambientes e cenários.
3. Preservar as pendências de [001](../001-despesas/validation.md) e
   [002](../002-filtro-periodo/validation.md) até haver evidência específica.
   PD-002, PD-005 e identidade futura de PD-001 permanecem abertas.

A situação de cada tarefa está em [tasks.md](tasks.md). A entrega continua
limitada à demonstração controlada com dados fictícios, conforme o PRD.
