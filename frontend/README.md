# Flutter — FinTrack

Interface de cadastro, listagem, filtro por período e resumo financeiro mensal, ligada à API definida em
[OpenAPI](../specs/001-despesas/contracts/openapi.yaml). Tema Material 3
preservado; estado local com StatefulWidget e cliente HTTP injetável.
O [OpenAPI 002](../specs/002-filtro-periodo/contracts/openapi.yaml) amplia o GET
com `startDate`/`endDate`. Preencha ambas as datas em `DD/MM/AAAA` e clique
em Filtrar para enviá-las como `YYYY-MM-DD`. Atualizar/repetir e a recarga após
cadastro mantêm o período aplicado; Limpar filtro sempre consulta tudo.
Editar datas sem Filtrar não muda a consulta. Carregamento/erro ocultam os
resultados anteriores; há mensagens distintas para coleção e período vazios.
Recuperar POST incerto consulta todo o histórico e limpa o filtro só no sucesso.

O [OpenAPI 003](../specs/003-resumo-mensal/contracts/openapi.yaml) preserva
`GET /api/v1/expenses/summary`. A interface evoluiu para o
[OpenAPI 005](../specs/005-receitas-e-resultado-mensal/contracts/openapi.yaml),
com `GET /api/v1/financial-summary`, ano de quatro dígitos e mês de 1 a 12.
Na abertura, a tela consulta o mês atual do relógio local. Escolha Mês e Ano
(`AAAA`, de 0001 a 9999) e clique em Consultar resumo para aplicar outro
período, inclusive futuro. O mês e ano exibidos identificam o período
aplicado. Atualizar resumo ou Tentar novamente repetem essa mesma consulta,
mesmo que os controles estejam em edição.

Despesas e Receitas têm formulários, filtros e estados próprios preservados
ao trocar de aba. Receita é dinheiro já recebido; sua data usa o mesmo hoje
do servidor e o formulário aceita valor com vírgula ou ponto sem milhares.
Há apenas um seletor mensal para as duas abas. O resumo tem estado independente
dos filtros das listagens. Após cadastro confirmado, a listagem afetada e o
resumo atualizam suas seleções aplicadas; a falha de um
mantém a confirmação e apresenta sua própria ação de recuperação. As respostas
atrasadas são descartadas por geração de consulta. `incomeTotal`, `expenseTotal`
e `balance` são strings decimais validadas, exibidas com vírgula e prefixo `R$`,
inclusive totais longos acima do limite individual. A identidade aritmética é
conferida em centavos BigInt; não há cálculo em double. O resultado também é
identificado por texto positivo, negativo ou zero. Mês vazio tem três zeros;
carregamento ou falha ocultam os três valores anteriores.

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
CORS, GET/POST nas coleções e GET/PUT nos registros individuais. Estes aceitam
Content-Type/Accept/If-Match e expõem ETag, sem credenciais. Não abra a aplicação
por 127.0.0.1 nem use outra porta sem revisar explicitamente a origem permitida.
A porta 8080 continua reservada ao Spring Boot.

## Edição

Os formulários existentes atendem cadastro e edição, com títulos e ações
distintos. Editar exige GET individual e ETag válidos antes de habilitar
Salvar alterações. Cancelar não escreve antes do envio. Em conflito ou
resultado incerto, os campos são preservados e o reenvio bloqueado até uma
consulta atual; substituir o rascunho requer confirmação explícita. Filtros
das duas abas e o mês do resumo permanecem independentes.

Testes de cliente e widgets ficam em `test/entry_editing_*_test.dart`.
O teste integrado usa `integration_test` do SDK Flutter, apenas como dependência
de desenvolvimento. Com API/PostgreSQL locais e adb reverse configurados,
execute separadamente das outras verificações:

```powershell
flutter test --concurrency=1
flutter test integration_test/entry_editing_live_test.dart -d <device-id> --dart-define=API_BASE_URL=http://127.0.0.1:8080
```

O teste integrado cria e preserva registros fictícios `Validacao006`.
Não executar em ambiente com dados reais. Cobertura: edição, cancelamento,
conflito, filtro e mudança de mês com API real. Opcionalmente, defina
`LIVE_EXPENSE_ID` e `LIVE_INCOME_ID` para conferir no Android registros
fictícios já alterados pela web, com
`--plain-name="live web changes visible on Android"`.
Comandos e resultados: [validação 006](../specs/006-edicao-lancamentos/validation.md).

No Windows/OneDrive, execute testes, integração e builds em sequência. Se
assets gerados estiverem bloqueados, encerre a execução correspondente e
arquive somente a pasta gerada afetada dentro de `frontend/build` antes de
repetir. Preserve fontes, banco e volume; encerre o servidor Flutter antes
do build web na mesma pasta.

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

A retomada de 02/01/2027 preserva a edição existente e separa os resultados
atuais de cliente/widgets, build web, integração Android e inspeção visual no
[relatório 007](../specs/007-manutencao-e-demonstracao/validation.md).
Build web e teste automatizado no emulador não concluem a demonstração visual
nem substituem teste em aparelho físico.

Recorte 005 aprovado em 2026-12-26: 123 testes Flutter, análise/formatação e
build web passaram. Cadastro/filtro/resumo e erro/recuperação foram observados
na web com API/PostgreSQL reais. O APK novo foi compilado, instalado e iniciado
no emulador API 37 com GETs 200 na API; aceite visual Android e intercâmbio
entre plataformas permanecem parciais por falha de captura da janela.
Ver [evidências 005](../specs/005-receitas-e-resultado-mensal/validation.md).

Em 2026-12-21, formatação e análise passaram sem problemas, os 45 testes
de cliente/widgets passaram e o build web foi gerado. A cobertura inclui
cadastro, filtros, erros, POST incerto, concorrência e viewport 360 × 800.
Consulte o [relatório 002](../specs/002-filtro-periodo/validation.md).
Naquela revisão, a web real foi parcialmente verificada no Edge. O
[relatório 001](../specs/001-despesas/validation.md) preserva o histórico.

Em 2026-12-23, a etapa de resumo mensal passou em `flutter pub get`,
formatação, análise estática, **69 testes** de cliente/widgets e `flutter build web`.
Os cenários incluem seleção de períodos, zero, total superior ao limite
individual, precisão de strings monetárias, falhas, retry, consultas fora
de ordem, independência do filtro, atualização pós-cadastro e teclado.
Na retomada do mesmo dia, a suíte Java completa passou com 214 testes
PostgreSQL/Testcontainers. O Chrome isolado executou o build real contra
API/Compose, confirmando cadastro e atualização do resumo, filtros,
validação local/422 real, recarga e reinício, conexão recusada, retry,
falhas isoladas após 201, recuperação de histórico após perda da resposta
de cadastro, teclado e viewport 360 × 800. Testes de cliente/widgets com MockClient
continuam registrados separadamente das evidências de integração real.
Em 25/12/2026, Android 17 no AVD Medium_Phone_API_37.0 e Chrome validaram
cadastros cruzados, filtro, resumo e persistência contra o mesmo PostgreSQL.
Veja [evidências e limites do aceite](../specs/004-consolidacao-mvp/validation.md).
