# 001 — Cadastro e listagem de despesas

| Campo | Valor |
| --- | --- |
| Status | Regras aprovadas; persistência/API verificadas; Flutter implementado com testes controlados; aceite integrado pendente |
| Data | 2026-12-20 |
| Requisitos principais | RF-001 e RF-002 |
| Contexto | Demonstração local, dados fictícios e perfil único |
| Documentos | [Plano](plan.md), [tarefas](tasks.md) e [OpenAPI](contracts/openapi.yaml) |

## 1. Referências e situação atual

Esta especificação detalha o recorte de cadastro e listagem do
[PRD](../../docs/prd.md). Suas regras e contrato foram aprovados pelo
responsável pelo produto em 2026-12-20; as decisões correspondentes foram
registradas no PRD, sem aprovar os demais recortes do MVP.
Respeita [AGENTS.md](../../AGENTS.md), o
[ADR-0001, aceito](../../docs/adr/0001-escolha-stack-tecnologia.md), e o
[ADR-0004, aceito](../../docs/adr/0004-adotar-maven.md).
O [ADR-0002](../../docs/adr/0002-adotar-monorepo.md) e o
[ADR-0003](../../docs/adr/0003-configurar-ambiente-local.md) continuam
**propostos**, conforme o [índice de ADRs](../../docs/adr/README.md).

Na elaboração inicial, em 2026-12-19, havia apenas o bootstrap Spring Boot
com JPA/PostgreSQL, saúde e Testcontainers, e uma tela Flutter estática.
A implementação autorizada em 2026-12-20 abrange somente persistência e API,
conforme os [ADRs 0005](../../docs/adr/0005-representacao-monetaria.md),
[0006](../../docs/adr/0006-migracoes-com-flyway.md) e
[0007](../../docs/adr/0007-contrato-http-de-despesas.md), aceitos.
A etapa seguinte implementa Flutter com cliente HTTP, formulário e listagem; a execução integrada real Android/web continua pendente. As evidências e pendências são
registradas em tasks.md; aprovação documental não equivale a aceite dos fluxos.

## 2. Decisões aprovadas e alcance

As decisões D-01 a D-08 foram aprovadas em 2026-12-20. A implementação Flutter, inicialmente adiada, foi autorizada nesta etapa, sem alteração das regras da interface.

| ID local | Decisão | Decisão do PRD e alcance |
| --- | --- | --- |
| D-01 | Demonstração local com dados fictícios, uma coleção compartilhada, sem autenticação, cadastro de perfis ou publicação para uso real. | Resolve PD-001 **para esta entrega**. A escolha definitiva sobre identidade no MVP e qualquer uso real permanece pendente de decisão explícita e requisitos de segurança. |
| D-02 | Descrição obrigatória, entre 1 e 120 caracteres após trim; sete categorias predefinidas. | Resolve a parte de texto e categorias de PD-003. |
| D-03 | Somente BRL; valor de 0.01 a 999999999.99, com até duas casas decimais e sem arredondamento. | Resolve o limite monetário de PD-003 e detalha RN-001/RN-006. |
| D-04 | Data obrigatória, válida e não posterior à data atual do servidor em America/Sao_Paulo. | Resolve PD-004, incluindo a referência de fuso para a fronteira do dia. |
| D-05 | Ordenar por expenseDate decrescente e UUID id crescente; retornar todos os registros, sem paginação ou limite silencioso. | Complemento de RF-002 para a demonstração. PD-005 não fica resolvida; crescimento de volume exigirá revisão. |
| D-06 | POST e GET em /api/v1/expenses, dinheiro como string decimal, datas civis YYYY-MM-DD, resposta com moeda BRL e erros estruturados. | Contrato aprovado, registrado nos ADRs 0005 e 0007. |
| D-07 | Descrições contam pontos de código Unicode, removem whitespace apenas nas bordas e rejeitam U+0000. Formulário aceita vírgula ou ponto decimal, sem separador de milhares. | Complementos aprovados de PD-003; formulário implementado, com aceite integrado pendente. |
| D-08 | Cadastros iguais são permitidos; POST não oferece idempotência e não será repetido automaticamente pelo cliente. | Define o comportamento de duplicidade e falhas de comunicação nesta entrega. |

