# 002 — Filtro de despesas por período

| Campo | Valor |
| --- | --- |
| Status | Aprovada pelo responsável pelo produto em 2026-12-21; implementada com validação registrada separadamente |
| Data | 2026-12-21 |
| Requisito principal | RF-003 |
| Contexto | Demonstração local, perfil único e dados fictícios |
| Documentos | [Plano](plan.md), [tarefas](tasks.md), [OpenAPI](contracts/openapi.yaml) |

## 1. Base e alcance

Detalha RF-003, RN-003/RN-004 e CA-003/CA-004 do [PRD](../../docs/prd.md),
com a parcela de listagem vazia de CA-006. Preserva RF-001/RF-002 e suas
regras aprovadas na [especificação 001](../001-despesas/spec.md).
Segue [AGENTS.md](../../AGENTS.md) e os ADRs aceitos
[0001](../../docs/adr/0001-escolha-stack-tecnologia.md),
[0004](../../docs/adr/0004-adotar-maven.md),
[0005](../../docs/adr/0005-representacao-monetaria.md),
[0006](../../docs/adr/0006-migracoes-com-flyway.md) e
[0007](../../docs/adr/0007-contrato-http-de-despesas.md).
ADRs 0002/0003 continuam propostos; PD-002/PD-005 continuam abertas.

Na inspeção inicial, o Git estava limpo na branch `main`. Cadastro e listagem
existem em Java e Flutter. O [relatório 001](../001-despesas/validation.md)
registra API/PostgreSQL e integração web verificados; Android e aceite
multiplataforma permanecem pendentes. Este recorte não conclui essas pendências.

Inclui dois campos de data, Filtrar, Limpar filtro, consulta filtrada no banco,
validação e estados de carregamento, erro e ausência de resultados em mobile
e web. Exclui resumo mensal, totais, edição, exclusão, autenticação, novos
filtros, paginação e persistência do filtro entre sessões. Não prevê mudança
de schema, migração, índice ou dependência.

## 2. Regras aprovadas

| ID | Regra | Rastreabilidade |
| --- | --- | --- |
| RP-01 | Exibir Data inicial, Data final, Filtrar e Limpar filtro na tela de despesas, mantendo Nova despesa e Atualizar despesas. | RF-003; RF-001/RF-002; RNF-006 |
| RP-02 | Filtrar exige ambas as datas válidas e inicial menor ou igual à final. Campos vazios, apenas um preenchido ou intervalo inválido mostram mensagem clara e não enviam GET. Dois campos vazios não equivalem a acionar Limpar filtro. | RF-003; RN-004; CA-004 |
| RP-03 | Selecionar por `startDate <= expenseDate <= endDate`, incluindo os dois limites e permitindo um único dia. Usar a data civil da despesa, sem horário, UTC ou data de criação. | RN-003/RN-004; CA-003 |
| RP-04 | Limites válidos usam anos 0001 a 9999 e calendário gregoriano. Limites futuros são permitidos, inclusive um período inteiramente futuro. O cadastro continua rejeitando despesa futura em relação ao servidor em America/Sao_Paulo. | RF-003; RN-003; preservação de RF-001 |
| RP-05 | Ao abrir a tela, consultar sem parâmetros e manter a listagem completa atual. Digitar datas não consulta automaticamente. | RF-002/RF-003 |
| RP-06 | Limpar filtro apaga ambas as datas e os erros de validação, remove o período aplicado e faz novo GET sem parâmetros, mesmo se os campos já estiverem vazios. | RF-003; CA-003 |
| RP-07 | Resposta filtrada sem itens é sucesso 200 com `{"items": []}`; apresentar “Nenhuma despesa no período selecionado” e permitir limpar o filtro e cadastrar. Sem filtro, preservar “Nenhuma despesa cadastrada”. | RF-003; parcela de CA-006; RNF-004 |
| RP-08 | Preservar ordenação `expenseDate DESC, id ASC`, todos os registros correspondentes, campos da resposta e valores monetários. Não filtrar ou reordenar uma lista completa no cliente. | RF-002; RNF-003; CA-003 |
| RP-09 | Falhas não se tornam estado vazio. Mostrar carregamento, erro e Tentar novamente. Respostas antigas não podem substituir o resultado de consulta mais recente. | RNF-004; preservação de RF-002 |

### Detalhes de interação aprovados

As escolhas D-01 a D-06 foram aprovadas junto à especificação revisada em
2026-12-21. A aprovação inclui manter o filtro após cadastro (D-04) e limpar
o filtro somente após consulta completa bem-sucedida de POST incerto (D-05).

