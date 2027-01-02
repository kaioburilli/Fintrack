# 007 — Manutenção e demonstração

Recorte de manutenção em quatro entregas solicitado em 02/01/2027.
A primeira sessão executou a entrega 1, documental. A segunda entrega foi
autorizada em 02/01/2027 para extrair a apresentação do resumo Flutter.
A terceira entrega foi autorizada em 02/01/2027 para organizar conceitos
Java compartilhados, como refatoração interna com contratos preservados.
A quarta entrega foi autorizada em 02/01/2027 para verificar a edição já
existente e consolidar evidências automatizadas, Android e web.
As sessões seguintes devem atualizar este mesmo recorte com implementação,
tarefas e evidências, conforme a entrega solicitada.

Referências: [PRD](../../docs/prd.md), [ADRs](../../docs/adr/README.md),
[receitas e resultado mensal](../005-receitas-e-resultado-mensal/spec.md),
[edição](../006-edicao-lancamentos/spec.md) e respectivas validações
[005](../005-receitas-e-resultado-mensal/validation.md) e
[006](../006-edicao-lancamentos/validation.md).

## Escopo e aceite por entrega

- **C1 — Apresentação:** o início do [README](../../README.md) explica produto,
  funcionalidades existentes e stack antes da configuração extensa. Inclui
  captura real do resumo financeiro, versionada, com caminho relativo,
  legenda e texto alternativo; encaminha à demonstração web e Android.
  Links dos ADRs 0008/0009 válidos no README e índice. Badge dinâmico do
  workflow existente e sucesso da CI vinculados aos commits verificados,
  sem afirmar validação de alterações posteriores. Somente documentação e
  imagens pertinentes; links e `git diff --check` verificados, sem builds.
- **C2 — Extração do resumo Flutter (verificada na entrega 2):** extrair a responsabilidade
  do resumo mensal preservando apresentação e comportamento aprovados:
  seleção mensal, precisão monetária, estados independentes, atualização
  após cadastro/edição e proteção contra respostas atrasadas. Rastreabilidade:
  RF-008/RF-010, RN-009/RN-012 e critérios pertinentes de 005/006.
- **C3 — Regras Java compartilhadas (verificada na entrega 3):** organizar regras comuns
  de receitas e despesas preservando particularidades de cada tipo,
  contratos HTTP, validações, valores exatos e controle de edição.
  Rastreabilidade: RN-001–003/006–008/010–012 e contratos 001–006.
  Não alterar migrações aplicadas ou acrescentar dependências sem necessidade.
- **C4 — Demonstração Android/web (parcial na entrega 4; parcela visual interrompida):** consolidar roteiro reproduzível
  de cadastro, filtros, resumo e edição, intercâmbio entre clientes e
  persistência após reinício. Registrar separadamente widgets, integração
  web e Android, incluindo layout/teclado e limitações de dispositivo.
  Rastreabilidade: RF-005, CA-007/008/010/012 e AC-15 de 006.

## Limites

Manter demonstração local de perfil único com dados fictícios. Autenticação,
publicação, exclusão e novas funcionalidades não integram este recorte.
Não encerrar PD-002/PD-005 nem aceitar ADRs propostos por consequência desta
manutenção. Preservar alterações anteriores e evidências históricas.

As entregas 2–4 exigem inspeção do código e detalhamento neste recorte na
respectiva sessão; ambiguidades que mudem comportamento ou escopo devem ser
esclarecidas antes da implementação afetada. Só marcar aceite após verificar
os critérios; impedimentos de validação permanecem explícitos.

[Plano](plan.md) · [Tarefas](tasks.md) · [Validação](validation.md)
