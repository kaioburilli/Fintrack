# Validação de consolidação — 24/12/2026

**Web e Android com intercâmbio e persistência verificados. Aceite integrado parcial.**
Referências [critérios](spec.md), [tarefas](tasks.md), [PRD](../../docs/prd.md).
As evidências anteriores de [001](../001-despesas/validation.md),
[002](../002-filtro-periodo/validation.md) e [003](../003-resumo-mensal/validation.md)
servem de histórico. Os resultados abaixo são desta sessão.

## Base e ambiente

Git main em 37634eb. Já existiam modificações em docs/adr/0007, índice dos
ADRs, PRD e tarefas/validações 001 e 002, além de ADRs 0008/0009 sem
rastreamento. Essas edições foram preservadas. A revisão manteve os contratos
001–003, decisões 0001–0009, Flyway V1, regras de negócio e dependências.

Windows 10 19045.6466, PowerShell 5.1, Git 2.56.1, Temurin 21.0.13.1,
Compose 5.8.1, Docker Engine 29.10.2, PostgreSQL 18, Flutter stable 3.47.9,
Dart 3.13.7 e Chrome 159.0.8154.113. API em localhost:8080, Flutter web-server
em localhost:3000. Docker Desktop estava parado e foi iniciado localmente.

## Comandos e resultados

| Execução | Evidência desta sessão |
| --- | --- |
| docker compose config --quiet e docker compose up -d --wait | Configuração válida, serviço saudável no volume existente. |
| backend · .\mvnw.cmd -B verify | BUILD SUCCESS, 214 testes, 0 falhas, 0 erros, 0 ignorados. Testcontainers criou PostgreSQL isolado. Log local backend/target/004.log. |
| frontend · flutter pub get --enforce-lockfile | Resolução aprovada com lockfile preservado. |
| dart format lib test e dart format --output=none --set-exit-if-changed lib test | 9 arquivos, 0 alterações em cada passagem. |
| flutter analyze | Sem problemas. |
| flutter test --concurrency=1 -r expanded | 70 aprovados, inclusive o novo teste de estado da lista. |
| flutter build web | Gerou build/web em 96,3 s. Avisos de Wasm e fonte CupertinoIcons. A demonstração usou flutter run em debug. |
| PowerShell | Parse de três arquivos aprovado. check-environment mostrou versões, run-backend iniciou duas vezes com health UP após reinício e run-web serviu o aplicativo. Logs Flutter locais em frontend/.dart_tool com prefixo 004 e run-web.log. |
| CI | Leitura local via package:yaml do SDK, três eventos, main, contents read e dois jobs com 5 e 8 etapas. Revisão manual dos comandos, tempos e relatórios. Execução Linux no GitHub pendente. |

