# Tarefas — 001 Despesas

Status: **regras aprovadas e back-end verificado em 2026-12-20**.
Flutter e aceitação integrada foram adiados explicitamente.
Marcar somente tarefas com evidência, sem concluir os critérios de produto
que dependem da interface.

Referências: [spec.md](spec.md), [plan.md](plan.md) e
[contracts/openapi.yaml](contracts/openapi.yaml).

## 1. Revisão antes da implementação

- [x] T01 — Revisar as propostas D-01 a D-08 com o responsável pelo produto.
  **Verificar:** registrar aprovação ou ajustes, o alcance limitado de PD-001,
  a proposta de solução de PD-003/PD-004 e a permanência de PD-002/PD-005 abertas.
  Não mudar status por inferência. **Depende:** nenhuma. **Cobre:** limites do recorte.
- [x] T02 — Registrar e revisar os ADRs pertinentes de dinheiro, contrato e
  migrações, usando a próxima numeração disponível; representação monetária
  exige ADR específico conforme ADR-0001.
  **Verificar:** contexto, alternativas, decisão, precisão/escala, política de
  rejeição sem arredondamento, consequências e status explícito; índice
  consistente. Registrar os aceites necessários antes do código afetado.
  Não promover ADR-0002/0003 automaticamente. **Depende:** T01.
- [ ] T03 — Consolidar spec, plan e OpenAPI conforme a revisão e registrar a
  matriz de demonstração (dispositivo/emulador Android, navegador e versões).
  **Verificar:** links e referências resolvidos, exemplos válidos e ausência
  de contradições; matriz não apresentada como resolução de PD-002.
  **Depende:** T01–T02. **Cobre:** AC-DES-007/013/015/016.
  **Situação:** documentos consolidados para o back-end; matriz Android/web
  pendente. A autorização de 2026-12-20 permite executar a parcela de back-end
  dependente desta tarefa sem aguardar a etapa Flutter. A tarefa completa
  permanece desmarcada.

## 2. Persistência e regras do serviço

- [x] T04 — Adicionar a integração de migrações aprovada e a primeira migração
  de expenses, sem alterar versões do bootstrap ou recriar dados.
  **Verificar:** aplicar em PostgreSQL Testcontainers vazio, conferir colunas,
  restrições e índice; iniciar novamente sem reaplicação; ddl-auto=validate
  após Flyway, conforme instrução aprovada em 2026-12-20, que substitui none
  da proposta inicial. **Depende:** consolidação documental de T03.
  **Cobre:** AC-DES-008/012.
- [x] T05 — Implementar entidade, categoria e repositório com consulta
  expense_date DESC, id ASC.
  **Verificar:** persistir e recuperar mínimo/máximo, permitir conteúdo
  duplicado com UUID distinto, rejeitar violações de restrições e consultar
  31 registros com empates em ordem estável. **Depende:** T04.
  **Cobre:** AC-DES-003/004/008/018.
- [x] T06 — Implementar normalização/validação de descrição e categorias.
  **Verificar:** 1/120/121 pontos de código, whitespace Unicode, emoji, U+0000,
  preservação de espaços internos e sete categorias exatas, incluindo
  rejeições. **Depende:** T03. **Cobre:** AC-DES-002/003.
- [x] T07 — Implementar validação e representação monetária exata do serviço.
  **Verificar:** strings inteiras/com 1 ou 2 casas, mínimo/máximo, zero,
  negativo, excesso de escala inclusive "1.230", expoente, vírgula, espaços,
  zeros à esquerda; saída canônica de duas casas sem arredondamento.
  **Depende:** T03. **Cobre:** AC-DES-004/005/018.
- [x] T08 — Implementar parsing estrito de data e relógio injetável em
  America/Sao_Paulo.
  **Verificar:** calendário, ano 0000, ano bissexto, ausência de horário,
  hoje/amanhã e fronteira 02:59:59Z/03:00:00Z; independência do fuso padrão.
  **Depende:** T03. **Cobre:** AC-DES-006.
