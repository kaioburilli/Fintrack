# Validação — 002 Filtro por período

**Retomada em 2026-12-23:** T14 (web real) concluída com os fluxos específicos
registrados no [relatório 003](../003-resumo-mensal/validation.md), incluindo
aplicar/limpar, limites inclusivos, futuro/vazio, validação, cadastro com
filtro, falha e recuperação, inclusive falha da listagem após confirmação
do cadastro e consulta ao histórico após perda da resposta, recarga e
layout/teclado. A suíte atual passou com 214 testes Java e 69 Flutter.
T15 (Android/intercâmbio) permanece aberta.
O histórico da revisão original segue abaixo.

Data: 2026-12-21. [Spec](spec.md), [plano](plan.md), [tarefas](tasks.md),
[contrato](contracts/openapi.yaml) e [ADR-0008](../../docs/adr/0008-filtro-periodo-no-get-de-despesas.md).
RP-01 a RP-09 e D-01 a D-06 aprovados pelo usuário nesta sessão.
Implementação entregue; aceite integrado multiplataforma ainda pendente.

## Ambiente e preservação

- Windows 10 build 19045.6466; Temurin Java/javac 21.0.13.1; Maven 3.10.2.
- Flutter stable 3.47.9; Dart 3.13.7; Docker Engine 29.10.2; PostgreSQL `postgres:18`.
- Edge 159.0.4402.72; Chrome disponível. Nenhum Android conectado;
  `flutter emulators` informou ausência de fontes de emulador/AVD.
- Git inicial tinha somente `specs/002-filtro-periodo/` não versionado.
  Conteúdo preservado e atualizado conforme aprovação; nenhum commit/push.
- V1, entidade, schema, índice, dependências e lockfile não foram alterados.
  Não houve exclusão de dados nem recriação de volume. A demonstração web
  leu a despesa fictícia já existente de 19/12/2026, no valor de R$ 35,90.

## Verificações automatizadas

| Comando/verificação | Resultado real |
| --- | --- |
| `backend/./mvnw.cmd verify` com JDK 21 e Docker | **Passou**: BUILD SUCCESS; 177 testes, 0 falhas, 0 erros, 0 ignorados; JAR gerado. |
| `flutter pub get` | **Passou**, sem alteração de dependências/lockfile. |
| `dart format --output=none --set-exit-if-changed lib test` | **Passou**: 7 arquivos, 0 alterações. |
| `flutter analyze` | **Passou**: No issues found. |
| `flutter test` | **Passou**: 45 testes. |
| `flutter build web` | **Passou**: Built build/web; compilação final em 81,1 s. |
| YAML e estrutura OpenAPI 3.1.1, contratos 001/002 | **Passou**: ambos lidos por SnakeYAML; 51 `$ref` internos/externos resolvidos. Não é validação formal de todos os schemas OpenAPI. |
| Links Markdown relativos e `git diff --check` | **Passaram**: 104 links relativos existentes e nenhuma falha de whitespace. |

O build emitiu aviso sobre a fonte CupertinoIcons ausente, sem falhar;
a aplicação usa MaterialIcons e não foi adicionada dependência de fontes.

Os testes com banco usam exclusivamente PostgreSQL de
`TestcontainersConfiguration` e `ExpensePersistenceTests`, com configuração
fornecida pelos containers. Não leem `.env` nem usam o Compose/banco de
desenvolvimento. O Compose foi iniciado somente para a demonstração manual,
com `.env` importado sem imprimir credenciais.

Surefire (em `backend/target/surefire-reports/`, ignorado): 64 casos HTTP,
2 de falhas, 1 de persistência/reinício, 34 de período, 75 de validação de
cadastro e 1 de saúde. Logs locais dos comandos: `maven-verify.log`,
`flutter-test.log` e `flutter-build.log`, também ignorados.

Incidentes resolvidos: acesso aos caches/Docker exigiu execução com acesso
local permitido. O filtro real revelou rejeição do preflight OPTIONS com
query; houve correção e teste HTTP de regressão. Um verify posterior passou
nos testes mas falhou ao renomear o JAR aberto pela API local; após parar
a API, o verify completo passou. Avisos de estilo e configuração incorreta
de viewport no novo teste foram corrigidos; análise e 45 testes finais passaram.

## Cobertura e rastreabilidade

