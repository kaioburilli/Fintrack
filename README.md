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
## Execução local

### Pré-requisitos

- Git.
- Docker Desktop em execução, utilizando containers Linux.
- Docker Compose disponível pelo comando `docker compose`.
- JDK 21 para o desenvolvimento do back-end.
- Flutter no canal stable para o desenvolvimento do front-end.

As aplicações ainda serão inicializadas.
Neste estágio, o ambiente permite executar o PostgreSQL.

### Configuração

Na raiz do repositório, copie o arquivo de exemplo,
caso ainda não exista um `.env`:

```powershell
Copy-Item -LiteralPath .env.example -Destination .env
```

Edite `.env` e configure uma senha local.
Esse arquivo não deve ser versionado.

Valide a configuração sem imprimir seus valores:

```powershell
docker compose config --quiet
```

### Inicialização do banco

```powershell
docker compose up -d --wait
docker compose ps
```

O serviço `postgres` deverá aparecer como saudável.

Com os valores padrão de usuário e banco, execute:

```powershell
docker compose exec postgres psql -U fintrack -d fintrack -c "SELECT 1;"
```

Se tiver alterado usuário ou banco no `.env`,
ajuste os argumentos correspondentes.

### Conexão por ferramentas locais

- Host: `127.0.0.1`
- Porta padrão: `5433`
- Banco: valor de `POSTGRES_DB`
- Usuário: valor de `POSTGRES_USER`
- Senha: valor de `POSTGRES_PASSWORD`

Se a porta estiver ocupada, altere `POSTGRES_PORT`
no `.env` e execute novamente o Compose.

### Logs e encerramento

```powershell
docker compose logs --tail 50 postgres
docker compose down
```

O encerramento preserva o volume nomeado.
A opção `down --volumes` remove os dados do ambiente.

As variáveis de inicialização do PostgreSQL são aplicadas
quando o diretório de dados está vazio. Alterar a senha
no `.env` não modifica automaticamente a senha de um banco
que já foi inicializado.

O `.env` é utilizado pelo Docker Compose.
A configuração do Spring Boot será realizada separadamente
durante a inicialização do back-end.
## Próximas etapas

- Padronizar o ambiente de desenvolvimento.
- Inicializar o back-end Spring Boot.
- Inicializar o front-end Flutter.
- Especificar e implementar a primeira funcionalidade.