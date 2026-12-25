# Tarefas — 003 Resumo mensal de despesas

Status: **aprovado em 2026-12-22; implementado, testes completos e web real aprovados em 2026-12-23; Android pendente**.
Referências: [spec](spec.md), [plano](plan.md), [contrato](contracts/openapi.yaml)
e [relatório de validação](validation.md).
As tarefas são concluídas com evidências dos critérios AC-RM da especificação.
O aceite integrado exige execução real com PostgreSQL e nas duas plataformas.

## 1. Revisão e preparação

- [x] T01 — Revisar RM-01 a RM-09, D-01 a D-06 e o contrato com o responsável
  pelo produto. Decidir especialmente formatos de query, período aplicado,
  comportamento do relógio local, apresentação monetária e atualização após
  cadastro. **Verificar** aprovação ou ajustes registrados em spec, plano e
  OpenAPI, com os mesmos critérios de aceitação.
- [x] T02 — Registrar a decisão arquitetural de contrato e agregação em novo
  ADR após aprovação; relacionar a spec ao RF-004 no PRD e atualizar o índice.
  **Verificar** histórico 001/002 preservado, status das decisões abertos e
  aceitos consistentes e links corretos. **Depende de** T01.
- [x] T03 — Conferir novamente Git, ambiente e matriz de demonstração antes
  da implementação. **Verificar** preservação das alterações existentes,
  JDK 21, Docker, Flutter, API/web locais e disponibilidade Android; registrar
  versões ou impedimentos. **Cobre** AC-RM-16/17/18. **Depende de** T01.

## 2. Back-end

- [x] T04 — Validar query do novo GET: par obrigatório único, ano ASCII
  de quatro dígitos em 0001–9999, mês ASCII canônico 1–12 sem zero inicial,
  rejeição de ausentes, vazios, repetidos, desconhecidos e corpo. Derivar
  primeiro e último dia inclusivos com `YearMonth`. **Verificar** AC-RM-03/06
  a 08, 400 antes de acessar o repositório e aceite de meses futuros.
  **Depende de** T01–T03.
- [x] T05 — Adicionar método escalar `SUM` ao repositório, serviço somente
  leitura e DTO de resumo. Usar `BigDecimal`, zero exato somente para soma
  vazia e escala 2 sem arredondamento. **Verificar** AC-RM-02 a 06/18, SQL
  agregado com intervalo inclusivo, total superior ao máximo individual e
  nenhuma materialização de despesas para calcular. V1/schema existentes.
  **Depende de** T04.
- [x] T06 — Expor o GET de resumo e adaptar configurações HTTP, CORS e
  `ExpenseErrorHandler` para a nova operação. **Verificar** AC-RM-06 a 08/15,
  sucesso 200 e 400/406/500/503 com headers, códigos e instância de resumo.
  Regressão de POST/GET atuais, filtro e preflight local. **Depende de** T05.
- [x] T07 — Implementar testes Java de período, integração HTTP/PostgreSQL,
  persistência e falhas conforme matriz do plano. **Verificar** AC-RM-02 a
  08/15/16 (persistência)/18, inclusive validações antes da consulta,
  bissexto, limites 0001/9999, precisão, zero, muitos registros, escalar no
  banco e reinício com dados preservados. Testcontainers isolado.
  **Depende de** T04–T06.

## 3. Flutter

- [x] T08 — Implementar resposta de resumo e `ExpensesApi.summary`. Validar
  seleção, construir URI com ano de quatro dígitos e mês canônico,
  interpretar resposta estrita e formatar string em BRL, sem conversão para
  ponto flutuante ou centavos limitados. **Verificar** AC-RM-05/06/09/11:
  `0.00`, agregado acima do teto individual, total além da faixa inteira
  exata da web e falhas de contrato/rede. **Depende de** T01–T02.
- [x] T09 — Integrar seção de resumo com seletor de mês, campo de ano,
  consulta explícita, período aplicado e atualização/retry próprios. Iniciar
  com mês do relógio local injetável nos testes. **Verificar** AC-RM-01/09/10/17,
  reabertura, invalidez sem GET, seleção futura e independência do filtro,
  navegação por teclado e responsividade. **Depende de** T08.
