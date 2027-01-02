# Validação — Manutenção e demonstração

## Entrega 1 — Apresentação (02/01/2027)

Base local: branch `main`, commit `14c5fa791b2301ea146de78fd7541de9ed6538d6`.
Antes das edições, `git status --short`, `git diff` e `git diff --cached`
não apresentaram alterações. Lidos AGENTS.md, README.md, frontend/README.md,
validações 005/006 e documentos de referência pertinentes.

O README apresenta produto, receitas, despesas, filtros, resumo mensal,
edição e stack antes da configuração. Inclui acesso aos guias web/Android,
limites de demonstração e badge dinâmico de `.github/workflows/ci.yml`
filtrado pela branch `main`. Workflow e código da aplicação não foram alterados.

### Imagem e referências

Inspeção visual de
[web-01-confirmacao.jpg](../005-receitas-e-resultado-mensal/evidence/web-01-confirmacao.jpg)
e [web-edicao-confirmada.png](../006-edicao-lancamentos/web-edicao-confirmada.png).
Escolhida a primeira: mostra dezembro/2026, entradas R$ 100,00, saídas
R$ 35,90, resultado positivo R$ 64,10, aba Receitas e filtros. Reutilizada
sem edição, com texto alternativo, legenda histórica e caminho relativo.
`git ls-files --error-unmatch specs/005-receitas-e-resultado-mensal/evidence/web-01-confirmacao.jpg`
confirmou que já estava versionada.

Os destinos dos ADRs 0008/0009 no README e no índice de ADRs existem e estão
corretos e versionados; não exigiram edição. Conferidos **80 links relativos,
incluindo três âncoras**, em sete documentos: README da raiz, README do frontend,
índice de ADRs e os quatro arquivos deste recorte. Os destinos de imagens
também foram resolvidos a partir do diretório de cada documento.

`git diff --check` passou. Os quatro arquivos novos também passaram em
`git -c core.autocrlf=false diff --no-index --check -- /dev/null <arquivo>`,
sem inclusão no índice. Apenas avisos de conversão LF/CRLF na verificação
padrão; nenhum erro de whitespace. Revisão dos diffs confirmou escopo
exclusivamente documental. **C1 e T01–T04 verificados**; entregas 2–4 pendentes.

### CI consultada no GitHub

