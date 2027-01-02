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

Pendente. Registrar implementação, comandos, resultados de cliente/widgets
e limitações após executar esta entrega.

## Entrega 3 — Regras Java compartilhadas (C3)

Pendente. Registrar organização adotada, regressões de contratos e resultado
do Maven com PostgreSQL isolado após executar esta entrega.

## Entrega 4 — Demonstração Android/web (C4)

Pendente. Registrar separadamente widgets, integração web e Android, com
ambientes, comandos, capturas, intercâmbio, reinício e limites de aceite.
