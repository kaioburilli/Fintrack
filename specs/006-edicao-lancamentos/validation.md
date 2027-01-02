# Validação — Edição de lançamentos

Data: 2026-12-28. Especificação, plano, contrato e ADR-0011 aprovados pelo
responsável pelo produto nesta sessão. Implementação realizada sem commit/push.
Aceite multiplataforma permanece parcial conforme os limites abaixo.

[Spec](spec.md) · [Plano](plan.md) · [Tarefas](tasks.md) ·
[Contrato](contracts/openapi.yaml) · [ADR-0011](../../docs/adr/0011-edicao-condicional-de-lancamentos.md).

## Resultado e arquivos

- Persistência: [V3](../../backend/src/main/resources/db/migration/V3__add_entry_versions.sql)
  acrescenta version BIGINT NOT NULL DEFAULT 0 e CHECK não negativa em ambas as
  tabelas. V1/V2 e registros anteriores preservados; entidades Expense/Income
  usam @Version. No-op também consome versão por incremento otimista forçado.
- API: ExpenseController/IncomeController e seus serviços adicionam GET/PUT
  individuais. Reutilizam CreateExpenseRequest/CreateIncomeRequest e os
  validadores existentes. Somente entidade gerenciada é alterada; sem upsert,
  novo id, tipo editável ou campo version no DTO. EntryVersion valida UUID/tag;
  VersionedRecord é interno. ExpenseErrorHandler trata 404/412/428 e locking
  inclusive no commit; ExpenseWebConfiguration preserva rotas antigas/CORS.
- Flutter: ExpensesApi/IncomesApi e
  [entry_editing_api.dart](../../frontend/lib/features/expenses/entry_editing_api.dart)
  fazem GET/PUT, preservam tag com aspas e classificam conflitos/incerteza sem
  retry de escrita. Os formulários existentes em expenses_page.dart e
  income_panel.dart agora distinguem cadastro/edição; GET obrigatório,
  cancelamento, bloqueio de duplo envio/saída durante PUT, rascunho preservado,
  confirmação de substituição e recargas independentes com períodos mantidos.
- Documentação: README da raiz e frontend, PRD §13, ADR/índice e recorte 006
  atualizados. Contratos 001–005 e demais documentos históricos preservados.
- Dependências: somente integration_test do SDK como dev_dependency Flutter,
  com pubspec.lock versionado e transitivas de teste; sem dependência nova de
  produção e sem mudança de pom.xml.

## Back-end e PostgreSQL isolado

Ambiente: JDK 21.0.13, Maven Wrapper do projeto, Docker Desktop 29.10.2,
PostgreSQL 18.7 em Testcontainers. Todos os testes usam instâncias isoladas;
não usam .env nem o banco de desenvolvimento.

Comando, na pasta backend, após selecionar JAVA_HOME conforme AGENTS.md:

```powershell
.\mvnw.cmd verify
```

**Resultado: BUILD SUCCESS; 387 testes, zero falhas, erros ou ignorados.**

Evidência nova: [EntryEditingApiTests](../../backend/src/test/java/dev/fintrack/EntryEditingApiTests.java)
(23 casos parametrizados/individuais) e
[EntryVersionPersistenceTests](../../backend/src/test/java/dev/fintrack/EntryVersionPersistenceTests.java).

Cobertura: ambos os tipos, cada campo e todos juntos, identidade/cardinalidade,
escala monetária exata, domínio inválido sem modificar versão/dados, UUID e
tipo errado, propriedades extras/imutáveis, inexistência sem criação,
400/404/406/412/415/422/428/500/503, headers/mídia/Problems e CORS.
Triggers deferred de UPDATE comprovam que erro no commit não retorna sucesso
e faz rollback de dados e versão; mensagens não expõem SQL/credenciais.

Duas transações coordenadas após leitura do mesmo registro comprovam um
commit e um conflito, tanto para alterações efetivas quanto para no-op.
A→B→A não revalida tag antiga. Teste de upgrade parte de V2 com as duas tabelas
populadas, aplica V3, confere dados/ids/índices/versões/check, edita, reinicia o
serviço e confere DTOs e tags preservados, sem reaplicar migração. Também há
regressão integral de cadastro/lista/filtro/resumos e resultados positivo,
zero e negativo após alteração de valor/data/mês.

A primeira execução completa revelou somente o mock de EntityManager ausente
no teste MVC legado de resumo. Ele foi acrescentado; nenhum comportamento
antigo foi relaxado. Expectativas de migrações aplicadas passaram de duas
para três nos testes de persistência existentes.

## Cliente e widgets Flutter

Ambiente: Flutter stable 3.47.9 / Dart 3.13.7. Na pasta frontend:

