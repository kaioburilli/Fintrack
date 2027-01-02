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

Pendente. Registrar separadamente widgets, integração web e Android, com
ambientes, comandos, capturas, intercâmbio, reinício e limites de aceite.
