# ADR-0003 — Configurar ambiente de desenvolvimento local

| Campo | Valor |
| --- | --- |
| Status | Proposta |
| Data | 2026-12-16 |
| Documentos relacionados | [ADR-0001](0001-escolha-stack-tecnologia.md) e [ADR-0002](0002-adotar-monorepo.md) |

## Contexto

O FinTrack utiliza Flutter, Java/Spring Boot e PostgreSQL.

Precisamos preparar um ambiente local que facilite
a execução, a depuração e a persistência de dados,
com instruções compartilhadas no repositório.

As aplicações serão inicializadas em uma etapa posterior.

## Critérios de decisão

- Facilidade de configuração no ambiente de desenvolvimento.
- Redução de diferenças na instalação do banco de dados.
- Persistência dos dados entre execuções.
- Compatibilidade com depuração pelo editor.
- Separação entre configurações locais e arquivos versionados.

## Alternativas consideradas

### Todas as ferramentas e serviços instalados diretamente

Simplifica o acesso direto aos processos, mas exige configurar
e manter uma instalação local independente do PostgreSQL.

### Banco no Docker e aplicações no computador

Padroniza a execução do banco e permite utilizar as ferramentas
de desenvolvimento e depuração de Java e Flutter diretamente.

Exige Docker disponível, além dos SDKs locais.

### Banco e aplicações em containers

Centraliza mais componentes no Docker, mas adiciona configuração
de build, depuração e integração com dispositivos e emuladores.

Essa complexidade não é necessária para a primeira etapa.

## Decisão

Adotar inicialmente:

- PostgreSQL 18 em container da imagem oficial.
- Docker Compose para configuração e execução do banco.
- Volume nomeado para persistência dos dados.
- Porta do banco publicada somente em 127.0.0.1.
- JDK 21 instalado no computador.
- Flutter no canal stable, com o Dart fornecido pelo SDK.
- Aplicações executadas localmente durante o desenvolvimento.
- `.env` para valores locais, sem versionamento.
- `.env.example` para documentar as variáveis necessárias.
- `.editorconfig` para convenções básicas de edição.
- `.gitignore` para excluir configurações locais e arquivos gerados.

As versões exatas dos SDKs utilizados e as dependências
das aplicações serão registradas durante sua inicialização.

A tag `postgres:18` permite atualizações da versão principal.
Ela não garante reprodução da mesma imagem em todos os momentos.

## Consequências

### Benefícios

- Banco configurado por arquivos versionados.
- Menor dependência de uma instalação manual do PostgreSQL.
- Facilidade para iniciar e interromper o serviço.
- Dados preservados ao recriar containers.
- Depuração local das aplicações pelo editor.

### Custos

- Necessidade de manter o Docker em execução.
- Consumo de recursos pelo serviço de containers.
- Necessidade de instalar e manter os SDKs de Java e Flutter.
- Possibilidade de diferenças entre versões locais dos SDKs.

## Limites

Esta configuração atende ao desenvolvimento local.

A inicialização do Spring Boot e Flutter, a definição das
dependências de aplicação e a integração contínua serão
realizadas em etapas posteriores.

O volume Docker oferece persistência, mas não substitui backup.

## Revisão

Reavaliar a abordagem caso a equipe necessite de um ambiente
mais rigidamente reproduzível ou de execução das aplicações
em containers.