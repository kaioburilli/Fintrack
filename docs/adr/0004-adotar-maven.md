# ADR-0004 — Adotar Maven no back-end

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-18 |
| Documentos relacionados | [ADR-0001 — Stack](0001-escolha-stack-tecnologia.md) e [PRD](../prd.md) |

## Contexto

O FinTrack utiliza Java e Spring Boot no back-end. O bootstrap precisa
de uma ferramenta de build que funcione em um repositório novo, ofereça
dependências de teste e não dependa de uma instalação global do Maven.

O projeto define Java 21 e Spring Boot 4.2.1. A escolha precisa permitir
compilar, testar e executar a aplicação por comandos reproduzíveis.

## Critérios de decisão

- Compatibilidade com Java 21 e Spring Boot.
- Suporte a testes automatizados e integração com Testcontainers.
- Execução reproduzível em diferentes máquinas por wrapper.
- Baixa complexidade para uma aplicação inicialmente pequena.
- Facilidade de leitura e manutenção das dependências do projeto.

## Alternativas consideradas

| Alternativa | Avaliação |
| --- | --- |
| **Maven com Maven Wrapper** | Usa `pom.xml` declarativo e comandos conhecidos no ecossistema Spring. O wrapper fixa a versão do Maven por projeto e permite executar `mvnw` sem instalar Maven globalmente. |
| Gradle com Groovy DSL | Integra-se bem ao ecossistema Java e oferece builds flexíveis. A DSL e a configuração de tarefas acrescentam conceitos que não são necessários para este bootstrap. |
| Gradle com Kotlin DSL | Oferece tipagem e edição assistida na configuração. Mantém a flexibilidade de Gradle, mas introduz uma DSL adicional sem benefício necessário para o escopo atual. |

## Decisão

Adotar Maven com Maven Wrapper para o back-end. O projeto utiliza o wrapper
gerado pelo Spring Initializr e fixa Maven 3.10.2 em
`backend/.mvn/wrapper/maven-wrapper.properties`.

O `pom.xml` fixa Spring Boot 4.2.1 e define Java 21 como versão-alvo.
Os comandos locais utilizam `mvnw.cmd` no Windows e `./mvnw` em sistemas Unix.

## Justificativa

Maven atende aos requisitos de build, dependências, empacotamento e testes
da aplicação com uma configuração declarativa pequena. É uma opção
amplamente documentada no ecossistema Spring e simplifica a execução
por meio do wrapper, mesmo em computadores sem Maven global.

Gradle também seria tecnicamente adequado. Para a aplicação inicial,
sua flexibilidade e as DSLs não justificam uma configuração adicional.

## Consequências e riscos

### Benefícios

- Versão do Maven vinculada ao projeto pelo wrapper.
- Mesmos comandos de build e teste para os colaboradores.
- Configuração direta das dependências Spring e Testcontainers.

### Custos

- A primeira execução do wrapper pode baixar a distribuição Maven.
- Java 21 continua sendo um pré-requisito local.
- O formato XML do Maven pode exigir mais linhas que uma configuração Gradle.
- Os testes de integração precisam de Docker para iniciar PostgreSQL isolado.

## Limites e revisão

Esta decisão define a ferramenta de build do back-end. Não define a estrutura
de módulos, a integração contínua nem a estratégia de implantação.

Reavaliar a escolha se o build passar a exigir uma configuração que torne
Gradle materialmente mais simples ou adequada ao projeto.

## Referências

- [Spring Initializr](https://start.spring.io/)
- [Requisitos do Spring Boot](https://docs.spring.io/spring-boot/system-requirements.html)
- [Maven Wrapper](https://maven.apache.org/wrapper/)
