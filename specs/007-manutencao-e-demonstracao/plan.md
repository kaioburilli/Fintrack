# Plano — Manutenção e demonstração

Executar em quatro entregas, acompanhando [C1–C4](spec.md) e atualizando
[tarefas](tasks.md) e [validação](validation.md) neste diretório.

1. **Apresentação documental:** ler instruções, READMEs e validações 005/006;
   inspecionar status/diffs e imagens existentes. Reorganizar a abertura do
   README, reutilizar captura versionada e conferir ADRs 0008/0009. Consultar
   o GitHub para documentar CI por commit e adicionar badge do workflow.
   Verificar links, imagens e diff; não executar builds ou testes da aplicação.
2. **Resumo Flutter — pendente:** inspecionar responsabilidades e testes atuais,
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