- [x] T10 — Implementar estados e concorrência do resumo com geração própria
  e verificação de `mounted`. **Verificar** AC-RM-04/11/12, sucesso com zero,
  loading/erro sem valor antigo, retry aplicado, respostas atrasadas positivas
  ou negativas, mesma seleção repetida, A–B–A e saída da tela.
  **Depende de** T09.
- [x] T11 — Integrar atualização de resumo e lista após 201, mantendo
  as seleções aplicadas e a confirmação. Preservar cancelamento e recuperação
  do POST incerto. **Verificar** AC-RM-13/14, despesa dentro/fora de cada
  período, falha isolada ou conjunta nas consultas e retry sem POST.
  **Depende de** T09–T10.
- [x] T12 — Adicionar testes de cliente/widgets previstos no plano, adequar
  mocks existentes ao novo GET inicial e preservar cobertura de cadastro,
  filtro e recuperação. **Verificar** AC-RM-01/04 a 06/09 a 14/17
  (parcela de widget); controladores de respostas e relógio reproduzíveis,
  assertions de requisições independentes e resultado exato em BRL.
  **Depende de** T08–T11.

## 4. Verificação e aceite

- [x] T13 — Executar `mvnw.cmd verify` com JDK 21 e Docker e a sequência
  Flutter (`pub get`, format, analyze, test, build web) do plano.
  **Verificar** comandos aprovados ou falhas/impedimentos registrados,
  testes PostgreSQL isolados do ambiente de desenvolvimento, cobertura de
  AC-RM e regressões 001/002. **Depende de** T07/T12.
- [x] T14 — Validar resumo e regressões na web real usando API/PostgreSQL
  locais, incluindo meses extremos/futuros, filtro independente, total
  preciso, vazio, erro e retry, cadastro com os dois períodos aplicados,
  recarga, layout estreito/largo e percurso por teclado. **Verificar**
  AC-RM-02/04/05/09 a 11/13/14/17 e pendências de web de 001/002. Registrar
  evidências da execução e resultado, preservando dados preexistentes.
  **Depende de** T06/T12/T13.
- [ ] T15 — Validar os fluxos em Android com o mesmo serviço da web e
  executar cadastros cruzados nos dois sentidos e recarga/reinício do
  serviço, consultando os mesmos registros e resumo. **Verificar**
  AC-RM-16/17, RF-005 e parcelas de CA-007/008/010. Registrar dispositivo,
  SO, navegador, versões e acessibilidade, ou indisponibilidade do ambiente.
  **Depende de** T14 e Android disponível.
- [x] T16 — Revisar contrato, links, rastreabilidade de todos os critérios,
  diffs e evidências. Registrar relatório de validação do recorte 003 e
  atualizar documentação de execução/estado efetivo. **Verificar** CA-005,
  CA-006 (resumo), CA-011 e parcelas de critérios compostos com evidência
  específica. Manter em aberto as tarefas de aceite real sem execução e as
  decisões pendentes. **Depende de** entregas e evidências disponíveis de
  T13–T15; o aceite completo depende de todas as verificações pertinentes.

## 5. Pendências herdadas de validação

Evidências anteriores, registradas em 2026-12-20 e 2026-12-21:

| Recorte | Evidência disponível | Pendência naquela revisão |
| --- | --- | --- |
| [001 — tarefas](../001-despesas/tasks.md), [relatório](../001-despesas/validation.md) | 140 testes Java aprovados com PostgreSQL isolado; 20 testes Flutter e build web aprovados. Retomada web real no Edge confirmou cadastro, recuperação de falha de comunicação, persistência após recarga e reinício da API. | T03, T19, T20, T23 e T24. Matriz de demonstração, Android/dispositivo ou AVD, intercâmbio Android/web, acessibilidade completa e aceite integrado. Perda de resposta após commit e POST confirmado seguido de GET indisponível ainda carecem de execução manual. |
| [002 — tarefas](../002-filtro-periodo/tasks.md), [relatório](../002-filtro-periodo/validation.md) | 177 testes Java com Testcontainers, 45 testes Flutter, formatação, análise e build aprovados. Web real parcial: lista inicial, filtro de dia único, erro e recuperação após correção de preflight. | T14 permanecia aberta: concluir fluxo real de aplicar/limpar, limites em dias distintos, validações, futuro/vazio, cadastro dentro/fora do filtro, recarga, layout estreito/largo e teclado. T15 permanecia aberta: Android e consulta cruzada com web. |

