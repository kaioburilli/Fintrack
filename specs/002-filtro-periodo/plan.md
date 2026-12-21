# Plano técnico — 002 Filtro por período

| Campo | Valor |
| --- | --- |
| Status | Aprovado em 2026-12-21; implementação e verificações em [validation.md](validation.md) |
| Data | 2026-12-21 |
| Base | [Especificação](spec.md), [contrato](contracts/openapi.yaml), [tarefas](tasks.md) |

## 1. Base inspecionada

| Componente atual | Extensão planejada |
| --- | --- |
| [ExpenseWebConfiguration](../../backend/src/main/java/dev/fintrack/expenses/ExpenseWebConfiguration.java) rejeita qualquer query e corpo no GET. | Liberar somente o par startDate/endDate no GET; manter rejeição de desconhecidos, múltiplos valores, corpo no GET e toda query no POST. Não basta alterar o controller. Preservar preflight/CORS. |
| [ExpenseController](../../backend/src/main/java/dev/fintrack/expenses/ExpenseController.java) e [ExpenseService](../../backend/src/main/java/dev/fintrack/expenses/ExpenseService.java) listam sem argumentos. | Receber/validar limites opcionais e encaminhar consulta completa ou filtrada, com transação somente leitura. |
| [ExpenseRepository](../../backend/src/main/java/dev/fintrack/expenses/ExpenseRepository.java) usa findAllByOrderByExpenseDateDescIdAsc. | Manter consulta completa e adicionar consulta derivada Between/OrderByExpenseDateDescIdAsc com LocalDate; equivalente a >= e <= no SQL. |
| [ExpenseErrorHandler](../../backend/src/main/java/dev/fintrack/expenses/ExpenseErrorHandler.java) já produz 400/INVALID_REQUEST/errors vazio. | Reutilizar InvalidExpenseRequestException e Problem Details; não deixar erro de parsing virar 500 nem aplicar 422 ao GET. |
| [V1](../../backend/src/main/resources/db/migration/V1__create_expenses.sql) já possui expense_date DATE e ix_expenses_date_id (expense_date DESC, id ASC). | Reutilizar tabela e índice; sem migrações ou alterações em V1, entidade ou configuração Flyway. |
| [ExpensesApi](../../frontend/lib/features/expenses/expenses_api.dart) lista sem parâmetros; POST e GET compartilham transporte. | Estender list com par opcional, construir URI por queryParameters e omitir query por completo sem filtro. Preservar URL/payload do POST, timeout e semântica de resultado incerto. |
| [ExpensesPage](../../frontend/lib/features/expenses/expenses_page.dart) tem carregamento, geração de consulta, atualização, cadastro e recuperação de POST incerto. | Acrescentar controles e estado do período; preservar proteção _generation, confirmação de cadastro e atualização explícita. Separar a consulta completa de recuperação do refresh comum conforme D-05 aprovada. |
| [expense.dart](../../frontend/lib/features/expenses/expense.dart) já valida/converte data civil DD/MM/AAAA. | Reutilizar para os limites, sem comparar com relógio local. Manter modelos e exatidão monetária. |

O estado mais recente de integração está em
[validation.md do recorte 001](../001-despesas/validation.md); os documentos
001 preservam histórico e contêm descrições de etapas anteriores. Não usar
essas descrições para substituir a inspeção do código atual.

## 2. Decisões técnicas aprovadas

1. Validar presença, cardinalidade e nomes de query antes de conversão. O
   contrato permite nenhuma data ou exatamente uma ocorrência de cada data.
   Distinguir ausência de string vazia; não deixar binding descartar valores
   vazios, escolher primeiro valor repetido ou normalizar entrada inválida.
2. Validar formato ASCII exato, comprimento, calendário/ano e ordem do par
   antes de acessar o repositório. Usar LocalDate com parsing estrito. Não
   reutilizar a validação de futuro de ExpenseValidator para os limites;
   o Clock continua relevante somente para cadastro. Uma pequena validação
   de intervalo basta; não introduzir mecanismo genérico de filtros.
3. Encaminhar par validado à consulta parametrizada do repositório. Aplicar
   predicado e ordenação no PostgreSQL, sem findAll seguido de stream.filter
   e sem carregar o histórico no Flutter para filtrar. Reutilizar DTOs e
   mapeamento de saída; não adicionar agregações nem paginação.
4. Manter estado local Flutter para datas em edição, período aplicado,
   período dos dados visíveis e geração da requisição. Cada GET captura um
   período imutável; somente a geração mais recente altera itens/erro/loading.
   Após filtro localmente inválido, manter consulta aplicada. Atualizar/retry
   não devem ler campos que ainda não foram aplicados.
5. Seguir D-01 a D-05 da spec aprovadas em 2026-12-21. Carregamento/erro não
   rotulam dados de outro intervalo como atuais. Limpar sempre faz GET
   completo. Manter comportamento de cadastro dentro/fora do período,
   cancelamento e confirmação mesmo quando a atualização falha. Recuperação
   de resultado incerto não pode ocultar a despesa sob investigação.
6. Não adicionar dependências, bibliotecas de estado, alteração de SDK,
   schema ou índices. Não estabelecer metas de desempenho sem medição.