- [x] T09 — Implementar serviço transacional de cadastro e consulta.
  **Verificar:** entrada inválida não grava, resposta só após commit, rollback
  em falha de gravação e dados permanecem após recriar o contexto do serviço
  com o mesmo PostgreSQL isolado. **Depende:** T05–T08.
  **Cobre:** AC-DES-001/008/010/012.

## 3. Contrato HTTP

- [x] T10 — Implementar POST com DTOs estritos e resposta 201.
  **Verificar:** quatro campos obrigatórios, sem coerção de tipos, id/BRL na
  resposta, descrição normalizada, amount string, data civil e ausência de
  Location inventado; comparar corpo real ao schema. **Depende:** T09.
  **Cobre:** AC-DES-001/004/007.
- [x] T11 — Implementar GET com envelope items e sem truncamento.
  **Verificar:** 200 vazio/ocupado, todos os campos, ordem estável e 31 itens;
  corpo e queries não suportados são rejeitados. **Depende:** T09.
  **Cobre:** AC-DES-007/008/009.
- [x] T12 — Implementar o tratamento uniforme de erros e negociação HTTP.
  **Verificar:** 400/406/415/422/500/503, codes, errors e Content-Type conforme
  OpenAPI; status do corpo igual ao HTTP; mídia/estrutura antes do domínio;
  falhas 4xx sem gravação; sem detalhes internos. **Depende:** T10–T11.
  **Cobre:** AC-DES-005/006/007/017.
- [x] T13 — Configurar CORS local, Cache-Control e execução controlada da API.
  **Verificar:** preflight e POST/GET a partir de localhost:3000; origem não
  permitida não ganha cabeçalhos de autorização CORS; sem credenciais;
  no-store e saúde preservada sem detalhes. Registrar bind local usado.
  **Depende:** T12. **Cobre:** AC-DES-007/016/017.

## 4. Flutter

- [x] T14 — Adicionar cliente HTTP configurável/injetável e modelos.
  **Verificar:** URL-base, serialização estrita, parsing de sucesso/erros,
  datas civis, centavos exatos e pubspec.lock versionado; nenhuma dependência
  desnecessária ou acesso direto ao banco. **Depende:** T03.
  **Cobre:** AC-DES-004/007/018.
- [x] T15 — Implementar conversões do formulário e apresentação.
  **Verificar:** sete rótulos, trim/limites, vírgula ou ponto sem milhares,
  inteiros convertidos sem ponto flutuante, data DD/MM/YYYY para YYYY-MM-DD
  e ausência de data presumida pelo relógio do aparelho. **Depende:** T14.
  **Cobre:** AC-DES-002/003/005/006/018.
- [x] T16 — Implementar listagem com carregamento, dados, vazio, erro e
  atualização explícita, preservando tema e nome FinTrack.
  **Verificar:** testes de widget para cada estado, erro diferente de vazio,
  dados antigos identificados, campos visíveis e ordem recebida da API;
  resposta antiga não sobrescreve consulta nova. **Depende:** T14–T15.
  **Cobre:** AC-DES-008/009/014.
- [x] T17 — Implementar formulário e cadastro integrado à listagem.
  **Verificar:** um envio enquanto ocupado, erros junto aos campos, sucesso
  somente em 201 válido, nova consulta após sucesso, GET posterior falho sem
  reenviar POST. Atualizar o teste da antiga tela estática para o fluxo real.
  **Depende:** T16. **Cobre:** AC-DES-001/007/010/011.
- [x] T18 — Tratar resultado incerto e recuperação no cliente.
  **Verificar:** timeout, desconexão após commit, 5xx e resposta inesperada
  preservam formulário, não dão falso sucesso e não repetem POST; ação de
  consulta disponível antes de reenvio manual. Testar dois POSTs deliberados
  iguais como dois registros. **Depende:** T12/T17. **Cobre:** AC-DES-010/011.
