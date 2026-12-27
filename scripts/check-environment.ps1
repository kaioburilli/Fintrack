$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$failed = $false
function Check-Tool($name, [string[]]$arguments, $hint) {
    if (Get-Command $name -ErrorAction SilentlyContinue) {
        & $name @arguments
        if ($LASTEXITCODE -eq 0) { return }
    }
    Write-Warning "$name indisponivel. $hint"
    $script:failed = $true
}
$PSVersionTable.PSVersion.ToString()
Check-Tool git '--version' 'Confira o PATH.'
Check-Tool java '--version' 'Selecione o JDK 21.'
Check-Tool javac '-version' 'Confira JAVA_HOME e PATH do JDK 21.'
Check-Tool docker @('compose','version') 'Verifique o Docker Compose.'
Check-Tool docker @('info','--format','{{.ServerVersion}}') 'Inicie o Docker Desktop.'
Check-Tool flutter '--version' 'Confira o Flutter stable no PATH.'
Check-Tool dart '--version' 'Confira o bin do Flutter no PATH.'
foreach ($file in '.env','compose.yaml','backend/mvnw.cmd','backend/.mvn/wrapper/maven-wrapper.properties','frontend/pubspec.yaml','frontend/pubspec.lock') {
    if (!(Test-Path -LiteralPath (Join-Path $root $file) -PathType Leaf)) {
        Write-Warning "Confira $file. Para criar o .env use .env.example."
        $failed = $true
    }
}
if ($failed) { exit 1 }
exit 0
