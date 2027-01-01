# Retomada da validação real — 001 Despesas

**Evidência adicional em 2026-12-23:** o [relatório 003](../003-resumo-mensal/validation.md)
registra novos cadastros, listagem, rejeição real 422, recarga/reinício e
falha de comunicação/recuperação no Chrome contra PostgreSQL real, além da
suíte de regressão com 214 testes Java e 69 Flutter aprovados. A execução
complementar confirmou a falha da listagem após 201 e a recuperação pelo
histórico de um cadastro persistido cuja resposta foi perdida, ambas com
API real e falha de transporte controlada. As tarefas de aceite ligadas a
Android, auditoria assistiva e matriz de demonstração permanecem pendentes.
O histórico original de 001 é mantido abaixo.

Data: 2026-12-20, aproximadamente 21:51–22:05 America/Sao_Paulo.
**Docker, PostgreSQL, Maven e fluxo real web aprovados nesta retomada.**
Android e aceite completo multiplataforma permanecem pendentes. Este registro
prevalece sobre o histórico de bloqueios mantido abaixo.

## Ambiente e resultados atuais

| Verificação | Resultado observado |
| --- | --- |
| Compose existente | config --quiet passou; up -d --wait iniciou fintrack-postgres-1 e ps confirmou healthy. Imagem postgres:18, mesma instância/volume, porta local configurada em .env: 15432. |
| Maven | mvnw.cmd -B verify com JDK 21: BUILD SUCCESS, 140 testes, zero falhas, erros ou ignorados. |
| Isolamento dos testes | @ServiceConnection e PostgreSQL Testcontainers; o teste de reinício usa container próprio mantido pelo JUnit entre contextos. Banco do Compose reservado à demonstração manual. |
| API | Iniciada com variáveis locais sem imprimir credenciais; /actuator/health retornou status UP antes e depois do reinício. |
| Web | Build real servido em http://localhost:3000 com API_BASE_URL=http://localhost:8080; Edge 159.0.4402.72 no Windows 10. Nenhuma resposta da API foi simulada ou interceptada. |
| Persistência | Registro criado pelo navegador confirmado por GET real e SELECT direto no PostgreSQL, inclusive depois de reiniciar a API. |
| Android | flutter devices: Windows, Chrome e Edge; nenhum Android. flutter emulators: nenhuma imagem disponível. Não executado. |

Os logs gerados desta execução estão em backend/target/validation-verify.log,
validation-api.log e validation-api-restarted.log; relatórios em
backend/target/surefire-reports/. São artefatos locais ignorados pelo Git.
Os 20 testes Flutter e build registrados na revisão anterior continuam como
evidência automatizada anterior. Não foram repetidos porque esta retomada
não modificou código; a evidência nova é a integração real descrita abaixo.

## Fluxo web real executado

1. Com PostgreSQL healthy e API UP, abrir localhost:3000 mostrou
   "Nenhuma despesa cadastrada". Essa foi uma resposta real do banco vazio,
   sem limpeza, seeds ou substituição de dados.
2. Abrir Nova despesa, preencher descrição com espaços nas bordas,
   categoria Alimentação, valor brasileiro 35,90 e data 19/12/2026.
   Descrição identificável: **Validacao web real 2153**.
3. Enviar pelo teclado. O formulário mostrou Salvando, depois a aplicação
   exibiu "Despesa cadastrada com sucesso" e o item na listagem com
   Alimentação, 19/12/2026 e R$ 35,90.
4. Consultar a API real confirmou amount como string "35.90", currency BRL,
   description sem espaços externos e UUID
   **a941f782-9e27-42f0-9114-b933ab13f726**.
5. Recarregar a página com Ctrl+R e aguardar sua nova renderização: o item
   permaneceu na lista; a mensagem transitória de sucesso desapareceu.
   Isso confirma nova consulta após recarga completa, sem depender do estado
   anterior do widget.

## Falha real de comunicação e recuperação

1. Interromper somente o processo Java da API iniciado nesta validação,
   mantendo PostgreSQL e servidor web ativos.
