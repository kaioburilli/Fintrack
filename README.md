# FinTrack

Aplicação de controle de despesas pessoais para mobile e web,
com Flutter, Java/Spring Boot e PostgreSQL.

## Estado atual

O repositório contém cadastro, listagem e filtro de despesas por período:

- Back-end Spring Boot com POST e GET em `/api/v1/expenses`, DTOs e validações
  do contrato aprovado, persistência JPA/PostgreSQL e valores monetários exatos.
- Migração Flyway para a tabela `expenses` e Hibernate com `ddl-auto=validate`.
- Saúde em `/actuator/health`, sem detalhes internos públicos.
- Front-end Flutter com formulário, listagem e filtro aplicado explicitamente,
  estados de carregamento, vazio geral/por período, erro e proteção contra respostas atrasadas.
- PostgreSQL local executado pelo Docker Compose.

O Flutter cadastra e lista despesas pela API; sua execução local está documentada em [frontend/README.md](frontend/README.md).
Autenticação, edição, exclusão e resumo mensal permanecem fora desta
entrega. A execução é local, de perfil único e somente com dados fictícios.

## Escopo planejado do MVP

- Cadastro manual de despesas.
- Listagem e filtro por período.
- Resumo mensal de gastos.
- Acesso pelas plataformas mobile e web.

O FinTrack registra informações de despesas. Não realiza pagamentos,
transferências ou movimentações financeiras.

## Stack

| Camada | Tecnologia |
| --- | --- |
| Front-end mobile e web | Flutter e Dart |
| Back-end | Java e Spring Boot |
| Banco de dados | PostgreSQL |

## Versões do bootstrap

| Componente | Versão configurada ou utilizada |
| --- | --- |
| Java / javac | Temurin 21.0.13.1 usado na verificação, com alvo Java 21. |
| Spring Boot | 4.2.1 |
| Maven e Maven Wrapper | Maven 3.10.2, Maven Wrapper 3.3.4 |
| Flutter | 3.47.9, canal stable |
| Dart | 3.13.7 |
| Docker | 29.10.2 |
| Docker Compose | 5.8.1 |
| Imagem PostgreSQL | `postgres:18` |

## Organização do repositório

| Local | Responsabilidade |
| --- | --- |
| `backend/` | Aplicação Spring Boot, configuração e testes. |
| `frontend/` | Aplicação Flutter, Android, web e testes de widget. |
| `docs/` | Requisitos, documentação e decisões arquiteturais. |
| `specs/` | Especificações e planos por funcionalidade, quando criados. |
| `.github/workflows/` | Integração contínua, quando configurada. |
| `AGENTS.md` | Instruções de desenvolvimento e comandos do projeto. |

## Desenvolvimento

Cada funcionalidade seguirá as etapas de especificação do comportamento,
critérios de aceitação, planejamento técnico, implementação incremental,
testes e revisão. Requisitos e decisões ficam no mesmo histórico do código.

## Documentação

- [Requisitos do produto — PRD](docs/prd.md)
- [Índice de decisões arquiteturais — ADRs](docs/adr/README.md)
- [ADR-0001 — Stack tecnológica](docs/adr/0001-escolha-stack-tecnologia.md)
- [ADR-0002 — Monorepo](docs/adr/0002-adotar-monorepo.md)
- [ADR-0004 — Maven](docs/adr/0004-adotar-maven.md)
- [ADR-0005 — Representação monetária](docs/adr/0005-representacao-monetaria.md)
- [ADR-0006 — Migrações Flyway](docs/adr/0006-migracoes-com-flyway.md)
- [ADR-0007 — Contrato HTTP](docs/adr/0007-contrato-http-de-despesas.md)
- [Especificação de despesas](specs/001-despesas/spec.md) e [OpenAPI](specs/001-despesas/contracts/openapi.yaml)
- [Filtro por período](specs/002-filtro-periodo/spec.md), [OpenAPI 002](specs/002-filtro-periodo/contracts/openapi.yaml) e [ADR-0008](docs/adr/0008-filtro-periodo-no-get-de-despesas.md)
- [Instruções de desenvolvimento](AGENTS.md)

## Execução local

### Pré-requisitos

- Git.
- Docker Desktop em execução, com containers Linux e Docker Compose.
- JDK 21 para o back-end.
- Flutter no canal stable para o front-end.
- Android Studio ou dispositivo Android conectado para validar Android.

### Banco de dados

Na raiz do repositório, crie `.env` a partir do exemplo somente se ainda
não houver um arquivo local:

```powershell
Copy-Item -LiteralPath .env.example -Destination .env
```

Configure uma senha local em `.env`. O arquivo é ignorado pelo Git e não deve
ser versionado. Valide a configuração e inicie o PostgreSQL:

```powershell
docker compose config --quiet
docker compose up -d --wait
docker compose ps
```

O mapeamento padrão publica o banco somente em `127.0.0.1:15433`.
Se `POSTGRES_PORT` estiver configurada em `.env`, o Compose usa esse valor.
O volume nomeado `postgres_data` é preservado por `docker compose down`.

Com os valores de exemplo, a conexão `psql` pode ser verificada assim:

```powershell
docker compose exec postgres psql -U fintrack -d fintrack -c "SELECT 1;"
```

Para logs e encerramento preservando os dados:

```powershell
docker compose logs --tail 50 postgres
docker compose down
```

### Back-end

Por padrão, o Spring Boot usa `127.0.0.1:8080` (`http://localhost:8080`).
Ao iniciar, Flyway aplica as migrações pendentes e Hibernate valida o schema.
A primeira migração cria `expenses`; não recria o volume nem remove dados.
Limpeza pelo Flyway e baseline automático permanecem desabilitados. Um schema
preexistente sem histórico deve ser analisado antes de qualquer ajuste manual.

