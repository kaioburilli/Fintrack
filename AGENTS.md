# Instruções de desenvolvimento — FinTrack

Para executar a demonstração siga o [guia rápido](README.md).
Finalize o servidor Flutter antes de gerar o build na mesma pasta.
Registre separadamente evidências de widgets, integração web e Android.

## Contexto

O FinTrack é uma aplicação de controle de despesas pessoais
para mobile e web.

Stack definida:
- Flutter e Dart no front-end.
- Java e Spring Boot no back-end.
- PostgreSQL como banco de dados.

O desenvolvimento segue Spec-Driven Development.

## Documentos de referência

Consulte os documentos pertinentes à tarefa:

- `docs/prd.md`: objetivos, escopo e requisitos do produto.
- `docs/adr/README.md`: índice das decisões arquiteturais.
- ADRs aceitos: decisões técnicas aplicáveis.
- `specs/`: especificações, planos e tarefas das funcionalidades,
  quando disponíveis.

Não trate decisões em aberto no PRD ou ADRs propostos
como decisões aprovadas.

## Organização

- `backend/`: aplicação Spring Boot.
- `frontend/`: aplicação Flutter para mobile e web.
- `docs/`: documentação e decisões arquiteturais.
- `specs/`: especificações por funcionalidade.
- `.github/workflows/`: integração contínua.

Crie os diretórios quando houver conteúdo correspondente.

## Execução das tarefas

- Mantenha as alterações relacionadas ao objetivo solicitado.
- Preserve alterações existentes que não pertençam à tarefa.
- Reutilize os padrões e componentes existentes quando adequados.
- Evite abstrações e dependências sem necessidade demonstrada.
- Respeite as decisões arquiteturais aceitas.
- Esclareça ambiguidades que alterem comportamento ou escopo
  antes de implementar a parte afetada.

## Requisitos e decisões

- Relacione mudanças de comportamento aos requisitos
  e critérios de aceitação aplicáveis.
- Atualize a documentação quando houver mudança aprovada
  no comportamento ou na arquitetura.
- Registre decisões arquiteturais relevantes em ADRs.
- Preserve o histórico de decisões substituídas.
- Não modifique requisitos apenas para acomodar
  uma implementação divergente.

## Validação

- Para alterações de documentação, confira caminhos,
  links relativos e consistência entre os arquivos.
- Para alterações de código, execute as verificações
  pertinentes à mudança.
- Adicione ou ajuste testes quando houver mudança
  de comportamento.
- Marque tarefas como concluídas somente após verificar
  seus critérios de aceitação.
- Informe verificações não executadas e seus motivos.

## Comandos dos componentes

### Back-end

Por padrão, o Spring Boot usa a porta 8080 (`http://localhost:8080`).

Requer JDK 21 e Docker em execução. O Maven Wrapper 3.3.4 fixa Maven 3.10.2.

No PowerShell, selecione o JDK 21 na sessão antes de usar o Maven Wrapper.
Neste ambiente, o JDK extraído está neste caminho. Ajuste-o se necessário:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
javac -version
```

Para verificar e iniciar a aplicação:

```powershell
Set-Location backend
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
```

Os testes de integração usam PostgreSQL isolado por Testcontainers;
nunca configure os testes para acessar o banco de desenvolvimento.
Eles requerem Docker em execução.

Para executar localmente contra o PostgreSQL do Compose, forneça
as variáveis ao processo Spring Boot no PowerShell. O Spring Boot
não carrega automaticamente o `.env` da raiz:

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

Esse trecho importa as variáveis para o processo PowerShell atual,
sem exibir seus valores. Use outro terminal para consultar
`http://localhost:8080/actuator/health`.

### Front-end

```powershell
Set-Location frontend
flutter pub get
dart format --output=none --set-exit-if-changed lib test
flutter analyze
flutter test
flutter build web
```

Para executar a aplicação web, use `flutter run -d web-server --web-port 3000`
e abra `http://localhost:3000`. A porta 8080 fica reservada ao Spring Boot.
Para Android, consulte `flutter devices`
e execute `flutter run -d <device-id>` em um emulador ou dispositivo conectado.

O bootstrap foi gerado com Spring Boot 4.2.1, Java 21 como versão-alvo,
Flutter stable 3.47.9 e Dart 3.13.7. O ambiente também precisa ter
Docker Compose para o banco e os testes de integração.

## Dados e configuração

- Utilize dados fictícios no desenvolvimento.
- Mantenha credenciais fora do repositório.
- Utilize valores de exemplo nos arquivos de configuração
  destinados ao versionamento.

## Git

- Versione `frontend/pubspec.lock`; mantenha `.env`, builds e caches ignorados.
- Crie commits e realize pushes somente quando solicitado.
- Agrupe alterações em unidades lógicas de trabalho.
- Utilize mensagens curtas e descritivas, em inglês.
- Siga o formato `tipo: descrição`.
- Utilize `docs`, `chore`, `feat`, `fix`, `test` ou `refactor`,
  conforme a natureza da alteração.

## Comunicação

Explique o resultado em português, informando:

- O que mudou.
- Como foi verificado.
- Quais pendências afetam a entrega.

## Ambiente local

O PostgreSQL é executado pelo Docker Compose na raiz.

- Validar configuração: `docker compose config --quiet`.
- Iniciar banco: `docker compose up -d --wait`.
- Consultar estado: `docker compose ps`.
- Consultar logs: `docker compose logs --tail 50 postgres`.
- Encerrar preservando os dados: `docker compose down`.

O `.env` contém configurações locais e não deve ser versionado.
O `.env.example` documenta as variáveis necessárias.