**PD-002 permanece aberta:** Android e web já existem no bootstrap, mas isso
não aprova sistemas, navegadores ou versões oficialmente suportados. O plano
propõe uma matriz de demonstração a registrar na validação.
**PD-005 permanece aberta:** não são estabelecidos SLOs, metas de latência,
disponibilidade ou capacidade sem medição. PD-003/PD-004 estão resolvidas;
PD-001 está resolvida apenas para esta demonstração. A aprovação não promove
ADR-0002/0003 a aceitos nem conclui o MVP.

## 3. Escopo e experiência

Os fluxos a seguir definem a funcionalidade completa aprovada. Nesta etapa,
a interface está implementada e coberta por testes com respostas controladas; a aceitação com API real em Android/web permanece pendente.

### Incluído

- Cadastrar uma despesa com descrição, categoria, valor e data.
- Persistir no PostgreSQL e confirmar sucesso somente após o commit.
- Consultar a mesma coleção pela aplicação Flutter em Android e web.
- Mostrar descrição, categoria legível, valor em reais e data de cada item.
- Exibir estados de carregamento, sucesso, erro, resultado incerto e lista vazia.
- Atualizar a listagem ao entrar na tela, por ação explícita do usuário e após
  cadastro confirmado. Não há atualização em tempo real entre dispositivos.

### Fora desta entrega

Edição, exclusão, filtros, pesquisa, resumo mensal, totalização da lista,
paginação, categorias personalizadas, múltiplas moedas, autenticação,
autorização, múltiplos perfis, uso real, publicação pública, sincronização
offline e deduplicação/idempotência de requisições. RF-003 e RF-004 continuam
no PRD para entregas posteriores. Não há GET de despesa por identificador.

### Fluxo de cadastro

1. Abrir o formulário, preencher os quatro campos e selecionar uma categoria.
   Não haverá categoria ou data presumida a partir do relógio local do aparelho.
2. Mostrar erros junto aos campos. Enquanto o POST estiver em andamento,
   indicar carregamento e impedir outro envio pelo mesmo formulário.
3. Com resposta 201 válida, informar cadastro confirmado, encerrar ou limpar
   o formulário e consultar novamente a listagem.
4. Se essa consulta falhar, manter a confirmação do cadastro e informar
   separadamente a falha ao atualizar o histórico. Não reenviar o POST.
5. Em rejeição dos dados, preservar o preenchimento e permitir correção.
   Em timeout, conexão interrompida, resposta inesperada ou 5xx, não declarar
   sucesso nem garantir ausência de gravação. Preservar os dados e orientar
   a atualizar o histórico antes de decidir por um novo envio manual.

### Fluxo de consulta

Ao carregar, mostrar progresso. Uma resposta 200 com items vazio mostra
"Nenhuma despesa cadastrada" e acesso ao cadastro. Uma falha mostra erro e
ação para tentar consultar novamente; nunca é convertida em lista vazia.
Se houver uma consulta anterior, ela pode permanecer visível, identificada
como não atualizada. Uma nova consulta bem-sucedida substitui a lista inteira.

O formulário e a lista se adaptam à largura disponível. Campos possuem
rótulos, valores e erros são legíveis sem depender apenas de cor e o fluxo web
permite navegação e acionamento por teclado.

## 4. Regras de dados

### Descrição

- JSON string obrigatória. Aplicar trim antes de validar e persistir.
- Trim remove apenas os caracteres Unicode White_Space nas extremidades:
  U+0009–U+000D, U+0020, U+0085, U+00A0, U+1680, U+2000–U+200A,
  U+2028, U+2029, U+202F, U+205F e U+3000.
- Após trim, exigir de 1 a 120 pontos de código Unicode. Não contar bytes ou
  unidades UTF-16. Espaços internos, acentos e capitalização são preservados;
  não há normalização Unicode adicional nem truncamento.
