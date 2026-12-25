# 003 — Resumo mensal de despesas

| Campo | Valor |
| --- | --- |
| Status | Aprovada em 2026-12-22, implementada e validada por testes completos e web real em 2026-12-23. Aceite Android/multiplataforma pendente. |
| Data | 2026-12-22 |
| Requisito principal | RF-004 |
| Contexto | Demonstração local, perfil único e dados fictícios |
| Documentos | [Plano](plan.md), [tarefas](tasks.md), [OpenAPI](contracts/openapi.yaml), [validação](validation.md) |

## 1. Base e alcance

Detalha RF-004, RN-003, RN-005 e RN-006 do [PRD](../../docs/prd.md),
incluindo CA-005, a parcela de resumo de CA-006 e CA-011. Contribui para
RF-005, RNF-001 a RNF-006 e os critérios compostos CA-007, CA-008,
CA-010 e CA-012. Integra-se ao cadastro, listagem e filtro aprovados nas
[especificações 001](../001-despesas/spec.md) e [002](../002-filtro-periodo/spec.md).

Aplicam-se [AGENTS.md](../../AGENTS.md) e os ADRs aceitos
[0001](../../docs/adr/0001-escolha-stack-tecnologia.md),
[0004](../../docs/adr/0004-adotar-maven.md),
[0005](../../docs/adr/0005-representacao-monetaria.md),
[0006](../../docs/adr/0006-migracoes-com-flyway.md),
[0007](../../docs/adr/0007-contrato-http-de-despesas.md) e
[0008](../../docs/adr/0008-filtro-periodo-no-get-de-despesas.md) e
[0009](../../docs/adr/0009-resumo-mensal-de-despesas.md).
Os ADRs 0002/0003 permanecem propostos e PD-002/PD-005 abertas, conforme o
[índice de ADRs](../../docs/adr/README.md) e o PRD.

O Git foi inspecionado em `main`, no commit `e8e8fb7` (filtro por período).
Já havia alterações locais no PRD, no índice de ADRs e no ADR-0007,
além do ADR-0008 ainda não versionado. Esta proposta parte desse conteúdo.
Cadastro, listagem e filtro estão implementados. As evidências anteriores
estão nos relatórios [001](../001-despesas/validation.md) e
[002](../002-filtro-periodo/validation.md), com aceite integrado pendente.

Inclui consulta do resumo de um único mês escolhido, exibição do total em BRL,
estados de consulta, seleção e atualização no Flutter mobile e web e agregação
no PostgreSQL. Gráficos, comparação entre meses, totais por categoria,
autenticação e demais funcionalidades excluídas do MVP estão fora do recorte.
A tabela `expenses` e seu índice existente atendem à proposta sem migração.

## 2. Regras aprovadas

| ID | Regra | Rastreabilidade |
| --- | --- | --- |
| RM-01 | Exibir em uma seção de resumo mensal da tela de despesas o mês, ano e total em reais, com duas casas decimais. Disponibilizar seleção de mês e ano nas duas plataformas. | RF-004, RF-005, RN-006, RNF-006 |
| RM-02 | Ao abrir a tela em uma nova sessão ou reabri-la, selecionar o mês e ano atuais segundo o calendário local do dispositivo e consultar imediatamente. | RF-004, RNF-004 |
| RM-03 | Somar todas as despesas cuja data civil `expenseDate` esteja entre o primeiro e o último dia do mês selecionado, inclusive, no calendário gregoriano. A consulta abrange o mês completo, inclusive além do dia atual. Horário, fuso e data de criação são irrelevantes para a agregação. | RF-004, RN-003, RN-005, CA-005 |
| RM-04 | O resumo possui seleção e consulta independentes do filtro da listagem. Aplicar e limpar o filtro, inclusive durante o carregamento, afeta apenas a listagem. Consultar outro mês afeta apenas o resumo. | RF-003, RF-004 |
| RM-05 | Aceitar meses de 1 a 12, anos de 0001 a 9999 e períodos passados, atuais e futuros. O mês sem despesas tem sucesso com total `0.00` (R$ 0,00). A regra de data do cadastro segue RN-003/PD-004, com referência em America/Sao_Paulo. | RN-003, RN-005, CA-006 |
| RM-06 | Calcular o total por agregação decimal no PostgreSQL, incluindo todos os registros correspondentes, inclusive despesas com conteúdo igual. Responder com string decimal canônica, duas casas e moeda BRL. O limite de RN-001 aplica-se ao valor individual. O total agregado admite valores maiores e zero, com precisão exata. | RN-001, RN-005, RN-006, RNF-003, CA-011 |
| RM-07 | Após confirmação de cadastro (201 e resposta válida), manter a indicação de sucesso e fazer novas consultas do resumo selecionado e da listagem conforme seu filtro aplicado, inclusive para despesa fora do mês ou do filtro. Ambas as consultas têm resultados e falhas independentes. | RF-001, RF-002, RF-003, RF-004, RNF-002, RNF-004 |
| RM-08 | Exibir carregamento, sucesso ou erro do resumo. Falha HTTP, indisponibilidade, timeout, desconexão ou resposta inválida apresentam erro claro e ação de nova tentativa para o mesmo mês selecionado. O valor R$ 0,00 representa exclusivamente sucesso com total zero. | RNF-004, CA-006 |
| RM-09 | Apenas a consulta mais recente do resumo pode alterar seu total, erro ou indicador de carregamento. Usar a mesma garantia em mudanças de mês, novas tentativas e atualização após cadastro, inclusive para consultas sucessivas do mesmo mês. | RF-004, RNF-004 |

