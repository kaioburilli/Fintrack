# Validação — Manutenção e demonstração

## Entrega 1 — Apresentação (02/01/2027)

Base local: branch `main`, commit `14c5fa791b2301ea146de78fd7541de9ed6538d6`.
Antes das edições, `git status --short`, `git diff` e `git diff --cached`
não apresentaram alterações. Lidos AGENTS.md, README.md, frontend/README.md,
validações 005/006 e documentos de referência pertinentes.

O README apresenta produto, receitas, despesas, filtros, resumo mensal,
edição e stack antes da configuração. Inclui acesso aos guias web/Android,
limites de demonstração e badge dinâmico de `.github/workflows/ci.yml`
filtrado pela branch `main`. Workflow e código da aplicação não foram alterados.

### Imagem e referências

Inspeção visual de
[web-01-confirmacao.jpg](../005-receitas-e-resultado-mensal/evidence/web-01-confirmacao.jpg)
e [web-edicao-confirmada.png](../006-edicao-lancamentos/web-edicao-confirmada.png).
Escolhida a primeira: mostra dezembro/2026, entradas R$ 100,00, saídas
R$ 35,90, resultado positivo R$ 64,10, aba Receitas e filtros. Reutilizada
sem edição, com texto alternativo, legenda histórica e caminho relativo.
`git ls-files --error-unmatch specs/005-receitas-e-resultado-mensal/evidence/web-01-confirmacao.jpg`
confirmou que já estava versionada.

Os destinos dos ADRs 0008/0009 no README e no índice de ADRs existem e estão
corretos e versionados; não exigiram edição. Conferidos **80 links relativos,
incluindo três âncoras**, em sete documentos: README da raiz, README do frontend,
índice de ADRs e os quatro arquivos deste recorte. Os destinos de imagens
também foram resolvidos a partir do diretório de cada documento.

`git diff --check` passou. Os quatro arquivos novos também passaram em
`git -c core.autocrlf=false diff --no-index --check -- /dev/null <arquivo>`,
sem inclusão no índice. Apenas avisos de conversão LF/CRLF na verificação
padrão; nenhum erro de whitespace. Revisão dos diffs confirmou escopo
exclusivamente documental. **C1 e T01–T04 verificados**; entregas 2–4 pendentes.

### CI consultada no GitHub