| ID | Decisão aprovada | Motivo |
| --- | --- | --- |
| D-01 | Entrada DD/MM/AAAA, reutilizando a validação civil existente; envio YYYY-MM-DD. Sem valor inicial presumido e sem restrição de hoje nos filtros. | Consistência com o formulário atual e suporte a datas futuras. Um seletor de calendário adicional não é necessário. |
| D-02 | Separar datas em edição do período aplicado. Após validação local, Filtrar define o período da consulta e dispara GET. Exibir o período aplicado; editar campos não altera os resultados até novo Filtrar. Atualizar/Tentar novamente usam o período aplicado, inclusive após falha. | Evitar que campos editados rotulem resultados de outro intervalo. |
| D-03 | Em falha ou carregamento de nova consulta, ocultar resultados de outro período; dados anteriores só podem continuar visíveis se pertencerem ao mesmo período, identificados como não atualizados. Limpar remove o filtro imediatamente; se o GET completo falhar, mostrar erro e repetir sem parâmetros. | Evitar apresentação de lista filtrada como histórico completo ou de itens de outro intervalo. |
| D-04 | Manter período aplicado ao abrir/cancelar cadastro e, após 201, consultar esse mesmo período. Confirmar cadastro mesmo se a nova despesa estiver fora do intervalo e não aparecer, ou se o GET falhar. Não inserir à força o item na lista. | Preservar intenção de consulta e confirmação do cadastro. |
| D-05 | Na recuperação de um POST sem confirmação, a ação Consultar histórico antes de reenviar deve consultar a coleção completa e, ao retornar à lista com sucesso, limpar também o filtro e os campos. Se a consulta falhar, preservar formulário e filtro. Nunca repetir POST automaticamente nem inferir ausência de gravação a partir da lista. | Um filtro poderia ocultar a despesa cuja confirmação se perdeu. Limpeza aprovada somente após sucesso da consulta completa. |
| D-06 | Parâmetros vazios, sem valor, repetidos (mesmo iguais) ou desconhecidos recebem 400; não aplicar trim ou normalização de datas da API. | Preservar rejeição de query não suportada e evitar seleção ambígua de limites. |

Mensagens locais: “Informe a data inicial.”, “Informe a data
final.”, “Informe uma data válida em DD/MM/AAAA.” e “A data inicial deve ser
menor ou igual à data final.” Mensagens junto aos campos, sem depender de cor.
Na web, os campos e botões devem ser acessíveis por teclado; o layout deve
acomodar larguras mobile e desktop. O filtro só existe no estado da tela;
recarregar/reabrir inicia consulta completa. Não acrescentar parâmetros à URL
do navegador ou armazenamento local neste recorte.

## 3. Contrato aprovado

O [OpenAPI deste recorte](contracts/openapi.yaml) descreve somente o GET
e reutiliza os schemas existentes. O POST continua integralmente no
[contrato 001](../001-despesas/contracts/openapi.yaml).

| Requisição | Resultado |
| --- | --- |
| `GET /api/v1/expenses` | 200, listagem completa atual. |
| `GET /api/v1/expenses?startDate=2026-11-01&endDate=2026-11-30` | 200, somente despesas de novembro, inclusive 01 e 30. |
| Exatamente um parâmetro informado | 400, nunca consulta sem filtro nem intervalo aberto. |
| Data inválida, vazia, repetida ou início posterior ao fim | 400. |
| Query desconhecida ou corpo no GET | 400, preservando o contrato anterior. |

“Sem os dois parâmetros” significa **nenhum deles presente**. Não tratar
um par incompleto como ausência de filtro. Aceitar os nomes exatos `startDate`
e `endDate`, uma ocorrência de cada, em qualquer ordem. Cada valor decodificado
deve ter exatamente dez caracteres ASCII YYYY-MM-DD e formar data válida
entre 0001-01-01 e 9999-12-31. Rejeitar ano zero, formato abreviado, espaços,
timestamps e offsets. Limites futuros não usam a validação de futuro do POST.

Todo erro de filtro é HTTP 400, `application/problem+json`, com
`type: urn:fintrack:problem:invalid-request`, `code: INVALID_REQUEST`,
`instance: /api/v1/expenses` e `errors: []`, preservando os demais campos
Problem Details existentes. Não adicionar códigos nem erros por campo ao 400.
A UI valida o intervalo localmente; para rejeição da API, apresenta mensagem
de filtro inválido e permite correção, sem depender do texto exato do servidor.
Não retornar 422 para erros do GET; 422 continua exclusivo do domínio do POST.

Preservar `Cache-Control: no-store`, negociação de conteúdo (406) e erros
500/503 existentes, sem detalhes internos. O sucesso mantém apenas `items`
com `id`, `description`, `category`, `amount` string, `currency: BRL` e
`expenseDate`. Não adicionar total, metadados do período ou paginação.
O POST continua rejeitando qualquer query, inclusive startDate/endDate.

O recorte 002 estende a restrição a queries do GET definida no recorte
001/ADR-0007, conforme [ADR-0008](../../docs/adr/0008-filtro-periodo-no-get-de-despesas.md).
O contrato 001 preserva o histórico; o [relatório](validation.md) registra
as evidências da implementação e as parcelas ainda pendentes.

## 4. Critérios de aceitação

Situação por critério no [relatório de validação](validation.md). Usar dados
fictícios e relógio fixo em 2026-12-21 nos novos testes que dependam de hoje.
A regressão 001 preserva seu relógio de fronteira em São Paulo (19/12/2026).
IDs AC-FP são locais; CA refere-se ao PRD.

