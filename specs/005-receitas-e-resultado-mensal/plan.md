# Plano — Receitas e resultado financeiro mensal

Status: **Aprovado em 2026-12-26** pelo responsável pelo produto. Implementação autorizada conforme
[spec](spec.md), [contrato](contracts/openapi.yaml) e
[ADR-0010](../../docs/adr/0010-receitas-e-resultado-mensal.md).

## Base inspecionada e compatibilidade

AGENTS.md, PRD, ADRs 0001–0009, contratos 001–003 e recorte 004 foram
consultados. ADRs 0002/0003 permanecem propostos; PD-002/PD-005 abertos e
aceite Android anterior pendente. O Git já tinha mudanças em PRD, índice,
ADR-0007, tarefas/evidências 001/002 e ADRs 0008/0009 não rastreados, além de
um arquivo não rastreado com nome semelhante a comando de commit. Preservá-los;
nenhum commit, limpeza ou implementação faz parte desta entrega.

A implementação atual concentra domínio HTTP em backend/.../expenses:
CreateExpenseRequest valida quatro strings; ExpenseValidator define trim,
BigDecimal e Clock; ExpenseRepository ordena/filtra/agrega; ExpenseErrorHandler
tem instance restrito às rotas antigas; ExpenseWebConfiguration contém CORS
e interceptor. V1 cria expenses e índice de data/id. Flutter concentra tela,
formulário e estados em expenses_page.dart; expenses_api.dart trata falhas e
POST incerto, expense.dart trata entrada individual e expense_summary.dart
aceita agregado string sem teto. Reutilizar esses padrões com regressões.

## Sequência técnica aprovada

1. Revisar e aprovar escopo no PRD §12, R1–R9, AC-01–14, contrato e ADR.
   Registrar aprovação em documentos novos sem reescrever specs 001–004.
2. Criar migração aditiva e domínio incomes com DTOs próprios, enum de sete
   categorias, validação estrutural/domínio e Clock já existente. Confirmar
   commit antes do 201. Filtrar/ordenar no banco; sem paginação ou GET por id.
3. Implementar financial-summary com dois agregados escalares independentes
   em uma instrução SQL e um snapshot, parâmetros compartilhados, COALESCE
   somente para ausência real. Usar primeiro/último dia válidos do YearMonth,
   BigDecimal e resultado assinado; sem cast do agregado para NUMERIC(11,2).
4. Estender tratamento de erros para instance exato das novas rotas,
   validação de query/corpo, negociação, no-store e CORS local. Preservar
   respostas antigas; evitar transformar a inclusão de receitas em refatoração
   ampla. Validar query antes de iniciar acesso transacional ao banco.
5. Acrescentar clientes/modelos Flutter de receitas e resumo financeiro.
   Validar tipos, campos, moeda, período e grafia canônica das respostas.
   Agregados ficam strings até a exibição; sem int/double/num para valores
   grandes. Se verificar a identidade aritmética no cliente, usar aritmética
   decimal exata (por exemplo BigInt em centavos), sem criar limite artificial.
6. Organizar seção mensal global e abas com estados próprios conforme spec;
   substituir chamada visual ao resumo antigo pela nova chamada, sem remover
   cliente/endpoint antigo quando necessário para compatibilidade. Separar
   estado de edição/aplicação, gerações e recuperação de POST incerto.
7. Executar testes e regressões; documentar evidências e limitações sem
   fechar tarefas sem aceite. Atualizar guia de execução/estado quando houver
   implementação aprovada e validada.

## Estratégia de testes e rastreabilidade

| Camada | Verificação planejada |
| --- | --- |
| Java unitário | AC-02–04/08: Unicode suplementar/trim, precedência de erros, valor lexical e limites, calendário, relógio fixo e virada do dia em São Paulo. |
| HTTP isolado | AC-01/05/08/12/13: estrutura, cardinalidade e parâmetros decodificados, negociação, status, erros por campo, paths instance, headers, CORS/preflight; verificar zero acesso ao repositório para query inválida e zero escrita para rejeições. |
| PostgreSQL Testcontainers | AC-01/05–09/13: V1 populada → nova migração, dados/ids antigos preservados, checks/índice, aplicação única e restart. Fixtures por datas, ano 0001/9999 e bissexto; agregação efetivamente no banco, nenhum JOIN multiplicador; concorrência coordenada com commits e inspeção da instrução única. Nunca usar .env/banco de desenvolvimento nos testes. |
| Falhas do serviço | AC-09/12: indisponibilidade 503 versus inesperada 500, inclusive falha no agregado de qualquer tabela; nenhuma resposta parcial e nenhum zero sintético por erro. |
| Cliente Dart | AC-03/07/08/11/12: URIs e UTF-8, parsing estrito, sinais/zero negativo, moeda/período divergentes, respostas malformadas/status inesperados, timeout/rede e ausência de retry POST; total 90071992547409.93 preservado na web. |
| Widgets | AC-10/11/14: abas, filtros próprios, mês único, estados independentes, pós-cadastro fora do período, falhas locais, retry, cancelamento, POST incerto, respostas fora de ordem/iguais/A–B–A e dispose. Viewports estreito/largo, foco/teclado e sinal sem cor. |
| Integração web real | AC-01/06/07/10–14: Flutter + API + PostgreSQL, cadastros de ambos os tipos, filtros e mês, valores/sinais exatos, falha/recuperação e restart com dados fictícios identificáveis. Evidência separada dos mocks. |
| Android real/emulador | AC-14 e regressões: registrar dispositivo/SO/configuração, teclado virtual, layout e intercâmbio web → Android e Android → web; ausência de ambiente mantém aceite pendente. |

Após aprovação e implementação: JDK 21 conforme AGENTS.md, Docker ativo e
`backend/./mvnw.cmd verify`; em frontend, `flutter pub get`,
`dart format --output=none --set-exit-if-changed lib test`, `flutter analyze`,
`flutter test`, `flutter build web`. Encerrar servidor Flutter antes de build
na mesma pasta. Demonstração segue [README](../../README.md), API 8080/web 3000;
não apagar volume. Registrar widgets, web e Android separadamente, dados,
versões, comandos, resultados, critérios cobertos e impedimentos.

Na etapa de especificação foi executada validação documental: links, referências,
OpenAPI, schemas/exemplos e consistência entre regras, tarefas e contrato.
Esses checks documentais não equivaliam a teste do comportamento naquela etapa.
Os resultados atuais da implementação constam de [validation.md](validation.md).
