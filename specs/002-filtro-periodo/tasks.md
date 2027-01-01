# Tarefas — 002 Filtro por período

Status: **aprovado e implementado em 2026-12-21, testes e web real aprovados na retomada de 2026-12-23. Android pendente**.
Referências: [spec](spec.md), [plano](plan.md) e [contrato](contracts/openapi.yaml).
Resultados e evidências em [validation.md](validation.md). Marcar conclusão
somente com evidência dos critérios indicados, distinguindo API, widgets e
experiência real em cada plataforma.

## 1. Revisão e preparação

- [x] T01 — Revisar e registrar aprovação/ajustes de RP-01 a RP-09, D-01 a
  D-06 e contrato. Resolver especialmente manutenção do filtro após cadastro
  e limpeza na recuperação de POST incerto antes de implementar esses fluxos.
  **Verificar:** spec, plano, contrato e AC-FP concordam com a decisão registrada.
- [x] T02 — Registrar evolução do GET em novo ADR, preservando histórico do
  ADR-0007 e regras de POST/erros; atualizar índice e PRD após aprovação.
  **Verificar:** não tratar RF-003 como implementado ou aceito e manter
  PD-002/PD-005 e ADRs propostos em seus estados corretos.
- [x] T03 — Antes de editar código, conferir Git e ambiente; preservar trabalho
  existente e planejar web/Android disponíveis para a demonstração.
  **Verificar:** JDK 21, Docker e Flutter; registrar dispositivo/versões ou
  impedimento, sem aprovar matriz oficial por inferência. AC-FP-13.

## 2. Back-end

- [x] T04 — Estender validação de query e entrada do GET: nenhum parâmetro
  ou par único, datas exatas/válidas, ano 0001–9999 e início <= fim; permitir
  futuro. Preservar queries desconhecidas/POST e corpo no GET rejeitados.
  **Verificar:** AC-FP-04 a 07/14; todos os inválidos retornam
  400/INVALID_REQUEST/errors vazio antes de consultar o banco, não 422/500.
- [x] T05 — Adicionar consulta de intervalo no repositório e encaminhamento
  no serviço/controller, mantendo consulta completa e DTOs existentes.
  **Verificar:** predicado inclusivo e ordem executados no PostgreSQL;
  AC-FP-01/02/03/06/08/14. Nenhuma migração, edição de V1 ou novo índice.
- [x] T06 — Adicionar testes Java de validação, HTTP e seleção/ordenação em
  PostgreSQL Testcontainers conforme matriz do plano.
  **Verificar:** cada limite inválido/externo/inclusivo, dia único,
  bissexto, limites extremos, futuro, mais de 31 resultados e UUIDs com bit
  alto; asserts dos headers e schemas. AC-FP-01 a 08/14.
- [x] T07 — Ampliar testes 500/503 para consulta filtrada e preservar regressão
  de cadastro, negociação de mídia, persistência/reinício e banco isolado.
  **Verificar:** AC-FP-07/09/14, sem detalhes internos e sem gravações pelo GET.

## 3. Flutter

- [x] T08 — Estender ExpensesApi.list com par opcional e URI construída pela
  API Uri, mantendo envelope/modelos, POST e timeout existentes.
  **Verificar:** mocks conferem URL completa/filtrada e falhas nunca viram
  lista vazia; par inválido não gera consulta silenciosamente completa.
  AC-FP-01/04/06/09/14.
- [x] T09 — Adicionar Data inicial, Data final, Filtrar e Limpar filtro;
  implementar validação local e separar edição do período aplicado.
  **Verificar:** AC-FP-01/02/04/08/10, futuro permitido, sem consulta ao digitar,
  erros claros, limpeza incondicional e GET completo ao limpar.
- [x] T10 — Integrar carregamento, estado vazio filtrado, erros/retry,
  atualização e proteção contra respostas antigas de períodos diferentes.
  **Verificar:** AC-FP-08/09/10; resultados, erro, loading e indicação de
  período pertencem à consulta correta; nunca mostrar falso vazio em falha.
- [x] T11 — Integrar cadastro com filtro: cancelamento, 201 dentro/fora do
  intervalo, GET falho após sucesso e consulta de histórico em POST incerto.
  **Verificar:** AC-FP-11/12 conforme decisões revisadas; preservar confirmação
  e formulário em falha; não repetir POST nem ocultar despesa na recuperação.