```powershell
dart format --output=none --set-exit-if-changed lib test integration_test
flutter analyze
flutter test --concurrency=1
```

**Resultado: formatação sem diferenças; analyze sem issues; 197 testes
aprovados.** A opção concurrency=1 mantém a suíte completa e evita colisão
de cache no diretório sincronizado pelo OneDrive.

- [entry_editing_api_test.dart](../../frontend/test/entry_editing_api_test.dart):
  52 casos, dois tipos, corpo/tag/id/moeda/normalização, headers sem distinção
  de caixa, PUT sem ETag de resposta, erros conhecidos, rede/timeout/JSON/mídia
  inválidos e ausência de reenvio automático.
- [entry_editing_widget_test.dart](../../frontend/test/entry_editing_widget_test.dart):
  22 casos, GET antes de editar, loading/retry/404, cancelamento sem PUT,
  duplo envio/voltar durante gravação, 422 com campos preservados, conflito,
  recarga confirmada/cancelada/falha, escrita incerta, dispose, A–B–A de GET,
  PUT atrasado de outro id e confirmação com falhas independentes. Os testes
  de integração da tela preservam filtros, mês, campos ainda não aplicados
  e consultas da outra aba, inclusive item que sai do filtro após editar.
- As suítes anteriores permanecem incluídas, com precisão, sinais/zero,
  layouts estreitos/largos, teclado e proteção de consultas fora de ordem.

Falhas encontradas e corrigidas: comparação case-insensitive de ETag e cópia
mutável do mapa de erros antes de resetar/editar formulário. A preservação
de rascunho após falha não depende de um mapa mutável fornecido pelo transporte.
GET e PUT ignoram resultados de gerações/ids anteriores.

O comando padrão flutter test também foi tentado; houve PathExistsException
ao copiar cache de compilação no OneDrive. Uma tentativa simultânea de suíte e
integração encontrou bloqueio em unit_test_assets. As execuções foram separadas,
somente pastas geradas foram arquivadas dentro de frontend/build, e a suíte
completa passou com concurrency=1. Não houve exclusão de fonte ou dados.

## Build web

`flutter build web` passou e gerou frontend/build/web. A primeira geração
levou 87 segundos, com avisos não impeditivos de dry run Wasm e fonte Cupertino
não utilizada. A aplicação usa MaterialIcons. Nenhum servidor Flutter estava
rodando na pasta durante o build. Depois da última integração Android, o build
final também passou em 79,2 segundos, com os mesmos avisos não impeditivos.
Builds e testes foram executados em sequência na conferência final.

## Integração web real — evidência separada

Chrome 159.0.8154.113, build web servido em http://localhost:3000, API Spring
em http://localhost:8080 e PostgreSQL do Compose. Perfil temporário exclusivo;
nenhuma sessão pessoal foi usada para os testes. Depois da instabilidade da
automação nativa, as interações foram executadas numa instância headless
isolada, por entrada real de mouse/teclado do protocolo de teste do navegador.

Registros fictícios criados e preservados:

| Tipo | UUID | Resultado persistido |
| --- | --- | --- |
| Despesa web | 5a9c7106-19db-4b6d-a606-9562ebabac0d | Validacao006 web expenses editada; 0.20; 2026-12-28; versão 2 |
| Receita web | c240179b-5555-4a6e-9598-79c2d785e984 | Validacao006 web incomes concorrente; 0.40; 2026-12-28; versão 2 |

Evidências efetivas:

1. Abertura pela lista executou GET e habilitou edição com tag; PUT via
   navegador confirmou despesa de 0.10 → 0.20 e descrição alterada, mesmo id.
   O resumo de dezembro passou de despesas 36.00/resultado 64.10 para
   36.10/64.00, mantendo entradas 100.10 naquele momento. A leitura de ETag
   no JavaScript e a escrita com If-Match funcionaram através de CORS real.
2. Outro cliente HTTP alterou a receita enquanto o formulário web mantinha
   a tag antiga. Salvar retornou conflito, preservou “Rascunho web preservado
   006” e bloqueou novo envio. Carregar versão atual mostrou o diálogo de
   substituição e só então trocou dados/tag.
3. Bloqueio de rede no navegador durante PUT não confirmou sucesso, preservou
   campos e ofereceu consulta atual, sem reenvio. Após recuperação explícita,
   a mensagem informou que o GET não confirma a tentativa anterior.
4. Nova edição manual confirmou receita 0.30 → 0.40. Bloquear apenas o GET do
   resumo após o commit manteve “Receita atualizada com sucesso.”, recarregou
   a lista e exibiu erro/retry mensal separado. Consulta individual confirmou
   0.40 e versão 2. Bloqueios de rede foram removidos após o teste.
