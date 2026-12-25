# Plano técnico — 003 Resumo mensal de despesas

| Campo | Valor |
| --- | --- |
| Status | Aprovado em 2026-12-22, back-end e Flutter implementados. Testes completos e web real aprovados em 2026-12-23. Android pendente. |
| Data | 2026-12-22 |
| Referências | [Spec](spec.md), [tarefas](tasks.md), [OpenAPI](contracts/openapi.yaml), [PRD](../../docs/prd.md) |

## 1. Base existente e estratégia

Implementar o recorte RF-004 na feature de despesas existente.
Usar Spring Boot/Java 21, Spring Data JPA, PostgreSQL e Flutter, com as
versões, comandos e isolamento de testes definidos em
[AGENTS.md](../../AGENTS.md). O modelo de despesa usa `LocalDate` e
`BigDecimal`; a migração [V1](../../backend/src/main/resources/db/migration/V1__create_expenses.sql)
cria `expense_date DATE`, `amount NUMERIC(11,2)` e o índice
`ix_expenses_date_id (expense_date DESC, id ASC)`. A seleção mensal pode
aproveitar a primeira coluna desse índice. A agregação mantém a escala 2.

O Flutter já tem cliente HTTP, formulário, listagem, estado do período
aplicado e proteção contra consultas atrasadas. Reutilizar essas convenções
para um resumo com estado próprio, mantendo as operações atuais utilizáveis
durante a consulta do resumo.

| Decisão aprovada | Aplicação e referência |
| --- | --- |
| GET dedicado de resumo em `/api/v1/expenses/summary`, com parâmetros lexicais estritos e Problem Details existente. | Extensão aditiva do contrato da API. [ADR-0007](../../docs/adr/0007-contrato-http-de-despesas.md), [ADR-0008](../../docs/adr/0008-filtro-periodo-no-get-de-despesas.md). |
| Agregação escalar de `amount` por intervalo civil inclusivo, com `BigDecimal` e resposta decimal string. | Preserva a representação do [ADR-0005](../../docs/adr/0005-representacao-monetaria.md) e distingue o domínio de agregado do de uma despesa. |
| Reutilização de tabela, migração, índice e dependências existentes. | [ADR-0006](../../docs/adr/0006-migracoes-com-flyway.md); estratégia de consulta JPA e convenções Flutter atuais. |
| Seleção aplicada independente, nova consulta no pós-cadastro e descarte de respostas antigas. | RM-01 a RM-09 e D-01 a D-06 da spec; integração com o comportamento aprovado no recorte 002. |

Com a aprovação do responsável pelo produto em 2026-12-22, a decisão de
contrato e agregação está registrada no [ADR-0009](../../docs/adr/0009-resumo-mensal-de-despesas.md),
no índice e na seção RF-004 do PRD. Preservar o histórico dos
ADRs e contratos 001/002. A aprovação, a implementação e o aceite integrado
serão registrados em etapas distintas. Os ADRs propostos e PD-002/PD-005
mantêm seus estados.

## 2. Back-end

### Entrada, período e roteamento

Em [ExpenseController](../../backend/src/main/java/dev/fintrack/expenses/ExpenseController.java),
adicionar um método GET para `/summary`, com resposta `application/json`
e `Cache-Control: no-store`. Validar o par obrigatório e único `year`/`month`
antes do serviço transacional. Usar valores textuais, validar o formato
com correspondência da string inteira (`year` com quatro dígitos ASCII,
excluindo 0000, e `month` de 1 a 12 sem zero inicial) e então converter para
inteiros. Rejeitar a entrada via `InvalidExpenseRequestException`.
Encapsular o par validado como `YearMonth` de Java. A validação deve aceitar
o intervalo completo 0001–9999 e ficar independente do `Clock` do cadastro.

