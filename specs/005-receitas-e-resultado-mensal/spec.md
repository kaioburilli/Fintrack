# 005 — Receitas e resultado financeiro mensal

Status: **Aprovada em 2026-12-26** pelo responsável pelo produto nesta sessão.
Implementação e aceite em [validation.md](validation.md).
[PRD §12](../../docs/prd.md#12-evolução-proposta--receitas-e-resultado-financeiro-mensal),
[plano](plan.md), [tarefas](tasks.md), [contrato](contracts/openapi.yaml) e
[ADR-0010](../../docs/adr/0010-receitas-e-resultado-mensal.md).

## Contexto e limites

Os recortes 001–004 registram despesas, filtro e resumo de despesas. Seus
documentos, endpoints e comportamentos permanecem históricos e vigentes.
Esta evolução adiciona receitas efetivamente recebidas; previsão ou agendamento
não constitui receita. O resultado mensal é receitas menos despesas do mesmo
mês, sem transporte de resultado anterior. Não representa saldo disponível
ou saldo bancário. Permanecem demonstração local, perfil único e dados fictícios.

Fora do escopo: contas bancárias, saldo inicial, transferências, recorrências,
recebimentos futuros, integrações bancárias, autenticação, edição, exclusão,
gráficos adicionais, paginação e deduplicação automática.

## Regras aprovadas

| ID | Regra e vínculo ao PRD |
| --- | --- |
| R1 | RF-006: cadastrar receita com exatamente quatro strings: `description`, `category`, `amount`, `receivedDate`. Confirmar somente após commit. UUID gerado pelo servidor; duplicatas permitidas; POST sem idempotência. |
| R2 | RN-007: descrição com trim apenas nas bordas de U+0009–000D, U+0020, U+0085, U+00A0, U+1680, U+2000–200A, U+2028, U+2029, U+202F, U+205F e U+3000. Após trim, 1–120 pontos de código Unicode; preservar espaços internos, caixa e acentos; sem normalização Unicode ou truncamento; rejeitar U+0000. |
| R3 | RN-007: categorias exatas, sem trim ou coerção de caixa: SALARIO, FREELANCE, RENDIMENTOS, REEMBOLSO, VENDAS, PRESENTE, OUTROS. Rótulos: Salário, Freelance, Rendimentos, Reembolso, Vendas, Presente, Outros. Reembolso é uma entrada independente; não estorna despesa automaticamente. |
| R4 | RN-007: BRL, 0.01–999999999.99 inclusivos; string ASCII com inteiro sem zeros à esquerda (exceto 0), opcionalmente ponto e uma ou duas casas. Sem sinal, espaços, expoente, vírgula ou agrupamento. Terceira casa inválida mesmo zero; sem arredondar/truncar. Saída canônica com duas casas. |
| R5 | RN-008: receivedDate civil ASCII YYYY-MM-DD, calendário gregoriano válido, ano 0001–9999, sem horário/offset/trim. Comparar com hoje calculado uma vez por validação usando o Clock injetável existente em America/Sao_Paulo. Hoje permitido, futuro rejeitado. |
| R6 | RF-007: GET sem filtro retorna todos; ou exatamente um startDate e um endDate válidos, inclusivos, início ≤ fim. Consultas futuras permitidas. Ordenar no PostgreSQL por received_date DESC, id ASC (bytes UUID, equivalente a string canônica minúscula). Sem paginação ou corte; vazio é 200 com items: []. |
| R7 | RF-008/RN-009: resumo exige year ASCII de quatro dígitos 0001–9999 e month canônico 1–12, sem zero inicial. Meses futuros permitidos. Somar cada tabela por sua data civil entre primeiro e último dia inclusivos; incluir fevereiro bissexto e dezembro de 9999 sem calcular ano 10000. Independente de ambas as listagens. |
| R8 | RN-009: incomeTotal e expenseTotal não negativos; balance = incomeTotal − expenseTotal, positivo, zero ou negativo. Todos strings exatas de escala 2, sem teto individual, zeros à esquerda, sinal +, expoente ou zero negativo. Sem movimentos: três "0.00". Se só há despesas, balance negativo; se só receitas, positivo. Falha de uma soma falha o resumo inteiro, nunca vira zero parcial. |
| R9 | RNF-002/003: três valores de um único snapshot do PostgreSQL por requisição. Cada GET novo vê os commits visíveis ao início da consulta; não é sincronização em tempo real. Persistir antes de confirmar e preservar receitas/despesas após reinício. |

## Contratos e erros

O [OpenAPI](contracts/openapi.yaml) é parcial e aprovado, somente para as três
operações novas. POST/GET `/api/v1/expenses` e GET `/api/v1/expenses/summary`
permanecem conforme os contratos [001](../001-despesas/contracts/openapi.yaml),
[002](../002-filtro-periodo/contracts/openapi.yaml) e
[003](../003-resumo-mensal/contracts/openapi.yaml). Nenhum campo novo em despesas.

POST `/api/v1/incomes`: JSON obrigatório, exatamente quatro propriedades string
não nulas, sem coerção; estrutura inválida dá 400. Strings de domínio inválidas
dão 422. Resposta 201 contém exatamente id, description normalizada, category,
amount canônico, receivedDate, currency BRL. Não emitir Location, pois não há
GET por id. Perda de resposta, timeout, 5xx ou 201 ilegível deixam resultado
incerto; não repetir POST automaticamente. Consultar histórico completo antes
de permitir novo envio manual, sem inferir confirmação pela igualdade de dados.

GET `/api/v1/incomes`: par de filtro opcional completo. GET
`/api/v1/financial-summary`: year/month obrigatórios completos. Validar nomes e
valores decodificados, sensíveis a caixa, sem trim; rejeitar desconhecidos,
repetidos mesmo iguais, vazios, parâmetros sem valor, par incompleto e corpo no
GET com 400/INVALID_REQUEST antes do banco. POST rejeita query não vazia. Query
vazia equivalente à ausência para incomes, inválida no resumo obrigatório.

Sucessos application/json, problemas application/problem+json e todas as
respostas no-store. Accept omitido permitido; clientes aceitam ambos os tipos
ou */*. Accept incompatível com JSON dá 406 antes de gravar; problema ainda
usa application/problem+json. POST requer application/json (charset UTF-8
permitido), senão 415. Preflight CORS local não executa validação de negócio;
origem http://localhost:3000, sem credenciais, headers Content-Type/Accept,
GET/POST em incomes, GET em financial-summary. Sem ampliar origens antigas.

Problem tem exatamente type, title, status, detail, instance, code, errors.
instance é caminho da operação sem query. Reutilizar URNs e mensagens seguras
existentes (sem SQL, stack trace, credenciais ou valores de entrada):

| HTTP | Sufixo urn:fintrack:problem: / code | title / detail |
| --- | --- | --- |
| 400 | invalid-request / INVALID_REQUEST | Requisição inválida / A estrutura da requisição não corresponde ao contrato da operação. |
| 406 | not-acceptable / NOT_ACCEPTABLE | Representação não aceita / A operação responde em JSON; ajuste o cabeçalho Accept. |
| 415 | unsupported-media-type / UNSUPPORTED_MEDIA_TYPE | Tipo de conteúdo não suportado / Envie o corpo com Content-Type application/json. |
| 422 | validation-error / VALIDATION_ERROR | Dados inválidos / Corrija os campos indicados e tente novamente. |
| 500 | internal-error / INTERNAL_ERROR | Falha interna / Não foi possível concluir a operação. |
| 503 | service-unavailable / SERVICE_UNAVAILABLE | Serviço indisponível / O serviço está temporariamente indisponível. |

errors vazio exceto 422, que contém um erro por campo inválido (field, code,
message em português sem eco de entrada), sem ordem entre campos. Descrição:
U+0000 tem precedência DESCRIPTION_INVALID_CHARACTERS; depois vazio
DESCRIPTION_REQUIRED; depois excesso DESCRIPTION_TOO_LONG. Categoria:
INVALID_CATEGORY. Valor: formato inválido INVALID_AMOUNT_FORMAT antes da
faixa AMOUNT_OUT_OF_RANGE. receivedDate: INVALID_DATE antes de FUTURE_DATE.
Usar as mensagens equivalentes do ExpenseValidator, trocando a mensagem de
futuro por “A data de recebimento não pode ser posterior ao dia atual em
America/Sao_Paulo.”. 400/406/415/422 não gravam. GET não usa 415/422.
Quando há múltiplas falhas de protocolo, não se garante precedência entre
400/406/415, mas nenhuma escrita deve ocorrer. 503 conserva a classificação
atual de indisponibilidade de armazenamento; falhas inesperadas usam 500.

## Interface e estados aprovados

Uma seção global “Resumo financeiro mensal” acima das abas “Despesas” e
“Receitas”, com um único seletor mês/ano e três valores rotulados “Receitas”,
“Despesas” e “Resultado do mês”. Substituir visualmente o resumo antigo,
preservando o endpoint antigo. Inicializar pelo mês local do dispositivo,
como hoje; servidor segue autoridade para data de cadastro. Exibir o período
aplicado; edição só aplica ao acionar Consultar resumo. Atualizar/repetir usa
o período aplicado; seleção inválida preserva a consulta vigente.

Cada aba mantém seu formulário, filtros editados/aplicados, itens, vazio,
carregamento, erro, retry e geração de requisição. Trocar aba preserva estados
durante a sessão da tela e não altera mês nem filtros da outra aba; sem
persistência local adicional. Carregar a lista ao primeiro acesso à aba;
Despesas é a aba inicial. Formulários separados “Nova despesa”/“Nova receita”,
sem seletor de tipo; receitas usam “Data de recebimento”. Reutilizar convenções
de entrada DD/MM/AAAA e valor com vírgula ou ponto, convertendo para contrato
canônico; servidor decide rejeição por futuro.

Após 201 válido de qualquer tipo, confirmar sucesso imediatamente e iniciar
em paralelo recarga da respectiva listagem com filtro aplicado e do resumo
com mês aplicado, mesmo se cadastro fora desses períodos. Não recarregar a
lista da outra aba. Falhas posteriores não desfazem o sucesso. Cada consulta
oculta dados antigos durante carregamento/erro; resumo trata os três valores
como unidade. Retry local não interfere em outras consultas. Proteger sucesso,
erro e finally por geração e mounted, inclusive A–B–A e requisições iguais.

Filtrar aplica explicitamente; Limpar consulta tudo somente na aba ativa.
Cancelar formulário preserva filtros/mês. Em POST incerto, preservar campos,
bloquear reenvio até consulta completa bem-sucedida da respectiva coleção;
limpar seu filtro apenas após esse sucesso, mantendo o mês e a outra aba.
A consulta não confirma nem descarta gravação; oferecer atualização do resumo.
Sem retries automáticos de escrita. Layout estreito empilha valores/controles;
desktop pode alinhá-los. Rótulos, foco, teclado e resultado negativo explícito,
sem depender de cor, inclusive totais longos sem perda de centavos.

## Critérios de aceitação aprovados

| ID | Cenário verificável | Regras |
| --- | --- | --- |
| AC-01 | Receita válida, inclusive hoje, retorna 201 após commit, UUID e seis campos normalizados; aparece na lista e persiste após reinício. Duplicatas recebem ids distintos. | R1–R5, R9 |
| AC-02 | Testar trim Unicode, 120/121 pontos de código (incluindo suplementares), vazio e NUL; categorias exatas e todas as sete opções; erros 422 por campo, sem gravação. | R2–R3 |
| AC-03 | Mínimo/máximo válidos, 0.10/0.20 exatos; zero, negativo, excesso, terceira casa zero, expoente, vírgula e zeros à esquerda rejeitados com classificação correta. Tipos JSON incorretos são 400. | R4 |
| AC-04 | Calendário inválido, ano 0000, horário e futuro rejeitados; hoje/ontem aceitos com Clock fixo perto da meia-noite de São Paulo. | R5 |
| AC-05 | Listagem completa e filtro inclusivo, dia único, futuro, vazio, desempate UUID e intervalo invertido; parâmetros duplicados/desconhecidos/incompletos e corpo rejeitados antes do banco. | R6 |
| AC-06 | Receitas 3000.00 e despesas 2200.00 no mês retornam 800.00; meses vizinhos e ambos os filtros não interferem. Só receitas, só despesas, igualdade e mês vazio produzem sinais/zeros corretos. | R7–R8 |
| AC-07 | 0.10 + 0.20, agregados acima de 999999999.99 e acima do inteiro exato da web mantêm centavos; resultado negativo e zero sem -0.00. | R8 |
| AC-08 | Primeiro/último dia, bissexto, virada anual, janeiro 0001 e dezembro 9999; year/month inválidos, ausentes, repetidos e corpo recebem 400, sem consulta. | R7 |
| AC-09 | Escritas concorrentes não misturam snapshots entre receitas e despesas; falha de qualquer soma retorna erro completo; nunca zeros por falha. | R8–R9 |
| AC-10 | Abas preservam filtros/estados próprios e compartilham um único mês; cada aba cadastra seu tipo e atualiza somente sua lista e o resumo independente. | Interface, R6–R7 |
| AC-11 | Erros, retry, cancelamento e POST incerto preservam os estados especificados; respostas atrasadas, A–B–A, iguais e descarte não publicam estado antigo. | Interface, RNF-004 |
| AC-12 | HTTP 400/406/415/422/500/503, Problem/instance, mídia, no-store e CORS correspondem ao contrato; falhas não expõem dados e GET não grava. | Contratos |
| AC-13 | Regressão integral de POST/GET/filtro/resumo de despesas, incluindo suas respostas de erro e recuperação incerta; V1 e dados antigos inalterados após migração. | Compatibilidade, R9 |
| AC-14 | Web e Android reais demonstram cadastro/consulta nos dois sentidos, persistência após reinício, filtros independentes, mês único, sinais, precisão, teclado/foco e layout estreito/largo. Evidências separadas de widgets, web e Android. | RNF-001/002/003/006 |

## Aprovação registrada

O responsável aprovou em 2026-12-26 regras R1–R9, categorias (incluindo significado de reembolso), nomes
receivedDate/balance e erros, organização da interface e ADR-0010 (tabela
própria, migração aditiva e snapshot único). Nesta implementação os rótulos
solicitados são “Entradas do mês”, “Saídas do mês” e “Resultado do mês”.
balance é nome de transporte;
texto do produto usa somente “Resultado do mês”. Aprovação desta proposta
não conclui pendências Android, PD-002/PD-005 nem autoriza uso real.