| Critério | Evidência e alcance |
| --- | --- |
| AC-FP-01 | Regressão HTTP sem filtro, envelope/campos/dinheiro/ordem; cliente sem query; widget de abertura. Consulta completa real observada no Edge. |
| AC-FP-02 | HTTP com 31/10, 01/11, 15/11, 30/11 e 01/12: somente novembro, ordem decrescente, limites inclusivos. Widgets aplicam/editam/limpam; sequência completa na web real pendente. |
| AC-FP-03 | PostgreSQL com 40 registros no mesmo dia, dias adjacentes excluídos, UUIDs com bit alto e repetição. Dia único real de 19/12 retornou registro existente. |
| AC-FP-04 | Widgets rejeitam vazios, par incompleto, calendário impossível e intervalo invertido sem GET; cliente rejeita par inválido sem fallback. |
| AC-FP-05 | HTTP rejeita incompletos, vazios/sem valor, repetidos, desconhecidos e corpo; ordem inversa aceita. |
| AC-FP-06 | HTTP/unidade verificam ASCII, calendário e ano, em ambos os limites; aceita bissexto, ano 0001 e limite 9999 em consultas válidas. |
| AC-FP-07 | Unidade/HTTP rejeitam intervalo invertido; GET aceita futuro/faixa extrema; regressão de POST futuro/hoje preservada com relógio fixo original de 001 (fronteira de 19/12 em São Paulo). O filtro não usa relógio. |
| AC-FP-08 | HTTP futuro sem despesas retorna 200/items vazio; widgets distinguem vazios e limpam erros/campos parciais. Vazio na web real pendente. |
| AC-FP-09 | Cliente: 400/500/503, timeout, desconexão e resposta ilegível são falhas. Widgets escondem itens antigos, preservam datas, repetem o aplicado e repetem limpeza sem query. Erro real não mostrou itens antigos/falso vazio; recuperação após CORS corrigido observada. |
| AC-FP-10 | Widgets com Completer: edição sem consulta, refresh do aplicado, sucesso/erro antigo após filtro/limpeza e conclusão antiga enquanto consulta nova carrega. |
| AC-FP-11 | Widgets: cadastro dentro/fora do período, cancelamento e GET falho após 201; período/confirmação preservados, sem POST repetido. Fluxo real na web/Android pendente. |
| AC-FP-12 | Widgets: recuperação de POST incerto consulta tudo; sucesso limpa filtro/campos; falha mantém formulário/período. Sem POST automático nem inferência de gravação. Execução real pendente. |
| AC-FP-13 | Reabertura sem filtro e viewport 360 × 800 cobertos por widget. Rótulos e Tab entre datas observados na web desktop. **Parcial**: demais fluxos reais, layout estreito no navegador e Android pendentes. |
| AC-FP-14 | HTTP/falhas: 406/500/503, Problem Details/headers e POST com query rejeitado; cadastro, persistência/reinício e saúde aprovados. Consulta derivada JPA `findAllByExpenseDateBetweenOrderByExpenseDateDescIdAsc` aplica BETWEEN e ORDER BY no PostgreSQL; stream somente mapeia DTOs. Sem filtro em memória Java/Dart. Preflight filtrado/origem local cobertos por HTTP. |

## Integração web real — parcial

API em `localhost:8080` e PostgreSQL Compose iniciados preservando o volume.
`docker compose config --quiet`, `up -d --wait` e `ps` confirmaram configuração
válida/container saudável. Banco local publica 15432 conforme `.env`, sem
alterar configuração. Nenhum dado foi criado ou apagado nessa demonstração.

`flutter run -d web-server --web-port 3000` foi tentado duas vezes e falhou
ao acessar/remover `frontend/build/flutter_assets`. Como alternativa, o build
web aprovado foi servido estaticamente em `http://localhost:3000`, com API
real/CORS normal. A automação por extensão estava indisponível; foi usada
automação nativa do Edge.

Observado: lista inicial com campos vazios; digitação sem mudança do rótulo
Todas as despesas; Tab do início para o fim; envio de 19/12/2026 a 19/12/2026;
falha de preflight sem itens antigos/vazio; após corrigir/reiniciar API e
repetir a consulta, rótulo Período aplicado e despesa existente de R$ 35,90.
A automação perdeu a janela alvo durante interação concorrente e foi
interrompida; os demais fluxos reais não são considerados aprovados.
API e servidor estático temporário foram encerrados ao final para liberar
portas/JAR. PostgreSQL e volume foram preservados.

## Pendências de aceite

1. Completar T14 com API/PostgreSQL reais: limpar, limites em dias diferentes,
   futuro/vazio, validações, cadastro dentro/fora, recarga e layout estreito/largo
   com percurso completo de teclado.
2. Disponibilizar dispositivo/AVD e executar T15: filtro/cadastro Android,
   consulta cruzada Android/web e comparação de dados no mesmo período.
3. RF-003 tem implementação e evidências automatizadas; aceite integrado
   parcial. RF-005/MVP não concluídos. PD-002/PD-005 e ADRs 0002/0003 mantêm
   seus estados. Resumo mensal e demais exclusões não foram incluídos.

## Arquivos da entrega

- Back-end: ExpenseController.java, ExpenseService.java, ExpenseRepository.java,
  ExpenseWebConfiguration.java e novo ExpensePeriod.java em
  `backend/src/main/java/dev/fintrack/expenses/`.
- Testes Java: `backend/src/test/java/dev/fintrack/ExpenseApiTests.java`,
  `ExpenseFailureTests.java` no mesmo diretório e novo `expenses/ExpensePeriodTests.java`.
- Flutter: `frontend/lib/features/expenses/expenses_api.dart` e `expenses_page.dart`;
  `frontend/test/expenses_api_test.dart` e novo `period_widget_test.dart`.
- Documentos: `README.md`, `frontend/README.md`, `docs/prd.md`, `docs/adr/README.md`,
  nota de evolução em ADR-0007 e novo ADR-0008; spec, plan, tasks, contrato e
  este relatório em `specs/002-filtro-periodo/`.