Em [ExpenseWebConfiguration](../../backend/src/main/java/dev/fintrack/expenses/ExpenseWebConfiguration.java),
estender o interceptor para o caminho exato de resumo, validando cardinalidade
dos parâmetros por operação antes de qualquer conversão/binding permissivo.
O resumo exige o par de query mesmo com query ausente ou vazia. Preservar as
regras dos paths atuais (GET de coleção sem parâmetros ou par do filtro,
POST com query rejeitada e corpo no GET rejeitado). Rejeitar valores vazios,
repetições e desconhecidos de acordo com a spec. O preflight CORS válido deve
passar pela configuração CORS, sem executar agregação ou validação de query
de negócio. Estender o mapeamento à nova rota, permitindo GET da origem
`http://localhost:3000`, cabeçalhos `Content-Type`/`Accept` e ausência de
credenciais. Manter as permissões existentes da rota de coleção.

### Consulta e resposta

Com `YearMonth` validado, derivar `startDate = atDay(1)` e
`endDate = atEndOfMonth()`. Usar intervalo inclusivo, inclusive fevereiro
bissexto e dezembro de 9999. Ambas as datas são `LocalDate` válidas para
a faixa persistida, inclusive no ano extremo. Evitar calcular o próximo
mês fora da faixa. Aplicar o predicado exclusivamente à coluna `expense_date`.

Adicionar em [ExpenseRepository](../../backend/src/main/java/dev/fintrack/expenses/ExpenseRepository.java)
um método escalar `BigDecimal` com `@Query` JPQL de soma e parâmetros de data,
equivalente à consulta PostgreSQL abaixo (representação de planejamento):

```sql
SELECT SUM(amount)
FROM expenses
WHERE expense_date BETWEEN :startDate AND :endDate;
```

Uma consulta SQL agregada retorna somente o resultado escalar. O predicado
por intervalo é compatível com o índice atual; a escolha do plano de execução
fica com o banco. O teste de integração e a inspeção da consulta executada
devem confirmar agregação e seleção no PostgreSQL. Evitar carregar entidades,
percorrer a coleção ou calcular soma no serviço/cliente.

Em [ExpenseService](../../backend/src/main/java/dev/fintrack/expenses/ExpenseService.java),
adicionar operação de resumo que recebe o período já validado e usa transação
`@Transactional(readOnly = true)`. Converter resultado nulo de `SUM` em
`BigDecimal.ZERO` exclusivamente após execução bem-sucedida da agregação
sem registros (`amount` é `NOT NULL`). Normalizar para escala 2 com
`RoundingMode.UNNECESSARY` e `toPlainString()`, como nos DTOs atuais.
Preservar a precisão do agregado em `BigDecimal` sem redução para
`NUMERIC(11,2)`, validação de RN-001, mais operações aritméticas ou `double`.
Criar DTO de resposta `ExpenseSummaryResponse` com `int year`, `int month`,
`String totalAmount` e `String currency` (`BRL`), distinto da entidade e do
DTO individual. Retornar 200 inclusive em resultado zero.

### Falhas e compatibilidade

Reutilizar [ExpenseErrorHandler](../../backend/src/main/java/dev/fintrack/expenses/ExpenseErrorHandler.java)
e a classificação de exceções 400/406/500/503. Hoje `instance` é fixo em
`/api/v1/expenses`. Adequar a construção do problema, inclusive na negociação
406 e nas exceções do interceptor/transação, para usar o caminho da operação
conhecido na requisição: `/api/v1/expenses/summary` no resumo e
`/api/v1/expenses` nas operações anteriores. Não incluir a query. Manter
status, URN, títulos, detalhe, código, `errors` e no-store. O schema `Problem`
do OpenAPI 001 possui `instance` fixo, por isso o OpenAPI 003 define sua variante
equivalente para o novo caminho; componentes compartilháveis, como `NoStore`,
são referenciados do contrato 001.

