# ADR-0007 — Contrato HTTP de cadastro e listagem de despesas

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-20 |
| Aprovação | Contrato da especificação 001 aprovado pelo responsável pelo produto. |
| Referências | [Especificação](../../specs/001-despesas/spec.md), [OpenAPI](../../specs/001-despesas/contracts/openapi.yaml), [ADR-0005](0005-representacao-monetaria.md) |

## Contexto e critérios

Evolução em 2026-12-21: o [ADR-0008](0008-filtro-periodo-no-get-de-despesas.md)
substitui a restrição de query somente no GET. Este documento e o contrato
001 preservam o histórico; as demais decisões continuam vigentes.

RF-001 e RF-002 precisam de um contrato comum para os futuros clientes
Flutter Android/web. Devem preservar valores, rejeitar entradas ambíguas,
confirmar apenas persistência efetiva e distinguir falhas de validação de
falhas de comunicação. Esta entrega é local, fictícia e de perfil único.

## Alternativas

| Alternativa | Avaliação |
| --- | --- |
| DTOs explícitos e OpenAPI versionado | Separa representação HTTP e persistência; permite revisão e testes do contrato. |
| Serializar entidades JPA diretamente | Acopla o contrato ao modelo e às configurações de serialização do ORM. |
| Erros padrão variados por componente | Dificulta apresentar falhas e associá-las aos campos de forma consistente. |
| Paginação e idempotência desde o primeiro recorte | Exigiriam regras e interface adicionais, fora do escopo aprovado da demonstração. |

## Decisão e justificativa

Adotar POST e GET em /api/v1/expenses com DTOs de entrada e saída. O POST
aceita exatamente quatro strings obrigatórias. Estrutura inválida recebe
400, sem coerção de números/booleanos; conteúdo de domínio inválido recebe
422 com erros por campo. Datas usam YYYY-MM-DD/LocalDate, sem horário; o
servidor usa Clock injetável e America/Sao_Paulo para rejeitar futuro.

Responder 201 após o commit do serviço transacional, com UUID, descrição
normalizada, categoria, amount, currency e expenseDate. A entidade usa
UUID gerado pela aplicação via JPA. Sem consulta individual, não emitir
Location. A lista retorna 200 com items, inclusive vazio, ordenada pelo banco
por expense_date DESC e id ASC, sem corte ou paginação.

Usar Problem Details com type, title, status, detail, instance, code e errors.
400/406/415/500/503 têm errors vazio; 422 contém violações. Não retornar
SQL, stack traces, credenciais ou os valores recebidos. Cache-Control é
no-store. Erros de mídia/negociação são tratados antes de gravar.

Cadastros iguais são permitidos. POST não é idempotente: perda de resposta
após commit pode deixar o resultado incerto, e o futuro cliente não deve
repetir o envio automaticamente. Essa interface permanece por implementar.

## Consequências, riscos e revisão

A API fica vinculada a loopback na configuração local. CORS permite somente
http://localhost:3000, sem credenciais. Isso não constitui autenticação ou
autorização: publicação e dados reais continuam fora do escopo.

Não tratar schema OpenAPI estático como prova de trim Unicode, calendário,
data atual ou commit; testes executáveis verificam essas regras. O desempate
por UUID é determinístico, sem representar ordem de criação. Paginação e
metas de desempenho exigirão nova avaliação, preservando PD-005 aberta.

## Referências técnicas

- [OpenAPI 3.1.1](https://spec.openapis.org/oas/v3.1.1.html).
- [RFC 9457 — Problem Details](https://www.rfc-editor.org/rfc/rfc9457.html).
