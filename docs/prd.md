# PRD — FinTrack

| Campo | Valor |
| --- | --- |
| Produto | FinTrack |
| Versão do documento | 0.6 (evoluções 005 e 006 aprovadas) |
| Data | 2026-12-28 |
| Status | Recortes anteriores preservados; edição aprovada (§13), implementação e validação registradas separadamente; aceite multiplataforma permanece parcial |

## 1. Visão do produto

Evolução aprovada em 2026-12-26: ampliar o acompanhamento de despesas para
controle de receitas efetivamente recebidas e despesas, com resultado mensal.
A seção 12 registra essa ampliação e sua aprovação. As seções 2–11 preservam
o escopo e o histórico anterior; a exclusão inicial de receitas na seção 4.2
não é apagada; a aprovação da evolução não altera esse histórico.

O FinTrack é uma aplicação de controle financeiro pessoal destinada ao registro e ao acompanhamento de despesas. O usuário poderá acessar suas informações tanto por um aplicativo mobile quanto pelo navegador, sem precisar manter cadastros independentes em cada plataforma.

O produto será desenvolvido de forma incremental, como um projeto de portfólio de engenharia de software full stack, com foco na qualidade, na rastreabilidade dos requisitos e na integridade dos dados.

## 2. Problema e público-alvo

Pessoas que desejam organizar suas finanças pessoais podem encontrar dificuldades para registrar gastos de maneira consistente, consultar despesas anteriores e entender quanto gastaram em determinado mês.

O público-alvo inicial são pessoas que desejam acompanhar despesas pessoais registradas manualmente, utilizando celulares e computadores.

## 3. Objetivos do MVP

- Permitir o registro manual de despesas em poucos passos.
- Disponibilizar o histórico de despesas e a consulta por período.
- Apresentar o total de despesas de um mês selecionado, com precisão monetária.
- Oferecer as mesmas funcionalidades essenciais nas experiências mobile e web.
- Manter os registros persistidos e disponíveis para consulta nas duas plataformas, quando vinculadas ao mesmo perfil ou contexto de demonstração.

## 4. Escopo do MVP

### 4.1 Funcionalidades incluídas

| ID | Funcionalidade | Prioridade |
| --- | --- | --- |
| RF-001 | Cadastro manual de despesas | Obrigatória |
| RF-002 | Listagem de despesas cadastradas | Obrigatória |
| RF-003 | Filtro de despesas por período | Obrigatória |
| RF-004 | Resumo mensal de despesas | Obrigatória |
| RF-005 | Acesso às funcionalidades essenciais em mobile e web | Obrigatória |

### 4.2 Fora do escopo inicial

- Integrações com instituições financeiras, Open Finance e importação automática de extratos.
- Transferências, pagamentos, PIX ou qualquer movimentação de dinheiro real.
- Gestão de receitas, investimentos, cartões e orçamentos.
- Edição e exclusão de despesas pela interface, até serem especificadas e aprovadas em uma próxima etapa.
- Sincronização offline e notificações automatizadas.
- Relatórios avançados e exportação de dados.

O FinTrack registrará informações sobre despesas; não executará operações financeiras.

## 5. Requisitos funcionais

### RF-001 — Cadastro de despesas

Como usuário, quero registrar uma despesa para manter meu histórico de gastos atualizado.

O sistema deve permitir informar:

| Campo | Obrigatório | Descrição |
| --- | --- | --- |
| Descrição | Sim | Identificação ou breve descrição da despesa. |
| Categoria | Sim | Classificação da despesa, como alimentação ou transporte. |
| Valor | Sim | Valor monetário da despesa em reais (BRL, premissa inicial do MVP). |
| Data da despesa | Sim | Data em que a despesa ocorreu. |

O sistema deve validar os dados, confirmar o cadastro somente após a persistência do registro e informar erros de forma compreensível. Entradas inválidas não devem gerar registros persistidos.

### RF-002 — Listagem de despesas

Como usuário, quero consultar minhas despesas registradas para acompanhar meu histórico.

O sistema deve exibir a descrição, a categoria, o valor e a data de cada despesa. A listagem deve apresentar as despesas mais recentes primeiro, considerando a data da despesa, e informar quando não houver registros a exibir.

