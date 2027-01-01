# Plano — Edição de lançamentos

Status: **Aprovado em 2026-12-28; implementação autorizada pelo responsável pelo produto nesta sessão.**

[Spec](spec.md) · [Tarefas](tasks.md) · [Contrato](contracts/openapi.yaml) ·
[ADR-0011](../../docs/adr/0011-edicao-condicional-de-lancamentos.md).

## Base inspecionada na etapa de especificação

Lidos AGENTS.md, README, PRD, ADRs 0001–0010, contratos 001/002/003/005 e
implementação Java/Flutter pertinente. Tabelas expenses/incomes próprias,
V1/V2 aplicáveis, entidades sem versão e sem atualização/GET individual.
ExpenseService/IncomeService validam DTOs e persistem transacionalmente;
ExpenseValidator/IncomeValidator concentram domínio. ExpenseErrorHandler usa
instance dinâmico e precisará classificar 404/412/428 antes do handler genérico.
ExpenseWebConfiguration registra rotas exatas e interceptor que hoje conhece
apenas coleções e resumos; não copiar sua regra de query de coleção para ids.
FinancialSummaryRepository já usa duas subconsultas numa instrução SQL.

No Flutter, ExpensesApi/IncomesApi têm list/create; o retorno atual da camada
de transporte descarta headers, portanto GET individual precisará devolver
registro junto da tag em um resultado próprio, sem mudar Expense/Income.
ExpensesPage hospeda resumo e despesas; IncomePanel mantém receitas com
callback de gravação para o resumo. Formulários atuais são somente cadastro;
reutilizar validação e controles adequados sem confundir POST/PUT, recuperação
de POST incerto ou mensagens específicas de cadastro com edição.
Estados de filtro/mês aplicados e gerações existentes devem ser preservados.

Git inicial: modificados docs/prd.md, docs/adr/README.md, ADR-0007,
tasks/validation de 001 e 002; ADRs 0008/0009 não rastreados e um arquivo
não rastreado com nome semelhante a comando de commit. Preservar todos.
Nesta etapa, apenas acrescentar §13 ao PRD, linha de índice do ADR e arquivos
novos; não limpar árvore, criar commit/push ou modificar código/migrações.

## Sequência de implementação aprovada

1. Registrar aprovação explícita da spec, PRD §13, contrato e ADR-0011.
   Resolver eventuais mudanças de comportamento antes da parte dependente.
2. Criar V3__add_entry_versions.sql se V3 continuar livre; caso contrário,
   usar próxima versão disponível. ALTER TABLE aditivo em ambas as tabelas:
   version BIGINT NOT NULL DEFAULT 0, CHECK version >= 0. Sem editar V1/V2.
   Mapear @Version, preservar ddl-auto=validate e políticas Flyway vigentes.
3. Adicionar GET individual por tipo e resultado interno contendo DTO e versão
   da mesma entidade/snapshot; serialização determinística e tag forte r1.
   Validar UUID canônico antes do banco. Separar /expenses/summary da rota id.
4. Implementar PUT com DTO explícito de quatro campos/reuso criterioso do
   validador correspondente, protocolo e precedência da spec. Transação carrega
   entidade gerenciada existente, verifica tag, aplica campos e flush/commit.
   @Version protege UPDATE; no-op exige incremento otimista forçado até
   commit, consumindo a versão. Capturar exceção traduzida no limite transacional e mapear
   para 412 com rollback, sem retry. Retornar DTO após commit, sem ETag no PUT.
   Testar que compare-then-save sem proteção atômica não seria suficiente.
5. Acrescentar erros 404/412/428 e seus códigos/URNs somente às novas operações,
   mantendo respostas antigas. Atualizar CORS/interceptor por rota com GET/PUT,
   If-Match permitido e ETag exposto, preservando origem/rotas antigas.
   OPTIONS não depende de validação, id, tag ou banco.
6. Adicionar operações Dart getById/update por tipo, resultado com DTO/tag e
   classificação de falhas de consulta, rejeição, conflito, versão ausente e
   escrita incerta. Validar mídia, corpo, id/tipo, moeda e ETag no GET; PUT
   confirmado não exige ETag. Nunca calcular tag ou usar double para valores.
7. Adicionar Editar por item e formulário por tipo com GET obrigatório. Reusar
   campos/categorias e parsing existentes onde adequado. Não criar hierarquia
   genérica de lançamentos nem redesenhar abas/resumo. Bloquear duplo envio,
   impedir saída durante envio e manter estados de conflito/resultado incerto.
   Substituir rascunho somente com confirmação explícita e GET válido.
8. Após 200 válido, preservar confirmação e recarregar lista daquele tipo e
   resumo em paralelo com períodos aplicados, invalidando gerações anteriores.
   Não mudar filtros ao recuperar edição incerta; recuperação de POST mantém
   seu comportamento anterior. Adaptar mensagens atuais “Cadastro confirmado”
   para informar corretamente a operação confirmada.
9. Validar e registrar evidências por camada; atualizar tarefas somente com
   respectivos critérios atendidos. Aprovação documental não encerra aceite.

## Estratégia de testes