2. No navegador preencher **Falha real preserva campos 2156**, Alimentação,
   14,50 e 20/12/2026 e enviar uma vez.
3. A aplicação mostrou "Cadastro não confirmado. Atualize o histórico antes
   de enviar novamente". Nenhuma mensagem de sucesso; todos os campos foram
   preservados.
4. Acionar Consultar histórico antes de reenviar enquanto a API permanecia
   parada: a consulta falhou e o formulário continuou aberto com os campos,
   exibindo a orientação de consulta falha. Isso valida no navegador real
   a correção de preservação feita na revisão anterior.
5. Reiniciar a API usando o mesmo banco e conferir health UP. O log do Flyway
   informou schema atualizado, sem migração necessária.
6. Sem reenviar POST, acionar novamente Consultar histórico antes de reenviar.
   A aplicação voltou à lista com a despesa original e sem falso sucesso.
7. GET real mostrou **um registro total e zero registros da tentativa falha**,
   inclusive após restauração da API. SELECT direto confirmou o UUID original,
   ALIMENTACAO, NUMERIC 35.90 e DATE 2026-12-19. Os dados fictícios foram mantidos.

Não houve reset, recriação de volume, exclusão de registros ou impressão de
credenciais. Banco, API restaurada e servidor web foram mantidos em execução
local ao finalizar a retomada, para permitir revisão pelo usuário.

## Critérios e tarefas — situação após a retomada

| Critério/tarefa | Evidência e alcance atual |
| --- | --- |
| AC-DES-001 / parcela web de CA-001 | Cadastro, normalização, BRL, confirmação e listagem verificados na web real; o valor do cenário manual foi R$ 35,90, complementando o caso R$ 85,50 dos testes automatizados. |
| AC-DES-004/018 | String decimal e valor preservado na entrada brasileira, resposta e PostgreSQL reais; testes isolados cobrem limites e precisão adicionais. Não conclui resumo mensal. |
| AC-DES-007/008/017 | Suíte HTTP/PostgreSQL reexecutada com sucesso, cobrindo validações, ordenação, lista completa, erros e saúde. Não confundir essa evidência isolada com execução de todos esses casos pela UI. |
| AC-DES-009 | Estado vazio real antes do cadastro, com API/banco disponíveis, observado no navegador. |
| AC-DES-010 / CA-009 | Falha real com API parada, preservação e ausência de falso sucesso; consulta falha não perde o formulário. Sem POST automático observado após restauração, confirmado pela ausência do registro falho no banco. Perda de resposta depois do commit continua sem execução manual. |
| AC-DES-012 | Recarga web e reinício real da API preservaram o registro e UUID. Parcela Android do critério permanece pendente. |
| AC-DES-014 | Consulta real recuperada depois de restaurar o serviço, sem sucesso fictício. Testes controlados anteriores cobrem outros estados. |
| T21 | Revalidada e concluída: 140 testes aprovados com PostgreSQL isolado. |
| T03/T19/T20/T23/T24 | Permanecem incompletas: matriz/execução Android, percurso completo de acessibilidade e aceite multiplataforma não foram realizados. Documentação e parcela web foram atualizadas. |

O bloqueio de infraestrutura anterior foi removido. Permanecem pendentes:
Android (sem dispositivo/AVD), troca de registros entre Android/web, matriz
oficial, validação completa de acessibilidade e os cenários manuais de resposta
perdida após commit e POST confirmado seguido de GET indisponível. Este último
continua comprovado apenas por widget. Não declarar RF-005, CA-007 ou MVP
concluídos. Filtros e resumo continuam fora do recorte.

---

# Revisão e validação — 001 Despesas

Data da revisão anterior: 2026-12-20. **Histórico de quando o Docker estava indisponível; superado pelos resultados da retomada acima.**
Esta revisão confronta spec.md, plan.md, tasks.md e contracts/openapi.yaml
com os fontes Java/Flutter, configurações, migração e testes existentes.

## Resultados da revisão anterior

