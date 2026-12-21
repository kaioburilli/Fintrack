# ADR-0006 — Migrações com Flyway e validação do schema pelo Hibernate

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-20 |
| Aprovação | Adoção de Flyway com suporte PostgreSQL e ddl-auto=validate solicitada pelo responsável pelo produto. |
| Referências | [ADR-0001](0001-escolha-stack-tecnologia.md), [ADR-0004](0004-adotar-maven.md), [plano](../../specs/001-despesas/plan.md) |

## Contexto e critérios

O bootstrap usa Spring Boot 4.2.1, Spring Data JPA e PostgreSQL, com
ddl-auto=none e sem tabelas de domínio. A primeira funcionalidade precisa
evoluir esse banco de maneira reproduzível, preservar dados existentes e
detectar incompatibilidades entre entidades e estrutura.

O mecanismo deve ter histórico revisável, integrar-se ao Maven/Boot existentes
e executar os mesmos scripts em desenvolvimento e no PostgreSQL isolado
dos testes, sem recriação de volumes ou geração automática de DDL pelo ORM.

## Alternativas

| Alternativa | Avaliação |
| --- | --- |
| Flyway com SQL versionado | Histórico e validação de migrações; mantém os recursos e restrições do PostgreSQL explícitos em SQL. |
| Liquibase | Atende à necessidade e oferece formatos declarativos adicionais, sem benefício necessário para esta primeira tabela. |
| Hibernate ddl-auto=update/create | Não substitui o histórico revisável de migrações; create pode destruir dados e update não documenta a evolução aprovada. |
| SQL aplicado manualmente | Exige controle externo de ordem e execução, aumentando a possibilidade de divergência entre ambientes. |

## Decisão e justificativa

Usar spring-boot-starter-flyway e flyway-database-postgresql, sem fixar versões
independentes do gerenciamento de dependências do Spring Boot 4.2.1. O BOM
existente resolve Flyway 12.11.0. Somente flyway-core não substitui a integração
modular do Boot nem o módulo de suporte ao PostgreSQL.

Manter migrações em backend/src/main/resources/db/migration/. A primeira é
V1__create_expenses.sql, com tabela, restrições e índice de ordenação. Ela
não contém DROP, TRUNCATE, dados de demonstração ou recriação de schema/volume.

Flyway aplica migrações antes da inicialização JPA. Após configurar essa
integração, usar **spring.jpa.hibernate.ddl-auto=validate**, conforme a
instrução aprovada em 2026-12-20, substituindo o none do bootstrap e da proposta
inicial do plano. Hibernate verifica o mapeamento, sem criar ou alterar tabelas.

Manter clean-disabled=true e baseline-on-migrate=false. Se houver um schema
preexistente sem histórico, interromper e avaliar sua estrutura; não apagar
dados nem adotar automaticamente um baseline que poderia pular V1. Não
utilizar schema.sql/data.sql como mecanismo concorrente de inicialização.

## Consequências, riscos e revisão

Uma falha de migração ou incompatibilidade do mapeamento impede a
inicialização, tornando o problema visível. Scripts aplicados devem permanecer
imutáveis; alterações futuras serão novas versões, sem editar o histórico.

Testcontainers verifica migração em banco vazio, restrições, segunda
inicialização sem reaplicação e preservação de registros após reiniciar o
serviço com o mesmo PostgreSQL. Os testes nunca acessam .env ou o banco do
Compose. O volume de desenvolvimento permanece preservado.

Hibernate validate não verifica todos os CHECKs ou índices; esses itens
também precisam de testes no PostgreSQL. Flyway não substitui backups ou uma
política futura de implantação. Revisar a estratégia se surgirem necessidades
de migração de produção, múltiplos schemas ou alterações de grande volume.

## Referência técnica

[Spring Boot — Database Initialization](https://docs.spring.io/spring-boot/how-to/data-initialization.html)
descreve o uso de Flyway como mecanismo de migração e a integração com JPA.