No recorte [001 — Despesas](../specs/001-despesas/spec.md), aprovado em
2026-12-20, o desempate é pelo identificador UUID crescente. A demonstração
retorna todos os registros, sem paginação ou truncamento silencioso.

### RF-003 — Filtro por período

Como usuário, quero selecionar um intervalo de datas para acompanhar meus gastos em períodos específicos.

O sistema deve permitir selecionar uma data inicial e uma data final, ambas inclusivas, exibir somente as despesas do período e oferecer uma forma de remover o filtro. Intervalos inválidos devem ser rejeitados com uma mensagem clara. A ausência de resultados não deve ser tratada como erro.

O recorte [002 — Filtro por período](../specs/002-filtro-periodo/spec.md),
aprovado em 2026-12-21, detalha o par opcional no GET e a interação Flutter.
Limites futuros de consulta são permitidos; cadastro continua rejeitando
datas futuras. Filtrar aplica o período explicitamente, Limpar consulta tudo
e o cadastro confirmado mantém o período aplicado. Implementação e evidências
constam do [relatório 002](../specs/002-filtro-periodo/validation.md), incluindo
a retomada web real em 2026-12-23. Aceite Android/RF-005 permanece pendente.

### RF-004 — Resumo mensal

Como usuário, quero visualizar o total de despesas de um mês para compreender meus gastos mensais.

O sistema deve permitir consultar um mês e um ano, identificar o período exibido e apresentar a soma dos valores das despesas ocorridas nesse mês. O resumo deve considerar apenas as despesas desse período, independentemente do filtro aplicado à listagem.

Quando não houver despesas no mês, o total deverá ser R$ 0,00.

O recorte [003 — Resumo mensal](../specs/003-resumo-mensal/spec.md), aprovado
em 2026-12-22, detalha seleção independente, agregação decimal no PostgreSQL,
contrato HTTP, seleção de meses futuros e atualização após cadastro confirmado.
Na retomada de 2026-12-23, back-end e interface Flutter tiveram a suíte
completa aprovada (214 testes Java, 69 Flutter e build web), além de fluxo
web real com cadastro, cálculo exato, persistência e recuperação de falhas.
O [relatório 003](../specs/003-resumo-mensal/validation.md) registra evidências
de CA-005, parcela de CA-006, CA-011 e os limites do aceite multiplataforma.

### RF-005 — Acesso multiplataforma

Como usuário, quero acessar o FinTrack pelo celular e pelo navegador para gerenciar minhas despesas em diferentes dispositivos.

O sistema deve disponibilizar RF-001 a RF-004 nas duas plataformas. Registros realizados em uma delas deverão ser consultáveis na outra após uma nova consulta bem-sucedida ao serviço, considerando o mesmo perfil ou contexto de demonstração.

## 6. Regras de negócio

| ID | Regra |
| --- | --- |
| RN-001 | O valor de uma despesa deve estar entre R$ 0,01 e R$ 999.999.999,99, inclusive, com no máximo duas casas decimais. Não arredondar ou truncar uma entrada inválida, inclusive quando a terceira casa for zero. |
| RN-002 | Descrição e categoria são obrigatórias. A descrição deve conter de 1 a 120 pontos de código Unicode após trim, preservar espaços internos e rejeitar U+0000. Categorias predefinidas: ALIMENTACAO, TRANSPORTE, MORADIA, SAUDE, EDUCACAO, LAZER e OUTROS. Códigos devem corresponder exatamente às opções. |
| RN-003 | A data da despesa deve ser válida no calendário, com ano de 0001 a 9999, e não posterior à data atual calculada pelo servidor em America/Sao_Paulo. Hoje é permitido. Filtros e resumos utilizam essa data civil, não a data em que o registro foi criado. |
| RN-004 | Na filtragem por período, a data inicial deve ser menor ou igual à data final. Despesas nas datas-limite devem ser incluídas. |
| RN-005 | O total mensal é a soma dos valores das despesas compreendidas no mês e ano selecionados. |
| RN-006 | O recorte 001 utiliza exclusivamente BRL, com apresentação e saída monetária em duas casas decimais; essa moeda permanece a premissa do MVP. Na API, valores são strings decimais. Conversão de moedas não faz parte do escopo. |

