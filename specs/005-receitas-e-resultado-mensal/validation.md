# Validação — Receitas e resultado financeiro mensal

## Aprovação e escopo

Especificação, plano, contrato e ADR-0010 aprovados pelo responsável pelo
produto em 2026-12-26 nesta sessão, com autorização para implementar e validar.
Sem publicação, commit ou push. Não altera aceite histórico de 001–004,
PD-002/PD-005 ou restrições a demonstração local com dados fictícios.

Git inicial: mudanças já existentes em docs/prd.md, docs/adr/README.md,
ADR-0007, tarefas/evidências 001/002; ADRs 0008/0009 e arquivo de nome
semelhante a comando de commit não rastreados. Foram preservados. PRD e índice
receberam apenas a evolução pertinente, sem restaurar suas versões do HEAD.

## Banco e back-end — execução automatizada

- Migração nova: `V2__create_incomes.sql`; V1 permanece byte a byte inalterada.
  Tabela incomes com UUID, descrição, categoria, NUMERIC(11,2), received_date,
  NOT NULL/CHECKs e índice `(received_date DESC, id ASC)`. Sem dependências novas.
- `POST /api/v1/incomes`, `GET /api/v1/incomes` e
  `GET /api/v1/financial-summary` acrescentados. Rotas antigas preservadas.
- JdbcTemplate executa dois SUM/COALESCE escalares independentes na mesma
  instrução PostgreSQL. O serviço readOnly subtrai BigDecimal e serializa
  escala 2, inclusive resultado negativo e zero normalizado. Não materializa
  entidades para somar, não usa JOIN multiplicador ou teto individual no total.
- JDK 21.0.13.1; Maven Wrapper do projeto; Docker 29.10.2; PostgreSQL 18 em
  Testcontainers isolados. `mvnw.cmd verify`: **363 testes, 0 falhas, 0 erros,
  0 ignorados; BUILD SUCCESS**. Relatórios XML em backend/target/surefire-reports
  e log local ignorado `maven-verify.log` nesta pasta.
- IncomeApiTests: 64 cenários HTTP reais/PostgreSQL, abrangendo tipos/estrutura,
  todos os campos/categorias, formatos, datas, centavos/tetos, filtros inclusivos,
  ordenação UUID, mais de 31 registros, CORS, mídia, commit rejeitado e duplicatas.
- IncomeValidatorTests: 75 casos, incluindo trim Unicode, suplementares,
  precedência de erros, NUL, limite de 120 pontos de código, valores e Clock
  na virada de dia em São Paulo. Regressões de despesas permanecem executadas.
- IncomePersistenceTests: banco explicitamente migrado somente até V1,
  despesa preexistente inserida, aplicação aplica V2 e preserva id/valor antigo;
  checks/índice/escala verificados, segunda migração não reaplica, reinício
  preserva receitas. ExpensePersistenceTests conserva suas verificações e
  atualiza somente a expectativa de quantidade de migrações para duas.
- FinancialApiTests: vazio, só receitas, só despesas, 100.00 − 35.90 = 64.10,
  50.00 − 100.00 = -50.00, igualdade = 0.00, 0.10 + 0.20 = 0.30, limites do
  mês, bissexto, ano 0001/9999, virada anual, parâmetros/corpo inválidos e
  agregado `99999999999000.00` a partir de lançamentos individuais válidos.
- Concorrência: view bloqueante e advisory lock somente no PostgreSQL isolado
  coordenam a consulta de resumo com um novo commit de despesa. A resposta
  em andamento mantém 35.90/64.10; nova consulta vê 45.90/54.10, demonstrando
  um snapshot por instrução. A view/tabela são restauradas no finally do teste.
- FinancialWebTests: limites inclusivos, negativo grande, 400 antes do banco,
  negociação 406, indisponibilidade 503 versus falha 500, nenhum total parcial,
  instance correto, no-store e preflight sem acesso ao repositório.

Uma execução intermediária falhou ao reconfigurar um mock que já lançava
exceção. Corrigido com doThrow; suíte completa reexecutada e aprovada.

## Flutter — cliente e widgets (ambiente controlado)

Flutter stable 3.47.9 / Dart 3.13.7, Windows 10 build 19045.6466.

- `flutter test --concurrency=1`: **123 testes aprovados**, incluindo toda
  a cobertura anterior. Log local ignorado `flutter-test.log` nesta pasta.
- `dart format --output=none --set-exit-if-changed lib test`: 18 arquivos,
  nenhuma alteração. SDK executado diretamente quando o wrapper .bat travou.
- `flutter analyze`: sem problemas (execução final em 5,1 s).
- `flutter build web`: aprovado em 157,5 s, inclusive Wasm dry run. O comando
  reportou aviso de família CupertinoIcons não encontrada; a aplicação não usa
  esses ícones e isso não impediu o build. Não foram adicionadas fontes ou
  dependências para silenciar o aviso.
- Cliente receitas testa URI, par de período, UTF-8, valor string, 201 obrigatório,
  erros 422, respostas inválidas, timeout/rede e ausência de repetição do POST.
