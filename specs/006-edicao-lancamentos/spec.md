# 006 — Edição de receitas e despesas

Status: **Aprovada em 2026-12-28 pelo responsável pelo produto nesta sessão; implementação autorizada.**

[PRD §13](../../docs/prd.md#13-evolução-proposta--edição-de-lançamentos) ·
[Plano](plan.md) · [Tarefas](tasks.md) · [OpenAPI](contracts/openapi.yaml) ·
[ADR-0011](../../docs/adr/0011-edicao-condicional-de-lancamentos.md).

## Escopo e base vigente

Adicionar edição explícita dos quatro campos de receitas e despesas existentes,
na web e no Android, preservando identidade, tipo e regras de cadastro.
Referências vigentes: specs [001](../001-despesas/spec.md),
[002](../002-filtro-periodo/spec.md), [003](../003-resumo-mensal/spec.md) e
[005](../005-receitas-e-resultado-mensal/spec.md), ADRs aceitos 0001 e 0004–0010.
ADRs 0002/0003 continuam propostos; PD-002/PD-005 e aceite Android anterior
permanecem pendentes. Esta proposta não encerra essas pendências.

Fora do escopo: exclusão, conversão entre tipos, autenticação, publicação,
alteração geral do design, auditoria completa, autosave, sincronização offline,
notificações em tempo real, PATCH, edição em lote e novas dependências sem necessidade.
Continuam demonstração controlada, perfil único e dados fictícios.

## Regras aprovadas

| ID | Comportamento normativo | Rastreabilidade |
| --- | --- | --- |
| ED-01 | Cada item das duas listagens tem ação acessível “Editar”, identificando o lançamento. Abrir “Editar despesa” ou “Editar receita” inicia GET individual novo. Não preencher com o snapshot da listagem nem habilitar Salvar antes de obter corpo válido e ETag forte correspondente. | RF-009, RF-005, RNF-004/006 |
| ED-02 | Preencher descrição, categoria, valor e data retornados pelo GET. Despesa usa expenseDate e suas categorias; receita usa receivedDate e suas categorias. Tipo não é editável. Usar convenções existentes de data DD/MM/AAAA, valor local convertido para string decimal e rótulos por tipo. | RF-009, RN-001–003/006–008 |
| ED-03 | Salvar envia PUT ao mesmo id com os quatro campos completos e If-Match obtido naquela abertura/recarga. Atualiza apenas registro existente; preserva id, tipo e quantidade de registros. Não é upsert. Cancelar/voltar antes do envio não escreve; alterações locais não disparam gravação. | RF-009, RN-010 |
| ED-04 | Aplicar as mesmas validações estruturais, normalização, códigos e mensagens de domínio do cadastro correspondente. O servidor é autoridade; rejeição não modifica campos nem versão. | RN-010, RN-001–003/006–008 |
| ED-05 | Confirmar “Despesa atualizada com sucesso.” ou “Receita atualizada com sucesso.” somente após PUT 200 com corpo válido correspondente ao id/tipo enviado, emitido após commit. Falha ou resposta ilegível nunca produz confirmação. | RF-009, RNF-002/004 |
| ED-06 | Após confirmação, fechar formulário e iniciar independentemente a recarga da lista do tipo editado e do resumo financeiro mensal, usando os períodos aplicados naquele momento. Preservar também campos de período ainda não aplicados e estado da outra aba. Não recarregar a lista da outra aba. | RF-010, RF-003/007/008, RN-012 |
| ED-07 | Reconsultar mesmo quando nova data sair do filtro/mês. Confirmar a edição e apresentar a lista correspondente ao filtro vigente, inclusive vazia; não limpar filtro nem mudar mês para tornar o item visível. A ordem continua data DESC, id ASC. Resumo reflete sua própria seleção, inclusive remoção da contribuição do mês antigo. | RF-010, RN-004/005/009/012 |
| ED-08 | Sucesso da escrita permanece visível se qualquer recarga falhar. Mensagens distinguem “Edição confirmada, mas a atualização da lista falhou.” e falha do resumo; retries são somente das consultas falhas. Ocultar dados antigos em carregamento/erro conforme padrões vigentes; nunca converter falha em vazio/zero. | RF-010, RNF-004 |
| ED-09 | Impedir perda silenciosa de alterações entre clientes pelo protocolo e pela comparação atômica da versão no banco. Não repetir PUT, resolver conflito ou mesclar automaticamente. Versão e ETag não são campos dos DTOs antigos. | RN-011, RNF-002 |

### Domínio reutilizado

Descrição: trim nas bordas de U+0009–000D, U+0020, U+0085, U+00A0, U+1680,
U+2000–200A, U+2028/2029, U+202F, U+205F e U+3000; 1–120 pontos de código
após trim, sem U+0000, sem truncamento/normalização Unicode e com espaços
internos preservados. Categoria exata, sem trim/coerção de caixa:

- Despesas: ALIMENTACAO, TRANSPORTE, MORADIA, SAUDE, EDUCACAO, LAZER, OUTROS.
- Receitas: SALARIO, FREELANCE, RENDIMENTOS, REEMBOLSO, VENDAS, PRESENTE, OUTROS.

Valor BRL string ASCII, 0.01–999999999.99, inteiro sem zeros à esquerda exceto
0, com ponto e uma/duas casas opcionais. Sem sinal, expoente, vírgula,
agrupamento, espaços, terceira casa mesmo zero ou arredondamento. Saída escala 2.
Datas civis ASCII YYYY-MM-DD, calendário gregoriano válido, anos 0001–9999,
sem horário/offset/trim. Hoje calculado uma vez por validação com Clock do
servidor em America/Sao_Paulo; hoje permitido, futuro rejeitado também na edição.
Receita continua sendo dinheiro efetivamente recebido.

## HTTP e compatibilidade

Contrato parcial aditivo: GET e PUT `/api/v1/expenses/{id}` e
`/api/v1/incomes/{id}`. Corpo de saída igual ao DTO existente do respectivo
tipo: id, description, category, amount, currency e expenseDate/receivedDate.
Sem version, type ou novos campos em POST, listas e resumos antigos; manter
status, headers e recuperação de POST existentes, inclusive ausência de
Location no cadastro. Os contratos históricos não serão reescritos.

Id de caminho: exatamente UUID canônico minúsculo com 36 caracteres; não
aceitar UUID abreviado, espaços, caixa alta ou texto arbitrário. UUID válido
ausente na tabela daquele tipo é 404, mesmo que exista na outra tabela.
`/expenses/summary` permanece rota literal vigente, não id inválido.
GET não aceita corpo; GET/PUT rejeitam query não vazia. Query vazia equivale
à ausência. PUT aceita exatamente quatro propriedades string não nulas;
id, type, currency, version, campo de data do outro tipo ou extras geram 400.
Não se exige ordem de propriedades JSON. Schemas descrevem entradas válidas;
400 é estrutural e 422 é conteúdo de domínio inválido, mesmo quando também
viola restrição de schema, conforme cadastros.

Sucesso application/json; erro application/problem+json. Todas as respostas
têm Cache-Control: no-store. Accept omitido é permitido; clientes enviam
application/json, application/problem+json ou */*. Accept incompatível com
JSON gera 406 antes de escrita. PUT requer Content-Type application/json
(charset UTF-8 permitido), senão 415. GET não usa 415/422.

| HTTP | code / sufixo de urn:fintrack:problem: | Condição e efeito |
| --- | --- | --- |
| 200 GET | — | Registro atual e ETag forte obrigatório, obtidos do mesmo snapshot; nenhuma escrita. |
| 200 PUT | — | Registro atualizado normalizado após commit; sem criação; sem ETag/Last-Modified na resposta. |
| 400 | INVALID_REQUEST / invalid-request | Id, estrutura, query, corpo no GET ou perfil de If-Match inválidos; nenhuma escrita. |
| 404 | RECORD_NOT_FOUND / record-not-found | UUID válido não encontrado no tipo; nenhuma criação/escrita. |
| 406 | NOT_ACCEPTABLE / not-acceptable | Negociação incompatível; nenhuma escrita. |
| 412 | VERSION_CONFLICT / version-conflict | Tag não corresponde ou corrida detectada pelo optimistic locking; rollback sem sobrescrever o vencedor. |
| 415 | UNSUPPORTED_MEDIA_TYPE / unsupported-media-type | Mídia inválida no PUT; nenhuma escrita. |
| 422 | VALIDATION_ERROR / validation-error | Violação de domínio no PUT; nenhuma escrita. |
| 428 | VERSION_REQUIRED / version-required | If-Match ausente no PUT; nenhuma escrita. |
| 500 | INTERNAL_ERROR / internal-error | Falha inesperada; resultado da escrita pode ser incerto. |
| 503 | SERVICE_UNAVAILABLE / service-unavailable | Armazenamento indisponível conforme classificação existente; escrita pode ser incerta. |

Problem conserva exatamente type, title, status, detail, instance, code,
errors. instance é caminho chamado sem query. errors vazio exceto 422, com
um erro por campo inválido, sem ordem entre campos; reutilizar FieldError,
precedência e mensagens dos contratos/validadores 001 e 005. Sem SQL, stack,
credenciais, eco de entrada ou versão atual embutida nos problemas.
As mensagens antigas permanecem as da spec 005. Novas mensagens fixas:

| HTTP | title | detail |
| --- | --- | --- |
| 404 | Lançamento não encontrado | O lançamento solicitado não foi encontrado. |
| 412 | Lançamento alterado | O lançamento foi alterado por outro cliente. Carregue a versão atual antes de salvar novamente. |
| 428 | Versão obrigatória | Consulte o lançamento e envie o ETag recebido no cabeçalho If-Match. |

Primeiro validar protocolo/estrutura (400/406/415, sem precedência entre si),
depois domínio (422), presença de If-Match (428), existência (404), comparação
da tag (412), atualização/flush/commit. Id/query inválidos não acessam banco;
preflight não passa por validação de negócio. A precedência de existência e
precondição aplica-se a requisições restantes válidas; PUT sem header pode
receber 428 mesmo para id ausente. Falha concorrente no flush/commit vira
412, não 500/503, e não é seguida de retry transacional automático.

## Concorrência aprovada

Adicionar coluna `version BIGINT NOT NULL DEFAULT 0`, CHECK não negativa,
a expenses e incomes, por nova migração Flyway (V3 se livre). Mapear @Version
nas entidades, sem expor entidade diretamente. Dados antigos recebem zero;
novos cadastros inicializam zero. UUID, tipos, valores, datas, índices e checks
existentes são preservados. Não alterar V1/V2, recriar tabelas/volume ou
reinicializar versões. Overflow não pode reutilizar versão; falha com rollback.

ETag forte e opaco para o cliente, com aspas, sem W/. Formato aprovado:
`"expense-<uuid>-v<version>-r1"` ou `"income-<uuid>-v<version>-r1"`.
Exemplo: `"expense-00000000-0000-4000-8000-000000000001-v0-r1"`.
Incluir tipo/id evita aceitar tag de outro recurso. r1 identifica a revisão da
representação; serialização JSON deve ser determinística, sem variantes de
conteúdo com a mesma tag; mudanças na representação exigem revisar esse sufixo.
Não usar timestamp, hash fraco ou número calculado pelo cliente. No GET,
obter corpo e versão da mesma leitura e retornar 200 com tag mesmo com no-store.

Perfil desta API exige **uma única tag forte explícita** em If-Match, copiada
integralmente do GET. Ausente é 428; vazio, sem aspas, sintaxe inválida, W/,
asterisco, lista ou múltiplos cabeçalhos são 400. Essa restrição deliberada do
perfil impede contornar a verificação de versão com `*`; não pretende aceitar
toda a gramática genérica HTTP. OWS externo do cabeçalho é permitido conforme
HTTP; não alterar conteúdo entre aspas. Uma tag forte sintaticamente válida
mas diferente da atual, inclusive de outro id/tipo ou desconhecida, é 412.

Carregar entidade gerenciada, comparar tag e aplicar os quatro campos na
mesma transação; @Version exige comparação da versão também no UPDATE.
Comparar apenas antes de save permite corrida e não atende ED-09. Mudança
efetiva incrementa versão; A→B→A não pode reviver tag antiga. PUT cujo conteúdo
normalizado já coincide também consome uma versão: usar incremento otimista
forçado quando não houver dirty update, preservando a comparação atômica até
o commit. Dois PUTs com a mesma tag não podem ambos confirmar, mesmo em no-op.
Não usar
merge de entidade nova com id nem save que possa inserir registro ausente.

Web e Android leem v0; web salva e passa a v1; Android envia v0 e recebe 412.
Isso vale também se ambos passaram a comparação inicial e disputaram o commit.
O rascunho perdedor não substitui a gravação vencedora. Não retornar sucesso
por simples igualdade entre os dados enviados e os persistidos após conflito.

O PUT aceita trim e normalização monetária e sua saída tem campos imutáveis
ausentes na entrada. Portanto, não emitir ETag/Last-Modified em seu sucesso,
conforme [RFC 9110 §9.3.4](https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.4).
Para outra edição, realizar novo GET; confirmação do PUT não depende dele.
412 segue [RFC 9110 §13.1.1](https://www.rfc-editor.org/rfc/rfc9110.html#section-13.1.1);
428 segue [RFC 6585 §3](https://www.rfc-editor.org/rfc/rfc6585.html#section-3).

## Interface, recuperação e CORS

Formulário usa estados próprios: carregando, pronto, salvando, rejeitado,
conflito, resultado incerto e falha de carregamento. GET falho/ilegível, id
divergente ou ETag ausente/fraco não habilita Salvar; oferecer Tentar novamente
e Cancelar. 404 informa indisponibilidade do registro e permite voltar/atualizar
a lista. Nunca preencher com dados antigos como se fossem atuais.

Durante PUT, bloquear duplo envio e saída do formulário (voltar/Cancelar).
Antes do envio, Cancelar/voltar descarta rascunho sem PUT e preserva listagens,
filtros e mês. Rejeição 400/406/415/422 mantém campos; 422 associa erros aos
campos. 428 bloqueia novo envio até GET válido. 404 bloqueia edição e permite
retorno à lista; nunca oferecer criação automática.

Em 412, manter rascunho visível e bloquear Salvar com a tag antiga. Oferecer
“Carregar versão atual” e “Cancelar”. A primeira ação avisa explicitamente que
substitui o rascunho pelos dados do servidor e exige confirmação antes de
substituí-lo. Se GET falhar, preservar rascunho e bloqueio. Após GET bem-sucedido,
trocar corpo e tag juntos; o usuário pode reaplicar manualmente sua intenção
e acionar Salvar. Não atualizar só a tag sob o rascunho antigo nem mesclar.

Timeout, rede, 5xx ou PUT 200 ilegível/id divergente deixam resultado incerto.
Preservar rascunho, explicar “Edição não confirmada. Consulte a versão atual
antes de salvar novamente.” e bloquear reenvio. Oferecer consulta individual
com a mesma confirmação de substituição do rascunho usada no conflito; falha
preserva tudo. GET bem-sucedido não comprova autoria nem sucesso da tentativa
anterior, mesmo com campos iguais; habilita somente uma nova edição explícita
da versão carregada. A recuperação não limpa filtros nem altera mês. Permitir
sair após a tentativa encerrada, mantendo aviso de que Cancelar não reverte
uma possível gravação já enviada. Não prometer desfazer uma escrita incerta.

Sucesso, carregamento, erro e finally obedecem mounted e geração da operação;
proteger GET individual, PUT e recargas de respostas atrasadas, inclusive troca
de id/tipo, consultas iguais e A–B–A. Cada edição descarta sua tag ao fechar.
Recargas pós-commit invalidam consultas anteriores da lista/resumo; uma resposta
iniciada antes da edição não pode restaurar valores antigos. Resumo mantém
três totais como unidade e usa snapshot SQL vigente. Não há snapshot conjunto
entre PUT, lista e resumo: cada GET observa commits visíveis à sua consulta,
inclusive alterações subsequentes de outro cliente.

CORS: manter somente http://localhost:3000, sem credenciais. Nas novas rotas
individuais permitir GET/PUT e cabeçalhos Content-Type, Accept, If-Match;
expor ETag via Access-Control-Expose-Headers no GET para o Flutter web.
Atender OPTIONS de preflight sem banco/corpo/If-Match. Manter GET/POST das
coleções e GET dos resumos como estão; a rota literal expenses/summary deve
continuar específica, sem herdar PUT da regra individual. Não usar wildcard
de origens ou ampliar todos os métodos de /api/**. Android usa o mesmo
protocolo de versão, embora não dependa de CORS.

## Critérios de aceitação aprovados

Todos os critérios de ambos os tipos são obrigatórios após aprovação.

| ID | Cenário verificável | Vínculo |
| --- | --- | --- |
| AC-01 | Cada item oferece Editar; abertura consulta servidor e mostra os quatro campos atuais e categorias corretas; Salvar bloqueado até corpo/tag válidos. Falha permite retry/cancelamento sem escrita. | ED-01/02 |
| AC-02 | PUT válido altera descrição/categoria/valor/data após commit, mantém id/tipo e cardinalidade, aparece em GET novo e persiste após reinício. Testar alteração de cada campo e dos quatro juntos, em ambos os tipos. | ED-03/05 |
| AC-03 | Cancelar/voltar e digitar sem Salvar não enviam escrita; duplo clique produz um PUT; saída durante envio bloqueada. | ED-03 |
| AC-04 | Mesmas fronteiras e erros do cadastro: Unicode/trim/NUL/120–121 pontos; categorias cruzadas; 0.01/máximo/0.10/0.20, zero/excesso/terceira casa zero; calendário/0001/9999/hoje/futuro com Clock fixo. Rejeições não alteram registro/versão. | ED-04 |
| AC-05 | HTTP distingue 400 id/estrutura/header, 404 inexistente/tipo errado, 406, 415, 422, 428, 412, 500 e 503; confirma 200 e no-store, Problems/instance e precedência descrita. PUT inexistente nunca insere. | HTTP |
| AC-06 | Dois clientes com mesma tag: exatamente um 200 e um 412, inclusive alterações diferentes, no-op e corrida coordenada após leitura/comparação; vencedor preservado, sem retry automático. Todo PUT aceito consome versão. Alterar e restaurar dados não aceita tag antiga. | ED-09 |
| AC-07 | Conflito mantém rascunho; recarregar requer confirmação de substituição, GET falho o preserva, GET válido substitui dados/tag juntos; nova gravação só após Salvar explícito. | Recuperação |
| AC-08 | Após PUT confirmado, atualizar apenas lista do tipo e resumo com filtro/mês aplicados; preservar seleções e campos ainda não aplicados das duas abas. Mudança de data para fora do filtro confirma e remove item da lista filtrada. | ED-06/07 |
| AC-09 | Editar valor/data entre meses atualiza resultado exato do mês aplicado (inclusive retirada do mês antigo), respeita filtros independentes e ordenação; resumos antigos também refletem despesas editadas quando consultados. | ED-07, RN-009 |
| AC-10 | Falha isolada ou conjunta das recargas mantém confirmação e oferece retries de consulta, sem repetir PUT e sem exibir vazio/zero por falha. | ED-08 |
| AC-11 | PUT incerto/200 ilegível não confirma nem reenvia; recuperação individual mantém períodos, GET não infere autoria, substituição do rascunho é explícita; após consulta válida, novo envio apenas manual. | Recuperação |
| AC-12 | Respostas atrasadas (id/tipo, A–B–A, mesmo período e dispose), inclusive consultas pré-edição, não sobrescrevem estado atual, sucesso ou loading de outra geração. | Interface |
| AC-13 | Browser lê ETag e envia PUT/If-Match após preflight; origem diversa negada, credenciais desabilitadas; summary não aceita PUT. GETs individuais retornam corpo/tag coerentes; PUT não emite validadores. | CORS, HTTP |
| AC-14 | Migração V1/V2 populadas preserva todos os dados/ids/índices/checks, inicializa versões, aplica uma vez e reinicia; regressão integral dos contratos 001–005 sem novos campos. | Compatibilidade |
| AC-15 | Web e Android reais exercitam edição nos dois sentidos e disputa do mesmo registro, filtros/mês, confirmação com falha de consulta, reinício, foco/teclado, rótulos e layouts estreito/largo. Evidências de widgets, web e Android separadas. | RF-005, RNF-001/002/006 |

## Aprovação registrada

ED-01–09/AC-01–15, status/códigos HTTP, perfil de If-Match,
tratamento de conflito/resultado incerto, política de no-op e ADR-0011 foram
aprovados pelo responsável pelo produto nesta sessão.
A especificação e as decisões revisadas foram aprovadas em 2026-12-28 nesta
sessão. Implementação autorizada em etapas verificáveis, sem commit/push.
Não há aceite antecipado; evidências serão registradas em [validation.md](validation.md).