O conjunto exato de whitespace para trim, as representações de entrada e os
erros estão na [especificação aprovada](../specs/001-despesas/spec.md).
Cadastros com conteúdo igual são permitidos; não há deduplicação automática.

## 7. Requisitos não funcionais

| ID | Requisito | Como verificar |
| --- | --- | --- |
| RNF-001 | Compatibilidade multiplataforma: as funcionalidades essenciais devem funcionar em mobile e web, com interfaces adaptadas ao tamanho da tela. | Repetir os fluxos principais em um dispositivo ou emulador mobile e em um navegador definidos para o MVP. |
| RNF-002 | Persistência e consistência: um cadastro confirmado deve continuar disponível após reabrir a aplicação e após reiniciar o serviço, sem depender exclusivamente de dados locais do cliente. | Cadastrar uma despesa, reiniciar o serviço e consultar o registro em ambas as plataformas. |
| RNF-003 | Precisão monetária: valores devem ser preservados do cadastro à consulta e ao cálculo do resumo, sem diferenças decorrentes de aproximações numéricas. | Verificar valores decimais e somas exatas nos testes de aceitação. |
| RNF-004 | Usabilidade: formulários e consultas devem apresentar estados de carregamento, sucesso, erro e ausência de dados quando aplicáveis. Erros de comunicação não podem ser apresentados como cadastros bem-sucedidos. | Simular operações válidas, inválidas, consultas vazias e indisponibilidade do serviço. |
| RNF-005 | Privacidade e proteção de dados: o desenvolvimento e a demonstração inicial devem utilizar dados fictícios em ambiente controlado. O acesso público ou o uso de dados reais exige definição e validação prévias de identidade, autorização e isolamento de dados entre usuários. | Verificar as restrições do ambiente de demonstração; antes de qualquer uso real, validar os requisitos definidos no ADR de segurança. |
| RNF-006 | Acessibilidade básica: os campos devem ter rótulos identificáveis; mensagens importantes devem ser compreensíveis sem depender exclusivamente de cores. Na web, os fluxos essenciais devem permitir navegação por teclado. | Testar o preenchimento, a consulta e os estados de erro com os recursos de interação aplicáveis à plataforma. |

## 8. Critérios de aceitação do MVP

Os cenários abaixo são uma referência inicial para validação. A especificação de cada funcionalidade poderá detalhar casos adicionais sem alterar o escopo aprovado.

| ID | Cenário de aceitação | Rastreabilidade |
| --- | --- | --- |
| CA-001 | Dada uma despesa válida de R$ 85,50, com descrição, categoria e data, ao confirmar o cadastro, o sistema informa sucesso e a despesa aparece na listagem, com seu valor apresentado em reais. | RF-001, RF-002, RN-001, RN-002, RN-003, RN-006 |
| CA-002 | Dado um valor zero, negativo ou com mais de duas casas decimais, ou um campo obrigatório inválido, ao tentar cadastrar a despesa, o sistema informa o erro e não cria o registro. | RF-001, RN-001, RN-002, RN-003 |
| CA-003 | Dadas despesas nas datas 01/11/2026, 30/11/2026 e 01/12/2026, ao filtrar de 01/11/2026 a 30/11/2026, somente as duas despesas de novembro são exibidas, com a mais recente primeiro. Ao remover o filtro, os três registros voltam a aparecer. | RF-002, RF-003, RN-003, RN-004 |
| CA-004 | Dado um período cuja data inicial é posterior à final, ao aplicar o filtro, o sistema informa que o intervalo é inválido. | RF-003, RN-004 |
| CA-005 | Dadas duas despesas de novembro de R$ 85,50 e R$ 14,50 e uma despesa de dezembro de R$ 20,00, ao consultar o resumo de novembro de 2026, o total exibido é R$ 100,00. | RF-004, RN-005, RNF-003 |
| CA-006 | Dado um mês sem despesas, ao consultar seu resumo, o sistema exibe R$ 0,00. Uma listagem sem resultados apresenta um estado vazio compreensível. | RF-002, RF-003, RF-004, RNF-004 |
| CA-007 | Dado um registro confirmado no mobile, ao abrir ou atualizar a consulta na web utilizando o mesmo contexto de dados, o registro aparece com os mesmos valores; o fluxo inverso também funciona. | RF-005, RNF-001, RNF-002 |
| CA-008 | Dado um registro confirmado, após reabrir a aplicação e reiniciar o serviço, o histórico e o resumo continuam consistentes. | RNF-002, RNF-003 |
| CA-009 | Dado que o serviço está indisponível durante uma tentativa de cadastro, o usuário recebe uma indicação de falha ou de resultado pendente de confirmação, e a interface não declara sucesso sem confirmação. | RF-001, RNF-004 |
| CA-010 | Dados os fluxos essenciais disponíveis, o usuário consegue cadastrar e consultar despesas em uma interface mobile e em um navegador, com campos rotulados e mensagens que não dependem exclusivamente de cores. Na web, os fluxos essenciais também são navegáveis por teclado. | RF-005, RNF-001, RNF-006 |
| CA-011 | Dadas duas despesas válidas de R$ 0,10 e R$ 0,20 no mesmo mês, ao consultar o resumo correspondente, o total é exatamente R$ 0,30. | RF-004, RN-005, RN-006, RNF-003 |
| CA-012 | Enquanto PD-001 estiver pendente, a entrega do MVP é limitada a uma demonstração controlada com dados fictícios. Uma entrega para uso real só será aceita após validação dos requisitos de proteção e isolamento de dados definidos no ADR de segurança. | RNF-005 |