O workflow segue a [orientação Maven do GitHub](https://docs.github.com/en/actions/tutorials/build-and-test-code/java-with-maven)
e as páginas dos mantenedores de [checkout](https://github.com/actions/checkout/releases/latest),
[setup-java](https://github.com/actions/setup-java/releases/latest),
[upload-artifact](https://github.com/actions/upload-artifact/releases/latest)
e [flutter-action](https://github.com/subosito/flutter-action/releases/latest).
O job Java usa o Docker do runner e o isolamento da suíte. Nenhum job importa
a configuração de demonstração. A validação YAML local não executa as actions.

## Achados e regressões

- A lista inicial exibia apenas um indicador circular enquanto o resumo
  identificava a consulta. A inclusão de “Carregando despesas…” torna a
  operação explícita. O novo teste em widget_test.dart retém o GET da lista,
  conclui o resumo e verifica a transição para lista vazia após resposta.
- Na primeira versão do check-environment, o PowerShell 5.1 expandiu um
  argumento escalar em caracteres. A declaração string[] corrigiu as chamadas
  e a repetição mostrou versões de Git, Java, Docker, Flutter e Dart.
- A política local Restricted impediu a chamada direta. Foi usado
  powershell -NoProfile -ExecutionPolicy RemoteSigned -File para cada script.
  O primeiro flutter run falhou ao substituir build/flutter_assets na pasta
  sincronizada. Renomear esse artefato para flutter_assets_before004 permitiu
  iniciar. A primeira tentativa de navegador expirou durante a inicialização.
- A árvore de acessibilidade de uma lista longa expôs inicialmente uma parte
  dos itens após reload. Uma busca textual global expirou. A conferência por
  GET filtrado após a reabertura e pelo banco confirmou a persistência.
  A inspeção isolada da árvore completa após reload ficou inconclusiva.

## Web real · C1, C2 e parcela de C3/C4

Chrome headless isolado via Playwright com semântica Flutter ativada,
Spring Boot e PostgreSQL Compose locais. O navegador recebeu respostas reais.
A indisponibilidade e a ordem de entrega foram controladas pelo Chrome.
Nenhum corpo de resposta foi fabricado.

1. Em 1280 × 900, abertura com histórico e dezembro de 2026 em R$ 35,90.
   Ano 0000 exibiu “Use 0001–9999.” ao acionar a consulta com Enter.
   Fevereiro de 2025 retornou R$ 0,00. Filtro de 01 a 28/02/2025 vazio.
2. Em 360 × 800, salvar o formulário vazio mostrou a validação de categoria.
   Voltar cancelou. Novo formulário com Alimentação, 28/02/2025, R$ 0,10
   teve POST 201 e exibiu item filtrado e resumo de fevereiro R$ 0,10.
   Limpar filtro trouxe “Todas as despesas”. Foi feita recarga da página.
3. Depois de reiniciar a API, a consulta no navegador de 28/02 a 28/02
   recuperou o item. Fevereiro de 2025 voltou a exibir R$ 0,10. Um SELECT
   confirmou nove linhas, uma desta sessão e soma de fevereiro igual a 0.10.
4. Em 360 × 800, Tab a partir de Ano e Enter consultaram fevereiro de 2024
   com R$ 0,00. Chrome offline gerou ERR_INTERNET_DISCONNECTED no resumo.
   A opção de nova tentativa recuperou o total ao restaurar a rede.
5. O Chrome reteve na etapa de resposta um GET de fevereiro de 2025 já
   respondido com HTTP 200. A consulta de fevereiro de 2024 terminou antes.
   Após liberar a primeira resposta, a tela continuou em 2024 com R$ 0,00.
   A segunda execução registrou oito HTTP 200 e uma falha offline. Marcadores
   PERSISTED, KEYBOARD OK, RECOVERED e RACE PASS em frontend/.dart_tool/004-real.log.
   O log local da segunda execução substituiu o log da primeira.

Único registro adicional preservado no Compose, com campos do 201:

| ID | Descrição | Categoria | Data civil | BRL |
| --- | --- | --- | --- | --- |
| 30a9aea8-b203-4a00-84cc-1cca861ff5c5 | FinTrack 004 web 2401 | ALIMENTACAO | 2025-02-28 | 0.10 |

Os processos temporários de API e web foram encerrados após conferir a
identidade. O PostgreSQL e os dados de demonstração foram preservados.

## Alcance dos critérios

Na revisão final, os 51 destinos relativos do README, AGENTS e documentos
004 foram encontrados em disco. `git diff --check` retornou 0. Os arquivos
novos em scripts, .github e 004 também foram conferidos para espaços finais.

- C1 e RNF-004. A suíte separou carregamento, vazio, erro e sucesso. Widgets
  exercitaram cadastro dentro/fora do filtro, edição, limpeza, falhas após
  confirmação, manutenção dos campos, recuperação incerta sem reenvio,
  lista tardia e resumo A–B–A. A integração desta sessão cobriu os passos
  numerados acima. A abertura com banco totalmente vazio, falha pós-201 e
  resposta perdida após gravação têm cobertura controlada ou histórica.
- C2 e RNF-003. A suíte Java exercitou limites, centavos, agregação no banco,
  meses adjacentes, fevereiro comum e bissexto, dezembro/janeiro e rejeição
  de futuro pelo relógio de America/Sao_Paulo. A suíte Dart cobriu a string
  de total além da precisão inteira JavaScript em viewport estreito.
  A execução real do navegador conferiu R$ 0,10 e zero. O valor extremo
  ficou restrito ao teste controlado.
- C3 e RNF-001/006 parciais. Controles localizados por rótulo, mensagens
  textuais, seleção, campos, rolagem automática do executor e recuperação
  nas larguras indicadas. Teclado cobriu ações do resumo. Faltam percurso
  integral sem mouse, inspeção do indicador de foco em cada controle,
  tecnologia assistiva e formulário com teclado virtual real.
- C4 e RNF-002 parciais. Registro consultado na web após reinício da API.
  RNF-005 e CA-012 limitam esta execução a dados fictícios locais.
- C5 parcial. Scripts e verificações locais exercitados. A execução no
  GitHub requer publicação posterior. PRD §10 continua aberto por RF-005,
  CA-007, parcelas de CA-008/010 e decisões de produto já registradas.

## Android e web em 25 de dezembro de 2026

**C4, CA-007 e CA-008 verificados na matriz abaixo. C3 e CA-010 parciais.**
Esta execução acrescenta evidências de integração aos testes de widget de
24/12. Os comandos de teste das suítes anteriores não foram repetidos.

- Windows 10, AVD Medium_Phone_API_37.0, Android 17 API 37 Google Play
  x86_64, 1080 × 2400, 420 dpi, emulador 37.3.10.0 com WHPX, sem janela.
  Chrome headless 159.0.8154.113, 1280 × 900, build web local de 004 servido
  pelo jwebserver em localhost:3000. Spring Boot e PostgreSQL Compose reais.
- Na raiz, `docker compose up -d --wait` e `scripts/run-backend.ps1`.
  Em frontend, `flutter build apk --debug --dart-define=API_BASE_URL=http://127.0.0.1:8080`
  gerou `build/app/outputs/flutter-apk/app-debug.apk` em 674,2 s. Gradle instalou
  NDK 28.2.13676358, plataforma 36 e CMake 3.22.1 com as licenças existentes.
  APK 1.0.0+1, target 36. Instalação via adb install bem-sucedida.
- O primeiro boot levou cerca de 350 s. Após um aviso de demora da interface
  do sistema, selecionei aguardar. A inicialização terminou e o ADB reconheceu
  emulator-5554. Usei `adb -s emulator-5554 reverse tcp:8080 tcp:8080`.
  HTTP local ficou restrito ao debug. Os comandos de toque e digitação e a
  leitura da árvore UIAutomator exercitaram o aplicativo instalado.

### Integração real com despesas fictícias

O resumo de março de 2025 começou em R$ 0,00. Foram acrescentadas e
preservadas duas despesas fictícias de Alimentação, verificadas por GET e
SELECT no PostgreSQL após reinício do serviço.

| Origem e descrição | Data | Valor | ID |
| --- | --- | --- | --- |
| FT004 Android 2512 | 01/03/2025 | R$ 0,10 | 5888c713-39d8-4c99-96f9-cfa2560f213e |
| FT004 Web 2512 | 31/03/2025 | R$ 0,20 | ceedea48-4f0a-4708-bc84-0faf537cf8b5 |

1. Android abriu com lista completa e dezembro/2026 em R$ 35,90. O envio
   vazio mostrou erros textuais de descrição, categoria, valor e data.
   Preenchi o formulário com teclado virtual e entradas via ADB. As mensagens
   de obrigatoriedade permaneceram até a nova validação. Salvar confirmou
   sucesso e preservou dezembro. A consulta de março/2025 mostrou R$ 0,10.
2. No Chrome, filtrar 01 a 31/03 recuperou o cadastro Android. O resumo de
   março exibiu R$ 0,10. O cadastro web recebeu 201 e atualizou para R$ 0,30.
   No Android, aplicar o período e atualizar o resumo trouxe ambos os itens,
   mais recente primeiro, com as duas datas-limite e R$ 0,30.
3. Com a API interrompida, atualizar o resumo exibiu erro textual e ação
   de recuperação. O filtro e ambos os itens continuaram disponíveis.
   Após reiniciar Spring Boot no mesmo banco e conferir health UP, a ação
   de nova tentativa restaurou R$ 0,30. Reabrir o Chrome e consultar o mês
   recuperou as duas despesas e o total sem repetir o POST.
4. Encerrei o aplicativo Android e abri um novo processo. A primeira leitura
   da interface expirou durante a transição. Uma captura nova confirmou o
   retorno a dezembro e R$ 35,90. Reaplicar março e o filtro recuperou as
   duas despesas e R$ 0,30. Limpar o filtro trouxe a lista completa mantendo
   o resumo de março. Outubro de 2026 exibiu R$ 1999999999,98. Nenhum erro
   de overflow ou exceção Flutter apareceu nas amostras de log consultadas.

Logs locais ignorados em `frontend/.dart_tool/` com nomes `004-apk.log`,
`004-android-emu.log`, `004-cross.log` e `004-reopen.log`. O último contém
`WEB REOPENED BOTH 0.30`. Os dados de UI e SELECT foram conferidos na sessão.
Removi o encaminhamento e encerrei o AVD, API e servidor web temporários.
O serviço postgres foi parado preservando o volume e os dados.

O recorte comprova intercâmbio nas duas direções e persistência na matriz
exercitada. Continuam pendentes o percurso completo por teclado na web,
tecnologia assistiva, revisão visual com teclado aberto, validação em
aparelho físico e os demais cenários específicos de 001–003. O aceite do
MVP continua parcial. Nenhum contrato ou código de aplicação foi alterado.

## Histórico de 24/12/2026 e roteiro de repetição

flutter devices encontrou Windows, Chrome e Edge. flutter emulators indicou
ausência de fontes para emulador. Nenhum fluxo Android executado.

1. Iniciar o banco e API pelo [README](../../README.md). Com aparelho ou
   AVD de teste, executar flutter devices e adb devices. Seguir o
   [guia Android debug](../../frontend/README.md#android-debug-local)
   com adb -s SERIAL reverse tcp:8080 tcp:8080 e API_BASE_URL=http://127.0.0.1:8080.
2. Registrar modelo, versão, largura e teclado. Cadastrar “004 Android A”
   em 01/03/2025 com R$ 0,10 e conferir na web com filtro do dia. Cadastrar
   “004 Web B” em 31/03/2025 por R$ 0,20. Atualizar Android e conferir a
   variação de R$ 0,30 sobre o total inicial de março nos dois clientes.
3. Testar teclado aberto, erros, retry, filtros, cancelamento e recarga.
   Reiniciar a API, reabrir ambos, conferir IDs, datas e resumo. Registrar
   evidências e remover o encaminhamento conforme o guia. Manter T15 de
   002/003 aberta até concluir os cenários próprios.
