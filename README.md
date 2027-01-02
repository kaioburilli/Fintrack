# FinTrack

[![CI — main](https://github.com/kaioburilli/Fintrack/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/kaioburilli/Fintrack/actions/workflows/ci.yml?query=branch%3Amain)

O FinTrack é uma aplicação de controle financeiro pessoal para registrar
receitas recebidas e despesas, consultar o histórico e acompanhar o resultado
de cada mês. A interface mobile e web usa **Flutter e Dart**, com API em
**Java/Spring Boot** e persistência em **PostgreSQL**.

## Funcionalidades disponíveis

- **Receitas e despesas:** cadastro manual e histórico de lançamentos em reais.
- **Filtros por período:** datas inicial e final inclusivas, com filtros próprios
  nas abas Despesas e Receitas.
- **Resumo financeiro mensal:** entradas, saídas e resultado (receitas menos
  despesas), com seleção de mês e ano independente dos filtros das listas.
- **Edição de lançamentos:** alteração explícita de descrição, categoria, valor
  e data, com cancelamento e tratamento de conflitos entre clientes.

O resultado mensal pode ser positivo, negativo ou zero; não representa saldo
bancário. A demonstração é **local, de perfil único e com dados fictícios**,
sem autenticação ou publicação para uso real. O aceite multiplataforma segue
parcial: há testes integrados no emulador, mas a inspeção visual Android,
o teclado virtual e a validação em aparelho físico ainda têm pendências.
Consulte as [evidências 005](specs/005-receitas-e-resultado-mensal/validation.md)
e [006](specs/006-edicao-lancamentos/validation.md) para o alcance de cada validação.
A retomada de manutenção de 02/01/2027, com o cenário automatizado de edição
100,00 → 10,00 e os limites atuais da demonstração, está registrada no
[relatório 007](specs/007-manutencao-e-demonstracao/validation.md).

## Aparência

![FinTrack na web: resumo de dezembro de 2026 com entradas de R$ 100,00, saídas de R$ 35,90 e resultado positivo de R$ 64,10, acima da aba Receitas e dos filtros.](specs/005-receitas-e-resultado-mensal/evidence/web-01-confirmacao.jpg)

*Captura da demonstração web do recorte 005, com dados fictícios, após confirmar
uma receita. Evidência histórica do resumo financeiro; não representa o aceite
visual Android nem a edição acrescentada no recorte 006.*

Para experimentar, siga a [demonstração rápida no Windows](#demonstração-rápida-no-windows).
O [guia Android local](frontend/README.md#android-debug-local) detalha a conexão
do emulador ou aparelho à mesma API.

## Demonstração rápida no Windows

Com Git, JDK 21, Docker Desktop Linux com Compose, PowerShell 5.1 e Flutter
stable 3.47.9 no PATH, prepare o arquivo local e execute na raiz:

```powershell
if (!(Test-Path .env)) { Copy-Item .env.example .env }
# Configure a senha local antes de iniciar o banco pela primeira vez.
powershell -NoProfile -ExecutionPolicy RemoteSigned -File scripts/check-environment.ps1
docker compose config --quiet
docker compose up -d --wait
powershell -NoProfile -ExecutionPolicy RemoteSigned -File scripts/run-backend.ps1
```

Em outro terminal na raiz, confira a saúde da API e inicie o cliente.

```powershell
Invoke-RestMethod http://localhost:8080/actuator/health
powershell -NoProfile -ExecutionPolicy RemoteSigned -File scripts/run-web.ps1
```

Abra [FinTrack local](http://localhost:3000). O parâmetro RemoteSigned vale
para o processo iniciado. O script do servidor aceita as quatro chaves de
`.env.example` em linhas únicas UTF-8 no formato NOME=valor literal, sem
aspas, comentários na linha ou interpolação. Mantenha os mesmos valores do
volume já inicializado. A [execução manual](#execução-local) inclui os
comandos de teste. Se o Flutter falhar ao substituir `build/flutter_assets`
no Windows, pare a execução Flutter do projeto e renomeie somente essa pasta
gerada antes de repetir. Evite builds simultâneos na mesma pasta.

Para encerrar use q no Flutter, Ctrl+C na API e `docker compose stop` na
raiz. O volume conserva os registros.

## Edição de receitas e despesas

Cada item tem a ação **Editar**. O formulário consulta o registro atual no
servidor e permite alterar descrição, categoria, valor e data. Use **Salvar
alterações** para persistir ou **Cancelar** para descartar o rascunho antes do
envio. Sem salvamento automático; identidade e tipo são preservados.

Após confirmação, a lista do tipo e o resumo são consultados novamente com
os períodos aplicados. Se a data sair do filtro, o item deixa de aparecer;
filtros e mês são mantidos. Falha posterior de consulta mantém a confirmação.

Em conflito, o rascunho é preservado e o envio fica bloqueado. **Carregar
versão atual** pede confirmação antes de substituí-lo. Após timeout ou perda
de resposta, não há reenvio automático: consulte e revise os dados antes de
uma nova gravação explícita. Cancelar não reverte uma escrita já enviada.

GET/PUT `/api/v1/expenses/{id}` e `/api/v1/incomes/{id}` usam ETag/If-Match,
sem campos novos nas respostas antigas. Versão ausente retorna 428 e conflito
412. PUT não cria registro ausente. V3 acrescenta version às duas tabelas sem
editar V1/V2. CORS mantém localhost:3000 e permite PUT/If-Match nas rotas
individuais, com ETag exposto. Veja a
[validação 006](specs/006-edicao-lancamentos/validation.md).

## Integração contínua

O [workflow](.github/workflows/ci.yml) define push em main, PR para main e
disparo manual. Dois jobs Linux independentes executam Maven Wrapper verify
com JDK 21 e PostgreSQL Testcontainers, e Flutter 3.47.9 com lock obrigatório,
formatação, análise, testes e build web. Relatórios Surefire XML e Flutter
JSON ficam disponíveis por sete dias quando gerados. Cada job tem 20 minutos.
O [run 52053646112](https://github.com/kaioburilli/Fintrack/actions/runs/52053646112)
terminou com sucesso no commit `3257035d04072d86ed71c5b64d3f2f3a412f9b80`.
Na consulta de 02/01/2027, a execução mais recente da branch `main`,
[run 53197713902](https://github.com/kaioburilli/Fintrack/actions/runs/53197713902),
também terminou com sucesso, no commit `14c5fa791b2301ea146de78fd7541de9ed6538d6`.
Cada execução comprova somente o commit indicado, não alterações posteriores
ou ainda locais. O badge no início acompanha dinamicamente o workflow da `main`.
Consulte o
[relatório de consolidação](specs/004-consolidacao-mvp/validation.md)
para os resultados locais e o roteiro Android.

## Estado atual

O repositório contém cadastro, listagem e filtro por período de despesas e
receitas, além do resumo financeiro mensal:

- Back-end Spring Boot com POST e GET em `/api/v1/expenses`, DTOs e validações
  do contrato aprovado, persistência JPA/PostgreSQL e valores monetários exatos.
- Back-end com `GET /api/v1/expenses/summary`, agregação mensal no PostgreSQL
  por data civil e valores decimais exatos, verificada com PostgreSQL e web real.
- Migração Flyway para a tabela `expenses` e Hibernate com `ddl-auto=validate`.
- Migração aditiva `V2__create_incomes.sql`, sem alteração da V1 ou dos registros
  de despesas. `POST /api/v1/incomes` cadastra receitas recebidas e
  `GET /api/v1/incomes` lista todas ou usa o par inclusivo `startDate`/`endDate`.
- `GET /api/v1/financial-summary?year=2026&month=12` retorna `incomeTotal`,
  `expenseTotal` e `balance` como strings decimais exatas. Duas somas escalares
  na mesma instrução PostgreSQL compartilham um snapshot; resultado pode ser
  negativo e não representa saldo disponível ou bancário.
- Saúde em `/actuator/health`, sem detalhes internos públicos.
- Front-end Flutter com formulário, listagem, filtro e resumo mensal com
  seleção explícita e estados de consulta independentes, incluindo proteção
  contra respostas atrasadas.
- PostgreSQL local executado pelo Docker Compose.

O Flutter cadastra, lista e edita receitas e despesas pela API; sua execução local está documentada em [frontend/README.md](frontend/README.md).
As abas Despesas e Receitas mantêm filtros e estados próprios. Uma única
seção mensal apresenta entradas, saídas e resultado com indicação textual
de positivo, negativo ou zero. Os filtros não alteram o mês do resumo.
O [recorte 005](specs/005-receitas-e-resultado-mensal/spec.md) e o
[ADR-0010](docs/adr/0010-receitas-e-resultado-mensal.md) foram aprovados em
2026-12-26; evidências e limitações estão em
[validation.md](specs/005-receitas-e-resultado-mensal/validation.md).
O [recorte 006](specs/006-edicao-lancamentos/spec.md), aprovado em 2026-12-28,
acrescenta edição de receitas e despesas. Autenticação e exclusão continuam
fora do escopo. Resultados e limites estão na
[validação 006](specs/006-edicao-lancamentos/validation.md).
A execução é local, de perfil único e somente com dados fictícios.

## Escopo planejado do MVP

- Cadastro manual de despesas.
- Listagem e filtro por período.
- Resumo mensal de gastos.
- Evolução 005 aprovada: receitas efetivamente recebidas e resultado financeiro mensal.
- Evolução 006 aprovada: edição explícita de receitas e despesas com controle de versão.
- Acesso pelas plataformas mobile e web.

O FinTrack registra informações de receitas e despesas. Não realiza pagamentos,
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
- [Resumo mensal](specs/003-resumo-mensal/spec.md), [OpenAPI 003](specs/003-resumo-mensal/contracts/openapi.yaml) e [ADR-0009](docs/adr/0009-resumo-mensal-de-despesas.md)
- [Manutenção em quatro entregas — apresentação, Flutter, Java e demonstração](specs/007-manutencao-e-demonstracao/spec.md)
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
if (!(Test-Path .env)) { Copy-Item -LiteralPath .env.example -Destination .env }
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
Invoke-RestMethod 'http://localhost:8080/api/v1/expenses/summary?year=2026&month=12'
```

POST retorna 201 após persistir. GET retorna `items`, inclusive vazio, por data
decrescente e UUID crescente. A API recebe dinheiro como string decimal e data
como `YYYY-MM-DD`; rejeita futuro usando `America/Sao_Paulo`. Consulte o
[contrato](specs/001-despesas/contracts/openapi.yaml) para regras e erros.
O [contrato de filtro](specs/002-filtro-periodo/contracts/openapi.yaml) estende
somente o GET: `startDate` e `endDate` são ambos ausentes ou ambos presentes,
em `YYYY-MM-DD`, com limites inclusivos e início menor ou igual ao fim.
Consulta aceita futuro; parâmetros inválidos retornam 400 no formato existente.
O [contrato de resumo 003](specs/003-resumo-mensal/contracts/openapi.yaml)
exige `year` em AAAA (0001–9999) e `month` de 1 a 12 sem zero inicial.
Retorna ano, mês, `totalAmount` como string de duas casas e `currency: BRL`.
Mês vazio retorna `0.00`; a soma independe do filtro da listagem.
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

O resumo mensal inicia com o mês e ano do relógio local. Escolha Mês e Ano
(quatro dígitos) e acione Consultar resumo. O período exibido identifica a
consulta aplicada. Atualizar resumo e Tentar novamente repetem esse período;
Filtrar, Limpar filtro e Atualizar despesas afetam a listagem. Após cadastro
confirmado, ambas as consultas são atualizadas independentemente, preservando
a confirmação. O total é apresentado em BRL com duas casas, inclusive
R$ 0,00 para mês vazio; falhas apresentam mensagem e nova tentativa.

## Próximas etapas

- Completar a matriz de acessibilidade, teclado e dispositivos após a
  validação cruzada entre o emulador Android 17 e o Chrome.
- Concluir o aceite multiplataforma e os cenários manuais pendentes dos
  recortes 001–003, conforme o [relatório 003](specs/003-resumo-mensal/validation.md).

## Estado da validação

Em 2026-12-21, `Maven verify` passou com 177 testes, sem falhas ou ignorados,
usando PostgreSQL isolado via Testcontainers. Formatação Dart e
`flutter analyze` passaram; `flutter test` passou com 45 testes e
`flutter build web` gerou `build/web`.
Resultados e alcance da validação real estão no
[relatório 002](specs/002-filtro-periodo/validation.md) e em
[tasks.md](specs/002-filtro-periodo/tasks.md).

Na revisão de 2026-12-21 a web real foi verificada parcialmente no Edge.
Os fluxos pendentes do filtro foram executados na retomada de 2026-12-23.
O [relatório 001](specs/001-despesas/validation.md) preserva o histórico anterior.

Na retomada de 2026-12-23, Docker/WSL voltaram a funcionar. `Maven verify`
passou com **214 testes**, incluindo PostgreSQL Testcontainers isolado.
Formatação, análise Dart, **69 testes Flutter** e build web passaram.

**Web:** Chrome 159.0.8154.113, em navegador de teste isolado contra API e
PostgreSQL locais, confirmou cadastro, listagem/filtro, resumo exato de
R$ 0,30 e R$ 1999999999,98, recarga, persistência/reinício, validações,
falhas reais de comunicação e recuperação, inclusive falhas após 201 e
perda da resposta após gravação, teclado e layout desktop/360 × 800. Os
sete cadastros fictícios identificados foram preservados, assim como o
registro anterior e a migração V1. A conferência final do PostgreSQL
confirmou oito registros. Os servidores temporários de API e web foram
encerrados e o banco do Compose permaneceu saudável.

**Android em 25/12/2026.** O emulador Android 17 e o Chrome trocaram
cadastros nos dois sentidos e recuperaram o histórico e o resumo após
reinício da API. O aceite completo segue parcial. Veja o
[relatório 004](specs/004-consolidacao-mvp/validation.md).