### Decisões de interação aprovadas

| ID | Decisão | Motivação |
| --- | --- | --- |
| D-01 | Seção “Resumo mensal” na tela de despesas, com seletor dos 12 meses, campo Ano (`AAAA`, quatro algarismos ASCII), botão “Consultar resumo” e rótulo do mês e ano efetivamente selecionados para a consulta, por exemplo, Novembro de 2026. Exibir o ano com quatro dígitos, inclusive `0001`. | Suportar todo o intervalo, com campos rotulados, navegação por teclado e uso em telas estreitas. |
| D-02 | Separar valores em edição do período selecionado (aplicado). Consultar resumo valida o par e aplica a seleção explicitamente. Entrada inválida mostra erro local e preserva o período aplicado, sem requisição. Editar campos não altera o total nem seu rótulo. Atualizar resumo e Tentar novamente consultam o aplicado, preservando a edição. | Reutilizar a interação explícita do filtro 002 e evitar atribuir um resultado ao período incorreto. |
| D-03 | Ler a data local do dispositivo na inicialização da tela, com relógio controlável nos testes. Conservar a seleção durante a sessão, inclusive em mudança de dia, virada de mês e retorno do formulário. Reabrir ou recarregar a aplicação inicia nova seleção pelo relógio local. | Preservar a intenção de consulta enquanto a tela estiver aberta. |
| D-04 | Iniciar a consulta ocultando o valor anterior e exibindo carregamento com o período aplicado. Sucesso mostra somente o total válido desse período; falha mostra erro textual e “Tentar novamente” no resumo. Oferecer “Atualizar resumo” mesmo após sucesso. Os controles Atualizar despesas, Filtrar e Limpar filtro continuam referentes à lista. | Permitir atualização de dados de outra plataforma e distinguir estados das duas consultas. |
| D-05 | Após 201 confirmado, manter a seleção aplicada e a edição do resumo, atualizar ambos os resultados independentemente e preservar o sucesso do cadastro mesmo se uma ou ambas as consultas falharem. Cancelar o formulário ou receber rejeição/resultado incerto preserva a seleção do resumo e segue o fluxo de cadastro vigente, sem declarar novo sucesso. A ação de histórico antes de reenviar segue D-05 do recorte 002: consulta completa e limpeza do filtro apenas após sucesso. O resumo mantém sua seleção e pode ser atualizado pelo próprio controle. | Preservar a semântica do POST não idempotente e a recuperação de cadastro já aprovada. |
| D-06 | Formatar a resposta monetária diretamente a partir da string canônica, com prefixo `R$ ` e vírgula decimal, como na lista (`R$ 100,00`, `R$ 1999999999,98`). Permitir quebra ou adaptação visual para totais longos. | Preservar todos os dígitos, inclusive no Flutter Web, sem aproximação numérica. |

## 3. Contrato HTTP aprovado

