# Decisões arquiteturais

Este diretório mantém o contexto, as alternativas e as consequências
das decisões relevantes para a arquitetura do FinTrack.

## Índice

| ADR | Decisão | Status |
| --- | --- | --- |
| [0001](0001-escolha-stack-tecnologia.md) | Escolha da stack tecnológica | Aceita |
| [0002](0002-adotar-monorepo.md) | Adoção da estrutura monorepo | Proposta |
| [0003](0003-configurar-ambiente-local.md) | Ambiente de desenvolvimento local | Proposta |
| [0004](0004-adotar-maven.md) | Ferramenta de build do back-end: Maven | Aceita |
| [0005](0005-representacao-monetaria.md) | Representação monetária de despesas | Aceita |
| [0006](0006-migracoes-com-flyway.md) | Migrações Flyway e validação do schema | Aceita |
| [0007](0007-contrato-http-de-despesas.md) | Contrato HTTP de despesas | Aceita |
| [0010](0010-receitas-e-resultado-mensal.md) | Tabela própria de receitas, migração aditiva e resultado mensal consistente | Aceita |

## Quando criar um ADR

Crie um ADR quando uma decisão tiver impacto relevante na estrutura,
manutenção, integração ou operação do sistema. Exemplos incluem
tecnologias, organização dos componentes, persistência, representação
monetária, autenticação e contratos de comunicação.

Ajustes locais de implementação não precisam necessariamente de um ADR.

## Convenção de nomes

Utilize numeração sequencial e um título descritivo:
`NNNN-titulo-da-decisao.md`. Não reutilize números anteriores.

## Estrutura dos documentos

Cada ADR deve apresentar status e data, contexto, critérios de decisão,
alternativas, decisão, justificativa, consequências e riscos e referências
quando necessárias.

## Estados possíveis

- **Proposta:** decisão em avaliação.
- **Aceita:** decisão aprovada para orientar o projeto.
- **Rejeitada:** proposta avaliada e não adotada.
- **Substituída:** decisão anterior substituída por outro ADR.

## Manutenção do histórico

Quando uma decisão aceita precisar mudar, crie outro ADR que referencie
a decisão anterior e atualize o índice após a aprovação. Preserve o histórico
das decisões substituídas. Correções editoriais não alteram a decisão original.
