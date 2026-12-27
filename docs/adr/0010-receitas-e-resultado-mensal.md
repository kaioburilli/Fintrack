# ADR-0010 — Persistência de receitas e resultado mensal

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-26 |
| Aprovação | Especificação e decisões revisadas aprovadas pelo responsável pelo produto em 2026-12-26 nesta sessão; implementação autorizada. |
| Referências | [Spec 005](../../specs/005-receitas-e-resultado-mensal/spec.md), [PRD §12](../prd.md#12-evolução-proposta--receitas-e-resultado-financeiro-mensal) |

## Contexto e critérios

Adicionar receitas preservando tabela expenses, UUIDs, contratos e migração V1.
Priorizar evolução aditiva, precisão decimal, regras específicas por tipo e
resultado mensal consistente. ADRs 0005–0009 continuam aceitos; este ADR
propõe estender suas convenções aos novos recursos, sem substituí-los.

## Alternativas

| Alternativa | Benefícios | Custos e consequências |
| --- | --- | --- |
| Tabela incomes própria | Migração aditiva; despesas e contratos isolados; restrições de categoria/data claras; menor risco para dados existentes. | DTOs, repositórios, validações e testes semelhantes; relatórios cruzados precisam consultar duas tabelas; futuras transferências ou listagem unificada exigirão nova avaliação. |
| Tabela unificada de movimentações com tipo | Estrutura monetária comum, consulta global simples e uma agregação por tipo. | Migrar despesas/ids e adaptar mapeamentos com risco maior; categorias e significado da data dependem do tipo; constraints condicionais e compatibilidade dos endpoints exigem trabalho adicional; generalização sem requisito atual de histórico unificado. |

## Decisão aceita e justificativa

Adotar incomes independente, seguindo a preferência inicial e o escopo atual.
Nova migração Flyway V2__create_incomes.sql (se V2 continuar livre na execução),
sem editar V1, renomear/copiar expenses, DROP/TRUNCATE ou recriar volume.
Colunas: id UUID PK gerado pela aplicação; description VARCHAR(120) NOT NULL;
category VARCHAR(16) NOT NULL; amount NUMERIC(11,2) NOT NULL; received_date
DATE NOT NULL. CHECKs de tamanho 1–120, sete categorias, positividade/teto e
data 0001-01-01–9999-12-31. Índice (received_date DESC, id ASC). Hoje depende
do Clock do serviço, não de CHECK dinâmico. Validar escala antes da coluna,
que poderia arredondar. Manter ddl-auto=validate e políticas do ADR-0006.

Agregar cada tabela em subconsulta escalar independente, numa única instrução
SQL com dois SUM/COALESCE e o mesmo par de datas inclusivas. Não fazer JOIN
entre lançamentos (multiplicaria somas), nem duas leituras sequenciais sob
READ COMMITTED (poderiam observar commits distintos). Uma instrução tem o
mesmo snapshot PostgreSQL. Serviço somente leitura usa BigDecimal, subtrai
os dois escalares e serializa escala 2 sem limite individual. Sem cache,
tabela de totais ou soma das entidades em memória. Falha interrompe resposta.

Adicionar os três endpoints aprovados no contrato 005; manter todos os de
despesas. Na interface, substituir apenas a apresentação do resumo por uma
seção compartilhada com um seletor, preservando o endpoint antigo para clientes.

## Consequências, riscos e revisão

Aceitar duplicação pequena e explícita; reutilizar utilitários comprovadamente
comuns sem criar hierarquia genérica de movimentações. Ajustar infraestrutura
de erros/instance e CORS para novas rotas sem alterar respostas antigas.
Testar migração sobre banco V1 populado, checks/índice, segunda inicialização,
reinício e concorrência em PostgreSQL Testcontainers isolado. Sem downgrade
destrutivo automático: se houver necessidade operacional, preservar dados e
planejar nova migração corretiva. A versão antiga pode continuar usando despesas;
isso não substitui validação de compatibilidade operacional na implementação.

Listagens completas mantêm risco de crescimento; PD-005 permanece aberta.
Reavaliar tabela unificada quando houver requisito aprovado de histórico
unificado, transferências ou outros tipos. Autenticação, publicação e novas
dependências não integram esta decisão. Aprovação registrada para persistência,
consistência do resumo e contrato. Aceite depende de evidências próprias.

## Evidência de implementação

Implementado sem novas dependências em V2__create_incomes.sql, domínio incomes
e serviço financial. FinancialSummaryRepository usa JdbcTemplate com uma única
instrução e subconsultas escalares independentes. O teste concorrente em
PostgreSQL confirma o snapshot; o teste de upgrade V1 → V2 preserva despesas.
Ver [validação 005](../../specs/005-receitas-e-resultado-mensal/validation.md)
para testes, integração web real e alcance parcial do Android. Esta evidência
não encerra automaticamente o aceite multiplataforma.