## 3. Compatibilidade e documentação após aprovação

Preservar respostas, headers, CORS local, dinheiro, data civil e regras do
POST conforme os ADRs aceitos no [índice](../../docs/adr/README.md). O novo
GET amplia a regra de rejeição de queries; o contrato 001 continua sendo o
registro histórico de cadastro/listagem e fornecedor dos schemas reutilizados.
O [OpenAPI 002](contracts/openapi.yaml) é um contrato parcial de GET, com
referências relativas ao 001, não uma especificação completa do POST.

Após aprovação, registrar em novo ADR a evolução do contrato de consulta,
referenciando o ADR-0007 e preservando suas decisões de cadastro/erros. Indicar
explicitamente a regra anterior substituída apenas no GET e atualizar o índice
e PRD com a referência ao recorte 002. Não promover ADRs propostos a aceitos
nem alterar requisitos para acomodar código divergente. Aprovação registrada
em 2026-12-21 e evolução documentada no
[ADR-0008](../../docs/adr/0008-filtro-periodo-no-get-de-despesas.md).

## 4. Estratégia de testes

A matriz abaixo orienta a implementação aprovada. Resultados efetivamente
executados e pendências estão no [relatório](validation.md), separados entre
testes automatizados e experiência real por plataforma.

| Camada | Cobertura e evidência esperada |
| --- | --- |
| Validação Java | Tabela de presença, vazios, repetições, formatos, calendário, faixa de ano, intervalo invertido/igual e futuro. Testar cada limite; nenhum acesso ao repositório para par inválido. AC-FP-04 a 07. |
| PostgreSQL/Testcontainers | Dados anteriores, em ambos os limites, internos e posteriores; mesmo dia com UUIDs determinísticos inclusive bit alto, bissexto e faixa extrema. Mais de 31 itens correspondentes sem corte. Verificar seleção, ordem e igualdade dos dados com a consulta completa. Inspecionar consulta JPA/SQL para confirmar WHERE e ORDER BY no banco; resultado correto sozinho não prova onde ocorreu filtragem. AC-FP-01/02/03/06/14. |
| HTTP com servidor real de teste | Ampliar [ExpenseApiTests](../../backend/src/test/java/dev/fintrack/ExpenseApiTests.java): GET completo/filtrado/vazio, parâmetros em ordem inversa, inválidos e queries extras. Manter corpo no GET e query no POST rejeitados. Asserções do envelope, campos, strings monetárias, 400 Problem Details exato, Cache-Control e 406; futuro no GET aceito versus POST/422. AC-FP-01 a 08/14. |
| Falhas no serviço | Ampliar [ExpenseFailureTests](../../backend/src/test/java/dev/fintrack/ExpenseFailureTests.java) para a consulta filtrada: 500/503 e ausência de vazamento de detalhes. Preservar testes de persistência/reinício existentes e schema com somente V1. AC-FP-09/14. |
| Cliente Dart | Ampliar [expenses_api_test.dart](../../frontend/test/expenses_api_test.dart): URI exata sem filtro e com o par, conversão civil, leitura do envelope inalterado, 400/5xx/timeout/resposta inválida como falha, POST inalterado. AC-FP-01/04/06/09/14. |
| Widgets | Ampliar [widget_test.dart](../../frontend/test/widget_test.dart): campos/botões, validar sem rede, aplicar/editar/atualizar/limpar/retry, vazio específico, resultados atrasados e erro de outro período; cadastro dentro/fora e recuperação incerta. Controlar ordem de respostas com Completer. AC-FP-01/02/04/08 a 12. |
| Integração manual | Web e Android contra API/PostgreSQL reais, com dados fictícios identificáveis, cobrindo AC-FP-02/07 a 13. Conferir teclado, layout estreito/largo, carregamento, indisponibilidade e recuperação. Registrar dispositivo, SO, navegador, versões, dados e resultados; não substituir Android real por teste de widget ou build web. |

Testes de integração automatizados usam exclusivamente PostgreSQL isolado
por Testcontainers. Nunca ler .env ou apontar testes para o banco Compose.
A demonstração manual usa a configuração local já existente, sem exclusão
de dados, recriação de volume ou exposição de credenciais.

## 5. Verificações previstas e entrega

Para documentos: validar YAML/OpenAPI, resolver todos os $ref locais/externos,
conferir links relativos, exemplos e rastreabilidade entre spec/plan/tasks.
Preservar a interpretação das dependências entre parâmetros em descrição e
testes: o OpenAPI não expressa nativamente o par opcional nem sua ordem.

Na implementação, selecionar JDK 21 conforme
[AGENTS.md](../../AGENTS.md) e executar em backend `./mvnw.cmd verify`,
com Docker disponível. Em frontend executar `flutter pub get`,
`dart format --output=none --set-exit-if-changed lib test`, `flutter analyze`,
`flutter test` e `flutter build web`. Usar API em 8080 e web em 3000.
Repetir os fluxos manuais nas duas plataformas e registrar evidências e
limitações em relatório do recorte 002. Só concluir tarefas cujos critérios
foram verificados; não declarar RF-005/MVP concluídos por este recorte.