Validação do resumo antecede a consulta ao banco e usa 400 sem erros por
campo. Falhas do banco são encaminhadas ao tratamento de exceções existente,
preservando a distinção entre indisponibilidade (503) e falha inesperada (500).
Manter V1 e Hibernate `ddl-auto=validate`, sem nova migração, alteração de
schema, cache, índice adicional, tabela de totais ou bibliotecas. Cada GET
calcula um novo resultado dos dados persistidos visíveis à consulta.

## 3. Flutter

### Cliente e modelo

Adicionar um modelo de resumo, por exemplo `ExpenseSummary`, no diretório
`frontend/lib/features/expenses/`, com ano/mês inteiros, total em string
e moeda BRL. Validar a estrutura de acordo com o contrato, incluindo quatro
campos, tipos, período solicitado e representação canônica. Manter dinheiro
como string da leitura à exibição, transformando o separador decimal apenas
para apresentação. O código atual de [expense.dart](../../frontend/lib/features/expenses/expense.dart)
valida `parseCents` e `decimalAmount` para valores individuais; a validação
de total deve ser própria, admitindo zero e quantidade variável de dígitos.
Evitar conversão do valor agregado em `int`, `double` ou `num`, especialmente
na web, onde grandes valores inteiros podem perder precisão.

Em [ExpensesApi](../../frontend/lib/features/expenses/expenses_api.dart),
adicionar `summary({required int year, required int month})` (assinatura
proposta). Validar a faixa localmente; construir URI da nova rota com
`year.toString().padLeft(4, '0')` e mês em decimal canônico, usando
`Uri` e o mesmo `API_BASE_URL`. Reutilizar cliente, timeout, UTF-8, headers,
interpretação de códigos e `ApiFailure`. Adaptar mensagens de GET para
identificar a operação (400 de resumo é seleção inválida, 5xx/rede/resposta
inválida são falhas de resumo). Preservar mensagens e comportamento de
POST incerto e de filtro da lista. Só aceitar HTTP 200 com resumo válido,
inclusive ano/mês iguais aos solicitados. `0.00` válido segue o fluxo normal
de sucesso. Qualquer resposta incompatível vira falha recuperável.

### Estado e fluxo

Em [ExpensesPage](../../frontend/lib/features/expenses/expenses_page.dart),
integrar uma seção de resumo antes do filtro/lista, com título, controles
rotulados, ação de consulta, período aplicado e estado visual da consulta.
Usar seletor de meses em português e ano digitável de quatro dígitos, com
validação local e layout adaptável (sem criar 9999 opções). A ação de
consulta aplica o par válido explicitamente. O rótulo do período permanece
visível mesmo em carregamento ou erro; o total aparece somente no sucesso.
Usar layout existente rolável, `Wrap`/flexibilidade quando necessário,
ação de atualizar resumo e nova tentativa com identificação acessível.

- Inicializar edição e mês/ano aplicado por `DateTime.now()` no calendário
  local ao criar a tela, com uma forma de injetar relógio nos testes.
  Iniciar simultaneamente consulta da listagem inicial e do resumo.
- Manter edição, período aplicado, resultado, erro e carregamento do resumo
  como estado independente de `_period`, `_items`, `_error`, `_loading` e
  `_generation` já usados pela lista. Usar contador de geração próprio
  incrementado a cada nova consulta do resumo, capturando o par aplicado
  antes da chamada assíncrona.
- Na aplicação de uma seleção válida, atualizar o período aplicado e iniciar
  o GET no mesmo fluxo, ocultando o total anterior. Editar campos ou validar
  entradas inválidas preserva a consulta já aplicada. Atualizar e Tentar
  novamente capturam o período aplicado atual.
- Verificar `mounted` e geração correspondente antes de todo efeito de
  resposta, erro e `finally`; proteger inclusive duas solicitações iguais,
  troca A–B–A, retry, recarga pós-cadastro e descarte da tela. Uma conclusão
  antiga não pode encerrar o carregamento de uma nova consulta.