- FinancialSummary valida tipos/campos/período/moeda, grafia e identidade
  aritmética com centavos BigInt, inclusive totais longos. Rejeita `-0.00`,
  sinal +, escala incorreta, valores incoerentes e números JSON monetários.
- Widgets de receitas cobrem formulário, campos preservados, confirmação,
  falha pós-cadastro, POST incerto com reenvio bloqueado até conferência,
  vazio, erro/retry, filtros, limpar, respostas antigas e descarte.
- FinancialWidgetTests verificam ambas as abas com filtros preservados,
  seletor mensal único, resultado também por texto, pós-receita sem recarregar
  despesas, falhas independentes e resumo longo durante outra consulta pendente.
- Cobertura anterior do resumo foi adaptada ao novo endpoint mantendo
  cenários de ano extremo, A–B–A, consultas iguais, pós-despesa, teclado e
  viewport estreito. Helper de interação centraliza o controle na área visível
  para clicar após rolagem; não remove assertions nem chama callbacks diretamente.

Incidentes de ambiente: wrapper Dart sem saída e colisão de arquivo gerado
no cache de testes Windows/OneDrive. Foram encerrados apenas processos desta
tarefa e renomeado o cache gerado dentro de frontend/build; execução final
sequencial passou. Não foram apagados arquivos fonte ou dados do banco local.

## Integração web real

Executada em Microsoft Edge 159.0.4402.78, Windows 10, Flutter web em
http://localhost:3000, API JAR verificado em http://localhost:8080 e PostgreSQL
18.7 do Compose. `docker compose config --quiet` e `up -d --wait` passaram;
container saudável, volume preexistente preservado. A API aplicou somente V2
sobre schema V1 existente. Credenciais importadas do .env sem exibir valores.

| Passo observado | Resultado |
| --- | --- |
| Abertura, antes de qualquer receita | Dezembro/2026: entradas 0.00, despesas 35.90, texto “Resultado negativo: R$ -35,90”. |
| Cadastro pelo formulário Flutter real | Descrição `FT005 web ficticia`, SALARIO, entrada `100,00`, data `20/12/2026`; confirmação visual após POST válido. A API retornou id `f915a2d6-41df-4852-ae08-b834fa42d569`, amount `100.00`, receivedDate `2026-12-20`, uma única ocorrência. |
| Atualização pós-cadastro | Confirmação preservada e resumo com incomeTotal `100.00`, expenseTotal `35.90`, balance `64.10`, texto positivo. |
| Filtro pela interface | Início e fim `20/12/2026`: receita aparece no limite inclusivo, valor R$ 100,00, categoria/data corretas; resumo continua em dezembro e 64.10. |
| API parada após confirmação e atualização manual do resumo | Erro próprio do resumo com nova tentativa, três valores antigos ocultos; confirmação, filtro e receita da lista preservados. |
| Reinício da API e nova tentativa na interface | Resumo recuperado com 64.10 e mesmo mês; filtro e confirmação continuam. GET filtrado retorna a mesma receita. |
| Comparação do banco após reinício | Os 11 registros de despesas anteriores são idênticos por id e todos os campos; nenhuma despesa removida/modificada. Receita e resumo persistidos. |

Evidências visuais do ambiente real, separadas dos testes de widgets:

- [Confirmação e resultado positivo](evidence/web-01-confirmacao.jpg).
- [Receita no filtro inclusivo](evidence/web-02-filtro.jpg).
- [Falha isolada do resumo com confirmação e lista mantidas](evidence/web-03-falha-resumo.jpg).
- [Recuperação após reinício](evidence/web-04-recuperacao.jpg).

A demonstração acrescentou somente essa receita fictícia; os dados existentes
foram preservados. O endpoint antigo de despesas e seu resumo continuaram na
suíte completa; a demonstração web não repetiu manualmente todos os casos
negativos nem todos os limites/extremos do contrato. Esses casos têm cobertura
automatizada, não devem ser descritos como todos executados manualmente.

O host de automação de browser não estava disponível. A inspeção da janela
pessoal do Edge foi rejeitada pela revisão automática por conter abas alheias
à tarefa; a validação foi concluída por Computer Use em uma janela nova,
dedicada exclusivamente ao FinTrack local. O servidor Flutter foi encerrado
com q antes do build Android. No início da execução web, o Windows bloqueou
a substituição de build/flutter_assets: somente essa pasta gerada foi
renomeada conforme o README; a segunda execução iniciou normalmente.

## Android

Emulador instalado `Medium_Phone_API_37.0`, iniciado nesta sessão e detectado
como `emulator-5554`, Android 17/API 37, android-x64.

