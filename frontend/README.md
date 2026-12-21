# Flutter — FinTrack

Interface de cadastro, listagem e filtro por período, ligada à API definida em
[OpenAPI](../specs/001-despesas/contracts/openapi.yaml). Tema Material 3
preservado; estado local com StatefulWidget e cliente HTTP injetável.
O [OpenAPI 002](../specs/002-filtro-periodo/contracts/openapi.yaml) amplia o GET
com `startDate`/`endDate`. Preencha ambas as datas em `DD/MM/AAAA` e clique
em Filtrar para enviá-las como `YYYY-MM-DD`. Atualizar/repetir e a recarga após
cadastro mantêm o período aplicado; Limpar filtro sempre consulta tudo.
Editar datas sem Filtrar não muda a consulta. Carregamento/erro ocultam os
resultados anteriores; há mensagens distintas para coleção e período vazios.
Recuperar POST incerto consulta todo o histórico e limpa o filtro só no sucesso.

Inicie PostgreSQL e back-end conforme o [README da raiz](../README.md).
Use dados fictícios. O cliente não repete POST automaticamente após falha:
consulte o histórico antes de decidir por novo envio. Datas futuras são
validadas pelo servidor com referência em America/Sao_Paulo.

## Web

Em frontend/:

```powershell
flutter pub get
flutter run -d web-server --web-hostname localhost --web-port 3000 --dart-define=API_BASE_URL=http://localhost:8080
```

Abra http://localhost:3000. O back-end permite exatamente essa origem em
CORS, GET/POST e Content-Type/Accept, sem credenciais. Não abra a aplicação
por 127.0.0.1 nem use outra porta sem revisar explicitamente a origem permitida.
A porta 8080 continua reservada ao Spring Boot.

## Android (debug local)

O localhost do Android é o próprio aparelho/emulador. Para alcançar o serviço
que escuta no loopback do computador, conecte o dispositivo por adb e configure
encaminhamento reverso antes de iniciar:

```powershell
flutter devices
adb devices
adb -s <serial-adb> reverse tcp:8080 tcp:8080
flutter run -d <device-id> --dart-define=API_BASE_URL=http://127.0.0.1:8080
```

O encaminhamento torna a porta 8080 do dispositivo um acesso à porta 8080
do computador. Repita ao reconectar o dispositivo. Para removê-lo:

```powershell
adb -s <serial-adb> reverse --remove tcp:8080
```

HTTP sem TLS está habilitado apenas no manifesto debug. O encaminhamento
permite manter a API em 127.0.0.1 no computador; não requer publicar o serviço
na rede. O endereço especial 10.0.2.2 só se aplica ao emulador Android padrão
e não substitui automaticamente a configuração de bind do servidor. O fluxo
recomendado acima usa adb reverse tanto no emulador quanto no dispositivo USB.

## Verificação

```powershell
dart format --output=none --set-exit-if-changed lib test
flutter analyze
flutter test
flutter build web --dart-define=API_BASE_URL=http://localhost:8080
```

A URL é configurada em tempo de build, não dinamicamente após publicar os
arquivos. O valor padrão é http://localhost:8080; nos comandos de execução,
forneça explicitamente API_BASE_URL. Testes usam MockClient, sem rede ou banco.

## Estado da validação

Em 2026-12-21, formatação e análise passaram sem problemas, os 45 testes
de cliente/widgets passaram e o build web foi gerado. A cobertura inclui
cadastro, filtros, erros, POST incerto, concorrência e viewport 360 × 800.
Consulte o [relatório 002](../specs/002-filtro-periodo/validation.md).
Web real parcialmente verificada no Edge; faltam os demais fluxos reais e
layout estreito no navegador. Android não executado por ausência de aparelho
ou AVD. O [relatório 001](../specs/001-despesas/validation.md) preserva o histórico.
MockClient e widgets não são evidência de execução em Android/API real.