| Execução | Branch / commit | Resultado |
| --- | --- | --- |
| [52053646112](https://github.com/kaioburilli/Fintrack/actions/runs/52053646112) | main / `3257035d04072d86ed71c5b64d3f2f3a412f9b80` | completed / success |
| [53197713902](https://github.com/kaioburilli/Fintrack/actions/runs/53197713902) | main / `14c5fa791b2301ea146de78fd7541de9ed6538d6` | completed / success |

A segunda era a execução mais recente da `main` na consulta de 02/01/2027;
foi criada em 01/01/2027 às 20:49:56 UTC e atualizada às 20:51:45 UTC.
Consulta pelo conector GitHub: execução informada e coleção de runs com
`branch=main&per_page=1`; ambas identificam `.github/workflows/ci.yml`.
Esses resultados comprovam somente seus commits. Não validam as alterações
documentais locais desta etapa nem as futuras entregas 2–4.

### Limites e arquivos

Nenhum build, teste da aplicação ou nova demonstração foi executado nesta
entrega exclusivamente documental. Evidências históricas de widgets,
integração web e Android continuam separadas nas validações 005/006.
Permanecem as pendências de inspeção visual Android/teclado virtual,
aparelho físico, matriz oficial de plataformas e demais aceites anteriores.
Não houve alteração de requisitos, decisões abertas, dados ou credenciais.

Arquivos desta etapa: `README.md` e, neste diretório, `spec.md`, `plan.md`,
`tasks.md` e `validation.md`. A imagem já versionada não foi modificada.
Sem commit ou push.

## Entrega 2 — Resumo Flutter (C2)

Data: 02/01/2027. Base `e0f621d1928c54b442d3bb2bbbae79090ca6e7d9`, branch
`main`; status e diffs (working tree e índice) limpos antes das alterações.
Lidos AGENTS.md, documentos 007, guia frontend, especificações 003/005/006,
contrato financeiro 005 (incluindo referência de período ao 003), modelo
FinancialSummary e testes relacionados.

### Responsabilidades e preservação

Extraída a apresentação de `_buildSummary` para
[MonthlyFinancialSummarySection](../../frontend/lib/features/financial/monthly_financial_summary_section.dart),
um StatelessWidget acima das duas abas. O nome distingue a seção do modelo
[FinancialSummary](../../frontend/lib/features/expenses/financial_summary.dart),
que permanece no local atual. A seção recebe estado/dados, chave de formulário,
controller, validador e callbacks; compõe Card/Form, controles e mensagens.

[ExpensesPage](../../frontend/lib/features/expenses/expenses_page.dart) mantém
o estado das consultas, geração/mounted, mês editado, período aplicado,
GlobalKey do formulário, controller de ano e seu dispose, validação, aplicação
e recarga. Cadastro/edição de ambos os tipos continuam acionando a mesma
recarga global. A seção não faz HTTP nem cria estado/controller duplicados.
Modelo, precisão/formatadores, rótulos, chaves, semântica, Wrap, dimensões,
estilos e navegação por teclado foram preservados.

### Cliente e widgets — ambiente controlado

Reaproveitada a suíte integral. Adaptado
[financial_widget_test.dart](../../frontend/test/financial_widget_test.dart)
para verificar seção única e campos mensais ainda não aplicados preservados
durante reconstrução/troca de abas, com recarga usando o período aplicado.
Mantidos testes da página, inclusive os de edição e períodos independentes
em entry_editing_widget_test e summary_widget_test.

Comandos na pasta `frontend`, usando o SDK existente. Os wrappers `.bat`
de `dart format` e `flutter analyze` ficaram sem saída e foram interrompidos.
A invocação direta Flutter inicialmente não abriu o lockfile do SDK devido
às permissões do sandbox; executada com acesso autorizado ao cache:

```powershell
$dartSdk = 'C:\Users\Padre\develop\flutter\bin\cache\dart-sdk\bin\dart.exe'
$flutterTool = 'C:\Users\Padre\develop\flutter\bin\cache\flutter_tools.snapshot'
& $dartSdk format lib/features/expenses/expenses_page.dart lib/features/financial/monthly_financial_summary_section.dart test/financial_widget_test.dart
& $dartSdk format --output=none --set-exit-if-changed lib test integration_test
& $dartSdk $flutterTool analyze
& $dartSdk $flutterTool test --concurrency=1
& $dartSdk $flutterTool build web
```

Formatação: 23 arquivos, zero diferenças na conferência. Analyze: sem problemas
(64,7 s). Suíte: **197 testes aprovados**, em 2 min 52 s, incluindo edição de
ambos os tipos, períodos independentes, sinais/zero, totais longos, falhas,
retry, A–B–A, descarte, layout estreito e teclado. Nenhuma colisão de cache
durante a suíte sequencial. **Build web aprovado**, em 152,0 s, com saída em
`frontend/build/web` (ignorada). Wasm dry run passou; houve aviso não impeditivo
de família CupertinoIcons ausente, já registrado nas validações anteriores,
e redução da fonte MaterialIcons por tree shaking.
Processos Dart inspecionados: somente ferramentas do editor/daemon, sem
servidor Flutter ativo; verificações executadas em sequência.

Conferidos 21 links relativos no recorte 007. `git diff --check` passou;
o widget novo também passou em `git -c core.autocrlf=false diff --no-index
--check -- /dev/null frontend/lib/features/financial/monthly_financial_summary_section.dart`.
Somente avisos de conversão LF/CRLF do Git. Revisão final confirmou sete
arquivos desta etapa, sem alterações em contratos, modelo, dependências ou
testes integrados reais. **C2 e T05–T07 verificados**.

### Integração web e Android

Não executadas nesta entrega de extração. Build web não equivale a integração
com API real. Demonstração Android, inspeção visual/teclado virtual e aparelho
físico continuam pendentes conforme o histórico 005/006 e a entrega 4.
Entregas 3 e 4 permanecem abertas; não houve commit ou push.

### Arquivos desta etapa

- `frontend/lib/features/expenses/expenses_page.dart`.
- `frontend/lib/features/financial/monthly_financial_summary_section.dart` (novo).
- `frontend/test/financial_widget_test.dart`.
- `specs/007-manutencao-e-demonstracao/spec.md`, `plan.md`, `tasks.md` e `validation.md`.

## Entrega 3 — Regras Java compartilhadas (C3)

Data: 02/01/2027. Base `a11470098cca5f7a28574e89b8261fc15a8e5b31`, branch
`main`; `git status --short`, `git diff` e `git diff --cached` limpos antes
das alterações. Preservadas as entregas anteriores. Lidos AGENTS.md, PRD,
recorte 007, ADRs aceitos 0005–0011, contratos HTTP 001/002/003/005/006,
implementações e testes relacionados. Organização detalhada no [plano](plan.md).

### Limites dos pacotes e dependências removidas

- `dev.fintrack.validation`: [FieldError](../../backend/src/main/java/dev/fintrack/validation/FieldError.java),
  [RequestValidationException](../../backend/src/main/java/dev/fintrack/validation/RequestValidationException.java)
  e [InvalidRequestException](../../backend/src/main/java/dev/fintrack/validation/InvalidRequestException.java).
  Representam violações de campo e falhas de entrada, sem conhecer categorias,
  regras de domínio, Spring MVC ou persistência. Listas continuam copiadas para
  impedir mutação. IncomeValidator, DTOs de receitas e EntryVersion deixam de
  importar tipos de `expenses`; os validadores de ambos os tipos usam as mesmas
  representações neutras. Distinção entre estrutura (400) e conteúdo (422) mantida.
- `dev.fintrack.periods`: [DatePeriod](../../backend/src/main/java/dev/fintrack/periods/DatePeriod.java)
  substitui ExpensePeriod/IncomePeriod. Centraliza exatamente seus algoritmos
  equivalentes: intervalo opcional (ambos ausentes retorna null), datas ASCII
  estritas, calendário, ano 0001–9999, início <= fim, futuro permitido e parse
  canônico de year/month para YearMonth. Serviços usam os mesmos predicados
  inclusivos; resumos continuam derivando primeiro/último dia por YearMonth.
  FinancialSummaryController deixa de depender de `incomes`. Sem utilitário
  genérico, hierarquia de lançamentos ou regra de cadastro no parser de consulta.
- `dev.fintrack.web`: [ApiProblem](../../backend/src/main/java/dev/fintrack/web/ApiProblem.java),
  [ApiErrorHandler](../../backend/src/main/java/dev/fintrack/web/ApiErrorHandler.java)
  e [ApiWebConfiguration](../../backend/src/main/java/dev/fintrack/web/ApiWebConfiguration.java).
  Envelope Problem Details, tradução de exceções, negociação, CORS e validação
  estrutural das rotas já eram compartilhados. Advice permanece global, sem
  restrição de pacote/controlador. Mantidos status/URN/códigos/títulos/detalhes,
  fields/instance, errors, no-store e classificação de falhas SQL/locking,
  incluindo causas encapsuladas. Mantido até o fallback histórico de instance
  para WebRequest não servlet. Clock recebe nome neutro `referenceClock`, mesmo
  tipo e fuso America/Sao_Paulo, sem depender de ExpenseValidator.

`expenses` e `incomes` mantêm categorias, DTOs, regras dos validadores,
expenseDate/receivedDate e mensagens de futuro específicas, entidades,
repositórios e serviços. Não se extraiu uma entidade/serviço/validador genérico.
`entries` mantém ETag/If-Match e edição; `financial` mantém SQL de snapshot único,
BigDecimal, subtração e serialização. Não houve alteração de rotas, parâmetros,
campos JSON, regras monetárias, schema, migrações, dependências ou configuração
de banco. Ajuste local de implementação dentro dos ADRs aceitos, sem nova
decisão arquitetural ou alteração de requisitos.

Comparação dos oito corpos originais extraídos (incluindo ambos os períodos)
com seus destinos confirmou equivalência após apenas renomeação, imports,
visibilidade pública do período e substituição do acesso ao fuso pelo mesmo
ZoneId literal. Busca de referências antigas no código de produção sem resultados.

### Regressões Java/HTTP

Matriz lexical/calendário original preservada em
[DatePeriodTests](../../backend/src/test/java/dev/fintrack/periods/DatePeriodTests.java):
pares incompletos/invertidos, datas impossíveis, espaços, Unicode, timestamps,
extremos, dia único, bissexto, futuro, anos/mês inválidos e limites mensais.
ExpensePeriodTests e IncomePeriodTests verificam rejeição no serviço antes do
repositório. Testes dos validadores adaptados aos nomes neutros agora comparam
as mensagens completas dos oito códigos de campo em cada domínio.

[ApiErrorHandlerWebTests](../../backend/src/test/java/dev/fintrack/web/ApiErrorHandlerWebTests.java)
usa os três controllers reais em WebMvcTest, sem importar explicitamente o
advice. Exercita descoberta pelo Spring, 400/422, nomes de campos específicos,
mensagens completas, sete propriedades do envelope, mídia, no-store e instance;
500/503 nas seis rotas de leitura (coleções, indivíduos e ambos os resumos);
404/428/412 e locking JPA/Spring encapsulado nos dois tipos. A suíte existente
verifica mídia 406/415, precedências, corpo/query/headers, CORS, persistência,
precisão, snapshot, ETag/If-Match, no-op, A–B–A, concorrência e rollback no commit.

Ambiente: Windows/PowerShell, Temurin JDK/Javac 21.0.13.1, Maven Wrapper 3.3.4
com Maven 3.10.2, Docker Engine 29.10.2, imagem `postgres:18` (servidor 18.7).
Docker Desktop estava parado; iniciado pelo executável instalado no perfil.
Acesso autorizado fora do sandbox aos caches Maven e ao Docker.

Comandos em `backend`:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
javac -version
.\mvnw.cmd clean verify
.\mvnw.cmd verify
```

Primeira tentativa: `clean verify` falhou no clean ao remover a pasta gerada
`target/classes/db/migration`, antes de executar testes. Conferido que os
`.class` antigos haviam sido removidos, inclusive os tipos extraídos. `verify`
recompilou os 34 fontes de produção e 20 fontes de teste. PostgreSQL criado
exclusivamente por Testcontainers/ServiceConnection, com banco `test` e portas
aleatórias; `.env` e banco de desenvolvimento não foram utilizados.

**Maven Wrapper verify: BUILD SUCCESS, saída 0, 410 testes, zero falhas,
erros ou ignorados, em 2 min 24 s**, concluído em 02/01/2027 às 11:34:07 -03:00.
Os 17 relatórios XML Surefire confirmam a soma:

| Cobertura | Testes aprovados |
| --- | ---: |
| ExpenseValidatorTests / IncomeValidatorTests | 75 + 75 |
| DatePeriodTests / ExpensePeriodTests / IncomePeriodTests | 55 + 5 + 5 |
| ApiErrorHandlerWebTests | 13 |
| ExpenseApiTests / IncomeApiTests / FinancialApiTests | 74 + 64 + 5 |
| EntryEditingApiTests | 23 |
| ExpenseSummaryWebTests / FinancialWebTests / ExpenseFailureTests | 5 + 4 + 3 |
| Persistência (três suítes) / saúde da aplicação | 3 + 1 |

Artefatos locais ignorados em `backend/target`: `maintenance-clean.log`,
`maintenance-verify.log`, `surefire-reports/` e JAR recompacotado. Avisos não
impeditivos: metadados dos feeds Flyway/MavenFeed com HTTP 401 e agente dinâmico
Mockito/Byte Buddy no JDK. Nenhuma mudança de dependência para contorná-los.
Inspeção do JAR confirmou os tipos neutros e ausência dos tipos antigos
extraídos, sem classes residuais após o clean parcial. Ao final, `docker ps`
não mostrou containers em execução; os containers de teste foram encerrados.

Conferidos **31 links relativos nos quatro documentos** do recorte 007.
`git diff --check` passou; os dez arquivos novos também foram conferidos com
`git -c core.autocrlf=false diff --no-index --check -- /dev/null <arquivo>`,
sem saída de erro de whitespace (no-index pode retornar 1 por haver diferenças).
Somente avisos de conversão LF/CRLF do Git na conferência padrão.
Revisão de status/diffs confirmou ausência de mudanças em contratos HTTP,
resources/migrações, pom.xml e frontend; índice continua vazio.
**C3 e T08–T10 verificados**.

### Arquivos desta etapa

35 caminhos afetados, incluindo oito exclusões substituídas pelos tipos neutros:

- `backend/src/main/java/dev/fintrack/entries/EntryVersion.java`.
- Em `backend/src/main/java/dev/fintrack/expenses/`: CreateExpenseRequest,
  ExpenseController, ExpenseService e ExpenseValidator atualizados; ExpenseFieldError,
  ExpenseValidationException, InvalidExpenseRequestException, ExpensePeriod,
  ExpenseProblem, ExpenseErrorHandler e ExpenseWebConfiguration removidos/movidos.
- Em `backend/src/main/java/dev/fintrack/incomes/`: CreateIncomeRequest,
  IncomeController, IncomeService e IncomeValidator atualizados; IncomePeriod removido.
- `backend/src/main/java/dev/fintrack/financial/FinancialSummaryController.java`.
- Novos pacotes Java `periods` (DatePeriod), `validation` (FieldError,
  RequestValidationException, InvalidRequestException) e `web` (ApiProblem,
  ApiErrorHandler, ApiWebConfiguration).
- Em `backend/src/test/java/dev/fintrack/`: expenses/ExpensePeriodTests,
  expenses/ExpenseValidatorTests e incomes/IncomeValidatorTests adaptados;
  incomes/IncomePeriodTests, periods/DatePeriodTests e web/ApiErrorHandlerWebTests novos.
- Neste recorte: `spec.md`, `plan.md`, `tasks.md` e `validation.md`.

### Limites desta entrega

Widgets Flutter, integração web em navegador e Android não executados nesta
refatoração Java. Testes HTTP com servidor real/Testcontainers estão separados
da demonstração multiplataforma. Evidências anteriores mantidas; entrega 4 e
suas pendências de layout/teclado/dispositivo permanecem abertas.
Sem commit ou push; comandos de staging fornecidos ao final da sessão.

## Entrega 4 — Demonstração Android/web (C4)

Retomada em 02/01/2027. Base `1b387f54cdf3fcd2393fbe2b20f5e4ad1bcdd1e0`,
working tree e índice limpos. Lidos AGENTS.md, recorte 007, README/guia Flutter,
ADR-0011, especificações, testes e validações 005/006. Preservado o histórico
anterior. Esta entrega verifica a edição existente; não implementa outra solução.

### Parte A — Integração automatizada com PostgreSQL isolado

Reutilizada a suíte
[EntryEditingApiTests](../../backend/src/test/java/dev/fintrack/EntryEditingApiTests.java),
com seus helpers HTTP e TestcontainersConfiguration/ServiceConnection existentes.
Acrescentado somente `reducingExpenseByNinetyUpdatesExactMonthlyTotalsAndRejectsStaleVersion`;
mantida a cobertura anterior de alteração de mês, precisão, identidade,
cardinalidade, no-op, A–B–A, concorrência coordenada e rollback no commit.

Fixtures `Manutenção 007 receita fictícia` e `Manutenção 007 despesa fictícia`,
ambas em 19/12/2026, criadas por POST no banco temporário Testcontainers.
UUIDs gerados pela API; uma receita e uma despesa. Nenhuma fixture da Parte A
é inserida no banco de desenvolvimento.

| Momento | Entradas | Saídas | Resultado |
| --- | ---: | ---: | ---: |
| Após receita 200.00 e despesa 100.00 | 200.00 | 100.00 | 100.00 |
| Após GET/ETag e PUT da mesma despesa para 10.00 | 200.00 | 10.00 | 190.00 |
| Após tentativa 1.00 com a tag antiga, rejeitada com 412 | 200.00 | 10.00 | 190.00 |

Delta do resultado comparado com `BigDecimal`: **90.00 exatos**. Valores HTTP
continuam strings de duas casas, sem ponto flutuante. O teste confere mesmo id,
uma linha em cada tabela, nova leitura JDBC de amount 10.00/versão 1 fora do
contexto de persistência JPA, GET independente com corpo idêntico e ETag nova,
VERSION_CONFLICT e ausência de alteração de dados/totais após a rejeição.

Comandos em `backend`, com JDK 21 selecionado conforme AGENTS.md:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd verify
```

**BUILD SUCCESS, saída 0, 411 testes, zero falhas/erros/ignorados, 5 min 47 s**,
concluído às 11:52:21 -03:00. EntryEditingApiTests: 24 casos aprovados, incluindo
o novo cenário. Relatórios Surefire e `backend/target/maintenance4-verify.log`
locais/ignorados. Todos os testes Maven usam PostgreSQL isolado; não carregam
`.env` nem apontam para o banco Compose.

### Parte B — Demonstração visível: controle interrompido

Inventário inicial: nenhuma API na porta 8080, nenhum servidor web na 3000,
nenhum container em execução, nenhum Android conectado; daemon adb já existente.
Docker Desktop já disponível. Iniciados nesta sessão Compose PostgreSQL sobre
o volume existente e emulador `Medium_Phone_API_37.0` com `-no-snapshot-save`.
API JAR verificada iniciada depois do Maven, com `.env` importado somente no
processo filho, sem exibir credenciais.

Ambiente Android: serial `emulator-5554`, Android 17/API 37, x86_64. Nenhum
aparelho físico conectado. Flutter 3.47.9/Dart 3.13.7, Windows 10 19045.6466,
Chrome 159.0.8154.113 e Edge 159.0.4402.78 detectados. Detectar navegador não
comprova execução da aplicação web.

O host de acesso estruturado ao navegador retornou `The browser access host
is unavailable`. Nenhuma aba pessoal foi acessada. A primeira captura nativa
do emulador retornou `encode capture bitmap failed: window crop is outside
captured monitor`, como no histórico 005/006. A recuperação por nova seleção
da janela/ativação foi interrompida pelo Esc físico; Computer Use informou
`Computer Use was stopped by the user with the physical Escape key`.
Novas interações visuais foram interrompidas conforme a skill computer-use.
Pedido de orientação enviado ao usuário; verificações independentes continuam.

Leitura inicial real da API/Compose às 11:53, antes da integração Android:
**13 despesas e 3 receitas**, saúde UP. Janeiro/2027: 0.00/0.00/0.00;
dezembro/2026: **100.40/36.10/64.30** (entradas/saídas/resultado).
Snapshot local ignorado em `backend/target/maintenance4-baseline.json`.
Esses totais incluem os registros históricos, não as fixtures isoladas da Parte A.

O roteiro visível de cadastro Android 100.00 → edição 10.00, atualização web,
capturas de formulário/teclado/botões/mensagens/resumo e recarga dos dois clientes
permanece sem execução/evidência nesta retomada. Não se usa o teste Maven nem
capturas antigas para declarar esse cenário concluído.

### Parte C — Cliente/widgets, build e integração Android

SDK executado diretamente, evitando os wrappers .bat que haviam travado nas
sessões anteriores. Comandos na pasta `frontend`, em sequência e sem servidor
Flutter ativo na mesma pasta:

```powershell
$dartSdk = 'C:\Users\Padre\develop\flutter\bin\cache\dart-sdk\bin\dart.exe'
$flutterTool = 'C:\Users\Padre\develop\flutter\bin\cache\flutter_tools.snapshot'
& $dartSdk format --output=none --set-exit-if-changed lib test integration_test
& $dartSdk $flutterTool analyze
& $dartSdk $flutterTool test --concurrency=1
& $dartSdk $flutterTool build web
```

- **Formatação:** 23 arquivos, zero alterações, saída 0.
- **Análise:** sem problemas, 131,6 s, saída 0.
- **Cliente/widgets:** 197 testes aprovados, 2 min 34 s, saída 0. Mantida a suíte
  integral, incluindo os 52 casos de cliente e 22 de widgets de edição, erros,
  confirmação independente, filtros/mês, precisão, layout e teclado controlados.
- **Build web:** aprovado, 63,5 s, saída 0, `frontend/build/web`. Wasm dry run
  passou; avisos não impeditivos de CupertinoIcons ausente e tree shaking de
  MaterialIcons já conhecidos. Não houve execução atual em navegador real.

Logs locais ignorados em `frontend/build/maintenance4-format.log`,
`maintenance4-analyze.log`, `maintenance4-test.log` e `maintenance4-web-build.log`.

**Integração Android automatizada — emulador, sem mocks HTTP/banco:** reutilizado
integralmente `integration_test/entry_editing_live_test.dart`, sem acrescentar
outro teste Flutter ou modificar a edição. Comandos, executados após build web:

```powershell
$adbTool = 'C:\Users\Padre\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adbTool -s emulator-5554 reverse tcp:8080 tcp:8080
& $dartSdk $flutterTool test integration_test/entry_editing_live_test.dart -d emulator-5554 --dart-define=API_BASE_URL=http://127.0.0.1:8080
```

Primeira tentativa: falha de `:app:cleanMergeDebugAssets`, incapaz de remover
pastas geradas fonts/shaders/flutter_assets no diretório sincronizado. Nenhum
teste chegou a executar nessa tentativa. Após conferir os caminhos absolutos
dentro de `frontend/build`, arquivada somente
`build/app/intermediates/assets/debug/mergeDebugAssets` em
`build/maintenance4-mergeDebugAssets-before-retry`, sem apagar fontes ou dados.

Repetição: **assembleDebug aprovado em 28,1 s, APK instalado em 1,384 s; dois
testes aprovados em 45 s após iniciar, saída 0**. Logs locais ignorados
`maintenance4-android-integration.log` e `maintenance4-android-integration-retry.log`.
Essa execução CLI de testes permaneceu separada do controle Windows por
Computer Use interrompido. Não há nova inspeção visual ou captura Android.

Cobertura atual de ambos os tipos: GET/ETag, cancelamento sem escrita,
rascunho mantido após 412 provocado por outro cliente HTTP, confirmação para
recarregar, edição com mesmo id, filtros preservados e mudança de mês/data,
com atualização exata em centavos. O teste reutilizado cria 0.10, concorre com
0.30, salva 0.20 e move para 15/11/2026 com 0.40; **não é o roteiro visível
100.00 → 10.00 da Parte B**.

Fixtures novas desta execução, com prefixo histórico `Validacao006` do teste
reutilizado; preservadas no PostgreSQL local:

| Tipo / descrição final | UUID | Valor / data / versão |
| --- | --- | --- |
| Despesa — `Validacao006 despesa 1798901929792 Android` | `98b6ac9d-9e45-4397-85d5-64f0f7b0b324` | 0.40 / 2026-11-15 / v3 |
| Receita — `Validacao006 receita 1798901954749 Android` | `1a63cea9-403a-4468-b520-689017325ecc` | 0.40 / 2026-11-15 / v3 |

ETags finais seguem o formato `"expense-<uuid>-v3-r1"` e
`"income-<uuid>-v3-r1"`. Após os testes, conferência HTTP de todos os campos e
ETags dos **16 registros anteriores** sem diferenças; contagens atuais
**14 despesas e 4 receitas**, exatamente duas inclusões. Dezembro/2026 permaneceu
100.40/36.10/64.30; novembro/2026 ficou **0.80/1.10/-0.30**, considerando todos
os registros do banco. Snapshot local em
`backend/target/maintenance4-before-api-restart.json`. Após reiniciar somente
a API desta sessão, os **18 registros**, todos os campos e ETags permaneceram
idênticos. Saúde UP, resumos de janeiro/2027, dezembro/2026 e novembro/2026
idênticos aos anteriores. Flyway validou o schema V3 existente, sem nova
migração. Essa leitura comprova persistência real após reinício da API;
não comprova recarga visual dos dois clientes, que permanece pendente.

### Encerramento e pendências

**T14–T16 verificados; C4 e T11–T13 permanecem parciais/pendentes** pela
parcela visual. Resumo do alcance atual:

| Parcela | Resultado atual |
| --- | --- |
| Parte A — PostgreSQL isolado, 200.00/100.00 → 200.00/10.00 | Verificada, diferença exata 90.00 e conflito sem efeitos |
| Cliente/widgets e build web | 197 testes / análise / formatação / build aprovados |
| Android automatizado no emulador | Dois testes existentes aprovados com API/PostgreSQL reais |
| Android visual: formulário/teclado/botões/mensagens/resumo | Não executado; captura falhou e recuperação foi interrompida |
| Web visível desta retomada / intercâmbio 100.00 → 10.00 / recarga dos clientes | Não executados; host do navegador indisponível e controle visual interrompido |
| Aparelho físico | Não conectado; não testado |
| Preservação e persistência real | 16 anteriores inalterados; duas inclusões preservadas; 18 registros/ETags conferidos após reinício da API |

Conferidos 103 links relativos, incluindo três âncoras de títulos, em sete
documentos (README, guia frontend, validação 006 e quatro documentos 007).
`git diff --check` passou; apenas avisos de conversão LF/CRLF na forma padrão
do Git. Revisão final restringe mudanças ao teste Java e à documentação.
Sem correção de produção, novas dependências, migração ou alteração de contrato;
não há correção de produção a separar em commit próprio. Sem staging/commit/push.

Encerrados somente temporários desta sessão: API original PID 24396 e API de
reinício PID 24272; encaminhamento adb tcp:8080 criado na sessão; emulador
iniciado pelo launcher PID 21604/qemu PID 3052; container postgres iniciado
com `docker compose up -d --wait`, agora parado com `docker compose stop postgres`.
Volume **fintrack_postgres_data** e as 18 linhas preservados. Não houve servidor
web temporário nem acesso a sessões pessoais. Docker Desktop e daemon adb
preexistentes foram mantidos. Logs, snapshots e artefatos continuam ignorados.

Arquivos desta etapa: teste `backend/src/test/java/dev/fintrack/EntryEditingApiTests.java`,
`README.md`, `frontend/README.md`, validação 006 e os quatro documentos deste
recorte. Nenhuma captura nova foi produzida; imagens históricas mantidas.
Pendentes retomada autorizada do controle visual, demonstração Android/web
solicitada e aparelho físico. PD-002/PD-005 e aceite multiplataforma não encerrados.
