# ADR-0011 — Edição condicional de lançamentos

| Campo | Valor |
| --- | --- |
| Status | Aceita |
| Data | 2026-12-28 |
| Aprovação | Especificação e decisões revisadas aprovadas pelo responsável pelo produto em 2026-12-28 nesta sessão; implementação autorizada. |
| Referências | [Spec 006](../../specs/006-edicao-lancamentos/spec.md), [Plano](../../specs/006-edicao-lancamentos/plan.md), [OpenAPI](../../specs/006-edicao-lancamentos/contracts/openapi.yaml), [PRD §13](../prd.md#13-evolução-proposta--edição-de-lançamentos) |

## Contexto e critérios

Web e Android podem carregar e editar o mesmo lançamento. Gravação sem
precondição perderia silenciosamente a alteração de outro cliente. O cadastro
possui validações explícitas e DTOs fechados; acrescentar version aos corpos
antigos quebraria clientes estritos. Expenses e incomes são tabelas distintas,
com UUID e migrações V1/V2; dados e histórico devem ser preservados.

Critérios: impedir lost update na persistência, manter contratos anteriores,
adicionar quatro operações individuais sem upsert, reutilizar domínio,
confirmar somente commit e evitar mudança geral da interface/dependências.
ADRs aceitos 0005–0010 continuam vigentes. Esta proposta amplia o escopo de
operações dos ADRs 0007/0010, que registravam ausência de GET individual,
sem reescrever suas decisões históricas ou alterar POST/listas/resumos.

## Alternativas avaliadas

| Alternativa | Avaliação |
| --- | --- |
| Última gravação vence | Simples, mas permite perda de dados entre clientes; rejeitada na proposta. |
| Versão apenas no cliente ou comparação antes de salvar | Não fecha a corrida entre leitura e UPDATE/commit. |
| Campo version nos DTOs antigos | Expõe persistência e viola schemas fechados/compatibilidade; novo envelope individual também duplicaria representações sem necessidade. |
| Lock pessimista entre abertura e envio | Exigiria manter transação/lock durante interação humana; inadequado para clientes HTTP desconectáveis. Lock só durante PUT não detecta leitura antiga sem versão. |
| updatedAt/Last-Modified | Granularidade temporal e relógios tornam a comparação menos direta; não são necessários para este domínio. |
| Coluna @Version + ETag forte no GET + If-Match obrigatório no PUT | Proteção do banco mais protocolo interoperável, sem mudar corpos antigos; alternativa recomendada. |
| PATCH ou novo recurso genérico de lançamentos | Aumenta regras de atualização parcial/tipos sem requisito; PUT de campos completos já atende. |

## Decisão aceita e justificativa

Adicionar em cada tabela version BIGINT NOT NULL DEFAULT 0 e CHECK não
negativa por nova migração Flyway (V3 se livre); mapear @Version. Não editar
migrações aplicadas, recriar tabelas, copiar ids ou excluir dados. Manter
ddl-auto=validate, clean desabilitado e índices/checks existentes.

GET individual retorna DTO já existente e ETag forte do mesmo snapshot,
com identidade do tipo/id, versão e revisão de representação r1. Serialização
determinística deve garantir força da tag; revisão de formato/variantes exige
rever o sufixo. Cliente trata tag como opaca e não numérica. Não colocar
versão/tipo em DTOs antigos nem exigir novos headers nas operações antigas.

PUT substitui exatamente description/category/amount/data do tipo, preserva
id e tipo, não cria inexistente e aplica as regras atuais. Exige uma tag
forte explícita copiada do GET: perfil restrito rejeita wildcard/listas/tags
fracas com 400; ausente é 428; diferente é 412. 404 para inexistente após
validações anteriores conforme spec. Não usar 409 para precondição de versão
falha: 412 expressa diretamente a falha de If-Match. Rejeições não escrevem.

O serviço compara ETag e atualiza entidade gerenciada em transação. O UPDATE
verifica @Version e incrementa em mudança efetiva, impedindo corrida após a
comparação inicial. No-op também consome versão por incremento otimista
forçado até commit: dois PUTs com a mesma tag não podem ambos confirmar.
A→B→A não restaura versão anterior. Conflito no flush ou
commit causa rollback e 412, nunca retry automático ou 200 por dados iguais.
O handler deve capturar exceções traduzidas de locking antes do genérico.

200 de PUT somente após commit, com DTO normalizado. Não enviar ETag ou
Last-Modified no sucesso do PUT: entrada sofre trim/normalização e é diferente
da representação de saída. A RFC 9110 §9.3.4 restringe validadores nesse caso.
Novo GET obtém tag para outra edição. Falha posterior não revoga confirmação.
Manter no-store em todas as respostas, mídia e Problem Details existentes;
estender novos códigos/URNs apenas para as novas operações.

CORS nas rotas individuais permite GET/PUT, Content-Type/Accept/If-Match,
expõe ETag e atende preflight sem domínio/banco. Preservar exclusivamente
http://localhost:3000, sem credenciais, e regras antigas de coleções/resumos;
não permitir PUT em /expenses/summary por colisão com regra de id.

Cliente realiza GET ao abrir, preserva rascunho em conflito/incerteza e exige
confirmação para substituí-lo com novo GET. Não trocar só a tag nem mesclar
automaticamente. Confirmação da escrita e recargas de lista/resumo têm estados
independentes; filtros/mês aplicados e campos ainda não aplicados são mantidos.
Um GET de recuperação não prova autoria de escrita perdida. Sem autosave,
reenvio automático ou promessa de desfazer operação já enviada.

## Consequências, riscos e revisão

Há uma leitura adicional por abertura, migração de duas tabelas e tratamento
explícito de 412/428 no cliente. Versão não substitui auditoria/autorização e
CORS não constitui segurança de usuário. Sem autenticação ou publicação.
Toda escrita suportada futura deve respeitar/incrementar a versão; scripts
SQL e bulk updates que a ignorem podem invalidar a proteção e não são uma
interface suportada. Backend anterior não oferece PUT; clientes antigos de
cadastro/consulta continuam atendidos pelo backend novo.

Provar compatibilidade operacional e migração em banco populado com
Testcontainers antes do aceite. Não operar escritores antigos que possam
atualizar sem versão, nem oferecer downgrade destrutivo/reinicialização de
versões; eventual correção de banco exige nova migração preservando dados.
Mudança futura da representação precisa revisar ETag forte. Crescimento de
listas e metas de desempenho permanecem PD-005; compatibilidade oficial e
aceite Android permanecem pendentes.

Testes devem coordenar duas transações após a leitura, incluir no-op,
mudança/restauração de conteúdo, erro no commit, CORS real e disputa web ×
Android. A estratégia completa e os critérios constam da spec/plano 006.
A aprovação foi registrada em 2026-12-28 nesta sessão; os status dos ADRs
anteriores são preservados. Implementação e evidências:
[validação 006](../../specs/006-edicao-lancamentos/validation.md).

## Referências técnicas

- [RFC 9110 §13.1.1 — If-Match e comparação forte](https://www.rfc-editor.org/rfc/rfc9110.html#section-13.1.1).
- [RFC 9110 §9.3.4 — PUT e validadores após transformação](https://www.rfc-editor.org/rfc/rfc9110.html#section-9.3.4).
- [RFC 6585 §3 — 428 Precondition Required](https://www.rfc-editor.org/rfc/rfc6585.html#section-3).
