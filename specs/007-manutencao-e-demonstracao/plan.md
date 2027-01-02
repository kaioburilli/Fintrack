# Plano — Manutenção e demonstração

Executar em quatro entregas, acompanhando [C1–C4](spec.md) e atualizando
[tarefas](tasks.md) e [validação](validation.md) neste diretório.

1. **Apresentação documental:** ler instruções, READMEs e validações 005/006;
   inspecionar status/diffs e imagens existentes. Reorganizar a abertura do
   README, reutilizar captura versionada e conferir ADRs 0008/0009. Consultar
   o GitHub para documentar CI por commit e adicionar badge do workflow.
   Verificar links, imagens e diff; não executar builds ou testes da aplicação.
2. **Resumo Flutter — executado na entrega 2:** inspecionar responsabilidades e testes atuais,
   delimitar a extração e registrar os arquivos afetados antes de editar.
   Reutilizar padrões existentes, sem redesenho ou mudança de contrato.
   Conferir formatação, análise e testes de cliente/widgets pertinentes,
   preservando cenários de precisão, período, falha, edição e concorrência.
3. **Regras Java — executado na entrega 3:** mapear duplicações e diferenças entre receitas
   e despesas; registrar a divisão proposta antes da implementação.
   Centralizar somente regras equivalentes. Verificar regressões com
   JDK 21 e Maven Wrapper `verify`, incluindo PostgreSQL isolado por
   Testcontainers; nunca usar o banco de desenvolvimento para testes.
4. **Demonstração — pendente:** executar os roteiros locais contra API/Compose
   com dados fictícios preservados. Conferir web e Android com a versão
   resultante das extrações, intercâmbio e reinício. Encerrar servidor Flutter
   antes de build na mesma pasta e executar verificações em sequência.
   Separar evidências de widgets, integração web e Android; registrar ambiente,
   comandos, resultados, capturas e pendências de teclado/dispositivo físico.

Ao final de cada entrega, conferir links e `git diff --check`, registrar
verificações não executadas e listar somente arquivos da etapa. Não fazer
commit ou push sem solicitação. Uma decisão arquitetural relevante exige
ADR conforme as convenções existentes; este plano não aprova decisões abertas.

## Extração da entrega 2

Criar `frontend/lib/features/financial/monthly_financial_summary_section.dart`
com `MonthlyFinancialSummarySection`, um StatelessWidget de apresentação comum
às duas abas. Manter `FinancialSummary` como modelo no arquivo atual, sem
renomeá-lo ou mover clientes nesta extração incremental.

`ExpensesPage` continua proprietária do estado assíncrono, geração/mounted,
período aplicado, mês editado, controller de ano e GlobalKey do formulário
(incluindo validação e dispose). O widget compõe o Form com essa chave,
recebe dados/estado e callbacks de mês, aplicação e recarga. Não consulta API,
não cria controller e não duplica estado. Rótulos, chaves, semântica, estilos,
Wrap responsivo e ações de teclado serão preservados.

Adaptar `financial_widget_test.dart` para conferir uma seção compartilhada
e retenção do mês/ano ainda não aplicados após reconstrução/troca de abas.
Reutilizar a suíte integral, inclusive summary_widget_test,
financial_api_test e entry_editing_widget_test, que já cobrem concorrência,
descarte, precisão, teclado e recargas após edição. Executar formatação em
lib/test/integration_test, analyze, testes com concurrency=1 e build web em
sequência, sem servidor Flutter ativo na pasta.

## Organização da entrega 3

Inspeção inicial: working tree e índice limpos, base
`a11470098cca5f7a28574e89b8261fc15a8e5b31`. Os parsers de ExpensePeriod e
IncomePeriod são equivalentes, incluindo ausência do filtro, calendário,
ASCII, extremos, futuro e ano/mês canônicos. ExpenseErrorHandler e
ExpenseWebConfiguration já atendem todas as funcionalidades. DTOs de entrada,
IncomeValidator e EntryVersion dependem de exceções nomeadas como despesas.

Delimitação antes da implementação:

- `dev.fintrack.validation`: FieldError, RequestValidationException (422) e
  InvalidRequestException (400). Somente representação de violações e falhas
  de entrada; sem categorias, regras de valor/data ou dependência de Spring MVC.
- `dev.fintrack.periods`: DatePeriod substitui os dois records e centraliza
  parse do intervalo opcional e de YearMonth. Preservar os algoritmos existentes
  e limites inclusivos; não reutilizar a restrição de futuro do cadastro.
- `dev.fintrack.web`: ApiProblem, ApiErrorHandler e ApiWebConfiguration, que
  concentram envelope/tradução HTTP, CORS e interceptação comuns. Advice global
  preservado, inclusive locking encapsulado, mídia, falhas de banco e instance.
  Manter o bean de Clock e seu fuso; retirar dependência da configuração web
  em ExpenseValidator, sem alterar a autoridade de hoje dos validadores.
- `expenses` e `incomes`: manter DTOs, categorias, validadores, mensagens de
  data específicas, serviços, entidades e repositórios. `entries` mantém
  protocolo de edição; `financial` mantém agregação e cálculo. Atualizar somente
  referências aos conceitos extraídos, sem hierarquia de lançamentos/utilitário
  genérico. Ajuste local dentro das decisões aceitas, sem nova decisão de
  persistência/contrato, migração ou dependência.

Mover a matriz de datas/períodos para DatePeriodTests e preservar a garantia
de rejeição antes da persistência nos dois serviços. Reutilizar as suítes HTTP,
persistência e edição; acrescentar regressão do advice descoberto pelo Spring
nas três funcionalidades, com mensagens, campos, mídia, no-store e conflitos.
Executar JDK 21 + Maven Wrapper verify com PostgreSQL 18 Testcontainers isolado,
conferir contratos/diffs/links e registrar resultados reais nesta entrega.