## 9. Decisões de produto e questões em aberto

As perguntas originais são preservadas abaixo. A aprovação de 2026-12-20
resolve as regras de cadastro/listagem, sem concluir o MVP ou aprovar uso real.

| ID | Questão | Situação | Decisão ou momento de resolução |
| --- | --- | --- | --- |
| PD-001 | O MVP será uma demonstração controlada de perfil único ou contemplará cadastro e autenticação de usuários? | Resolvida para o recorte 001; identidade futura permanece aberta. | Aprovada demonstração local com dados fictícios, perfil único, sem autenticação ou publicação para uso real. Decidir identidade, autorização e isolamento antes de qualquer ampliação para acesso público/uso real. |
| PD-002 | Quais sistemas operacionais mobile, navegadores e versões serão oficialmente suportados no primeiro lançamento? | Aberta. | Antes de definir a matriz de compatibilidade e validação do lançamento. |
| PD-003 | As categorias serão predefinidas ou cadastradas pelo usuário? Quais serão os limites de texto e de valor? | Resolvida em 2026-12-20. | Sete categorias predefinidas, descrição de 1 a 120 pontos de código após trim e valor positivo até 999999999.99 BRL, conforme RN-001/RN-002 e a especificação 001. |
| PD-004 | Serão permitidas despesas com data futura? | Resolvida em 2026-12-20. | Não. Comparar com a data atual do servidor em America/Sao_Paulo; aceitar hoje. |
| PD-005 | Quais são as metas mensuráveis de desempenho e disponibilidade, considerando o volume esperado de dados? | Aberta. | Após definir os cenários de uso e medir uma linha de base. |

Persistência, API e Flutter, incluindo filtro e resumo, estão implementados.
Os fluxos web foram validados com API/PostgreSQL reais. O aceite integrado
permanece parcial por Android e demais pendências identificadas no
[relatório 003](../specs/003-resumo-mensal/validation.md).
O [relatório 001](../specs/001-despesas/validation.md) preserva a revisão anterior.
A restrição a demonstração controlada e dados
fictícios continua vigente. Não há aprovação de autenticação, publicação,
uso real, matriz oficial de plataformas ou metas de desempenho.

## 10. Definição de pronto

O MVP estará concluído quando:

- [ ] Os requisitos obrigatórios tiverem especificações aprovadas e critérios de aceitação atendidos.
- [ ] Os fluxos de cadastro, listagem, filtro e resumo forem validados nas duas plataformas previstas.
- [ ] Os testes automatizados pertinentes passarem e os cenários de aceitação tiverem evidências de validação.
- [ ] Não houver regressões conhecidas que impeçam os fluxos essenciais nem exposição de credenciais ou dados reais.
- [ ] A documentação de execução e as decisões arquiteturais relevantes estiverem atualizadas.
- [ ] As decisões em aberto que condicionam o tipo de entrega tiverem sido resolvidas ou expressamente adiadas, respeitando as restrições de demonstração e privacidade.