| Execução | Branch / commit | Resultado |
| --- | --- | --- |
| [52053646112](https://github.com/kaioburilli/Fintrack/actions/runs/52053646112) | main / `3257035d04072d86ed71c5b64d3f2f3a412f9b80` | completed / success |
| [53197713902](https://github.com/kaioburilli/Fintrack/actions/runs/53197713902) | main / `14c5fa791b2301ea146de78fd7541de9ed6538d6` | completed / success |

A segunda era a execução mais recente da `main` na consulta de 02/01/2027;
foi criada em 01/01/2027 às 20:49:56 UTC e atualizada às 20:51:45 UTC.
Consulta pelo conector GitHub: execução informada e coleção de runs com
`branch=main&per_page=1`; ambas identificam `.github/workflows/ci.yml`.
Esses resultados comprovam somente seus commits. Não validam as alterações
documentais locais desta etapa nem as futuras entregas 2–4.

### Limites e arquivos

Nenhum build, teste da aplicação ou nova demonstração foi executado nesta
entrega exclusivamente documental. Evidências históricas de widgets,
integração web e Android continuam separadas nas validações 005/006.
Permanecem as pendências de inspeção visual Android/teclado virtual,
aparelho físico, matriz oficial de plataformas e demais aceites anteriores.
Não houve alteração de requisitos, decisões abertas, dados ou credenciais.

Arquivos desta etapa: `README.md` e, neste diretório, `spec.md`, `plan.md`,
`tasks.md` e `validation.md`. A imagem já versionada não foi modificada.
Sem commit ou push.

## Entrega 2 — Resumo Flutter (C2)

Data: 02/01/2027. Base `e0f621d1928c54b442d3bb2bbbae79090ca6e7d9`, branch
`main`; status e diffs (working tree e índice) limpos antes das alterações.
Lidos AGENTS.md, documentos 007, guia frontend, especificações 003/005/006,
contrato financeiro 005 (incluindo referência de período ao 003), modelo
FinancialSummary e testes relacionados.

### Responsabilidades e preservação

Extraída a apresentação de `_buildSummary` para
[MonthlyFinancialSummarySection](../../frontend/lib/features/financial/monthly_financial_summary_section.dart),
um StatelessWidget acima das duas abas. O nome distingue a seção do modelo
[FinancialSummary](../../frontend/lib/features/expenses/financial_summary.dart),
que permanece no local atual. A seção recebe estado/dados, chave de formulário,
controller, validador e callbacks; compõe Card/Form, controles e mensagens.

[ExpensesPage](../../frontend/lib/features/expenses/expenses_page.dart) mantém
o estado das consultas, geração/mounted, mês editado, período aplicado,
GlobalKey do formulário, controller de ano e seu dispose, validação, aplicação
e recarga. Cadastro/edição de ambos os tipos continuam acionando a mesma
recarga global. A seção não faz HTTP nem cria estado/controller duplicados.
Modelo, precisão/formatadores, rótulos, chaves, semântica, Wrap, dimensões,
estilos e navegação por teclado foram preservados.

### Cliente e widgets — ambiente controlado

Reaproveitada a suíte integral. Adaptado
[financial_widget_test.dart](../../frontend/test/financial_widget_test.dart)
para verificar seção única e campos mensais ainda não aplicados preservados
durante reconstrução/troca de abas, com recarga usando o período aplicado.
Mantidos testes da página, inclusive os de edição e períodos independentes
em entry_editing_widget_test e summary_widget_test.

Comandos na pasta `frontend`, usando o SDK existente. Os wrappers `.bat`
de `dart format` e `flutter analyze` ficaram sem saída e foram interrompidos.
A invocação direta Flutter inicialmente não abriu o lockfile do SDK devido
às permissões do sandbox; executada com acesso autorizado ao cache:

```powershell
$dartSdk = 'C:\Users\Padre\develop\flutter\bin\cache\dart-sdk\bin\dart.exe'
$flutterTool = 'C:\Users\Padre\develop\flutter\bin\cache\flutter_tools.snapshot'
& $dartSdk format lib/features/expenses/expenses_page.dart lib/features/financial/monthly_financial_summary_section.dart test/financial_widget_test.dart
& $dartSdk format --output=none --set-exit-if-changed lib test integration_test
& $dartSdk $flutterTool analyze
& $dartSdk $flutterTool test --concurrency=1
& $dartSdk $flutterTool build web
```

Formatação: 23 arquivos, zero diferenças na conferência. Analyze: sem problemas
(64,7 s). Suíte: **197 testes aprovados**, em 2 min 52 s, incluindo edição de
ambos os tipos, períodos independentes, sinais/zero, totais longos, falhas,
retry, A–B–A, descarte, layout estreito e teclado. Nenhuma colisão de cache
durante a suíte sequencial. **Build web aprovado**, em 152,0 s, com saída em
`frontend/build/web` (ignorada). Wasm dry run passou; houve aviso não impeditivo
de família CupertinoIcons ausente, já registrado nas validações anteriores,
e redução da fonte MaterialIcons por tree shaking.
Processos Dart inspecionados: somente ferramentas do editor/daemon, sem
servidor Flutter ativo; verificações executadas em sequência.

Conferidos 21 links relativos no recorte 007. `git diff --check` passou;
o widget novo também passou em `git -c core.autocrlf=false diff --no-index
--check -- /dev/null frontend/lib/features/financial/monthly_financial_summary_section.dart`.
Somente avisos de conversão LF/CRLF do Git. Revisão final confirmou sete
arquivos desta etapa, sem alterações em contratos, modelo, dependências ou
testes integrados reais. **C2 e T05–T07 verificados**.

### Integração web e Android

Não executadas nesta entrega de extração. Build web não equivale a integração
com API real. Demonstração Android, inspeção visual/teclado virtual e aparelho
físico continuam pendentes conforme o histórico 005/006 e a entrega 4.
Entregas 3 e 4 permanecem abertas; não houve commit ou push.

### Arquivos desta etapa

- `frontend/lib/features/expenses/expenses_page.dart`.
- `frontend/lib/features/financial/monthly_financial_summary_section.dart` (novo).
- `frontend/test/financial_widget_test.dart`.
- `specs/007-manutencao-e-demonstracao/spec.md`, `plan.md`, `tasks.md` e `validation.md`.

## Entrega 3 — Regras Java compartilhadas (C3)

Pendente. Registrar organização adotada, regressões de contratos e resultado
do Maven com PostgreSQL isolado após executar esta entrega.

## Entrega 4 — Demonstração Android/web (C4)

Pendente. Registrar separadamente widgets, integração web e Android, com
ambientes, comandos, capturas, intercâmbio, reinício e limites de aceite.