- Rejeitar U+0000, que não pode ser armazenado como texto no PostgreSQL.
- A API devolve a descrição normalizada. O tamanho do texto bruto não deve
  rejeitar uma descrição válida apenas por conter espaços nas bordas.

### Categoria

Não aplicar trim, conversão de caixa ou criação automática a códigos da API.
A interface oferece exatamente estas opções:

| Código da API | Rótulo na interface |
| --- | --- |
| ALIMENTACAO | Alimentação |
| TRANSPORTE | Transporte |
| MORADIA | Moradia |
| SAUDE | Saúde |
| EDUCACAO | Educação |
| LAZER | Lazer |
| OUTROS | Outros |

### Valor e moeda

- amount é string JSON decimal, positiva, com valor máximo inclusivo
  "999999999.99". Não aceitar JSON number, notação exponencial, sinais,
  vírgulas, espaços, separadores de milhares ou zeros à esquerda na API.
- São aceitos "35", "35.9" e "35.90"; a saída é sempre "35.90".
  "0.01" é o mínimo. "0", "0.00", "-1", "1.001", "1.230",
  "1000000000.00", "01.00", "1e2" e "35,90" são inválidos.
- Uma terceira casa decimal é inválida mesmo quando zero. Nunca arredondar
  ou truncar uma entrada para fazê-la caber no contrato.
- A resposta contém currency igual a BRL. O cadastro não recebe currency;
  fornecer esse campo é um erro de estrutura, assim como fornecer id.
- A interface aceita um separador decimal, vírgula ou ponto, com uma ou duas
  casas, e valores inteiros. Não aceita agrupamento de milhares. Converte
  textualmente para o contrato, sem passar por ponto flutuante, e apresenta
  valores como "R$ 35,90". As mesmas regras de positividade e limite se aplicam.

### Data

- expenseDate é string obrigatória no formato exato YYYY-MM-DD, com ano
  entre 0001 e 9999, e uma data válida no calendário gregoriano.
- A data representa o dia da despesa, sem horário ou conversão para UTC.
  Não há prazo mínimo de antiguidade além do intervalo representável acima.
- O servidor calcula uma vez por cadastro a data atual em America/Sao_Paulo,
  no momento da validação. Hoje é permitido; amanhã é rejeitado. Não usar o
  fuso padrão do processo, do banco ou do aparelho como referência implícita.
- Na interface, usar seletor ou entrada DD/MM/YYYY e converter apenas os
  componentes civis para a API. A validação de data futura é autoritativa no
  servidor; um relógio incorreto no dispositivo não pode mudar a regra.

### Persistência, identidade e ordem

- Cada cadastro confirmado tem id UUID gerado pelo servidor, estável e único,
  exposto em representação canônica minúscula. Não representa uma pessoa.
- Ordenar por expenseDate DESC e id ASC. A ordem de UUIDs é a dos seus bytes,
  equivalente à ordem lexicográfica da representação canônica de tamanho fixo.
  O desempate não representa horário de cadastro.
- Despesas idênticas criadas em dois POSTs válidos recebem ids diferentes.
- Uma entrada inválida não grava nenhuma despesa. Falha transacional antes
  do commit desfaz a gravação. Perda da resposta após commit pode deixar um
  cadastro persistido sem confirmação no cliente.
- A consulta retorna todos os registros persistidos visíveis no início da
  consulta; uma gravação concorrente posterior aparece na próxima consulta.

## 5. Contrato HTTP aprovado

