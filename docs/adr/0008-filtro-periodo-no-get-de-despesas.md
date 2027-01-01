# ADR-0008 — Filtro por período no GET de despesas

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-21 |
| Aprovação | Especificação revisada 002 e implementação aprovadas pelo responsável pelo produto nesta sessão. |
| Referências | [Spec 002](../../specs/002-filtro-periodo/spec.md), [OpenAPI 002](../../specs/002-filtro-periodo/contracts/openapi.yaml), [ADR-0007](0007-contrato-http-de-despesas.md) |

## Contexto e critérios

RF-003 exige consultar um intervalo inclusivo pela data civil da despesa,
preservando cadastro, listagem completa, ordenação, dinheiro e erros existentes.
O contrato 001 rejeitava toda query. Apenas essa restrição do GET é substituída;
o contrato de POST e as demais decisões do ADR-0007 permanecem vigentes.

## Alternativas

| Alternativa | Avaliação |
| --- | --- |
| Par opcional no GET existente e consulta derivada JPA | Preserva o endpoint e executa seleção e ordenação no PostgreSQL. |
| Novo endpoint para período | Duplica a operação de coleção sem necessidade demonstrada. |
| Filtrar o histórico na memória Java ou Flutter | Carrega dados desnecessários e desloca a seleção da persistência existente. |

## Decisão e justificativa

Aceitar nenhum parâmetro ou exatamente uma ocorrência de `startDate` e
`endDate`. Validar ASCII `YYYY-MM-DD`, calendário, ano 0001–9999 e início
menor ou igual ao fim, sem trim e permitindo futuro. Entrada inválida usa
400/INVALID_REQUEST/errors vazio antes do repositório. Rejeitar desconhecidos,
repetidos, corpo no GET e toda query no POST. Preservar preflight CORS local.

Usar `Between` e `OrderByExpenseDateDescIdAsc` no repositório existente,
com transação somente leitura. Manter DTOs, envelope `items`, headers,
erros e consulta completa. Reutilizar tabela e índice atuais sem migração.

No Flutter, separar edição e período aplicado. Filtrar valida e consulta;
Atualizar/repetir e recarga após cadastro usam o período aplicado. Limpar
sempre apaga campos/erros e consulta tudo. Ocultar os itens ao iniciar uma
consulta e aceitar alterações de estado apenas da geração mais recente.
Falhas continuam visíveis como erros, sem estado vazio ou dados antigos.

Manter confirmação de 201 mesmo fora do período ou com GET posterior falho.
Na recuperação de POST incerto, consultar tudo e limpar o filtro somente
após sucesso; em falha, preservar formulário e período. Nunca repetir POST
automaticamente nem inferir confirmação/ausência de gravação pela consulta.

## Consequências, riscos e revisão

O OpenAPI 002 é parcial para GET e reutiliza schemas históricos do 001.
Calendário, dependência entre parâmetros, comparação e concorrência exigem
testes executáveis. Testes de banco usam PostgreSQL Testcontainers isolado.
Ausência de paginação e filtro apenas em memória da tela permanecem decisões
do recorte. Não há nova dependência, índice, resumo, autenticação ou publicação.
PD-002/PD-005 e ADRs 0002/0003 continuam abertos/propostos; aceite Android e
RF-005 dependem de validação real separada.
