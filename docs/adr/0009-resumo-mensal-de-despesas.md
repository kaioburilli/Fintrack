# ADR-0009 — Contrato e agregação do resumo mensal de despesas

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-22 |
| Aprovação | Especificação revisada 003 aprovada pelo responsável pelo produto nesta sessão, com implementação inicial do back-end. |
| Referências | [Spec 003](../../specs/003-resumo-mensal/spec.md), [OpenAPI 003](../../specs/003-resumo-mensal/contracts/openapi.yaml), [PRD](../prd.md) |

## Contexto e critérios

RF-004, RN-003/RN-005/RN-006 e RNF-003 exigem total mensal exato, por data
civil, independente do filtro da listagem. A consulta aceita períodos
futuros e anos de 0001 a 9999. Um total pode exceder o limite individual
de RN-001. A API precisa distinguir uma consulta vazia bem-sucedida de
falhas, preservando o contrato de cadastro e listagem.

## Alternativas

| Alternativa | Avaliação |
| --- | --- |
| GET dedicado e agregação escalar no PostgreSQL | Retorna somente o período e seu total, preserva os contratos existentes e usa precisão decimal. |
| Acrescentar o total ao GET da listagem | Acopla o total ao filtro e altera o envelope aprovado. |
| Somar a coleção em Java ou Flutter | Materializa registros desnecessariamente e exige cálculo no cliente/serviço. |
| Tabela de totais mensais | Exige schema e manutenção de dados agregados em cada escrita, sem necessidade demonstrada neste recorte. |

## Decisão e justificativa

Adicionar GET `/api/v1/expenses/summary` com `year` e `month` obrigatórios,
únicos e validados lexicalmente (ano ASCII com quatro dígitos de 0001 a
9999 e mês ASCII canônico de 1 a 12). Responder 200 com ano e mês inteiros,
`totalAmount` string decimal exata de escala 2 e `currency` BRL. Usar
400/406/500/503, os códigos e URNs Problem Details existentes e
`instance: /api/v1/expenses/summary`, sem query. Preservar cache-control
no-store e CORS local. O [ADR-0007](0007-contrato-http-de-despesas.md) e
o [ADR-0008](0008-filtro-periodo-no-get-de-despesas.md) continuam aplicáveis
às operações anteriores.

Derivar primeiro e último dia do mês com `YearMonth`; executar `SUM(amount)`
com predicado inclusivo em `expense_date` no PostgreSQL e transação somente
leitura. Tratar soma nula da consulta bem-sucedida como zero, usando
`BigDecimal`, escala 2 com `RoundingMode.UNNECESSARY` e `toPlainString()`.
O [ADR-0005](0005-representacao-monetaria.md) rege os valores individuais;
o agregado tem comprimento variável sem o teto de RN-001. Reutilizar a
tabela e o índice atuais conforme [ADR-0006](0006-migracoes-com-flyway.md).

No Flutter, aplicar D-01 a D-06 da spec 003,
incluindo seleção e estados independentes da lista, relógio local inicial,
atualização após 201, exibição a partir da string e proteção contra respostas
atrasadas.

## Consequências e riscos

A agregação consulta dados persistidos a cada requisição, com seleção pelo
índice de datas existente quando o PostgreSQL optar por usá-lo. Testcontainers
verifica calendário, precisão, ausência de registros, persistência, falhas
e regressões. Metas de desempenho continuam em PD-005. A experiência real
em web/Android, RF-005 e o aceite integrado exigem evidências próprias.
PD-002 e identidade futura permanecem em aberto; o ambiente de demonstração
local usa dados fictícios. As regras e os contratos históricos 001/002 são
preservados.