- [ ] T19 — Ajustar responsividade, rótulos e percurso por teclado.
  **Verificar:** formulário/lista em largura mobile e desktop, foco visível,
  campos acessíveis e erros compreensíveis sem depender de cores.
  **Depende:** T17–T18. **Cobre:** AC-DES-015.
- [ ] T20 — Conectar a demonstração Android e web ao mesmo serviço local.
  **Verificar:** URL-base, CORS e encaminhamento adb; INTERNET/HTTP local
  restritos ao debug quando necessário, sem abrir publicação pública.
  **Depende:** T13/T19. **Cobre:** AC-DES-013/016.

## 5. Verificação e entrega da funcionalidade

- [x] T21 — Executar a suíte do back-end com JDK 21 e Docker.
  **Verificar:** mvnw.cmd verify passa; relatórios incluem testes de despesas,
  contrato, migração, isolamento PostgreSQL e saúde existente. Testes não
  leem .env nem usam o banco de desenvolvimento. **Depende:** T04–T13.
- [x] T22 — Executar verificações Flutter.
  **Verificar:** pub get, format, analyze, test e build web passam; testes
  abrangem sucesso, vazio, rejeição, resultado incerto e recuperação.
  **Depende:** T14–T20.
- [ ] T23 — Validar aceitação em Android e navegador registrados.
  **Verificar:** AC-DES-001 a AC-DES-018 com evidências adequadas a cada
  camada; cadastro bidirecional, reinício preservando o histórico, acessibilidade
  e comportamento sob falha. Não destruir volume do Compose nem usar dados
  reais. Falta de ambiente mantém os critérios correspondentes pendentes.
  **Depende:** T21–T22.
- [ ] T24 — Atualizar documentação de execução e registrar o aceite do recorte.
  **Verificar:** comandos/links corretos, contrato alinhado com a implementação,
  evidências associadas aos critérios e limitações relatadas. Marcar apenas
  tarefas comprovadas; RF-003/RF-004, PDs não resolvidas e parcelas de
  CA-003/006/008/010/012 permanecem pendentes conforme spec.md.
  **Depende:** T23. Não concluir o MVP por concluir esta funcionalidade.
  **Situação:** README, PRD, ADRs e documentação do back-end atualizados;
  aceite completo depende da interface e da verificação integrada.

## 6. Evidências da entrega de persistência/API

Em 2026-12-20, executado `mvnw.cmd -B verify` em backend/, com JDK 21,
Spring Boot 4.2.1, Maven 3.10.2 e Docker. Resultado: **BUILD SUCCESS; 140 testes,
0 falhas, 0 erros, 0 ignorados**. Todos os bancos usados foram criados por
Testcontainers com PostgreSQL 18.7 a partir da imagem postgres:18. Não foi
iniciado, migrado ou limpo o banco do Compose; seu volume foi preservado.

| Evidência versionada | Casos executados | Tarefas e comportamento comprovados |
| --- | --- | --- |
| [ExpenseValidatorTests](../../backend/src/test/java/dev/fintrack/expenses/ExpenseValidatorTests.java) | 75 | T06–T08: trim Unicode, pontos de código, categorias, formato/faixa/escala monetária, calendário e meia-noite em São Paulo; entrada inválida não chama o repositório. |
| [ExpenseApiTests](../../backend/src/test/java/dev/fintrack/ExpenseApiTests.java) | 61 | T05/T09–T13: HTTP real em porta aleatória, DTOs, precisão, 400/406/415/422, lista vazia, 31 itens ordenados, duplicidade, CORS/no-store e rollback de falha diferida no commit com 500. |
| [ExpenseFailureTests](../../backend/src/test/java/dev/fintrack/ExpenseFailureTests.java) | 2 | T12: falhas de armazenamento e inesperadas injetadas no repositório retornam 503/500 em GET e POST sem expor detalhes. Contexto usa PostgreSQL isolado. |
| [ExpensePersistenceTests](../../backend/src/test/java/dev/fintrack/ExpensePersistenceTests.java) | 1 | T04/T05/T09: migração em banco vazio, tipos/índice/restrições, validação JPA, nenhuma reaplicação e mesmos ids, valores e ordem após fechar/reabrir dois contextos sobre o mesmo container. |
| [FintrackApplicationTests](../../backend/src/test/java/dev/fintrack/FintrackApplicationTests.java) | 1 | T13/T21: teste existente de inicialização e saúde com banco, sem detalhes públicos, preservado e aprovado. |

