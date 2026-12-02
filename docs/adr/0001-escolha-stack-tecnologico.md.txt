# ADR-0001 — Escolha da stack tecnológica

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-01 |
| Requisito de referência | [PRD — FinTrack](../prd.md) |

## 1. Contexto

O FinTrack será uma aplicação full stack de controle de despesas pessoais, disponível tanto como aplicativo mobile quanto pelo navegador. O MVP contempla o cadastro de despesas, a consulta do histórico, a filtragem por período e o resumo mensal.

As duas plataformas devem oferecer as mesmas funcionalidades essenciais e consultar um conjunto de dados comum. O sistema também precisa preservar a precisão dos valores monetários e persistir os registros de maneira consistente.

O projeto será desenvolvido incrementalmente, com recursos limitados de uma equipe individual e o objetivo educacional de aplicar competências de engenharia de software relevantes para ambientes corporativos e financeiros.

A escolha da stack deve equilibrar os requisitos do produto, a manutenção e a aprendizagem, sem criar complexidade desnecessária.

## 2. Critérios de decisão

1. **Multiplataforma:** atender às experiências mobile e web, favorecendo o compartilhamento de código quando apropriado (RF-005 e RNF-001).
2. **Manutenibilidade:** manter componentes com responsabilidades claras, ecossistemas documentados e possibilidades de evolução incremental.
3. **Consistência e precisão:** oferecer persistência confiável, integridade de dados e representação exata de valores monetários (RNF-002 e RNF-003).
4. **Testabilidade:** permitir validar separadamente as regras de negócio, a persistência, a integração entre componentes e a experiência em cada plataforma.
5. **Viabilidade do MVP:** limitar a duplicação de trabalho e a complexidade operacional para um desenvolvimento individual.
6. **Objetivo educacional:** praticar tecnologias e conceitos alinhados à formação full stack e ao interesse profissional por sistemas corporativos e financeiros.

## 3. Alternativas consideradas

### 3.1 Front-end

| Alternativa | Avaliação |
| --- | --- |
| **Flutter + Dart** | Uma base de desenvolvimento para mobile e web, com possibilidade de compartilhar componentes visuais e lógica de apresentação. Requer atenção às particularidades de cada plataforma. |
| React + React Native | Alternativa viável, com ecossistema JavaScript/TypeScript e potencial de compartilhamento de lógica. Exigiria definir a estratégia de reutilização entre as interfaces web e mobile e avaliar a compatibilidade dos componentes. |
| Desenvolvimento nativo mobile + front-end web separado | Ofereceria maior especialização por plataforma, mas aumentaria o número de implementações e o esforço de manutenção para o escopo atual. |

### 3.2 Back-end

| Alternativa | Avaliação |
| --- | --- |
| **Java + Spring Boot** | Oferece uma base estruturada para serviços, configuração, integração com persistência e testes, além de estar alinhada ao objetivo de aprendizagem de Java no projeto. |
| C# + ASP.NET Core | Alternativa madura para aplicações corporativas, com recursos adequados aos requisitos. Não foi priorizada porque o objetivo deste projeto é desenvolver competências no ecossistema Java. |
| Node.js + NestJS | Alternativa viável para APIs estruturadas em TypeScript, com potencial de desenvolvimento rápido. Não foi priorizada pelo mesmo objetivo de aprofundar Java e Spring. |

### 3.3 Banco de dados

| Alternativa | Avaliação |
| --- | --- |
| **PostgreSQL** | Banco relacional cliente-servidor, com transações, restrições de integridade e tipos de precisão decimal adequados ao domínio de despesas. |
| MySQL | Banco relacional também capaz de atender ao MVP. Não foi priorizado porque o PostgreSQL atende aos critérios e corresponde à tecnologia que se pretende aprofundar neste projeto. |
| SQLite | Solução relacional embarcada e de configuração simples, viável inclusive em determinados serviços. O FinTrack prioriza desde o início a experiência com um banco cliente-servidor independente, em vez de uma solução embarcada. |

## 4. Decisão

Adotar a seguinte stack tecnológica para o FinTrack:

| Camada | Linguagem / tecnologia | Responsabilidade |
| --- | --- | --- |
| Front-end mobile e web | Dart / Flutter | Interface, interação com o usuário e comunicação com o back-end. |
| Back-end | Java / Spring Boot | API compartilhada, regras de negócio, validação e acesso à persistência. |
| Banco de dados | PostgreSQL | Armazenamento persistente, integridade relacional e transações. |

O front-end mobile e o front-end web serão gerados a partir da mesma base Flutter, compartilhando código sempre que adequado. Os dois clientes utilizarão a mesma API do back-end. Somente o back-end realizará operações diretamente no banco de dados.