O [OpenAPI 003](contracts/openapi.yaml) descreve a nova operação
`GET /api/v1/expenses/summary`, sem corpo. Os contratos de
[POST 001](../001-despesas/contracts/openapi.yaml) e
[GET 002](../002-filtro-periodo/contracts/openapi.yaml) continuam vigentes
para `/api/v1/expenses`, incluindo validações, ordenação e envelope `items`.

### Parâmetros

Os dois parâmetros são obrigatórios, com nomes sensíveis a maiúsculas e
minúsculas, exatamente uma ocorrência de cada, em qualquer ordem. Validar
os valores da query após decodificação URL, antes de conversão numérica,
sem trim ou coerção. A API exige seleção explícita, inclusive na abertura da UI.

| Parâmetro | Formato aceito | Exemplos válidos | Exemplos inválidos |
| --- | --- | --- | --- |
| `year` | Exatamente quatro algarismos ASCII `[0-9]`, ano de `0001` a `9999`. | `0001`, `0999`, `2026`, `9999` | `0000`, `1`, `26`, `02026`, `10000` |
| `month` | Representação decimal canônica ASCII de 1 a 12, sem zero inicial (`[1-9]` ou `1[0-2]`). | `1`, `9`, `10`, `12` | `0`, `00`, `01`, `09`, `13`, `001` |

Rejeitar em qualquer campo valores vazios, parâmetros sem valor (`year`),
sinais (`+1`, `-1`), espaços, quebras de linha, dígitos Unicode não ASCII,
frações, vírgulas, expoentes, textos, listas e datas completas. Ausência de um
ou dos dois, repetição (inclusive valores iguais), parâmetros desconhecidos
(inclusive `startDate`, `endDate`, `page`, `size` e `sort`) e corpo no GET
também geram HTTP 400. A consulta futura válida usa o mesmo contrato.

### Resposta de sucesso

`GET /api/v1/expenses/summary?year=2026&month=12` retorna HTTP 200,
`Content-Type: application/json` e `Cache-Control: no-store`. Exemplo com
total de cem reais no período solicitado:

```json
{
  "year": 2026,
  "month": 12,
  "totalAmount": "100.00",
  "currency": "BRL"
}
```

O objeto contém exatamente esses quatro campos obrigatórios e não nulos.
`year` e `month` são inteiros JSON, correspondentes à consulta (por exemplo,
`year=0001&month=1` retorna `year: 1, month: 1`). `totalAmount` é uma string
decimal não negativa em ASCII, com ponto, duas casas, sem sinal, zeros à
esquerda, separadores de milhares, espaços ou expoentes. A parte inteira é
`0` ou começa por 1–9, com comprimento variável. O contrato de agregado
dispensa o teto e o limite de dígitos usados no `amount` individual.
Com duas despesas de `999999999.99`, a resposta é `"1999999999.98"`.
Com nenhuma despesa correspondente, retorna `"0.00"`, com HTTP 200 e o
mesmo período/moeda. A moeda é sempre a string `BRL`.

O total corresponde aos registros persistidos visíveis à consulta SQL;
um cadastro confirmado antes de uma nova consulta deve ser contabilizado
se pertencer ao mês. Uma gravação concorrente posterior será observável em
uma consulta subsequente. Listagem e resumo são consultas distintas.

### Erros

Sucesso usa `application/json`; erros da operação usam
`application/problem+json`. Aceitar a ausência de `Accept`, `*/*` ou JSON
compatível, seguindo a negociação existente. Os clientes anunciam
`application/json, application/problem+json`. Respostas da operação usam
`Cache-Control: no-store`.

| HTTP | `code` | Condição |
| --- | --- | --- |
| 400 | `INVALID_REQUEST` | Query ausente, incompleta, inválida, repetida, desconhecida ou corpo presente. |
| 406 | `NOT_ACCEPTABLE` | `Accept` incompatível com a representação JSON de sucesso, seguindo a negociação existente. |
| 500 | `INTERNAL_ERROR` | Falha inesperada ao processar a consulta, inclusive falha de agregação/representação. |
| 503 | `SERVICE_UNAVAILABLE` | Dependência PostgreSQL indisponível, conforme classificação existente. |

