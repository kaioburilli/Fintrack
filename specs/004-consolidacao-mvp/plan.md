# Plano de consolidação

1. Conferir o Git, [PRD](../../docs/prd.md), contratos, ADRs e evidências
   anteriores. Delimitar mudanças de interface usando os testes existentes.
2. Reproduzir lacunas, registrar causas e testar estados independentes.
   Reutilizar Testcontainers para calendário, dinheiro, HTTP e persistência.
3. Exercitar scripts no Windows e revisar o workflow Linux com os mesmos
   comandos das suítes locais. Preservar lockfile, V1 e volumes.
4. Usar Compose somente para demonstração. Conferir POST, GET e resumo com
   navegador real. Comparar com SELECT e repetir após reiniciar a API.
5. Registrar por plataforma o alcance de [C1 a C5](spec.md), falhas e
   impedimentos em [validação](validation.md). Revisar links e diff.
