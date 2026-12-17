# FinTrack

Aplicação de controle de despesas pessoais para mobile e web,
com Flutter, Java/Spring Boot e PostgreSQL.

## Sobre o projeto

O FinTrack permitirá registrar despesas, consultar o histórico
de gastos, filtrar registros por período e acompanhar o total
de despesas de um mês.

O projeto é desenvolvido como parte de um portfólio de engenharia
de software full stack, utilizando Spec-Driven Development
e agentes de desenvolvimento com supervisão humana.

## Estado atual

O projeto está na fase de definição de requisitos e arquitetura.

A implementação do back-end e do front-end ainda não foi iniciada.
As funcionalidades abaixo representam o escopo planejado do MVP.

## Funcionalidades do MVP

- Cadastro manual de despesas.
- Listagem de despesas.
- Filtro por período.
- Resumo mensal de gastos.
- Acesso por aplicativo mobile e navegador.

O FinTrack registra informações sobre despesas.
Não realiza pagamentos, transferências ou movimentações financeiras.

## Stack definida

| Camada | Tecnologia |
| --- | --- |
| Front-end mobile e web | Flutter e Dart |
| Back-end | Java e Spring Boot |
| Banco de dados | PostgreSQL |

As justificativas e alternativas estão documentadas no
[ADR-0001](docs/adr/0001-escolha-stack-tecnologia.md).

## Organização do repositório

O projeto adotará um monorepo.

| Local | Responsabilidade |
| --- | --- |
| `backend/` | Aplicação Java/Spring Boot. |
| `frontend/` | Aplicação Flutter para mobile e web. |
| `docs/` | Requisitos, documentação e decisões arquiteturais. |
| `specs/` | Especificações, planos e tarefas por funcionalidade. |
| `.github/workflows/` | Fluxos de integração contínua, quando configurados. |
| `AGENTS.md` | Instruções para agentes de desenvolvimento. |

Os diretórios de implementação serão adicionados conforme
os componentes forem inicializados.

A decisão está descrita no
[ADR-0002](docs/adr/0002-adotar-monorepo.md).

## Processo de desenvolvimento

Cada funcionalidade seguirá estas etapas:

1. Especificação do comportamento esperado.
2. Esclarecimento de requisitos e critérios de aceitação.
3. Planejamento técnico.
4. Divisão em tarefas.
5. Implementação incremental.
6. Testes e revisão.

Requisitos, decisões e código serão mantidos no mesmo
histórico de versionamento.

## Documentação

- [Requisitos do produto — PRD](docs/prd.md)
- [Índice de decisões arquiteturais — ADRs](docs/adr/README.md)
- [Instruções para agentes](AGENTS.md)

## Execução local

O ambiente de desenvolvimento ainda será configurado.

Os pré-requisitos, versões e comandos de execução serão
documentados após a inicialização das aplicações.

## Próximas etapas

- Padronizar o ambiente de desenvolvimento.
- Inicializar o back-end Spring Boot.
- Inicializar o front-end Flutter.
- Especificar e implementar a primeira funcionalidade.