Executado `adb -s emulator-5554 reverse tcp:8080 tcp:8080` e
`flutter run -d emulator-5554 --no-resident --dart-define=API_BASE_URL=http://127.0.0.1:8080`.
Resultado final: **assembleDebug aprovado (53,3 s), APK instalado (4,6 s),
Flutter iniciado com Impeller/OpenGLES e sincronização concluída**. Processo
`dev.fintrack.fintrack` confirmado no emulador (PID 6626 nesta execução).
O log HTTP local, sem corpos/query/credenciais, registrou GET de despesas e
GET de financial-summary com **200** após a inicialização Android, enquanto
o servidor Flutter web já estava encerrado. Isso comprova execução e acesso
inicial à API, sem comprovar por si só a apresentação visual dos valores.

Log local ignorado: flutter-android.log. O APK novo tem 63.506.006 bytes em
frontend/build/app/outputs/flutter-apk/app-debug.apk (não versionar).
Tentativas anteriores falharam por bloqueio Windows/OneDrive ao substituir
mergeDebugAssets e merged_native_libs. Preservar por renomeação somente
frontend/build/app e regenerar a saída resolveu o build; nenhum fonte ou
dado de aplicação foi removido. O aviso informativo de RAM do emulador foi
fechado sem alterar suas configurações.

**Aceite visual Android parcial/pendente:** captura da janela nativa falhou
com `encode capture bitmap failed: window crop is outside captured monitor`,
inclusive após nova seleção/ativação e fechamento do aviso. A interface do
emulador não ficou disponível para validar com segurança cadastro/filtro,
teclado virtual, layout e intercâmbio completo web → Android → web. Não usar
o APK anterior de 25/12 como evidência deste recorte. Não há aparelho físico
validado. T17 e AC-14 permanecem abertos nessa parcela.

## Validação documental

OpenAPI 3.1.1 lido com parser YAML já disponível no SDK Flutter: sintaxe válida,
55 referências resolvidas, dois paths/três operações. Sem nova dependência no
projeto. Isso não equivale a certificação por validador completo de OpenAPI.
Links relativos e `git diff --check` também são conferidos na revisão final.

## Matriz de aceite

| Critérios | Evidência automatizada | Integração |
| --- | --- | --- |
| AC-01–05 | IncomeApiTests, IncomeValidatorTests, IncomePersistenceTests, cliente e widgets | Cadastro/filtro/reinício web reais; negativos/extremos automatizados |
| AC-06–09 | FinancialApiTests, FinancialWebTests, financial_api_test.dart | Resultado negativo inicial e positivo após receita; concorrência/zero/limites automatizados |
| AC-10–11 | FinancialWidgetTests e widgets de período/cadastro de ambos os tipos | Mês independente do filtro, atualização, confirmação e erro/retry reais na web |
| AC-12–13 | Suíte completa Maven, cliente Dart e regressões Flutter | Despesas locais preservadas após upgrade/reinício e falha de rede do resumo |
| AC-14 | Widgets em layouts estreito/largo, rótulos/teclado e totais longos | Web real acima; Android build/instalação/inicialização/API 200, aceite visual e intercâmbio pendentes |

## Limites permanentes

Sem edição/exclusão, autenticação, previsão, recorrência, contas/saldo inicial,
transferências ou integrações bancárias. Listagens completas sem paginação;
metas de volume/desempenho permanecem PD-005. Emulador não substitui aparelho
físico nem define matriz oficial de plataformas (PD-002).

## Arquivos sugeridos para o commit da entrega 005

- Banco/back-end: `backend/src/main/resources/db/migration/V2__create_incomes.sql`,
  diretórios `backend/src/main/java/dev/fintrack/incomes/` e `financial/`,
  `expenses/ExpenseErrorHandler.java` e `expenses/ExpenseWebConfiguration.java`.
- Testes Java: FinancialApiTests, FinancialWebTests, IncomeApiTests,
  IncomePersistenceTests, incomes/IncomeValidatorTests e ajuste de expectativa
  de migrações em ExpensePersistenceTests.
- Flutter: `frontend/lib/features/incomes/`,
  `frontend/lib/features/expenses/financial_summary.dart`, expenses_api.dart,
  expenses_page.dart; novos testes financial_api, financial_widget, incomes_api,
  income_widget, income_period_widget e adaptação de widget_test/summary_widget_test.
- Documentação: README.md, frontend/README.md, docs/prd.md,
  docs/adr/0010-receitas-e-resultado-mensal.md, docs/adr/README.md e todo o
  recorte `specs/005-receitas-e-resultado-mensal/`, incluindo quatro capturas JPG.

PRD e índice já tinham mudanças anteriores: revisar os trechos ao preparar
o commit. ADRs 0007–0009 e tarefas/evidências 001/002 já estavam pendentes
antes desta entrega e devem manter sua unidade lógica própria. O arquivo
não rastreado de nome semelhante a comando de commit não pertence ao recorte.
Não incluir .env, logs, runtime, arquivos .tmp, APKs, build ou caches. Não houve
alteração de pom.xml, pubspec.yaml/pubspec.lock, V1 ou dependências.

Revisão final: links relativos válidos e `git diff --check` sem erros; apenas
avisos de conversão LF/CRLF do ambiente Git. Servidor Flutter web encerrado;
API local, PostgreSQL e emulador permanecem disponíveis para continuação do
aceite visual. Não houve publicação, commit ou push.