A indisponibilidade anterior de Android é um impedimento documentado à época;
rever a disponibilidade quando chegar à validação 003. O bloqueio inicial do
Docker de 001 foi superado na retomada daquele recorte. As contagens acima
são evidências históricas, e a implementação 003 exigirá nova execução das
suítes. T14/T15 do recorte 003 podem reunir evidências para os recortes
anteriores, desde que os cenários próprios de cada tarefa sejam efetivamente
executados, registrados e verificados antes de atualizar seu status.

RF-005, aceite integrado de RF-001 a RF-004 e parcelas de CA-007, CA-008 e
CA-010 permanecem pendentes. RF-004 tem regras aprovadas, implementação,
testes completos e validação web real na retomada registrada na seção 8.
PD-002 (matriz oficial), PD-005 (metas de desempenho/disponibilidade) e
identidade futura de PD-001 permanecem abertas. O contexto aprovado de
demonstração local de perfil único, com dados fictícios, continua aplicável
ao critério CA-012 e RNF-005. A seção 8 registra a situação atual das
pendências anteriores, com as evidências específicas da retomada.

## 6. Evidências históricas do back-end — 2026-12-22

- T01/T02 concluídas. Aprovação explícita recebida, spec, plano e contrato
  atualizados, [ADR-0009](../../docs/adr/0009-resumo-mensal-de-despesas.md)
  aceito, índice e PRD atualizados. Preservados os contratos 001/002 e as
  alterações anteriores dos ADRs 0007/0008.
- T03: Git, JDK 21.0.13.1 e disponibilidade do Docker conferidos. Validação
  da plataforma Flutter/Android permanece para a etapa correspondente.
- T04–T07: código do resumo e testes de período, HTTP/PostgreSQL, falhas e
  reinício implementados. Compilação de código/testes e verificação de
  unidade/MVC aprovadas. A revisão da consulta JPQL confirmou `SUM` com
  `BETWEEN` e chamada escalar pelo serviço somente leitura. A migração V1
  mantém o mesmo hash SHA-256 anterior à intervenção. As tarefas ficam
  abertas até a execução dos cenários reais com Testcontainers.
- T13 (parcial): `mvnw.cmd -B -Dtest=ExpensePeriodTests,ExpenseValidatorTests,ExpenseSummaryWebTests verify`
  com JDK 21 concluído com **BUILD SUCCESS; 135 testes, 0 falhas, 0 erros,
  0 ignorados**, incluindo 55 testes de período, 75 de cadastro e 5 de MVC
  usando repositório simulado. Cobertura parcial de AC-RM-03/05/06/07/08/15/18.
- A execução completa de `mvnw.cmd -B -Dlogging.level.org.hibernate.SQL=DEBUG verify`
  compilou o back-end e os testes, mas ficou travada na descoberta do Docker
  pelo Testcontainers. Foi interrompida após confirmar a indisponibilidade
  do motor. Docker Desktop falhou ao inicializar por timeout ao listar
  distribuições WSL. O serviço Windows `WslService` ficou em `STOP_PENDING`;
  a tentativa de iniciar o serviço retornou falta de acesso. PostgreSQL
  isolado, execução real de `SUM`, integração/reinício e suíte de regressão
  completa permanecem sem evidência nesta etapa. Retomar `verify` completo
  após recuperar WSL/Docker. Logs locais ignorados em
  `backend/target/summary-maven-verify.log` e `backend/target/summary-unit-verify.log`.
- Na etapa de back-end, T08–T12 e T14–T16 ainda estavam abertas. Os dados de
  desenvolvimento, V1 e o schema permaneceram preservados; não houve
  commit ou push. A etapa Flutter está registrada abaixo.

## 7. Evidências anteriores da etapa Flutter — 2026-12-23