5. GETs reais no navegador consultaram as duas edições feitas no Android,
   ambas com 0.40 e data 2026-11-15, no mesmo banco.

Capturas do navegador de teste:
[abertura](web-inicial.jpg), [despesa confirmada](web-edicao-confirmada.png),
[conflito com rascunho](web-conflito.png), [resultado incerto](web-edicao-incerta.png),
[confirmação com resumo falho](web-sucesso-consulta-falha.png).

## Android real/emulador — evidência separada

Emulador Medium_Phone_API_37.0, serial emulator-5554, Android 17/API 37,
x86_64. HTTP somente no manifesto debug já existente; adb reverse 8080
mantém a API no loopback do computador. Nenhuma configuração de produção ou
exposição do serviço na rede foi adicionada.

```powershell
adb -s emulator-5554 reverse tcp:8080 tcp:8080
flutter test integration_test/entry_editing_live_test.dart -d emulator-5554 --dart-define=API_BASE_URL=http://127.0.0.1:8080
```

**Resultado: APK debug compilado/instalado; dois testes integrados aprovados
no dispositivo, em 55 segundos após a inicialização. Sem mocks HTTP/banco.**
O teste usa a aplicação real e fixtures identificáveis. Cobriu ambos os tipos,
GET atual, cancelamento sem mudança de ETag, PUT com id preservado, conflito
causado por outro cliente HTTP, rascunho preservado e recarga confirmada;
depois alterou valor para 0.20 e moveu para novembro com 0.40, retirando o item
do filtro de 15/10/2026 e a contribuição de 0.20 do resumo de outubro sem mudar
as seleções. Registros finais preservados:

| Tipo | UUID | Estado final |
| --- | --- | --- |
| Despesa Android | 78b0dfe7-2cb1-4451-b61d-26a22377453f | 0.40; 2026-11-15; versão 3 |
| Receita Android | b652825f-f845-4e28-8283-f7dbd4b44dd6 | 0.40; 2026-11-15; versão 3 |

O primeiro build Android falhou ao substituir mergeDebugAssets no OneDrive.
Somente essa pasta gerada foi arquivada dentro de frontend/build, sem apagar
fontes; a repetição compilou, instalou e executou os testes acima.

A conferência adicional web → Android passou após o reinício da API:
`flutter test integration_test/entry_editing_live_test.dart -d emulator-5554 --plain-name="live web changes visible on Android" --dart-define=API_BASE_URL=http://127.0.0.1:8080 --dart-define=LIVE_EXPENSE_ID=5a9c7106-19db-4b6d-a606-9562ebabac0d --dart-define=LIVE_INCOME_ID=c240179b-5555-4a6e-9598-79c2d785e984`.
APK recompilado em 30,4 segundos, instalado, e um teste integrado aprovado em
17 segundos após iniciar. O Android abriu despesa web 0.20 e receita web 0.40
e cancelou ambas as edições, mantendo ETags. O build incluiu a versão final
dos formulários e sua proteção contra respostas de outro registro.

**Limite visual:** a captura nativa do emulador falhou duas vezes com
“encode capture bitmap failed: window crop is outside captured monitor”,
inclusive após recuperar a janela. Portanto, os testes integrados no aparelho
não são apresentados como inspeção visual humana de teclado virtual/layout,
nem como teste em dispositivo físico. Essa parcela de AC-15 permanece pendente.

## Persistência real após reinício

A API desta tarefa foi encerrada e iniciada novamente com a mesma configuração
local e o mesmo volume Compose. Os quatro registros acima foram consultados
antes/depois; DTOs e ETags permaneceram idênticos. Actuator retornou UP; Flyway
validou três migrações, com schema já em V3, sem reaplicar/alterar V1/V2.
Além dessa verificação real, o teste Testcontainers cobre upgrade e reinício
isolados de ambas as entidades. Dados fictícios novos foram preservados.

## Matriz de aceite

| Critérios | Evidências | Situação |
| --- | --- | --- |
| AC-01–05 | EntryEditingApiTests; cliente e widgets de edição; web e Android reais | Verificados |
| AC-06 | Duas transações coordenadas, no-op, A→B→A e conflito HTTP real | Verificado |
| AC-07 | Widgets, conflito/diálogo web e teste Android integrado | Verificado |
| AC-08–09 | API e agregações, widgets de períodos e Android com mudança de mês/filtro | Verificados |
| AC-10 | Widgets com falhas isoladas/conjuntas e web com falha mensal após commit | Verificado |
| AC-11 | Cliente rede/timeout/200 inválido, widgets e escrita bloqueada na web | Verificado |
| AC-12 | Widgets A–B–A, id diferente durante PUT, dispose e regressões de lista/resumo | Verificado |
| AC-13 | Matriz HTTP/preflight/origem/headers e GET/PUT com CORS real no Chrome | Verificado |
| AC-14 | Upgrade V2 populado/reinício/checks e regressões completas; reinício real | Verificado |
| AC-15 | Widgets, web headless real e Android integrado no emulador; captura nativa falhou | Parcial; inspeção visual Android/teclado virtual e aparelho físico não realizados |