| Verificação | Resultado atual | Limite da evidência |
| --- | --- | --- |
| dart format lib test e verificação sem alteração | Aprovada. | Fontes Flutter e testes. |
| flutter analyze | Aprovada, sem apontamentos após os ajustes. | Análise estática. |
| flutter test | 20 testes aprovados: 11 de regras/cliente HTTP e 9 de widget. | Respostas controladas; não comprovam integração com API real. |
| flutter build web com API_BASE_URL=http://localhost:8080 | Build gerado. | Não comprova execução com banco nem Android. |
| Maven verify com JDK 21 | BUILD FAILURE: 140 casos reportados, 75 aprovados, 65 erros, 0 falhas de asserção e 0 ignorados. | Erros dos contextos/Testcontainers por Docker indisponível; integração PostgreSQL não foi revalidada. |
| docker compose config --quiet | Aprovada. | Configuração válida não significa banco iniciado. |
| docker compose up -d --wait | Falhou: Docker Desktop is unable to start. | Banco local não iniciado. |
| docker desktop start/restart | Start informou aplicativo já aberto; restart expirou em 45 segundos sem encerrar os processos. | Não foi feito reset, limpeza de volume ou alteração de configurações do Docker. |

Os 140 testes aprovados registrados na entrega anterior são evidência histórica,
não o resultado desta execução. Os relatórios atuais estão em
backend/target/surefire-reports/ e substituem os artefatos gerados anteriores.

O build emitiu aviso sobre fonte CupertinoIcons ausente e recomendação de
execução Wasm; isso não impediu a geração web. Não foi adicionada dependência
Cupertino sem necessidade demonstrada.

## Web real — o que foi observado

Ambiente: Windows 10, Microsoft Edge 159.0.4402.72, http://localhost:3000,
build web real com API_BASE_URL=http://localhost:8080. O build foi servido
por servidor HTTP local, sem interceptar ou simular respostas da API.
Não havia API escutando em 8080 porque o PostgreSQL local não pôde iniciar.

1. A página apresentou FinTrack, Nova despesa e erro de conexão na consulta.
   A indisponibilidade não foi apresentada como lista vazia.
2. O formulário foi aberto no navegador. A submissão vazia mostrou mensagens
   nos campos de descrição, categoria, valor e data, além dos rótulos.
3. Foi preenchido um exemplo fictício: descrição Revisao web ficticia,
   categoria Alimentação, valor 35,90 e data 19/12/2026. A submissão foi
   acionada por teclado. O formulário mostrou cadastro não confirmado,
   orientação para consultar o histórico e preservou os campos. Não houve
   mensagem de sucesso.

**Não validado:** cadastro confirmado por 201, consulta de registros reais,
recarga da página mantendo os dados e persistência/reinício com PostgreSQL.
Uma tentativa de recarga foi interrompida pelo controle de automação ao
detectar entrada do usuário na janela; não é evidência de recarga concluída.
O erro real de comunicação observado não comprova CORS com a API funcionando.
Também não comprova o caso de resposta perdida depois do commit.

O comando flutter run de debug encontrou acesso bloqueado a build/flutter_assets.
Foi utilizado o build web concluído para os testes visuais. O servidor
temporário da revisão foi encerrado ao terminar; os comandos permanentes estão
em frontend/README.md. Não houve alteração ou remoção dos dados locais.

## Android — registro separado

flutter devices encontrou somente Windows, Chrome e Edge. Nenhum Android
conectado. flutter emulators informou ausência de fontes/imagens de emulador.
Não foi iniciado emulador, executado aplicativo Android, testado adb reverse
nem realizado build Android nesta revisão. A configuração debug e os comandos
documentados foram revisados, mas não constituem evidência de funcionamento.
PD-002 continua aberta e CA-007/RF-005 não estão concluídos.

## Achados e correções

- **Corrigido:** após resultado incerto, a ação de consultar o histórico
  fechava o formulário mesmo se o GET falhasse. A consulta agora informa
  sucesso/falha; em falha o formulário permanece aberto e preserva os dados.
  Teste de regressão comprova a preservação sem novo POST.
