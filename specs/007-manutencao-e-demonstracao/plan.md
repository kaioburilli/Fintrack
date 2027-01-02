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
4. **Demonstração — entrega 4 parcial, limites registrados:** executar os roteiros locais contra API/Compose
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

## Verificação da edição — entrega 4

Base inicial `1b387f54cdf3fcd2393fbe2b20f5e4ad1bcdd1e0`, working tree e índice
limpos. Preservar código e evidências de 005/006 e das entregas 1–3. A edição
já existe; não criar outra solução nem alterar domínio, schema ou dependências.

1. Reutilizar EntryEditingApiTests/TestcontainersConfiguration e seus helpers.
   Acrescentar um único teste encadeado para receita 200.00, despesa 100.00 e
   edição da mesma despesa para 10.00 no mês 12/2026. Conferir totais
   200.00/100.00/100.00 → 200.00/10.00/190.00, diferença BigDecimal 90.00,
   id/cardinalidade, nova leitura HTTP e JDBC fora do contexto JPA, nova tag e
   rejeição 412 da tag original sem alterar dados/totais. Preservar os testes
   anteriores de mudança de mês, no-op, disputa coordenada e rollback.
2. Executar Maven Wrapper verify isolado. Em sequência na pasta frontend:
   formatação lib/test/integration_test, analyze, suíte concurrency=1, build
   web e integração Android disponível. Não manter servidor Flutter durante
   testes/builds na mesma pasta; guardar logs locais em target/build ignorados.
3. Para a demonstração, inventariar serviços/dispositivos antes de iniciar e
   usar somente o Compose/volume existente, API e clientes reais. Fotografar
   o estado dos registros anteriores por leituras, sem expor credenciais.
   Criar pelo Android somente uma despesa identificável `Validacao007`, 100.00,
   com data no mesmo mês do resumo. Conferir na web e registrar totais reais,
   incluindo os demais lançamentos; editar no Android para 10.00 e confirmar
   na web o mesmo id e deltas exatos de -90.00 nas saídas / +90.00 no resultado,
   com entradas inalteradas. Recarregar clientes e conferir persistência.
4. Separar testes de cliente/widgets, integração Android automatizada,
   inspeção visual no emulador e aparelho físico. Capturar formulário, teclado,
   botões, mensagens e resumo quando acessíveis. Uma falha de captura ou
   interrupção do controle visual não equivale a aceite; concluir verificações
   independentes e registrar o bloqueio. Preservar histórico e decisões abertas.
5. Conferir links/diff e registrar resultados atuais, fixtures, capturas e
   pendências. Encerrar apenas serviços iniciados nesta sessão, preservando
   o volume e os registros. Fornecer comandos git add sem staging/commit/push.