## Limites e pendências

Conferência documental final: 127 links relativos/âncoras verificados; YAML
sem chaves duplicadas, quatro operações, 184 referências resolvidas e 30
exemplos verificados nas restrições de schema aplicáveis. Não equivale à
metaschema OpenAPI completa. git diff --check passou; V1/V2 e pom.xml não
foram alterados. Comparação com a base inicial confirmou preservação de
ADRs 0007–0009 e tarefas/evidências 001/002 que já tinham alterações.

Não há commit, push, publicação, exclusão, autenticação ou conversão de tipo.
ADRs 0002/0003, PD-002/PD-005 e aceite multiplataforma anterior não foram
encerrados. Disputa coordenada foi provada no PostgreSQL e conflitos foram
exercitados no navegador e no Android contra outro cliente HTTP; não se afirma
uma disputa manual simultânea entre duas janelas nativas web/Android.

O acesso à sessão pessoal do Edge foi rejeitado pela revisão automática por
risco de expor abas privadas. Essa sessão não foi inspecionada; a validação
prosseguiu em perfis temporários exclusivos. O diálogo de conta do Edge
temporário não recebeu interação; os testes usaram Chrome isolado. A falha da
captura Android permanece registrada acima, sem impedir as demais verificações.

## Inventário de arquivos desta entrega

Caminhos abaixo são relativos à raiz. Arquivos com alterações anteriores e
sem relação com 006 foram preservados e não integram este inventário.

| Diretório | Arquivos criados ou alterados nesta implementação |
| --- | --- |
| backend/src/main/resources/db/migration/ | V3__add_entry_versions.sql |
| backend/src/main/java/dev/fintrack/entries/ | EntryEditException.java, EntryVersion.java, VersionedRecord.java |
| backend/src/main/java/dev/fintrack/expenses/ | Expense.java, ExpenseController.java, ExpenseService.java, ExpenseErrorHandler.java, ExpenseWebConfiguration.java |
| backend/src/main/java/dev/fintrack/incomes/ | Income.java, IncomeController.java, IncomeService.java |
| backend/src/test/java/dev/fintrack/ | EntryEditingApiTests.java, EntryVersionPersistenceTests.java, ExpensePersistenceTests.java, IncomePersistenceTests.java |
| backend/src/test/java/dev/fintrack/expenses/ | ExpensePeriodTests.java, ExpenseSummaryWebTests.java, ExpenseValidatorTests.java |
| backend/src/test/java/dev/fintrack/incomes/ | IncomeValidatorTests.java |
| frontend/lib/features/expenses/ | entry_editing_api.dart, expenses_api.dart, expenses_page.dart |
| frontend/lib/features/incomes/ | incomes_api.dart, income_panel.dart |
| frontend/test/ | entry_editing_api_test.dart, entry_editing_widget_test.dart |
| frontend/integration_test/ | entry_editing_live_test.dart |
| frontend/ | pubspec.yaml, pubspec.lock, README.md |
| docs/ | prd.md |
| docs/adr/ | 0011-edicao-condicional-de-lancamentos.md, README.md |
| specs/006-edicao-lancamentos/ | spec.md, plan.md, tasks.md, contracts/openapi.yaml, validation.md e cinco capturas web referenciadas acima |
| Raiz | README.md |

API e PostgreSQL locais permaneceram disponíveis ao final, com saúde UP e
volume preservado; emulador conectado. Servidor web temporário encerrado
(porta 3000 sem listener) e apenas navegadores de teste temporários fechados.
Logs, drivers auxiliares de validação e artefatos de build ficaram ignorados;
não foram incluídos nos arquivos de entrega.

## Retomada posterior — manutenção 007 (02/01/2027)

Os resultados acima preservam a execução de 28/12/2026. A nova verificação
da edição existente, incluindo receita 200.00/despesa 100.00 → 10.00,
diferença exata de 90.00, leitura JDBC independente e rejeição da versão
antiga, está no [relatório 007](../007-manutencao-e-demonstracao/validation.md).
Ele registra separadamente os comandos atuais, a integração Android e os
bloqueios da demonstração visível. O aceite parcial de AC-15 continua explícito;
esta referência não converte testes automatizados em inspeção visual/física.
