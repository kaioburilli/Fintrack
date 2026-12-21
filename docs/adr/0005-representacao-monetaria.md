# ADR-0005 — Representação monetária de despesas

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-20 |
| Aprovação | Regras de despesas e implementação de BigDecimal/NUMERIC(11,2) aprovadas pelo responsável pelo produto. |
| Referências | [PRD](../prd.md), [ADR-0001](0001-escolha-stack-tecnologia.md), [especificação](../../specs/001-despesas/spec.md) e [contrato](../../specs/001-despesas/contracts/openapi.yaml) |

## Contexto e critérios

RN-001, RN-006 e RNF-003 exigem valores positivos em BRL, exatidão decimal e
rejeição de entradas com mais de duas casas, sem arredondamento silencioso.
PD-003 foi resolvida para valores entre 0.01 e 999999999.99. O ADR-0001 deixou
a representação monetária para uma decisão específica, registrada aqui.

A solução deve preservar centavos na entrada, persistência e resposta,
ser interoperável entre Java e os futuros clientes Flutter e permitir
verificação em PostgreSQL real, isolado por Testcontainers.

## Alternativas

| Alternativa | Avaliação |
| --- | --- |
| BigDecimal e NUMERIC(11,2), strings na API | Representa o domínio em unidades monetárias e fornece precisão decimal explícita. Exige validar antes da conversão para a coluna de escala fixa. |
| Centavos inteiros no Java e BIGINT no banco | Também preserva exatidão, mas exige conversões de unidade e outra convenção de modelagem. É uma opção apropriada para o futuro cliente Dart. |
| double/float e número JSON | Não estabelece representação decimal exata entre plataformas; não atende à política de preservação de centavos. |
| Texto no banco | Preserva a grafia, mas dificulta restrições, ordenação numérica e cálculos futuros. |

## Decisão e justificativa

- Usar BigDecimal construído diretamente da string validada, nunca de double.
- Persistir em NUMERIC(11,2): nove dígitos inteiros e dois decimais, com CHECK
  de positividade e limite máximo. Somente BRL; não há conversão de moeda.
- Receber amount como string decimal sem sinais, expoentes, vírgulas,
  espaços ou agrupamento; aceitar inteiro ou uma/duas casas. Rejeitar
  terceira casa mesmo quando zero e zeros à esquerda.
- Validar formato e faixa no serviço antes de persistir. A atribuição a
  NUMERIC com escala pode arredondar; a coluna não substitui essa validação.
- Normalizar somente entradas já válidas para escala 2 com
  RoundingMode.UNNECESSARY. Responder com toPlainString(), duas casas e
  currency igual a BRL. O contrato não recebe currency no cadastro.
- Manter DTOs distintos da entidade. O futuro cliente Flutter utilizará
  strings e centavos inteiros; sua implementação permanece fora desta etapa.

Essa combinação atende ao domínio sem depender do comportamento de ponto
flutuante do cliente e permite restrições declarativas no PostgreSQL.

## Consequências, riscos e revisão

A validação lexical faz parte do contrato: "1.230" é inválido mesmo sendo
numericamente igual a "1.23". Um campo amount que seja número JSON recebe
400; uma string com conteúdo inválido recebe 422. Testes cobrem mínimo,
máximo, zero, excesso de escala e preservação de "0.10"/"0.20" individualmente.

Escrita direta no banco não é uma interface suportada. Resumos e somas ainda
não foram implementados; a preservação individual não conclui CA-011.
Revisar este ADR antes de aumentar o teto, aceitar outra moeda ou mudar a
escala. A alteração exigirá revisão de contrato e migração, mantendo o histórico.

## Referência técnica

[PostgreSQL 18 — Numeric Types](https://www.postgresql.org/docs/18/datatype-numeric.html)
documenta precisão, escala e arredondamento na atribuição a NUMERIC.
