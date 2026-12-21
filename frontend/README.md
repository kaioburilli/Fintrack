# Flutter — FinTrack

Interface de cadastro e listagem de despesas, ligada à API definida em
[OpenAPI](../specs/001-despesas/contracts/openapi.yaml). Tema Material 3
preservado; estado local com StatefulWidget e cliente HTTP injetável.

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

Consulte o [relatório de revisão](../specs/001-despesas/validation.md). Na revisão de 2026-12-20,
Flutter passou em formatação/análise, 20 testes controlados e build web.
No Edge real foram verificados campos obrigatórios e falha de comunicação
com campos preservados. Cadastro, listagem e persistência reais continuam
bloqueados pelo motor Docker indisponível. Maven verify atual falhou por
esse motivo. Android não foi executado: nenhum dispositivo ou AVD disponível.
Os testes controlados não são evidência de integração real.