O [OpenAPI](contracts/openapi.yaml) define schemas, exemplos e respostas.
URL local: http://localhost:8080. Não há credenciais ou seleção de perfil.
Sucesso usa application/json; erros usam application/problem+json no formato
[Problem Details](https://www.rfc-editor.org/rfc/rfc9457.html), com extensões
code e errors. Respostas da API usam Cache-Control: no-store.

| Operação | Entrada | Sucesso |
| --- | --- | --- |
| POST /api/v1/expenses | Objeto com exatamente description, category, amount e expenseDate; Content-Type application/json. Todos obrigatórios, strings e não nulos. | 201 com id, description normalizada, category, amount com duas casas, currency e expenseDate, após commit. Sem Location, pois não existe consulta individual. |
| GET /api/v1/expenses | Sem corpo e sem parâmetros de consulta. | 200 com {"items": [...]}; sem dados, {"items": []}. Todos os itens usam o mesmo schema da resposta de cadastro. |

Accept pode ser omitido; os clientes devem aceitar application/json e
application/problem+json (ou */*). Um Accept incompatível com JSON resulta
em 406. Parâmetros de consulta não reconhecidos, inclusive filtros,
page/size/sort, são rejeitados com 400 nas duas operações, sem simular suporte.

| HTTP / code | Quando ocorre | errors |
| --- | --- | --- |
| 400 / INVALID_REQUEST | JSON malformado, corpo ausente ou diferente de objeto no POST, campo ausente/nulo/com tipo errado, propriedade desconhecida, query não suportada ou corpo no GET. | [] |
| 406 / NOT_ACCEPTABLE | O Accept não permite a representação JSON da operação. A resposta de erro mantém application/problem+json. | [] |
| 415 / UNSUPPORTED_MEDIA_TYPE | POST com Content-Type ausente ou diferente de application/json; charset UTF-8 é permitido. | [] |
| 422 / VALIDATION_ERROR | Objeto estruturalmente correto, mas descrição, categoria, valor ou data violam regras de domínio. | Um ou mais erros por campo. |
| 500 / INTERNAL_ERROR | Falha inesperada do serviço. | [] |
| 503 / SERVICE_UNAVAILABLE | Serviço responde, mas a dependência PostgreSQL está indisponível. | [] |

Erros contêm type (URN estável), title, status igual ao status HTTP, detail,
instance (caminho /api/v1/expenses), code e errors. Cada erro de domínio
contém field, code e message em português. Mensagens são compreensíveis, mas
o cliente se baseia nos códigos, não no texto exato. Os códigos por campo
estão enumerados no contrato; não há ordem garantida entre erros de campos.
Não retornar stack traces, SQL, credenciais ou os valores recebidos.

Validar primeiro mídia e estrutura; só aplicar as regras de domínio a um
objeto estruturalmente válido. Entre violações de domínio do mesmo campo,
priorizar formato antes de faixa e data válida antes de data futura.
Rejeições 400/406/415/422 ocorrem antes de qualquer gravação. Respostas 5xx ou
ausência de resposta não dão garantia de que o cadastro deixou de ocorrer.
Não há 409 por conteúdo duplicado, nem 401/403 por autenticação neste recorte.

## 6. Critérios de aceitação da funcionalidade

Os critérios abrangem a funcionalidade completa, incluindo a interface implementada cujo aceite integrado permanece pendente. Consultar tasks.md para evidências da parcela de back-end; não marcar
um cenário completo a partir apenas de seus testes de API. Dados são fictícios;
testes de data usam relógio fixo. Referências CA abaixo pertencem ao PRD.

| ID | Cenário verificável | Rastreabilidade |
| --- | --- | --- |
| AC-DES-001 | Com hoje fixado em 2026-12-19, cadastrar description "  Almoço  ", category ALIMENTACAO, amount "85.50" e expenseDate "2026-12-18". Receber 201 após commit, UUID, descrição "Almoço", amount "85.50" e currency BRL; uma nova consulta mostra o item e a UI exibe R$ 85,50. | RF-001, RF-002; CA-001 |
| AC-DES-002 | Aceitar descrições de 1 e 120 pontos de código após trim, incluindo acentos/emoji. Rejeitar vazia, apenas whitespace, 121 pontos de código e U+0000 com 422, sem registro. Verificar espaços externos Unicode e preservação dos internos. | RF-001; RN-002; CA-002; D-02/D-07 |
| AC-DES-003 | Aceitar cada uma das sete categorias. Rejeitar vazio, código desconhecido, minúsculas ou espaços ao redor com 422. Mostrar os sete rótulos correspondentes no formulário e na lista. | RF-001, RF-002; RN-002; PD-003 |
| AC-DES-004 | Aceitar "0.01", "0.1", "1", "35.9" e "999999999.99"; consultar respectivamente "0.01", "0.10", "1.00", "35.90" e "999999999.99", sempre como strings. | RF-001, RF-002; RN-001/RN-006; RNF-003 |
| AC-DES-005 | Rejeitar zero, negativo, excesso de casas inclusive "1.230", valor acima do máximo, expoente, vírgula, espaços e zeros à esquerda com 422. Um amount numérico JSON recebe 400. Nenhum caso cria registro ou arredonda valor. | RF-001; CA-002; RN-001 |
| AC-DES-006 | Em 2026-12-20T02:59:59Z, a referência em São Paulo é 2026-12-19: aceitar 19 e rejeitar 20. Em 03:00:00Z, aceitar 20. Aceitar 2024-02-29 e rejeitar 2026-02-29, ano 0000, timestamp e formato DD/MM/YYYY na API. | RF-001; RN-003; PD-004 |
| AC-DES-007 | Validar ausentes/nulos/tipos incorretos, JSON inválido, corpo inesperado, propriedades extras (inclusive id/currency), query desconhecida, Content-Type e Accept; receber os status e schemas definidos sem gravação. | RF-001; CA-002; contrato |
| AC-DES-008 | Semear despesas de datas distintas e vários UUIDs na mesma data; GET retorna expenseDate DESC e id ASC, repetível após novas consultas e reinício. Com 31 registros, retorna os 31, sem corte oculto. | RF-002; parcela de CA-003 |
| AC-DES-009 | Em banco vazio, GET retorna 200 e {"items": []}; a UI mostra estado vazio e acesso ao cadastro. Uma falha de rede não produz esse estado vazio. | RF-002; parcela de CA-006; RNF-004 |
| AC-DES-010 | Clique repetido enquanto o POST está em curso gera apenas uma requisição no formulário. Timeout, desconexão após commit e 5xx preservam campos, não declaram sucesso e não repetem POST; permitem consultar o histórico antes de novo envio. Dois POSTs deliberados iguais criam dois ids. | RF-001; CA-009; D-08 |
| AC-DES-011 | Após 201, simular falha no GET de atualização: a UI mantém a confirmação do cadastro e informa o erro da consulta, sem novo POST. | RF-001, RF-002; RNF-004 |
| AC-DES-012 | Cadastrar, fechar/reabrir o cliente e reiniciar o serviço mantendo o PostgreSQL; consultar o mesmo id e dados nas duas plataformas. Não verificar resumo mensal nesta etapa. | RF-001, RF-002; RNF-002; parcela de CA-008 |
| AC-DES-013 | Cadastrar no Android e atualizar a web no mesmo contexto; depois cadastrar na web e atualizar o Android. Os registros coincidem em todos os campos. Registrar dispositivo, SO, navegador e versões usados. | Parcela de RF-005; CA-007; PD-002 ainda aberta |
| AC-DES-014 | Testar carregamento inicial, lista com dados, nova consulta, indisponibilidade e recuperação. Erro permite nova tentativa; dados antigos visíveis são identificados como não atualizados. | RF-002; RNF-004 |
| AC-DES-015 | Em largura mobile e desktop, preencher e consultar sem campos inacessíveis; testar rótulos, erros em texto, foco e percurso completo pelo teclado na web. | RNF-001/RNF-006; parcela de CA-010 |
| AC-DES-016 | Executar somente localmente com dados fictícios e contexto único; verificar ausência de fluxos de edição/exclusão/filtro/resumo/autenticação. A demonstração não autoriza exposição pública ou dados reais. | RNF-005; parcela de CA-012; D-01 |
| AC-DES-017 | Simular falha inesperada e indisponibilidade do PostgreSQL; verificar 500/503 e Problem Details sanitizado, sem dados internos. O endpoint de saúde existente continua sem detalhes públicos. | RNF-004; contrato; preservação do bootstrap |
| AC-DES-018 | Cadastrar e consultar separadamente "0.10" e "0.20" e o valor máximo, sem perda de centavos. Na UI, "35,90" e "35.9" geram "35.90"; "1.234,56" é rejeitado como entrada com agrupamento. Não calcular total. | RNF-003; RN-001/RN-006; CA-011 continua fora |

## 7. Cobertura do PRD e significado de conclusão

**Integral prevista** significa que este recorte descreve todo o cenário;
**parcial prevista** significa que apenas a parcela indicada será atendida.
Nenhuma dessas classificações significa "concluído". As parcelas verificadas
no back-end são registradas em tasks.md; interface e aceite integrado continuam
pendentes, sem concluir RF-001/RF-002 como experiência de produto.

| Requisito | Cobertura prevista | O que falta para o requisito completo |
| --- | --- | --- |
| RF-001 | Integral | Back-end verificado; implementar interface de cadastro e verificar a experiência completa, incluindo falhas de comunicação. |
| RF-002 | Integral | Back-end verificado; implementar a interface e verificar exibição, atualização e estados da lista. Filtros pertencem a RF-003. |
| RF-003 | Nenhuma | Especificar e entregar filtro por período. |
| RF-004 | Nenhuma | Especificar e entregar resumo mensal. |
| RF-005 | Parcial | RF-003/RF-004 nas duas plataformas e matriz oficial de compatibilidade (PD-002). |

| Critério do PRD | Cobertura prevista nesta entrega | Parcela que continua pendente |
| --- | --- | --- |
| CA-001 | Integral: cadastro e exibição em reais. | Cadastro/API verificados; exibição na interface e evidência integrada pendentes. |
| CA-002 | Integral: rejeitar entradas inválidas sem persistir. | Rejeição no servidor verificada; fluxo e mensagens da interface pendentes. |
| CA-003 | Parcial: ordem por data da despesa. | Aplicar/remover filtro e limites inclusivos. Não marcar CA-003 concluído. |
| CA-004 | Nenhuma. | Validação do intervalo de filtro. |
| CA-005 | Nenhuma. | Soma mensal. |
| CA-006 | Parcial: lista vazia compreensível. | Resumo de mês vazio e consulta filtrada sem resultados. Não marcar CA-006 concluído. |
| CA-007 | Integral do cenário de intercâmbio de cadastros na matriz de demonstração. | Executar nos dois sentidos; não conclui RF-005 nem aprova PD-002. |
| CA-008 | Parcial: persistência do histórico após reabrir/reiniciar. | Persistência e consistência do resumo. Não marcar CA-008 concluído. |
| CA-009 | Integral: falha ou resultado incerto sem falso sucesso. | Implementação e evidência, incluindo resposta perdida após commit. |
| CA-010 | Parcial: cadastro/listagem acessíveis em Android e web. | Validação dos demais fluxos essenciais e matriz de lançamento. |
| CA-011 | Nenhuma: preservar dois valores individualmente não comprova soma. | Resumo mensal exato de R$ 0,30. |
| CA-012 | Parcial: restrição à demonstração controlada com dados fictícios. | Segurança/isolamento e aceite de eventual entrega para uso real. |

RN-001, RN-002, RN-003 e RN-006 orientam este recorte. RN-004 e RN-005
continuam fora dele. RNF-001 a RNF-006 são verificados somente nas parcelas
aplicáveis a cadastro/listagem; precisão de totais, matriz oficial e proteção
para uso real não são concluídas aqui.

## 8. Condição de aceite deste recorte

Regras, contrato e ADRs pertinentes foram aprovados em 2026-12-20, incluindo
a representação monetária requerida pelo ADR-0001. Para o aceite completo,
verificar todos os AC-DES, registrar evidências e limitações de ambiente e
confirmar que contrato, comportamento e documentação concordam. Só então
marcar as tarefas correspondentes como concluídas, preservando explicitamente
as pendências do MVP descritas acima.
