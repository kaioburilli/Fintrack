$ErrorActionPreference = 'Stop'
if (!(Get-Command flutter -ErrorAction SilentlyContinue)) { throw 'Disponibilize Flutter stable no PATH.' }
Push-Location (Join-Path (Split-Path $PSScriptRoot) 'frontend')
try {
    flutter run -d web-server --web-hostname localhost --web-port 3000 --dart-define=API_BASE_URL=http://localhost:8080
    exit $LASTEXITCODE
} finally {
    Pop-Location
}