Os relatórios da execução ficam em `backend/target/surefire-reports/` e são
gerados, não versionados. T01/T02 são comprovadas pela aprovação explícita
e pelo registro no PRD e nos ADRs 0005–0007. As versões de Spring Boot,
Java-alvo e Maven do bootstrap foram mantidas.

Revisão documental: OpenAPI 3.1.1 validado sem erros; 80 links locais
conferidos em README, PRD, índice/novos ADRs e documentos da funcionalidade;
`git diff --check` sem problemas de whitespace. O contrato foi promovido a
aprovado sem alteração dos campos, regras ou respostas previstas.

### Cobertura e pendências de aceitação

| Critérios | Situação nesta etapa |
| --- | --- |
| AC-DES-002/004/005/006/007 | Regras do servidor e contrato verificadas por testes; não constituem validação da interface ainda ausente. |
| AC-DES-001/003/009/018 | Cadastro, categorias, vazio e valores verificados na API; rótulos, apresentação em reais e entradas do formulário pendentes. |
| AC-DES-008/012 | Ordenação e persistência após reiniciar o serviço verificadas no PostgreSQL isolado; aceitação integrada nas duas plataformas pendente. |
| AC-DES-010 | Dois cadastros deliberados criam ids distintos e falha de commit não dá 201; clique repetido, timeout/resposta perdida e recuperação no cliente permanecem pendentes. |
| AC-DES-017 | Erros 500/503 sanitizados e saúde sem detalhes verificados. |
| AC-DES-011/013/014/015/016 | Dependem da interface e/ou demonstração integrada. Configuração local de loopback/CORS foi verificada, mas não conclui esses cenários. |

Flutter não foi alterado nem compilado/testado nesta etapa, conforme a
instrução de escopo. T03, T14–T20 e T22–T24 permanecem pendentes. RF-001/RF-002
ainda não estão concluídos como experiência de produto; RF-003/RF-004,
PD-002/PD-005 e identidade futura de PD-001 permanecem abertos. Critérios
compostos do MVP continuam com as parcelas pendentes descritas em spec.md.

## 7. Entrega Flutter — cadastro e listagem

A etapa Flutter foi autorizada após a entrega do back-end. Implementação em
frontend/lib/features/expenses/: modelo/validações, cliente HTTP injetável e
apresentação com StatefulWidget/setState. Tema Material 3 e cores preservados.
API_BASE_URL é recebido por dart-define. Valores usam strings e centavos
inteiros, sem double; datas civis não passam por conversão de fuso.

Testes controlados em frontend/test/widget_test.dart e expenses_api_test.dart:
18 cenários aprovados, abrangendo carregamento/vazio/erro/recuperação, cadastro,
validação antes do POST, envio único enquanto ocupado, confirmação apenas após
201, sucesso com falha na atualização, campos preservados em 422/503, timeout
sem retry mesmo com conclusão tardia, UTF-8, escala e limites monetários.
A análise e formatação estão sem apontamentos. Build web com API_BASE_URL
explícita executado. Relatórios/artefatos gerados não são versionados.

CORS já está restrito a http://localhost:3000 no back-end e foi preservado;
nenhuma origem geral foi introduzida. Os comandos fixam essa origem e porta.
Android debug permite HTTP local; frontend/README.md documenta adb reverse
antes da execução, sem presumir que localhost no Android seja o computador.
Nenhum código Java ou configuração CORS foi alterado nesta etapa, portanto
Maven verify não foi repetido; a evidência anterior de 140 testes é preservada.

