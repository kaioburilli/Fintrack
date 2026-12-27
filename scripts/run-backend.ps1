$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
Set-Location (Join-Path $root 'backend')
if (!(Test-Path .\mvnw.cmd) -or !(Get-Command javac -ErrorAction SilentlyContinue)) {
    throw 'Confira o Maven Wrapper e o JDK 21.'
}
$config = Join-Path $root '.env'
if (!(Test-Path $config)) { throw 'Crie .env a partir de .env.example.' }
$settings = @{}
foreach ($line in Get-Content -LiteralPath $config -Encoding UTF8) {
    if ($line -cmatch '^(POSTGRES_DB|POSTGRES_USER|POSTGRES_PASSWORD|POSTGRES_PORT)=(.*)$') {
        $key = $Matches[1]
        $value = $Matches[2]
        if ($settings.ContainsKey($key) -or !$value -or $value -match '^["'']|\$|\s+#') {
            throw "Confira o valor literal e unico de $key no .env."
        }
        $settings[$key] = $value
    }
}
foreach ($key in 'POSTGRES_DB','POSTGRES_USER','POSTGRES_PASSWORD','POSTGRES_PORT') {
    if (!$settings[$key]) { throw "Defina $key no .env." }
}
docker compose exec -T postgres pg_isready -q
if ($LASTEXITCODE) { throw 'Execute docker compose up -d --wait na raiz.' }
# Limitar as variaveis ao processo filho e restaurar a sessao ao sair.
$previous = @{}
try {
    foreach ($key in $settings.Keys) {
        $previous[$key] = [Environment]::GetEnvironmentVariable($key)
        [Environment]::SetEnvironmentVariable($key, $settings[$key])
    }
    .\mvnw.cmd spring-boot:run
    exit $LASTEXITCODE
} finally {
    foreach ($key in $previous.Keys) {
        [Environment]::SetEnvironmentVariable($key, $previous[$key])
    }
    Set-Location $root
}