No PowerShell, selecione o JDK 21 antes de chamar o Maven Wrapper. Neste
ambiente, o JDK extraído está neste caminho. Ajuste-o se a instalação estiver
em outra pasta:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
javac -version
```

O Spring Boot não carrega automaticamente o `.env` usado pelo Docker Compose.
O trecho abaixo importa suas variáveis para o processo PowerShell atual sem
exibir os valores e permite ao Spring Boot conectar-se ao mesmo PostgreSQL:

```powershell
$postgres = @{}
Get-Content .env | ForEach-Object {
    if ($_ -match '^(POSTGRES_DB|POSTGRES_USER|POSTGRES_PASSWORD|POSTGRES_PORT)=(.*)$') {
        $postgres[$matches[1]] = $matches[2]
    }
}
$env:POSTGRES_DB = $postgres.POSTGRES_DB
$env:POSTGRES_USER = $postgres.POSTGRES_USER
$env:POSTGRES_PASSWORD = $postgres.POSTGRES_PASSWORD
$env:POSTGRES_PORT = $postgres.POSTGRES_PORT
Set-Location backend
.\mvnw.cmd spring-boot:run
```

Em outro terminal, consulte o endpoint público de saúde:

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
```

No Actuator, somente `/actuator/health` fica exposto por HTTP. A resposta não
inclui detalhes internos; a saúde agrega a conexão com o banco.

Para cadastrar um exemplo fictício e consultar a coleção em outro terminal:

```powershell
$expenseExample = @{
    description = 'Almoco ficticio'
    category = 'ALIMENTACAO'
    amount = '35.90'
    expenseDate = '2026-12-19'
} | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/v1/expenses -ContentType 'application/json; charset=utf-8' -Body $expenseExample
Invoke-RestMethod http://localhost:8080/api/v1/expenses
Invoke-RestMethod 'http://localhost:8080/api/v1/expenses?startDate=2026-11-01&endDate=2026-11-30'
```

POST retorna 201 após persistir. GET retorna `items`, inclusive vazio, por data
decrescente e UUID crescente. A API recebe dinheiro como string decimal e data
como `YYYY-MM-DD`; rejeita futuro usando `America/Sao_Paulo`. Consulte o
[contrato](specs/001-despesas/contracts/openapi.yaml) para regras e erros.
O [contrato de filtro](specs/002-filtro-periodo/contracts/openapi.yaml) estende
somente o GET: `startDate` e `endDate` são ambos ausentes ou ambos presentes,
em `YYYY-MM-DD`, com limites inclusivos e início menor ou igual ao fim.
Consulta aceita futuro; parâmetros inválidos retornam 400 no formato existente.
Não há autenticação nesta demonstração. CORS permite `http://localhost:3000`,
sem credenciais; essa configuração não autoriza publicação ou dados reais.

Para build e testes automatizados:

```powershell
Set-Location backend
.\mvnw.cmd verify
```

Os testes de API, migração, persistência e saúde usam PostgreSQL isolado em
Testcontainers e não acessam `.env` ou o banco de desenvolvimento. Docker deve
estar em execução. Os testes também verificam os limites das regras,
preservação de centavos, ordenação e reinício do serviço sem perder registros.
As evidências e parcelas ainda pendentes estão em
[tasks.md](specs/001-despesas/tasks.md).

### Front-end

```powershell
Set-Location frontend
flutter pub get
dart format --output=none --set-exit-if-changed lib test
flutter analyze
flutter test
flutter build web
```

Versione `frontend/pubspec.lock` para manter as versões resolvidas das
dependências. Os diretórios `frontend/build/` e `frontend/.dart_tool/`
contêm arquivos gerados e permanecem ignorados pelo Git.

Para executar e conferir no navegador:

```powershell
flutter run -d web-server --web-hostname localhost --web-port 3000 --dart-define=API_BASE_URL=http://localhost:8080
```

Abra `http://localhost:3000` no navegador. A porta 8080 fica reservada ao
Spring Boot. Para Android, consulte os destinos
disponíveis com `flutter devices` e inicie com `flutter run -d <device-id>`.

Na listagem, preencha Data inicial e Data final em `DD/MM/AAAA` e clique
em Filtrar. Editar os campos não consulta nem muda o período aplicado.
Atualizar/Tentar novamente e a recarga após cadastro mantêm esse período.
Limpar filtro apaga datas/erros e consulta a coleção completa. Na recuperação
de cadastro sem confirmação, Consultar histórico antes de reenviar consulta
tudo e limpa o filtro somente após sucesso.

## Próximas etapas

- Validar os fluxos implementados com API real em Android e web.
- Validar a experiência integrada em Android e web e registrar a matriz de demonstração.
- Especificar resumo mensal, preservando as decisões ainda abertas no PRD.

## Estado da validação

Em 2026-12-21, `Maven verify` passou com 177 testes, sem falhas ou ignorados,
usando PostgreSQL isolado via Testcontainers. Formatação Dart e
`flutter analyze` passaram; `flutter test` passou com 45 testes e
`flutter build web` gerou `build/web`.
Resultados e alcance da validação real estão no
[relatório 002](specs/002-filtro-periodo/validation.md) e em
[tasks.md](specs/002-filtro-periodo/tasks.md).

A web real foi verificada parcialmente no Edge com API/PostgreSQL locais.
Falta completar os fluxos reais de aplicar/limpar, vazio, cadastro com filtro
e layout estreito. Android permanece bloqueado por ausência de dispositivo
ou emulador. Testes controlados e build não substituem aceite multiplataforma.
O [relatório 001](specs/001-despesas/validation.md) preserva o histórico anterior.