- Em `_newExpense`, após o formulário retornar `created == true` (POST
  confirmado e resposta interpretada), apresentar sucesso antes das duas
  consultas. Disparar ambas usando as seleções aplicadas atuais, sem espera
  da listagem para iniciar o resumo. Cada operação trata sua falha e retry
  localmente, sem reverter a confirmação. Sempre obter o total do GET.
- Preservar o fluxo `ExpenseForm.refresh` de consulta completa para recuperar
  POST incerto, inclusive a limpeza do filtro somente após sucesso e a
  preservação dos campos em falha. Essa ação continua sendo consulta de
  histórico; o controle do resumo permite atualizar o mês sem inferir
  confirmação de cadastro nem alterar o filtro. Cancelar formulário mantém
  o período do resumo.

Fluxo planejado de uma confirmação de cadastro:

```mermaid
flowchart TD
    A["POST confirmado"] --> B["Exibir confirmação"]
    B --> C["GET da lista com filtro aplicado"]
    B --> D["GET do resumo com mês e ano aplicados"]
    C --> E["Itens, vazio ou erro da lista"]
    D --> F["Total ou erro do resumo"]
```

## 4. Estratégia de verificação

| Camada | Casos previstos e critérios |
| --- | --- |
| Regras Java | Testar validação lexical do par e limites, calendário mensal (28, 29, 30 e 31 dias), dezembro de 9999, janeiro de 0001 e ausência de dependência do relógio de cadastro. AC-RM-03/06/07/08. |
| HTTP e PostgreSQL | Ampliar [ExpenseApiTests](../../backend/src/test/java/dev/fintrack/ExpenseApiTests.java) ou criar testes dedicados com Testcontainers. Usar datas imediatamente exteriores/inclusivas, outro ano, bissexto, dezembro/janeiro, mês vazio e futuro; fixtures isoladas permitem verificar o limite 9999 e mês completo mesmo com relógio de cadastro anterior. Cobrir CA-005, 0.10 + 0.20, duas despesas de valor máximo, duplicatas e mais de 31 registros. Confirmar resultado escalar exato, 200/headers/estrutura, GET somente leitura, e consulta SQL/JPQL com `SUM` e `BETWEEN` efetivamente executada no banco. AC-RM-02 a 08/18. |
| Erros e regressão HTTP | Exercitar inválidos com Accept compatível (incluindo ausentes, duplicados, caracteres codificados e corpo) e verificar ausência de chamadas ao repositório. Testar 406 e ampliar [ExpenseFailureTests](../../backend/src/test/java/dev/fintrack/ExpenseFailureTests.java) para 500/503 do resumo, validação independentemente da disponibilidade de dados, `instance`, ausência de vazamento, headers e preflight da nova rota com query. Reexecutar contratos do POST/GET antigo e saúde. AC-RM-07/08/15/18. |
| MVC isolado | [ExpenseSummaryWebTests](../../backend/src/test/java/dev/fintrack/expenses/ExpenseSummaryWebTests.java) usa o repositório simulado para verificar seleção da consulta escalar, limites, 200/400/406/500/503, CORS e regressões de roteamento sem depender do PostgreSQL. Complementa os testes reais HTTP/PostgreSQL. |
| Persistência | Ampliar [ExpensePersistenceTests](../../backend/src/test/java/dev/fintrack/ExpensePersistenceTests.java) ou cenário equivalente para verificar o mesmo total antes/depois da reinicialização com PostgreSQL preservado; conferir total após cadastro confirmado. AC-RM-16/18 (parcela automatizada). |
| Cliente Dart | [expenses_api_test.dart](../../frontend/test/expenses_api_test.dart) cobre URI com ano de quatro dígitos, mês canônico, tipos e campos de resposta, período incompatível, total vazio/negativo/com escala ou grafia inválida, moeda divergente, JSON ilegível, status incorreto, desconexão e timeout. Resposta `90071992547409.93` preserva a exibição completa; complementar com execução web real ou teste no navegador para precisão da plataforma. Preservar testes de POST/lista. AC-RM-05/06/09/11/14. |
| Widgets | [summary_widget_test.dart](../../frontend/test/summary_widget_test.dart) usa relógio injetado e `MockClient`/`Completer`, assim como [widget_test.dart](../../frontend/test/widget_test.dart) e [period_widget_test.dart](../../frontend/test/period_widget_test.dart). Cobre abertura, edição/aplicação, erro e retry, zero, total longo, virada de mês, independência de requisições/estado da lista, gerações fora de ordem, descarte da tela, atualização após 201 com lista/resumo em sucesso ou falha, cancelamento e recuperação incerta. Mocks da tela inicial respondem à nova rota e mantêm assertions anteriores. Conferir viewport estreito/largo e teclado. AC-RM-01/04/05/09 a 14/17. |
| Integração real | Em Android e web, executar os fluxos de resumo e regressões pendentes de 001/002 com API/PostgreSQL reais, dados fictícios identificáveis, comparar consultas nos dois sentidos e após reinício. Verificar seleção, filtro independente, total exato (inclusive agregado acima do limite individual), mês vazio/futuro, erro/recuperação, confirmação pós-cadastro e acessibilidade. Registrar dispositivo, SO, navegador, versões, dados e observações. AC-RM-02/04/05/09 a 11/13/14/16/17. |

