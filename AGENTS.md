# Instruções de desenvolvimento — FinTrack

## Contexto

O FinTrack é uma aplicação de controle de despesas pessoais
para mobile e web.

Stack definida:
- Flutter e Dart no front-end.
- Java e Spring Boot no back-end.
- PostgreSQL como banco de dados.

O desenvolvimento segue Spec-Driven Development.

## Documentos de referência

Consulte os documentos pertinentes à tarefa:

- `docs/prd.md`: objetivos, escopo e requisitos do produto.
- `docs/adr/README.md`: índice das decisões arquiteturais.
- ADRs aceitos: decisões técnicas aplicáveis.
- `specs/`: especificações, planos e tarefas das funcionalidades,
  quando disponíveis.

Não trate decisões em aberto no PRD ou ADRs propostos
como decisões aprovadas.

## Organização

- `backend/`: aplicação Spring Boot.
- `frontend/`: aplicação Flutter para mobile e web.
- `docs/`: documentação e decisões arquiteturais.
- `specs/`: especificações por funcionalidade.
- `.github/workflows/`: integração contínua.

Crie os diretórios quando houver conteúdo correspondente.

## Execução das tarefas

- Mantenha as alterações relacionadas ao objetivo solicitado.
- Preserve alterações existentes que não pertençam à tarefa.
- Reutilize os padrões e componentes existentes quando adequados.
- Evite abstrações e dependências sem necessidade demonstrada.
- Respeite as decisões arquiteturais aceitas.
- Esclareça ambiguidades que alterem comportamento ou escopo
  antes de implementar a parte afetada.

## Requisitos e decisões

- Relacione mudanças de comportamento aos requisitos
  e critérios de aceitação aplicáveis.
- Atualize a documentação quando houver mudança aprovada
  no comportamento ou na arquitetura.
- Registre decisões arquiteturais relevantes em ADRs.
- Preserve o histórico de decisões substituídas.
- Não modifique requisitos apenas para acomodar
  uma implementação divergente.

## Validação

- Para alterações de documentação, confira caminhos,
  links relativos e consistência entre os arquivos.
- Para alterações de código, execute as verificações
  pertinentes à mudança.
- Adicione ou ajuste testes quando houver mudança
  de comportamento.
- Marque tarefas como concluídas somente após verificar
  seus critérios de aceitação.
- Informe verificações não executadas e seus motivos.

As aplicações ainda não foram inicializadas.
Os comandos de build e testes serão documentados
após a configuração de cada componente.

## Dados e configuração

- Utilize dados fictícios no desenvolvimento.
- Mantenha credenciais fora do repositório.
- Utilize valores de exemplo nos arquivos de configuração
  destinados ao versionamento.

## Git

- Crie commits e realize pushes somente quando solicitado.
- Agrupe alterações em unidades lógicas de trabalho.
- Utilize mensagens curtas e descritivas, em inglês.
- Siga o formato `tipo: descrição`.
- Utilize `docs`, `chore`, `feat`, `fix`, `test` ou `refactor`,
  conforme a natureza da alteração.

## Comunicação

Explique o resultado em português, informando:

- O que mudou.
- Como foi verificado.
- Quais pendências afetam a entrega.

## Ambiente local

O PostgreSQL é executado pelo Docker Compose na raiz.

- Validar configuração: `docker compose config --quiet`.
- Iniciar banco: `docker compose up -d --wait`.
- Consultar estado: `docker compose ps`.
- Consultar logs: `docker compose logs --tail 50 postgres`.
- Encerrar preservando os dados: `docker compose down`.

O `.env` contém configurações locais e não deve ser versionado.
O `.env.example` documenta as variáveis necessárias.