T03, T19, T20, T23 e T24 permanecem incompletas: faltam matriz de demonstração,
verificação manual de teclado/acessibilidade e fluxos com API real no navegador
 e Android. Os testes de widget foram executados no ambiente Flutter, não em
um emulador/dispositivo nem navegador conectado à API. Não declarar RF-005,
CA-007, aceitação integrada ou MVP concluídos a partir desses testes.
As notas anteriores de adiamento do Flutter descrevem a entrega anterior;
este registro atualiza sua situação. PD-002/PD-005 continuam abertas.

## 8. Revisão atual — evidência prevalente

Consulte [validation.md](validation.md) para revisão contra spec/plan/OpenAPI,
resultados atuais, critérios e bloqueios separados por plataforma.

T21 foi reaberta: o novo Maven verify falhou por ausência do motor Docker
(75 testes de regras aprovados; 65 erros de inicialização, sem teste ignorado).
O sucesso anterior com 140 testes é preservado somente como histórico.
Não executar testes contra outro banco para substituir o PostgreSQL isolado.

T22 foi repetida após corrigir a recuperação do formulário: formatação,
análise, 20 testes controlados e build web. Novos testes de widget verificam
consulta de recuperação falha sem perder campos nem reenviar POST e resposta
antiga não sobrescrevendo dados novos. A correção permanece sem validação
integrada real porque a API/PostgreSQL estão bloqueados.

Web real: Edge 159.0.4402.72 exibiu erro de consulta com API inacessível,
validações de obrigatoriedade e preservação dos campos no cadastro não
confirmado. Cadastro bem-sucedido, listagem real e recarga com persistência
não foram comprovados. Android: nenhum dispositivo/AVD; nada executado.
T03/T19/T20/T23/T24 permanecem pendentes. A revisão de documentação foi feita,
mas T24 inclui aceite integrado e não pode ser marcada como concluída.

## 9. Retomada após recuperação do Docker — 2026-12-20

Evidência prevalente em [validation.md](validation.md), seção de retomada.
Compose healthy, API UP e Maven verify aprovados: 140 testes, zero falhas,
erros e ignorados. Os testes usam PostgreSQL Testcontainers isolado;
o banco do Compose foi usado somente na demonstração manual. T21 concluída
novamente; a falha de ambiente da seção anterior permanece como histórico.

Web real no Edge 159.0.4402.72: cadastro fictício por formulário, lista vazia
antes do cadastro, sucesso após confirmação, listagem de R$ 35,90 e recarga
com o mesmo registro. UUID a941f782-9e27-42f0-9114-b933ab13f726 confirmado no
GET e SELECT direto. Reinício real da API preservou id e dados.

Com API parada, outra tentativa manteve campos e não mostrou sucesso;
consulta de recuperação também falhou preservando formulário. Depois de
restaurar a API, consultar novamente recuperou a listagem sem reenviar POST:
zero registros da tentativa falha e um registro total. Nenhuma resposta
simulada foi usada como evidência dessa integração.

Android continua pendente: nenhum dispositivo/AVD disponível na nova consulta.
T03/T19/T20/T23/T24 ficam desmarcadas por conterem matriz, acessibilidade,
Android ou aceite completo. Cenários manuais de resposta perdida após commit
e POST confirmado com GET seguinte indisponível também não foram exercitados.
Sem mudança de código, commit, push, limpeza de dados ou recriação de volume.

## Evidências adicionais na web — 2026-12-23

O [relatório 003](../003-resumo-mensal/validation.md) registra os dois
cenários de comunicação que estavam pendentes. Após o 201, a listagem
falhou e a nova consulta recuperou o item sem repetir o cadastro. Quando
a resposta se perdeu após a gravação, o histórico encontrou o mesmo ID
persistido pela API. Os dois fluxos usaram Chrome, Spring Boot e PostgreSQL
reais, com interrupções controladas do transporte.

T03, T19, T20, T23 e T24 continuam abertas pelas parcelas de matriz de
demonstração, acessibilidade, Android e aceite integrado.