Manter a estrutura Problem Details de sete campos (`type`, `title`,
`status`, `detail`, `instance`, `code`, `errors`), com URNs, títulos,
mensagens seguras em português e códigos existentes. Para o resumo,
`instance` é `/api/v1/expenses/summary`, sem query; `errors` é sempre `[]`.
O 400 é estrutural e ocorre antes do acesso ao repositório. 415 e 422
continuam referentes ao POST conforme o contrato 001; mês vazio é 200.
Na negociação incompatível, preservar o 406 e Problem Details mesmo quando
o cliente não aceita esse tipo de erro. Ausência de resposta HTTP também
é falha de consulta no cliente. Exemplo de 400:

```json
{
  "type": "urn:fintrack:problem:invalid-request",
  "title": "Requisição inválida",
  "status": 400,
  "detail": "A estrutura da requisição não corresponde ao contrato da operação.",
  "instance": "/api/v1/expenses/summary",
  "code": "INVALID_REQUEST",
  "errors": []
}
```

O cliente valida o status e a resposta, incluindo tipos, campos, período
solicitado, moeda e representação monetária. Uma resposta bem-sucedida
ilegível ou incompatível com a consulta é tratada como falha recuperável.
Mensagens do cliente identificam a operação de resumo e orientam a correção
da seleção ou nova tentativa. A API omite SQL, stack traces, credenciais e
dados recebidos, como nas operações existentes.

## 4. Critérios de aceitação

Os critérios abaixo serão verificados conforme a implementação de cada etapa.
Para cenários com uma massa de dados definida, usar banco de testes isolado;
a demonstração real utilizará despesas fictícias identificáveis.