- T03 concluída com inventário e impedimentos registrados em
  [validation.md](validation.md). Flutter 3.47.9/Dart 3.13.7, JDK 21,
  Chrome/Edge disponíveis. Android indisponível; matriz oficial em aberto.
- T08–T12 concluídas. Modelo `ExpenseSummary` valida os quatro campos e a
  string decimal sem limitação individual, `ExpensesApi.summary` usa URI
  e mensagens específicas, a tela mantém geração/estado próprio, seleciona
  o período explicitamente e atualiza ambos GETs após 201. Os testes cobrem
  zero, agregado elevado, precisão da string, extremos de ano, loading/erro,
  retry, ordem de respostas, reabertura, filtro independente, cadastro dentro
  ou fora do período, falhas isoladas/conjuntas, cancelamento, recuperação
  incerta, largura 360 × 800 e interação por teclado.
- T13 parcial: `flutter pub get`, formatação, `flutter analyze`,
  **69 testes Flutter aprovados** e `flutter build web` concluídos.
  O Maven verify completo foi repetido com JDK 21 e terminou com 214 casos
  reportados, 135 aprovados, 79 erros de inicialização Testcontainers (Docker
  indisponível) e zero falhas de asserção. T04–T07 seguem abertas até prova
  da consulta real no PostgreSQL e aprovação da suíte completa.
- A verificação complementar com `flutter test --platform chrome` ficou
  travada no carregamento das suítes; foi interrompida sem executar os casos.
  O build web e os 69 testes padrão passaram. O navegador real permanece
  com aceite pendente.
- T14–T16 permanecem abertas; relatório parcial e documentação de execução
  atualizados. A web/Android reais, reinício e consulta cruzada aguardam
  validação. Nenhuma pendência dos recortes anteriores foi encerrada por
  inferência; esquema, migração, dependências e dados foram preservados.

## 8. Retomada com PostgreSQL e navegador real — 2026-12-23

- T04–T07 concluídas: Docker/WSL recuperados, 214 testes Java sem falhas,
  erros ou ignorados, incluindo PostgreSQL isolado, API, limites e formatos,
  erros, CORS, reinício, somas exatas e regressões. SQL real registrado com
  `SUM`/`BETWEEN`, migração V1 inalterada. AC-RM-02 a 08/15/18 e parcela de 16.
- T13 concluída: `mvnw.cmd verify` completo, `flutter pub get`, formatação,
  `flutter analyze`, 69 testes Flutter e build web aprovados. A colisão do
  cache gerado e o tratamento de avisos em stderr foram superados. Os logs e
  resultados estão no [relatório de validação](validation.md).
- T14 concluída para a web: Chrome 159.0.8154.113 isolado executou o build
  real contra API/PostgreSQL locais. Seis cadastros confirmados no navegador,
  um cadastro recuperado pelo histórico após perda da resposta 201, 422 de data futura,
  soma de centavos, agregado acima do limite individual, seleção/filtro/vazio,
  teclado, viewport desktop/360 × 800, recarga, falhas isoladas de resumo e
  lista após 201 e parada da API, recuperação após reinício e dados preservados.
  SELECT final confirmou sete registros de validação e o registro anterior.
  Evidências próprias encerram T14 de 002 e os dois cenários manuais de
  comunicação descritos na seção 5 para 001. Os testes com MockClient
  registram cobertura automatizada, inclusive casos controlados de concorrência.
- T15 **aberta**: dispositivos Android/AVD ausentes mesmo após nova consulta.
  Intercâmbio Android/web e aceite multiplataforma continuam pendentes.
  A web real não encerra RF-005 nem tarefas Android de 001/002.
- T16 concluída como revisão e registro de evidências disponíveis, incluindo
  CA-005, parcela de CA-006, CA-011, critérios compostos e pendências.
  Os três contratos OpenAPI foram lidos como YAML, com 69 referências
  resolvidas e 20 exemplos conferidos. Links relativos, `git diff --check` e
  rastreabilidade conferidos. Auditoria assistiva completa e Android seguem
  pendentes, conforme o relatório. O aceite integrado do MVP continua parcial.