## 11. Rastreabilidade e documentação relacionada

- [ADR-0001 — Escolha da stack tecnológica](adr/0001-escolha-stack-tecnologia.md): decisão técnica para atender aos requisitos deste PRD.
- [Especificação 001 — Despesas](../specs/001-despesas/spec.md): regras aprovadas e rastreabilidade de RF-001/RF-002, com cobertura parcial dos critérios compostos do MVP.
- [ADR-0005 — Dinheiro](adr/0005-representacao-monetaria.md), [ADR-0006 — Migrações](adr/0006-migracoes-com-flyway.md) e [ADR-0007 — API](adr/0007-contrato-http-de-despesas.md): decisões aceitas para a implementação do recorte.
- As próximas funcionalidades serão detalhadas em `specs/`, com especificação, plano técnico, tarefas e critérios de aceitação rastreáveis.
- [Especificação 002 — Filtro por período](../specs/002-filtro-periodo/spec.md) e [ADR-0008](adr/0008-filtro-periodo-no-get-de-despesas.md): evolução aprovada do GET, preservando o histórico do recorte 001.
- [Especificação 003 — Resumo mensal](../specs/003-resumo-mensal/spec.md) e [ADR-0009](adr/0009-resumo-mensal-de-despesas.md): contrato e agregação mensal aprovados; validação por etapa.

Este PRD descreve o comportamento e os limites do produto. Decisões de arquitetura devem ser registradas em ADRs. Lacunas de requisito devem ser esclarecidas antes da implementação correspondente; alterações de escopo devem atualizar a documentação antes de orientar o código.

## 12. Evolução proposta — Receitas e resultado financeiro mensal

**Status: evolução aprovada em 2026-12-26 pelo responsável pelo produto nesta sessão. Implementação autorizada; aceite registrado separadamente.**
O MVP original excluía gestão de receitas. A nova entrega aprovada acrescenta-as,
preservando RF-001–005, RN-001–006, contratos de despesas e specs anteriores.
Esta seção amplia o escopo a partir da aprovação; não altera retroativamente
o significado das entregas 001–004 ou suas evidências e pendências.

| ID novo | Requisito aprovado em 2026-12-26 |
| --- | --- |
| RF-006 | Cadastrar receitas efetivamente recebidas, com descrição, categoria predefinida, valor BRL e data de recebimento; confirmar após persistência. |
| RF-007 | Listar receitas completas ou por período inclusivo, ordenadas por data de recebimento decrescente e UUID crescente, com estados e filtros próprios. |
| RF-008 | Consultar total de receitas, total de despesas e resultado do mês (receitas menos despesas), do mesmo mês selecionado, independente dos filtros das duas listagens. Uma única seção mensal e seletor compartilhado substituem a apresentação anterior; endpoint de resumo de despesas permanece disponível. |
| RN-007 | Receita adota descrição com trim Unicode e 1–120 pontos de código, rejeição de U+0000 e valor positivo 0.01–999999999.99, sem arredondar/terceira casa, conforme despesas. Categorias exatas: SALARIO, FREELANCE, RENDIMENTOS, REEMBOLSO, VENDAS, PRESENTE, OUTROS. |
| RN-008 | Data civil válida 0001–9999, não futura em relação ao hoje do servidor em America/Sao_Paulo. Somente dinheiro já recebido; consultas por período ou mês podem incluir futuro. |
| RN-009 | Totais e resultado exatos em BRL com duas casas e sem teto individual, no mesmo snapshot. Resultado pode ser positivo, zero ou negativo; não representa saldo disponível/bancário e não acumula meses anteriores. Mês sem movimentos retorna três zeros; falha nunca retorna zero sintético. |

RF-006–008 devem atender RNF-001–006 nas duas plataformas, mantendo demonstração
controlada e dados fictícios. Contas bancárias, saldo inicial, transferências,
recorrências, recebimentos futuros, integrações bancárias, autenticação,
edição/exclusão e gráficos adicionais ficam fora desta evolução.

