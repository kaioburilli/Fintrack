# Decisões arquiteturais

Este diretório contém os Architecture Decision Records
(ADRs) do FinTrack.

Cada ADR registra uma decisão arquitetural relevante,
o contexto em que foi tomada, as alternativas avaliadas
e suas consequências.

## Índice

| ADR | Decisão | Status |
| --- | --- | --- |
| [0001](0001-escolha-stack-tecnologia.md) | Escolha da stack tecnológica | Aceita |
| [0002](0002-adotar-monorepo.md) | Adoção da estrutura monorepo | Proposta |

## Quando criar um ADR

Criar um ADR quando uma decisão tiver impacto relevante
na estrutura, manutenção, integração ou operação do sistema.

Exemplos:

- Escolha de tecnologias.
- Organização dos componentes.
- Representação de valores monetários.
- Estratégia de persistência.
- Autenticação e autorização.
- Contratos de comunicação.

Ajustes locais de implementação não precisam,
necessariamente, de um ADR.

## Convenção de nomes

Utilizar numeração sequencial e um título descritivo:

`NNNN-titulo-da-decisao.md`

Não reutilizar números de decisões anteriores.

## Estrutura dos documentos

Cada ADR deve apresentar:

- Status e data.
- Contexto.
- Critérios de decisão.
- Alternativas consideradas.
- Decisão.
- Justificativa.
- Consequências e riscos.
- Referências, quando necessárias.

## Estados possíveis

- **Proposta:** decisão em avaliação.
- **Aceita:** decisão aprovada para orientar o projeto.
- **Rejeitada:** proposta avaliada e não adotada.
- **Substituída:** decisão anteriormente aceita,
  substituída por outro ADR.

## Manutenção do histórico

Quando uma decisão aceita precisar mudar:

1. Criar um novo ADR com o contexto atualizado.
2. Referenciar a decisão anterior.
3. Após a aprovação, marcar o ADR anterior como substituído.
4. Atualizar este índice.

Correções editoriais e esclarecimentos podem ser feitos
no documento existente. Mudanças na decisão devem preservar
o histórico e a justificativa original.