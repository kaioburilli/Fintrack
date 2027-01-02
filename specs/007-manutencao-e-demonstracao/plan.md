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
3. **Regras Java — pendente:** mapear duplicações e diferenças entre receitas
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
