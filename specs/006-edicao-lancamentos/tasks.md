# Tarefas — Edição de lançamentos

Status: **Implementação e verificações concluídas em 2026-12-28; aceite multiplataforma parcial.**

[Spec](spec.md) · [Plano](plan.md) · [Contrato](contracts/openapi.yaml) · [Evidências](validation.md).
Aprovação registrada nesta sessão; implementação e aceite dependem das evidências.

## Revisão

- [x] T01 Aprovar PRD §13, ED-01–09 e AC-01–15, incluindo períodos,
  confirmação independente das recargas e comportamento de cancelamento.
- [x] T02 Aprovar ADR-0011: versão aditiva, @Version, ETag forte/If-Match,
  proteção atômica inclusive no-op, compatibilidade e ausência de ETag no PUT.
- [x] T03 Aprovar OpenAPI: PUT completo, UUID, 404/412/428, perfil restrito de
  If-Match, validação, precedência e CORS. Aprovar recuperação de conflito e
  resultado incerto, incluindo confirmação para substituir rascunho.
  Registrar aprovação/data antes de iniciar tarefas dependentes.

## Persistência e API — dependem de T01–T03

- [x] T04 Criar migração aditiva na próxima versão livre e @Version em ambos
  os tipos; provar upgrade populado, dados/ids/índices/checks preservados,
  inicialização de versões, aplicação única e reinício. AC-14.
- [x] T05 Implementar GET individual com validação UUID, 404, DTO existente,
  ETag forte coerente com corpo e no-store; preservar /expenses/summary. AC-01/05/13.
- [x] T06 Implementar PUT completo por tipo com validação existente,
  preservação id/tipo, sem upsert, transação e 200 somente após commit;
  testar rejeições sem efeitos e persistência/reinício. AC-02/04/05.
- [x] T07 Implementar precondição obrigatória e comparação atômica de versão,
  proteção de no-op e erros no flush/commit; provar disputa coordenada,
  rollback do perdedor, A→B→A e ausência de retries. AC-06.
- [x] T08 Integrar Problems 404/412/428, mídia, headers e CORS/preflight com
  If-Match permitido/ETag exposto e origem mantida; regredir coleções/resumos.
  AC-05/13/14.

## Flutter — depende do contrato aprovado e API disponível

- [x] T09 Adicionar getById/update e resultado registro/tag sem alterar
  modelos antigos; parsing e classificação de rejeição/conflito/incerteza;
  testar headers, campos, timeouts, JSON/id/tag inválidos e zero retry. AC-01/05/11/13.
- [x] T10 Adicionar Editar por item e formulário com consulta atual obrigatória,
  campos/categorias do tipo, cancelamento, bloqueio de duplo envio e saída
  durante PUT; testes de widgets e rótulos/foco. AC-01/03/04/15.
- [x] T11 Implementar conflito/428/404 e resultado incerto preservando
  rascunho, confirmação de substituição e GET como condição para nova edição
  explícita; nunca atualizar apenas tag nem inferir sucesso por igualdade.
  Testar recuperação bem-sucedida/falha/cancelada. AC-07/11.
- [x] T12 Recarregar lista do tipo e resumo após confirmação, preservar filtros,
  mês e edições não aplicadas; lidar com item fora do filtro, falhas locais
  e gerações de requisição inclusive pré-commit. AC-08–12.

## Validação e aceite

- [x] T13 Executar regressão de cadastros/listas/filtros/resumos e migrações
  001–005; conferir respostas antigas sem campos novos, precisão e totais
  após mudança entre meses. AC-09/14.
- [x] T14 Executar Maven verify com JDK 21/Docker/Testcontainers isolado;
  formatação/analyze/testes Flutter e build web, encerrando servidor Flutter
  antes do build. Registrar resultados reais e falhas, se houver.
- [x] T15 Registrar evidências de widgets separadas, com estados, acessibilidade,
  viewports e requisições fora de ordem. AC-01/03/07/08/10–12/15 (parcela).
- [x] T16 Validar integração web real com API/PostgreSQL: CORS, versão,
  edição confirmada/falha posterior, filtro/mês e reinício. AC-13/15 (parcela).
- [ ] T17 Validar Android real/emulador e intercâmbio nos dois sentidos,
  conflito web × Android, recuperação e reinício; evidência própria. AC-15.
- [x] T18 Criar validation.md com matriz AC-01–15 e evidências distintas de
  widgets/web/Android, atualizar documentação de uso conforme implementação,
  registrar impedimentos e solicitar aceite sem encerrar pendências herdadas.

T17 permanece parcial: dois testes Android integrados e uma conferência
web → Android passaram no emulador, com API/PostgreSQL reais. Captura nativa,
inspeção visual de teclado virtual/layout e disputa manual simultânea entre
as janelas web/Android não foram concluídas. Concorrência foi provada com
transações coordenadas e clientes HTTP; ver [validation.md](validation.md).