| Camada | Cobertura e prova esperada |
| --- | --- |
| Unidade Java | AC-04: mesmas matrizes de validação de cadastro para edição; Clock fixo na virada de São Paulo, Unicode suplementar e trim, todos os códigos por campo. Tag/UUID e perfil do header sem coerção. |
| HTTP | AC-01/02/05/13: matriz GET/PUT de ambos os tipos, schemas/mídia/headers/Problems, rejeições e precedência; sem repositório para id/query inválidos, sem escrita nas rejeições; 404 nunca cria. Não regredir rota summary. |
| PostgreSQL Testcontainers | AC-02/06/09/14: banco vazio e upgrade V1/V2 populadas, versões/checks/índices/ids/dados, segunda inicialização e reinício. Duas transações coordenadas por barreira após leitura para forçar disputa, um vencedor e rollback do perdedor; A→B→A, no-op concorrente e falha no commit. Testes nunca usam .env ou Compose. |
| Agregação/regressão | AC-08/09/14: mudar mês/data/valor e confirmar lista ordenada, resumo financeiro e endpoint legado exatos, limites de mês/bissexto e 0.10/0.20; sem alterar snapshot SQL vigente. Regressão POST/GET/filtros/resumos 001–005 e suas respostas antigas exatas. |
| Cliente Dart | AC-01/05/07/11/13: URI, quatro strings, If-Match com aspas, leitura case-insensitive de header, tag ausente/fraca, id divergente, JSON inválido, 412/428 e rede/timeout/5xx/200 ilegível; zero retries de escrita. Manter parsing monetário exato. |
| Widgets | AC-01/03/07/08/10–12: carregar antes de editar, cancelamento sem PUT, duplo clique, sair durante envio, rascunho em conflito/recarga falha, confirmação para substituição, recuperação incerta, filtro sem resultado, sucesso com falhas independentes, seleções não aplicadas e outra aba preservadas, mounted/gerações/A–B–A. |
| Integração web real | AC-13/15: Flutter + API + PostgreSQL, verificar preflight real e acesso JS a ETag, PUT condicional, filtros/mês, reinício, falha após commit e teclado/layout. Dois clientes independentes editam mesmo id. Não equiparar mocks a CORS real. |
| Android real/emulador | AC-15: registrar dispositivo/SO, executar edição e intercâmbio web→Android/Android→web, conflito web × Android do mesmo id, recuperação, reinício e layout/teclado. Ausência do ambiente mantém critério pendente. |

Após implementação aprovada: selecionar JDK 21 e Docker conforme
[AGENTS.md](../../AGENTS.md); na pasta backend, executar `.\mvnw.cmd verify`.
No frontend: `flutter pub get`, `dart format --output=none --set-exit-if-changed lib test`,
`flutter analyze`, `flutter test`, `flutter build web`.
Encerrar servidor Flutter antes do build na mesma pasta. Demonstração conforme
[README](../../README.md), API 8080/web 3000, banco preservado.

Criar validation.md somente com resultados efetivos, comandos, versões,
fixtures fictícias identificáveis, ACs cobertos e impedimentos; separar
evidências de widgets, integração web e Android. Não reclassificar pendências
anteriores como aceitas por passar testes desta funcionalidade.

## Histórico da etapa documental anterior à aprovação

Na etapa inicial, conferir links relativos, resolução de $ref, sintaxe OpenAPI 3.1.1 e consistência
de status/headers/regras/ACs/tarefas. Verificar diff e preservação dos conteúdos
anteriores do PRD e do índice. Não executar migração, servidores, Maven,
testes Flutter ou build naquela etapa, pois ainda não havia autorização para implementar.

Conferência executada em 2026-12-28: YAML analisado com SnakeYAML local,
sem chaves duplicadas; quatro operações e matriz de status/headers conferidas;
184 referências resolvidas em quatro contratos e 30 exemplos verificados nas
restrições de schema aplicáveis. Esse verificador cobre estrutura e um
subconjunto de JSON Schema, não a metaschema OpenAPI 3.1 completa nem regras
de execução/domínio. Conferidos 60 links relativos e âncoras Markdown,
whitespace/codificação dos arquivos novos e `git diff --check`, sem erros.
Comparação com o conteúdo inicial confirmou preservação do histórico anterior
do PRD, do índice e dos demais arquivos preexistentes alterados. Nenhum código,
migração ou dependência foi modificado; nenhuma tarefa de implementação/aceite
foi marcada como concluída.

## Implementação autorizada

Após aprovação nesta sessão, V3 e @Version foram adicionados em ambas as
tabelas. EntryVersion compartilha parsing de UUID/If-Match e construção da tag;
serviços e validações permanecem por tipo. VersionedRecord é resultado interno,
sem mudar DTOs públicos. No-op usa OPTIMISTIC_FORCE_INCREMENT e mudanças usam
UPDATE versionado; PUT não usa save/merge de entidade nova.

Flutter reutiliza ExpenseForm/IncomeForm com recordId opcional, mantendo POST
e sua recuperação anterior. O transporte de edição compartilha headers e
classificação de falhas; os modelos monetários permanecem em uso. GET/PUT são
protegidos por geração/mounted. A integração Android usa integration_test do
SDK como dependência de desenvolvimento, com lock atualizado; nenhuma nova
dependência de produção. Resultados: [validation.md](validation.md).