Usar PostgreSQL isolado por Testcontainers nos testes automatizados, inclusive
nos testes de reinício; `.env` e o banco de desenvolvimento são reservados à
demonstração manual. Exercitar a fronteira superior por dados fictícios
controlados de teste, preservando a validação de data futura do POST.

## 5. Comandos e evidências futuras

Antes da implementação, validar Markdown, links relativos, YAML/OpenAPI,
referências externas/locais, formatos, exemplos e cobertura de AC-RM-01 a 18.
Os parâmetros obrigatórios são expressos pelos schemas OpenAPI; cardinalidade,
desconhecidos, ausência de corpo, correspondência do período com a resposta
e concorrência exigem também testes executáveis.

Após implementação aprovada, selecionar JDK 21 conforme AGENTS.md e executar:

```powershell
# Na raiz, validar o Compose da demonstração manual.
docker compose config --quiet
Set-Location backend
.\mvnw.cmd verify
```

Com Docker em execução para Testcontainers. No front-end, a partir da raiz:

```powershell
Set-Location frontend
flutter pub get
dart format --output=none --set-exit-if-changed lib test
flutter analyze
flutter test
flutter build web
```

Na validação manual, iniciar PostgreSQL pelo Compose, API em 8080 e web em
3000 conforme [README](../../README.md) e
[frontend/README.md](../../frontend/README.md). Identificar dispositivo ou
emulador Android disponível e usar a configuração de acesso local documentada.
Preservar dados/volume existentes e credenciais. Registrar resultados e
impedimentos em relatório de validação do recorte 003, incluindo a situação
das tarefas anteriores relacionadas. A execução de build e testes isolados
complementa a validação real de cada plataforma.

## 6. Dependências de aceite

Os [relatórios 001](../001-despesas/validation.md) e
[002](../002-filtro-periodo/validation.md) registram testes automatizados
aprovados, integração web parcial do filtro e ausência de Android à época.
O planejamento e o aceite técnico de partes isoladas do resumo podem seguir
com as evidências disponíveis. O aceite real de Android/web, CA-007/008/010
e RF-005 exige as execuções correspondentes. Ver
[tarefas](tasks.md#5-pendências-herdadas-de-validação) para os itens em aberto.
Registrar limitações de ambiente e conservar a situação das tarefas sem
evidência. A demonstração usa somente perfil único e dados fictícios; PD-001
para identidade futura, PD-002 e PD-005 conservam seus estados no PRD.
