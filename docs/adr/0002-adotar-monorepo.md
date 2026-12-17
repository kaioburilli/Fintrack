# ADR-0002 — Adotar estrutura monorepo

| Campo | Valor |
| --- | --- |
| Status | Proposta |
| Data | 2026-12-11 |
| Documentos relacionados | [PRD](../prd.md) e [ADR-0001](0001-escolha-stack-tecnologia.md) |

## 1. Contexto

O FinTrack terá um front-end Flutter para mobile e web,
um back-end Java/Spring Boot e documentação de produto
e arquitetura.

As funcionalidades exigirão alterações coordenadas
entre requisitos, contratos de comunicação, interface
e regras de negócio.

O desenvolvimento inicial será realizado individualmente,
com apoio de agentes de desenvolvimento.

Precisamos organizar os componentes de forma que facilite
a navegação, a revisão e a rastreabilidade das alterações,
mantendo suas responsabilidades separadas.

## 2. Critérios de decisão

- Facilidade de manutenção por um desenvolvedor individual.
- Rastreabilidade entre documentação e implementação.
- Facilidade para coordenar mudanças entre front-end e back-end.
- Contexto acessível aos agentes de desenvolvimento.
- Baixa complexidade administrativa no estágio inicial.
- Possibilidade de builds e entregas independentes por componente.

## 3. Alternativas consideradas

### Repositórios separados

Manter front-end, back-end e documentação em repositórios
distintos.

Benefícios:
- Permissões e ciclos de manutenção separados.
- Histórico específico de cada componente.

Custos:
- Maior esforço para coordenar alterações relacionadas.
- Necessidade de consultar múltiplos repositórios.
- Referências entre requisitos e código ficam distribuídas.

### Monorepo

Manter os componentes e a documentação em um único
repositório Git.

Benefícios:
- Alterações relacionadas podem ser revisadas em conjunto.
- Documentação e implementação compartilham o histórico.
- Menor esforço administrativo para o desenvolvimento inicial.

Custos:
- Exige convenções claras para separar os componentes.
- A automação precisa considerar diferentes ferramentas.
- O histórico contém alterações de diferentes partes do produto.

## 4. Decisão

Adotar um único repositório Git para o FinTrack.

Organização prevista:

| Local | Responsabilidade |
| --- | --- |
| `backend/` | Código, testes e configuração da aplicação Spring Boot. |
| `frontend/` | Código, testes e configuração da aplicação Flutter. |
| `docs/` | Requisitos e documentação do projeto. |
| `docs/adr/` | Histórico das decisões arquiteturais. |
| `specs/` | Especificações, planos e tarefas por funcionalidade. |
| `.github/workflows/` | Fluxos de integração contínua. |
| `README.md` | Apresentação e orientações de entrada no projeto. |
| `AGENTS.md` | Instruções para agentes de desenvolvimento. |

Os diretórios serão adicionados quando houver conteúdo
a ser versionado.

O front-end e o back-end manterão suas próprias dependências,
configurações de build e testes.

## 5. Justificativa

O monorepo atende ao tamanho e à organização inicial
da equipe.

Uma mudança que afete especificação, API e interface poderá
ser avaliada no mesmo contexto, reduzindo a necessidade
de coordenação entre repositórios.

Essa organização também facilita o acesso dos agentes
à documentação relevante e aos componentes afetados.

A escolha busca reduzir o esforço operacional do projeto
sem impedir a evolução independente das aplicações.

## 6. Consequências

### Positivas

- Centralização da documentação e do código.
- Rastreabilidade de mudanças entre os componentes.
- Revisões conjuntas de alterações relacionadas.
- Um único ponto de entrada para novos colaboradores
  e agentes de desenvolvimento.

### Negativas e mitigações

| Consequência | Mitigação |
| --- | --- |
| Crescimento do repositório ao longo do tempo. | Evitar versionar dependências baixadas e artefatos gerados. |
| Convivência entre ferramentas Java e Flutter. | Documentar os comandos e dependências de cada componente. |
| Verificações desnecessárias em componentes não afetados. | Avaliar a seleção de verificações na configuração da CI, preservando testes de integração necessários. |
| Possibilidade de acoplamento entre componentes. | Manter responsabilidades claras e comunicação por contratos definidos. |

## 7. Limites da decisão

O monorepo não exige:

- Uma única aplicação executável.
- Deploy simultâneo do front-end e do back-end.
- Um único sistema de build.
- Adoção de microsserviços ou de monólito modular.

Este ADR não define a ferramenta de build, o ambiente
de desenvolvimento nem a estratégia de implantação.

## 8. Revisão da decisão

Reavaliar a organização se houver necessidade de permissões
distintas por componente, equipes independentes ou custos
de manutenção que justifiquem a separação.

Uma eventual substituição deverá ser documentada em novo ADR,
preservando o histórico desta decisão.