Os critérios aprovados AC-01–14, estratégia de testes, interface e decisões
estão na [spec 005](../specs/005-receitas-e-resultado-mensal/spec.md),
no [plano](../specs/005-receitas-e-resultado-mensal/plan.md), nas
[tarefas](../specs/005-receitas-e-resultado-mensal/tasks.md) e no
[contrato](../specs/005-receitas-e-resultado-mensal/contracts/openapi.yaml).
O [ADR-0010](adr/0010-receitas-e-resultado-mensal.md) compara tabela própria
com tabela unificada e registra a migração aditiva aprovada. Regras,
categorias, contrato, interface e persistência foram aprovados nesta sessão;
PD-002/PD-005 e o aceite Android anterior não são resolvidos por esta proposta.

## 13. Evolução proposta — Edição de lançamentos

**Status: evolução e decisões revisadas aprovadas em 2026-12-28 pelo responsável pelo produto nesta sessão; implementação autorizada, aceite separado.**

Esta evolução aprovada permite editar receitas e despesas existentes na web e no
Android. Preserva integralmente o histórico das seções 2–12, a exclusão de
edição no escopo inicial e no recorte 005, seus contratos e pendências de
aceite. A inclusão de edição foi aprovada nesta seção e na spec 006;
exclusão continua fora do escopo. A evolução 005 permanece aprovada.

| ID novo | Requisito ou regra aprovados em 2026-12-28 |
| --- | --- |
| RF-009 | Oferecer Editar em cada receita/despesa; consultar registro atual no servidor antes de preencher descrição, categoria, valor e data; salvar explicitamente no mesmo registro e confirmar somente após persistência. Cancelar antes do envio não altera o banco; sem salvamento automático. |
| RF-010 | Após edição confirmada, atualizar a lista do tipo e o resumo financeiro do mês aplicado, preservando filtros, mês, seleções ainda não aplicadas e estado da outra aba. Se a data sair do filtro, confirmar e mostrar a lista correspondente ao filtro. Falhas de consulta posteriores mantêm a confirmação e permitem nova tentativa da consulta. |
| RN-010 | Edição preserva id e tipo e substitui os quatro campos editáveis completos, com as mesmas validações, categorias e normalização do cadastro correspondente (RN-001–003/006–008); registro ausente não é criado. |
| RN-011 | Impedir sobrescrita silenciosa entre clientes por versão na persistência e precondição de atualização. Leitura individual fornece ETag forte; PUT exige If-Match; versão ausente retorna 428 e conflito retorna 412. Preservar rascunho em conflito, sem mescla/reenvio automáticos; recarga que substitui rascunho requer confirmação explícita. Não adicionar campos incompatíveis aos corpos antigos. |
| RN-012 | Lista e resumo seguem períodos aplicados independentes, inclusive quando a edição muda mês ou deixa de satisfazer filtro. Consultas novas usam dados persistidos visíveis ao servidor; não há sincronização em tempo real. Resultado incerto exige consulta individual e nova ação explícita, sem inferir sucesso por igualdade dos dados. |

Aplicam-se RNF-001–006 e demonstração controlada com dados fictícios. Qualquer
migração será aditiva, preservará registros e não editará migrações aplicadas.
Fora do escopo: exclusão, conversão receita↔despesa, autenticação, alteração
geral de design e histórico completo de auditoria. PD-002/PD-005 e o aceite
multiplataforma anterior permanecem pendentes.

Regras ED-01–09 e critérios AC-01–15 aprovados estão na
[spec 006](../specs/006-edicao-lancamentos/spec.md), com
[plano e estratégia de testes](../specs/006-edicao-lancamentos/plan.md),
[tarefas](../specs/006-edicao-lancamentos/tasks.md) e
[contrato HTTP](../specs/006-edicao-lancamentos/contracts/openapi.yaml).
O [ADR-0011 aceito](adr/0011-edicao-condicional-de-lancamentos.md) registra
coluna de versão/@Version, ETag/If-Match, respostas HTTP e compatibilidade.
Implementação e evidências estão na
[validação 006](../specs/006-edicao-lancamentos/validation.md); aprovação não
equivale a aceite antecipado nem encerra pendências anteriores.