| ID | Cenário verificável | Rastreabilidade |
| --- | --- | --- |
| AC-FP-01 | Ao abrir, GET sem query retorna a coleção atual com mesmos campos, BRL, ordem e ausência de corte; campos vazios e quatro controles do filtro/cadastro acessíveis. | RP-01/05/08; RF-002/RF-003 |
| AC-FP-02 | Com despesas em 31/10, 01/11, 15/11, 30/11 e 01/12/2026, filtrar novembro retorna exatamente 01, 15 e 30, em ordem decrescente; limpar consulta sem query e volta a exibir as cinco. | RP-03/06; CA-003; RN-004 |
| AC-FP-03 | Início e fim iguais a 15/11 incluem todas as despesas desse dia, excluem dias adjacentes e desempatem por UUID crescente, incluindo UUIDs com bit alto. Repetir consulta preserva ordem. | RP-03/08; RF-002/RF-003 |
| AC-FP-04 | Na UI, ambos vazios, só início, só fim, data impossível e intervalo invertido mostram erros sem GET e sem substituir a consulta aplicada; corrigir e Filtrar envia exatamente um GET com os dois limites. | RP-02; CA-004; D-02 |
| AC-FP-05 | Na API, cada parâmetro isolado, ambos vazios, só um vazio, valor sem `=`, repetido igual/diferente, nome desconhecido e corpo no GET retornam 400 no formato existente. Os dois nomes válidos em ordem inversa são aceitos. | RP-02; D-06; contrato |
| AC-FP-06 | Testar em cada limite: 2026-02-29, 2026-04-31, 0000-01-01, ano de cinco dígitos, DD/MM/AAAA, dia/mês sem zero, texto, espaços, timestamp e offset: todos 400. Aceitar 2024-02-29, 0001-01-01 e 9999-12-31 em intervalos válidos. | RP-04; contrato |
| AC-FP-07 | Intervalo invertido recebe 400, nunca resultado vazio ou 422. Aceitar início no passado/fim futuro e ambos futuros; este último retorna 200 vazio com dados atuais. POST de despesa futura continua 422/FUTURE_DATE; hoje continua permitido. | RP-02/04/07; CA-004; RN-003 |
| AC-FP-08 | Período sem despesas retorna 200/items vazio e mensagem específica do período. Limpar também funciona nesse estado e com preenchimento parcial/inválido, removendo campos/erros e consultando tudo. | RP-06/07; parcela de CA-006 |
| AC-FP-09 | Simular 400, 500, 503, timeout, desconexão e resposta ilegível no GET: sem falso vazio/sucesso. Falha ao filtrar preserva datas; Tentar novamente usa o período aplicado. Falha ao limpar mantém campos vazios e nova tentativa sem query. | RP-09; D-02/03; RNF-004 |
| AC-FP-10 | Editar datas sem Filtrar não dispara GET; Atualizar usa o período aplicado. Após Filtrar A, Filtrar B ou Limpar, concluir resposta antiga por último: ela não muda itens, erro, carregamento ou período mais recente. | RP-05/09; D-02/03 |
| AC-FP-11 | Com filtro aplicado, cadastrar despesa dentro e fora do período: manter confirmação, atualizar com o mesmo par e exibir apenas itens correspondentes. Cancelar preserva filtro; GET falho após 201 não perde confirmação nem reenvia POST. | RP-08; D-04; RF-001/RF-002 |
| AC-FP-12 | Com filtro ativo e POST incerto, Consultar histórico antes de reenviar usa GET completo: sucesso limpa filtro e retorna à lista; falha mantém campos de cadastro/filtro e formulário. Nenhum POST automático ou falsa confirmação. | D-05; RF-001; RNF-004 |
| AC-FP-13 | Reabrir/recarregar inicia sem filtro. Executar aplicar, corrigir, limpar, vazio e erro em web e Android com API real; verificar layout, rótulos, erros textuais e teclado na web. Registrar versões e evidências separadas por plataforma. | D-01/02; RF-005 parcial; RNF-001/006; parcela de CA-010 |
| AC-FP-14 | GET filtrado e completo preservam 406/500/503, headers e schemas. POST com qualquer query continua 400. Suíte de cadastro/listagem existente permanece aprovada. Consulta usa predicado no PostgreSQL, sem filtrar resultados na memória do Java ou Dart. | RP-08/09; RF-001/RF-002; ADR-0007 |

## 5. Revisão e pendências

RP-01 a RP-09, contrato, critérios e D-01 a D-06 aprovados em 2026-12-21.
O pedido autoriza implementação preservando cadastro e listagem, sem commit
ou push. D-04/D-05 seguem as decisões registradas acima; não há dúvida
comportamental pendente para esta implementação.

Não há dúvida bloqueante sobre inclusão de limites, campo consultado, datas
futuras de consulta, HTTP 400 ou ausência de migração: foram explicitados no
pedido. A matriz oficial de plataformas continua aberta, e Android deverá
ter dispositivo/emulador disponível para aceite real. Aprovação documental
não conclui tarefas de código nem critérios de aceitação.