```mermaid
flowchart TD
    M["Flutter Mobile"] --> A["API Java / Spring Boot"]
    W["Flutter Web"] --> A
    A --> P[("PostgreSQL")]
```

O diagrama representa a arquitetura de alto nível decorrente da escolha da stack, não uma decisão sobre implantação, autenticação ou organização interna dos componentes.

## 5. Justificativa

### Flutter e Dart

O requisito central é oferecer o FinTrack em mobile e web. Flutter permite direcionar uma mesma base de código para essas plataformas, o que reduz a necessidade de manter interfaces inteiramente independentes.

O modelo de aplicação interativa do FinTrack, com formulários, histórico e dashboard financeiro, é compatível com o foco do Flutter Web.

Compartilhar o código não significa que todos os componentes devam ser idênticos. O projeto deverá adaptar a navegação e o layout aos dispositivos e testar cada plataforma separadamente. Essa escolha também não estabelece Flutter como solução obrigatória para eventuais páginas públicas predominantemente textuais.

### Java e Spring Boot

A escolha de Java e Spring Boot permite centralizar o comportamento do sistema em um serviço independentemente do dispositivo utilizado.

O ecossistema Spring oferece recursos para configuração, desenvolvimento de serviços e integração com componentes de infraestrutura.

Além dos requisitos técnicos, a stack corresponde ao objetivo de formação full stack com Java. Isso justifica a preferência sobre outras alternativas igualmente capazes; a decisão não pressupõe que Spring Boot seja universalmente superior.

### PostgreSQL

O domínio de despesas possui dados estruturados que se beneficiam de restrições de integridade e transações. PostgreSQL oferece esses mecanismos e tipos de precisão decimal, como `NUMERIC`, apropriados para valores monetários.

Utilizar PostgreSQL permite praticar modelagem relacional e administração básica de um banco cliente-servidor.

A seleção do tipo numérico, da precisão, da escala e da política de validação e arredondamento será detalhada em um ADR específico de representação monetária; este ADR não substitui essa decisão.

## 6. Consequências e riscos

### Benefícios esperados

- Maior reaproveitamento de código entre os clientes mobile e web.
- Uma única fonte de regras de negócio e de acesso aos dados.
- Base adequada para testes de interface, serviço e persistência.
- Suporte à consistência dos registros e à precisão requerida pelo domínio.
- Experiência prática em desenvolvimento full stack com tecnologias complementares.

### Custos e mitigações

| Consequência ou risco | Mitigação prevista |
| --- | --- |
| Flutter Web e mobile podem exigir adaptações próprias de interface, integrações e comportamento. | Definir a matriz de plataformas e validar os fluxos essenciais em cada uma. |
| Java/Spring introduz uma curva de aprendizagem e convenções de projeto adicionais. | Implementar funcionalidades em etapas pequenas e documentar as convenções relevantes. |
| PostgreSQL exige configuração e operação de um serviço de banco de dados. | Padronizar o ambiente de desenvolvimento e os procedimentos de configuração em ADR posterior. |
| O funcionamento das duas interfaces depende da disponibilidade do serviço compartilhado. | Prever estados de carregamento e erro; a eventual sincronização offline permanece fora do MVP. |
| A tecnologia, por si só, não garante precisão financeira, segurança ou desempenho. | Definir regras de representação monetária, requisitos de segurança e testes verificáveis em decisões e especificações posteriores. |

## 7. Limites e revisão da decisão

Este ADR não define versões de SDKs e dependências, sistema de build, monorepo, estratégia de implantação, autenticação, contratos da API, ferramentas de migração ou organização interna dos componentes.

Esses aspectos serão especificados separadamente, conforme o roadmap de arquitetura e as necessidades das funcionalidades.

A escolha deverá ser reavaliada se os requisitos multiplataforma mudarem, se houver incompatibilidades relevantes nas plataformas-alvo ou se as restrições de recursos e manutenção se tornarem incompatíveis com o MVP.

Caso a decisão seja substituída, registrar um novo ADR, referenciando este e atualizando seu status, para preservar o histórico arquitetural.

## 8. Referências técnicas

1. Flutter — [Web support for Flutter](https://docs.flutter.dev/platform-integration/web).
2. Spring — [Spring Boot](https://spring.io/projects/spring-boot).
3. PostgreSQL — [Numeric Types](https://www.postgresql.org/docs/current/datatype-numeric.html).
4. PostgreSQL — [Transactions](https://www.postgresql.org/docs/current/tutorial-transactions.html).
5. PostgreSQL — [Constraints](https://www.postgresql.org/docs/current/ddl-constraints.html).