- **Corrigido:** o indicador de resultado incerto permanecia de uma tentativa
  anterior. Ele é reiniciado a cada envio manual, recebendo o resultado da
  tentativa atual.
- **Cobertura adicionada:** resposta de listagem atrasada não substitui a
  consulta mais recente. Verificado por teste controlado com duas consultas.
- **Documentação corrigida:** referências ao Flutter como não implementado
  e à validação exclusivamente futura foram atualizadas. Histórico de
  execução foi preservado, com situação atual explícita.
- **Bloqueio atual:** indisponibilidade do motor Docker impede API/PostgreSQL
  reais e a nova aprovação de Maven verify. Não é classificado como defeito
  de regra de negócio sem execução da integração.

## Rastreabilidade dos critérios

| Critério | Evidência disponível e situação |
| --- | --- |
| AC-DES-001 | POST/GET e apresentação com resposta controlada; cadastro real no navegador bloqueado. Não concluído. |
| AC-DES-002 | Regras Unicode/limites aprovadas em unidade Java/Dart; obrigatoriedade observada na web. Sem nova validação HTTP/PostgreSQL. |
| AC-DES-003 | Códigos/rótulos presentes; categorias em testes de unidade. Aceite em ambas as plataformas pendente. |
| AC-DES-004/005 | Conversões/limites/rejeições aprovados em unidade; formato de envio verificado com cliente falso. Precisão persistida depende de nova integração. |
| AC-DES-006 | Calendário e limite do dia em São Paulo aprovados nos testes de regras Java; calendário local em Dart. Data futura via API real pendente. |
| AC-DES-007 | DTO e erros revisados contra OpenAPI; testes HTTP desta execução bloqueados. Evidência anterior é histórica. |
| AC-DES-008 | Ordenação implementada no repositório e índice; teste HTTP/PostgreSQL atual bloqueado. |
| AC-DES-009 | Estado vazio controlado aprovado; falha real na web não virou vazio. Banco vazio real não testado nesta revisão. |
| AC-DES-010 | Bloqueio de envio, timeout sem retry e resposta tardia verificados com respostas controladas. Web real preservou campos e não mostrou sucesso sem API. Commit com resposta perdida não testado no navegador. |
| AC-DES-011 | Sucesso de POST com GET posterior falho aprovado em teste de widget. Não exercitado com API real. |
| AC-DES-012/013 | Bloqueados: persistência real após recarga/reinício e intercâmbio Android/web. |
| AC-DES-014 | Carregamento/erro/recuperação cobertos por widget; falha de consulta real observada. Recuperação real com serviço restaurado pendente. |
| AC-DES-015 | Campos rotulados e acionamento de envio por teclado observados em desktop. Matriz mobile e percurso completo de acessibilidade pendentes. |
| AC-DES-016 | Execução local e dados fictícios; revisão confirma ausência das funcionalidades excluídas. Não aprova publicação ou uso real. |
| AC-DES-017 | Saúde e erros revisados; testes de integração atuais bloqueados por Docker. |
| AC-DES-018 | Centavos exatos e conversões aprovados em unidade, sem double. Entrada 35,90 observada na web; consulta monetária real pendente. |

Nenhum critério que exige integração real é concluído apenas por MockClient
ou teste de widget. RF-001/RF-002 continuam com aceite integrado pendente;
RF-003/RF-004 e parcelas de CA-003/006/008/010/012 permanecem fora ou incompletas.

## Bloqueios identificados na revisão anterior

1. Recuperar o motor Docker e iniciar o PostgreSQL preservando o volume.
2. Reexecutar Maven verify com PostgreSQL Testcontainers isolado.
3. Iniciar a API e repetir no navegador: criar, conferir dados/ordem,
   recarregar a página, reiniciar serviço e conferir o mesmo registro.
4. Exercitar validação de servidor, comunicação interrompida e recuperação
   com API real, mantendo os resultados distintos de cadastro e consulta.
5. Disponibilizar Android e executar o fluxo nos dois sentidos com web,
   registrando versões e acessibilidade. Finalizar T03/T19/T20/T23/T24.
