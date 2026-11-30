# Instala a versao mais recente do Treinos JM no celular ligado por USB.
# Uso: de dois cliques em "Instalar no celular.bat" (na pasta acima) ou rode este script.
#   -Apk <arquivo>   instala um APK especifico em vez de baixar o mais recente
#   -Branch <nome>   baixa o APK do ultimo build daquele branch (precisa do GitHub CLI logado)
param(
    [string]$Apk = "",
    [string]$Branch = ""
)

$ErrorActionPreference = "Stop"
$Repo = "marvinds-ribeiro/Treinos-JM"
$Package = "com.aistudio.treinosmv.kxzpqr"
$Activity = "com.example.MainActivity"
$Root = Split-Path -Parent $PSScriptRoot
$Tools = Join-Path $PSScriptRoot "platform-tools"
$Downloads = Join-Path $Root "local\apk"

function Write-Step($text) { Write-Host ""; Write-Host "== $text" -ForegroundColor Cyan }
function Write-Problem($text) { Write-Host $text -ForegroundColor Yellow }

function Get-Adb {
    $found = Get-Command adb -ErrorAction SilentlyContinue
    if ($found) { return $found.Source }
    $local = Join-Path $Tools "adb.exe"
    if (Test-Path $local) { return $local }

    Write-Step "Baixando as ferramentas USB do Android (Google, cerca de 7 MB)"
    $zip = Join-Path $env:TEMP "platform-tools-windows.zip"
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri "https://dl.google.com/android/repository/platform-tools-latest-windows.zip" -OutFile $zip -UseBasicParsing
    Expand-Archive -Path $zip -DestinationPath $PSScriptRoot -Force
    Remove-Item $zip -Force
    if (-not (Test-Path $local)) { throw "Nao consegui preparar o adb em $Tools." }
    return $local
}

function Get-LatestApk {
    New-Item -ItemType Directory -Force -Path $Downloads | Out-Null
    $target = Join-Path $Downloads "treinos-jm.apk"

    if ($Branch -eq "") {
        Write-Step "Baixando a versao mais recente publicada"
        try {
            [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
            Invoke-WebRequest -Uri "https://github.com/$Repo/releases/latest/download/treinos-jm.apk" -OutFile $target -UseBasicParsing
            return $target
        } catch {
            Write-Problem "Ainda nao ha versao publicada. Vou procurar o ultimo build no GitHub."
        }
    }

    $gh = Get-Command gh -ErrorAction SilentlyContinue
    if (-not $gh) { throw "Sem versao publicada e sem o GitHub CLI (gh) para baixar o build. Instale o gh ou informe -Apk <arquivo>." }

    Write-Step "Baixando o ultimo build do GitHub"
    $listArgs = @("run", "list", "--repo", $Repo, "--workflow", "android.yml", "--status", "success", "--limit", "1", "--json", "databaseId", "--jq", ".[0].databaseId")
    if ($Branch -ne "") { $listArgs += @("--branch", $Branch) }
    $runId = (& gh @listArgs | Out-String).Trim()
    if ($runId -eq "") { throw "Nao encontrei nenhum build concluido no GitHub." }
    if (Test-Path $target) { Remove-Item $target -Force }
    & gh run download $runId --repo $Repo --name treinos-jm-apk --dir $Downloads
    if (-not (Test-Path $target)) { throw "O build $runId nao trouxe o arquivo treinos-jm.apk." }
    return $target
}

function Wait-ForDevice($adb) {
    Write-Step "Procurando o celular"
    & $adb start-server | Out-Null
    for ($try = 0; $try -lt 30; $try++) {
        $lines = (& $adb devices) | Select-Object -Skip 1 | Where-Object { $_.Trim() -ne "" }
        $ready = @($lines | Where-Object { $_ -match "\tdevice$" })
        $waiting = @($lines | Where-Object { $_ -match "\tunauthorized$" })
        if ($ready.Count -eq 1) { return ($ready[0] -split "\t")[0] }
        if ($ready.Count -gt 1) { throw "Ha mais de um celular ligado. Deixe so um conectado e rode de novo." }
        if ($waiting.Count -gt 0) {
            if ($try -eq 0) { Write-Problem "Desbloqueie o celular e toque em PERMITIR na pergunta de depuracao USB." }
        } elseif ($try -eq 0) {
            Write-Problem "Ligue o celular no cabo USB com a depuracao USB ativada (Opcoes do desenvolvedor)."
        }
        Start-Sleep -Seconds 2
    }
    throw "Nenhum celular autorizado apareceu em 1 minuto."
}

try {
    $adb = Get-Adb
    if ($Apk -eq "") { $Apk = Get-LatestApk }
    if (-not (Test-Path $Apk)) { throw "Arquivo nao encontrado: $Apk" }
    $serial = Wait-ForDevice $adb
    $model = (& $adb -s $serial shell getprop ro.product.model | Out-String).Trim()

    Write-Step "Instalando em $model"
    $output = (& $adb -s $serial install -r $Apk 2>&1 | Out-String)
    if ($output -notmatch "Success") {
        if ($output -match "INSTALL_FAILED_UPDATE_INCOMPATIBLE" -or $output -match "signatures do not match") {
            Write-Problem "O celular tem uma versao assinada por outra chave (por exemplo, a instalada pelo AI Studio)."
            Write-Problem "Para trocar, a versao antiga precisa ser removida. Os dados da nuvem (login Google) continuam salvos;"
            Write-Problem "dados do modo 'sem conta' que estiverem so neste celular serao apagados."
            $answer = Read-Host "Remover a versao antiga e instalar a nova? (s/n)"
            if ($answer -notmatch "^[sS]") { throw "Instalacao cancelada." }
            & $adb -s $serial uninstall $Package | Out-Null
            $output = (& $adb -s $serial install $Apk 2>&1 | Out-String)
        }
        if ($output -notmatch "Success") { throw "A instalacao falhou:`n$output" }
    }

    Write-Step "Abrindo o app"
    $startArgs = @("-s", $serial, "shell", "am", "start", "-n", "$Package/$Activity")
    $tokenFile = Join-Path $Root "local\appcheck-debug-token.txt"
    if (Test-Path $tokenFile) {
        $token = (Get-Content $tokenFile -Raw).Trim()
        if ($token -ne "") { $startArgs += @("--es", "FIREBASE_APPCHECK_DEBUG_TOKEN", $token) }
    }
    & $adb @startArgs | Out-Null

    Write-Host ""
    Write-Host "Pronto: Treinos JM instalado em $model." -ForegroundColor Green
} catch {
    Write-Host ""
    Write-Host "Nao deu certo: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
