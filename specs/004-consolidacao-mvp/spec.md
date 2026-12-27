# 004 — Consolidação do MVP

Recorte de engenharia para demonstração local com dados fictícios.
Referências [PRD](../../docs/prd.md), [ADRs](../../docs/adr/README.md),
[001](../001-despesas/spec.md), [002](../002-filtro-periodo/spec.md)
e [003](../003-resumo-mensal/spec.md). Valem as regras e contratos aprovados
nesses recortes. Evoluções de produto, identidade, publicação, migrações e
mudanças de contrato ficam fora desta entrega.

## Aceite

- C1 · RF-001 a 004, RNF-004. Abertura e recarga distinguem consultas em
  andamento, vazias e com erro. Cadastro confirmado atualiza cada consulta
  aplicada. Cancelamento, validação, edição do período e falha de comunicação
  preservam os estados pertinentes. Resultado incerto exige conferência do
  histórico antes de repetir. Somente a geração vigente publica resultados.
- C2 · RNF-003. Manter valores exatos, inclusive zero e totais acima do teto
  individual, datas civis, limites inclusivos, fevereiro e viradas de ano.
  A despesa futura é avaliada em America/Sao_Paulo.
- C3 · RNF-001/006. Conferir teclado, foco, mensagens, recuperação, largura
  estreita e desktop. Registrar separadamente a experiência com teclado
  virtual e aparelho real.
- C4 · RNF-002/005. Identificar dados fictícios e conferir persistência após
  recarga e reinício. Validar intercâmbio web/Android nos dois sentidos.
- C5 · PRD §10. Comandos locais, CI, regressões e evidências reproduzíveis.
  Distinguir validação estática, testes controlados, integração e aceite.
  O fechamento do MVP depende também de RF-005, CA-007/008/010 e decisões
  abertas do PRD. CA-012 restringe uso à demonstração controlada.

[Plano](plan.md) · [Tarefas](tasks.md) · [Evidências](validation.md)
