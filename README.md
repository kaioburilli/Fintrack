# FinTrack

Aplicação de controle de despesas pessoais para mobile e web,
com Flutter, Java/Spring Boot e PostgreSQL.

## Estado atual

O repositório contém o bootstrap das aplicações:

- Back-end Spring Boot com conexão PostgreSQL por variáveis de ambiente,
  persistência JPA sem criação automática de tabelas e saúde em `/actuator/health`.
- Front-end Flutter com tela inicial estática para Android e web.
- PostgreSQL local executado pelo Docker Compose.

Esta etapa ainda não implementa cadastro, autenticação, dashboard financeiro,
despesas ou comunicação entre o front-end e a API.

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

Por padrão, o Spring Boot usa a porta 8080 (`http://localhost:8080`).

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

Somente `/actuator/health` fica exposto por HTTP. A resposta pública não inclui
detalhes internos; a saúde agrega a conexão com o banco.

Para build e testes automatizados:

```powershell
Set-Location backend
.\mvnw.cmd verify
```

O teste de inicialização usa PostgreSQL isolado em Testcontainers e não acessa
o banco de desenvolvimento. Docker deve estar em execução.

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
flutter run -d web-server --web-port 3000
```

Abra `http://localhost:3000` no navegador. A porta 8080 fica reservada ao
Spring Boot. Para Android, consulte os destinos
disponíveis com `flutter devices` e inicie com `flutter run -d <device-id>`.

## Próximas etapas

- Especificar a primeira funcionalidade do MVP e seus critérios de aceitação.
- Implementar funcionalidades somente após esclarecer os requisitos aplicáveis.