| ID | Cenário e resultado esperado | Rastreabilidade |
| --- | --- | --- |
| AC-RM-01 | Com o relógio local fixado em dezembro de 2026, abrir a tela dispara uma consulta `year=2026&month=12` e inicia a lista completa. Testar também relógio local em janeiro enquanto a data UTC/servidor ainda está em dezembro. Reabrir recalcula o período inicial. | RM-01/02; D-03; RF-004; RNF-004 |
| AC-RM-02 | Dadas despesas de R$ 85,50 e R$ 14,50 em 01/11 e 30/11/2026 e R$ 20,00 em 01/12/2026, consultar novembro mostra R$ 100,00. Incluir teste adicional com 31/10 e outro ano para comprovar exclusão. | RM-03/06; CA-005; RN-003/005; RNF-003 |
| AC-RM-03 | Verificar fevereiro bissexto (29/02/2024), não bissexto (28/02/2026), virada dezembro/janeiro, limites 0001-01-01 e 9999-12-31. Consulta de dezembro de 9999 é válida. Com relógio fixo na metade do mês, a condição de consulta continua abrangendo o mês inteiro. | RM-03/05; RN-003/005 |
| AC-RM-04 | Banco vazio e mês sem despesas em banco com registros de outros meses retornam 200, `0.00` e período/moeda corretos. Mês futuro também retorna zero quando vazio; cadastro de data futura continua rejeitado. | RM-05; CA-006; RN-003/005; RNF-004 |
| AC-RM-05 | Somar `0.10` e `0.20` no mesmo mês resulta exatamente em `0.30`/R$ 0,30; somar duas despesas máximas resulta em `1999999999.98`; incluir mais de 31 despesas e conteúdo igual, sem corte. Validar no cliente um total com centavos além da faixa de inteiros exatos do JavaScript (`90071992547409.93`), preservando a string e todos os dígitos na UI. | RM-06; D-06; CA-011; RN-001/005/006; RNF-003 |
| AC-RM-06 | API aceita os formatos válidos e ordem invertida dos parâmetros, limites `year=0001&month=1` e `year=9999&month=12`. Responde com quatro campos, inteiros para ano/mês, string para total e BRL, inclusive zero; verificar cabeçalhos. | RM-05/06; contrato |
| AC-RM-07 | Ausência do par, cada parâmetro isolado, valores vazios/sem valor, desconhecidos, repetidos iguais ou diferentes e corpo no GET retornam 400/`INVALID_REQUEST`/`errors: []`, antes de consultar o banco. | Contrato; RNF-004 |
| AC-RM-08 | Todos os formatos inválidos da tabela e da descrição de parâmetros, inclusive espaços codificados, sinais, Unicode, `year=0000`, `year=10000`, `month=01` e `month=13`, produzem o mesmo 400. Ano/mês válidos decodificados são aceitos. | RM-05; contrato |
| AC-RM-09 | Alterar a edição para outro mês/ano mantém o total e período aplicados até Consultar resumo. Ano vazio/inválido mostra erro sem GET; seleção válida aplica o par e carrega o novo mês. Atualizar resumo/retry usam o período aplicado. | RM-01/04/08; D-01/02/04; RF-004; RNF-004 |
| AC-RM-10 | Com resumo de novembro, aplicar filtro da lista para dezembro ou um único dia de novembro e depois limpar: total, seleção e requisição do resumo permanecem independentes. Alterar e atualizar o resumo preserva o filtro, itens e estado da lista. | RM-04; RF-003/004; CA-005 |
| AC-RM-11 | Em carregamento e após falha (400, 406, 500, 503, timeout, desconexão, JSON ilegível, campos/tipos inválidos, moeda ou período incorreto, total inválido), ocultar o total e mostrar o estado correspondente. Tentar novamente para o mesmo par permite sucesso e exibe inclusive zero válido. | RM-08; D-04; RNF-004 |
| AC-RM-12 | Selecionar A e depois B; concluir A com sucesso ou erro após B, inclusive enquanto B carrega. Nenhum estado de A substitui B. Repetir com duas consultas do mesmo mês, A–B–A, atualização pós-cadastro e descarte da tela, sem alterações tardias de estado. | RM-09; RNF-004 |
| AC-RM-13 | Com resumo e filtro distintos, cadastrar despesa dentro e fora do resumo. Após 201, duas novas consultas usam os períodos já aplicados; o total corresponde ao mês e a lista ao filtro. Falha em uma ou ambas preserva confirmação e permite retry independente, sem novo POST. | RM-07/09; D-05; RF-001/003/004; RNF-002/004 |
| AC-RM-14 | Cancelamento, POST rejeitado ou sem confirmação preservam seleção do resumo e o fluxo existente do formulário. Consultar histórico antes de reenviar usa lista completa; sucesso limpa somente o filtro, falha preserva formulário/filtro. Nenhum POST automático ou confirmação inferida pela consulta do resumo. | D-05; RF-001; CA-009; RNF-004 |
| AC-RM-15 | 406/500/503 retornam Problem Details com URN/code/status, `instance` de resumo, erros vazios, no-store e conteúdo sanitizado. POST e GET anteriores preservam seus contratos, erros e `instance`. Preflight local do novo endpoint com query permite GET e cabeçalhos atuais, sem credenciais. | Contrato; RNF-004/005; ADR-0007/0008 |
| AC-RM-16 | Executar cadastro e consultas reais no Android e web apontando ao mesmo serviço. Após novo cadastro em uma plataforma, atualizar resumo e lista na outra, nos dois sentidos. Reabrir clientes e reiniciar API com mesmo banco; consultar o período e conferir os registros e total exatos. | RF-005; RNF-001/002/003; CA-007/008 |
| AC-RM-17 | Executar seleção, carregamento, erro, recuperação e total longo nas larguras mobile e desktop, com API real, rótulos claros, mensagens textuais e percurso de teclado na web. Registrar dispositivos, SO, navegadores e versões. | RF-005; RNF-001/004/006; CA-010 |
| AC-RM-18 | Verificar consulta escalar `SUM` e predicado de datas no PostgreSQL, sem materializar despesas para calcular em Java/Dart. Banco mantém schema e migração V1; consultas são somente leitura. Suíte dos recortes 001/002 passa e ambiente permanece demonstração controlada com dados fictícios. | RM-06; RNF-002/003/005; CA-012; ADR-0005/0006 |

## 5. Cobertura e pendências de aceite

CA-005 e CA-011 são centrais deste recorte; a parcela de resumo de CA-006
é coberta por AC-RM-04/11. CA-008 passa a incluir persistência do total
recalculado, e CA-007/CA-010 exigem integração real nas duas plataformas.
CA-001 a CA-004 e CA-009 integram a regressão dos recortes existentes.
CA-012 continua condicionado às restrições de PD-001/RNF-005.

A situação histórica de validação é preservada nos relatórios 001/002.
As tarefas de aceite anteriores ainda abertas e o alcance das evidências
estão registrados em [tarefas](tasks.md). A aprovação desta especificação
orienta a implementação do back-end e Flutter; o aceite de RF-004, RF-005 e do MVP
depende das verificações pertinentes, com pendências mantidas até haver
evidências. PD-002/PD-005 e a identidade futura permanecem questões abertas.
