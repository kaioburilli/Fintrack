# Tarefas — Receitas e resultado financeiro mensal

Status: **Aprovado em 2026-12-26** pelo responsável pelo produto.
[Spec](spec.md) · [Plano](plan.md) · [Contrato](contracts/openapi.yaml) · [Evidências](validation.md).

## Revisão e aprovação

- [x] T01 Aprovar evolução PRD RF-006–008/RN-007–009, R1–R9 e AC-01–14.
- [x] T02 Aprovar ADR-0010: tabela própria, migração aditiva e snapshot único.
- [x] T03 Aprovar contrato: receivedDate, categorias, balance assinado,
  validações/erros e compatibilidade dos endpoints antigos.
- [x] T04 Aprovar seção mensal única, abas, estados e recuperação incerta.
  Registrar decisões e data antes de implementar tarefas dependentes.

## Persistência e API (após T01–T04)

- [x] T05 Criar nova migração conforme ADR, mantendo V1 e expenses intactos;
  verificar banco vazio, upgrade V1 populada, checks/índice e reinício. AC-13.
- [x] T06 Criar domínio/DTOs/validador/POST de receitas; testes de normalização,
  categorias, valor, data, Clock e commit/duplicatas. AC-01–04.
- [x] T07 Criar GET completo/filtrado com validação antes do banco e ordenação
  inclusiva/determinística; testes HTTP/PostgreSQL. AC-05.
- [x] T08 Criar resumo escalar de snapshot único e subtração decimal exata;
  testar sinais/zero, fronteiras, agregados grandes e concorrência. AC-06–09.
- [x] T09 Integrar erros/instance, negociação, no-store, CORS e preflight;
  testar 400/406/415/422/500/503 e ausência de resultado parcial. AC-09/12.
- [x] T10 Executar regressões completas de despesas e persistência antiga,
  incluindo filtro, resumo, erros e recuperação incerta. AC-13.

## Flutter (após contrato e serviços)

- [x] T11 Criar cliente/modelos receitas e resumo, parsing estrito, precisão
  sem ponto flutuante e tratamento de POST incerto; testes Dart. AC-01/03/07/12.
- [x] T12 Criar formulários/listas/filtros por aba e seção mensal compartilhada;
  preservar convenções de despesas e atualizar consultas após 201. AC-10.
- [x] T13 Verificar gerações, descarte, falhas, retry, cancelamento e consulta
  completa após POST incerto com testes de widgets. AC-11/13.
- [x] T14 Verificar rótulos, foco, teclado, sinais, totais longos e layout
  estreito/largo; registrar evidências de widgets. AC-14 (parcela controlada).

## Validação integrada e entrega

- [x] T15 Executar Maven verify com PostgreSQL isolado, formatação, analyze,
  testes Flutter e build web, encerrando antes o servidor Flutter.
- [x] T16 Registrar integração web real separadamente, com API/PostgreSQL,
  falhas/recuperação, reinício e regressões. AC-01/06/07/10–14.
- [ ] T17 Registrar Android real/emulador separadamente, intercâmbio em ambos
  os sentidos e persistência; documentar impedimentos sem marcar aceite. AC-14.
- [x] T18 Criar validation.md com comandos/evidências por camada e matriz
  AC-01–14; atualizar documentação de uso após implementação. Manter pendências
  herdadas e PD-002/PD-005 até decisão explícita. Aceite exige evidência,
  não apenas implementação ou mocks aprovados.

T17 permanece parcial: build, instalação, inicialização e GETs 200 executados;
aceite visual e intercâmbio entre plataformas pendentes conforme validation.md.