- [x] T12 — Adicionar testes de cliente/widgets, com respostas controladas e
  conclusões fora de ordem, mantendo toda a suíte de cadastro/listagem.
  **Verificar:** AC-FP-01/02/04/06/08 a 12/14; cobertura dos fluxos de aplicar,
  editar, limpar e repetir, inclusive após consulta pendente ou falha.

## 4. Validação e aceite

- [x] T13 — Executar verify com JDK 21/Docker e verificações Flutter do plano.
  **Verificar:** testes, formatação, análise e build aprovados; registrar
  comandos/resultados e impedimentos. Não usar banco de desenvolvimento
  nos testes automatizados. AC-FP-14 e regressão do recorte 001.
- [x] T14 — Validar integração real na web: aplicar/limpar, limites, data
  futura de consulta, vazio, erro/recuperação e cadastro com filtro ativo;
  verificar teclado e layout mobile/desktop, recarga e rótulos.
  **Verificar:** AC-FP-02/07 a 13, evidências e versões registradas sem
  modificar/apagar dados existentes; respostas reais, sem mocks.
- [ ] T15 — Repetir fluxos reais em Android e comparar consultas do mesmo
  período/contexto com a web após cadastro em ambas as plataformas.
  **Verificar:** AC-FP-13 e preservação de RF-005 parcial; ausência de
  dispositivo/emulador é pendência explícita, não conclusão da tarefa.
- [x] T16 — Revisar evidências, links, OpenAPI e rastreabilidade final;
  registrar relatório de validação do recorte 002 e estado de cada critério.
  **Verificar:** AC-FP-01 a 14 com alcance documentado; tarefas sem evidência
  permanecem abertas; resumo mensal e demais exclusões não foram incluídos.

## Resultados reais — 2026-12-21

- T01/T02: aprovação registrada na spec/plano/contrato, ADR-0008 aceito;
  histórico de ADR-0007/001 preservado, índice e PRD atualizados.
- T03: ambiente inventariado; JDK 21, Docker e Flutter disponíveis.
  Android indisponível, sem alterar a matriz oficial de plataformas.
- T04–T07: validação do par, consulta derivada inclusiva/ordenada no PostgreSQL,
  regressão de cadastro/erros/persistência e preflight CORS filtrado verificados
  pelo Maven verify: **177 testes, 0 falhas/erros/ignorados, BUILD SUCCESS**.
- T08–T12: cliente e widgets cobrem aplicação explícita, limpeza, validação,
  estados vazio/erro/loading, concorrência, cadastro e recuperação incerta.
  **45 testes Flutter aprovados**, incluindo viewport 360 × 800.
- T13: `flutter pub get`, formatação Dart (7 arquivos, 0 alterações),
  `flutter analyze` (sem problemas), `flutter test` e `flutter build web`
  aprovados; testes PostgreSQL exclusivamente em Testcontainers isolado.
- T14 **permanecia aberta naquela revisão**: web real parcialmente observada no Edge com
  API/Compose, incluindo consulta completa, erro sem dados antigos e recuperação
  do filtro de dia único. Demais fluxos reais e layout estreito pendentes;
  detalhes e impedimentos em [validation.md](validation.md).
- T15 **permanece aberta/bloqueada**: nenhum dispositivo Android ou AVD.
  Testes de widget/build web não substituem execução Android.
- T16: relatório com AC-FP-01 a 14, alcance das evidências, arquivos e
  pendências. YAML/estrutura de ambos OpenAPI lidos; 51 referências resolvidas.
  Links relativos e whitespace conferidos na revisão final.

Nenhuma tarefa de integração real foi concluída por inferência a partir
dos testes automatizados. Não houve commit, push, alteração de V1, exclusão
de dados, nova dependência ou inclusão de resumo mensal.

## Retomada real — 2026-12-23

- T14 concluída com evidências específicas do [relatório 003](../003-resumo-mensal/validation.md):
  Chrome com API/PostgreSQL reais, filtro de dia único e de 01/11 a 30/11,
  intervalo invertido, futuro/vazio, cadastro dentro/fora do filtro,
  aplicar/limpar por teclado em viewport 360 × 800, desktop, falhas de
  comunicação, recuperação incerta, recarga e persistência. A lista filtrada
  foi recuperada após falha do GET com cadastro já confirmado, e o histórico
  completo recuperou o ID de um cadastro após perda da resposta 201. A seleção
  do resumo preservou independência. Dados preexistentes preservados.
- Regressões confirmadas na suíte atual de 214 testes Java e 69 Flutter.
  T15 segue aberta por ausência de dispositivo/emulador Android e consulta
  cruzada. Aceite multiplataforma continua parcial.
