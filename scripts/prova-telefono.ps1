# Aggiorna "Euro Coins TEST" sul telefono con un ramo, in un comando: unione nel worktree di prova, build, installazione.
#
#   .\scripts\prova-telefono.ps1              # il ramo in checkout
#   .\scripts\prova-telefono.ps1 -Ramo main
#
# Il worktree .claude/worktrees/prova-telefono ha i commit "SOLO PROVA" (altro applicationId, Pro acceso, niente R8, firma di debug):
# non si unisce mai. Senza R8 il giro costa circa 30 secondi invece di 2 minuti; R8 si prova una volta sola, con il .aab.
# Installa sempre sopra (install -r) e non disinstalla mai: l'app vera ha un altro nome e non si tocca.
param(
    [string]$Ramo = "",
    [string]$Telefono = "487e0cf2"
)
$ErrorActionPreference = "Stop"
$radice = Split-Path $PSScriptRoot -Parent
$prova = Join-Path $radice ".claude\worktrees\prova-telefono"
$pacchetto = "com.michele.eurocoins.prova"
if (-not $Ramo) { $Ramo = git -C $radice rev-parse --abbrev-ref HEAD }
if (-not (Test-Path "$prova\gradlew.bat")) { throw "Manca il worktree di prova: $prova (CLAUDE.md, Telefono)" }
if (git -C $prova status --porcelain) { throw "Il worktree di prova ha modifiche non salvate" }
if (git -C $radice status --porcelain -- app) { Write-Warning "Ci sono modifiche in app/ senza commit: nella copia non ci saranno" }

$inizio = Get-Date
git -C $prova merge -q $Ramo -m "SOLO PROVA: $Ramo"
if ($LASTEXITCODE -ne 0) { git -C $prova merge --abort; throw "Unione di $Ramo non riuscita: annullata" }

if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-25.0.5.103-hotspot" }
& "$prova\gradlew.bat" -p $prova --offline -q :app:assembleRelease -x lintVitalRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease
if ($LASTEXITCODE -ne 0) { throw "Build non riuscita" }
$apk = "$prova\app\build\outputs\apk\release\app-release.apk"
$aapt = Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\build-tools\*\aapt2.exe" | Select-Object -Last 1
if ((& $aapt.FullName dump packagename $apk) -ne $pacchetto) { throw "Il pacchetto non e' $pacchetto`: non installo" }

$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
if (-not ((& $adb devices) -match "^$Telefono\s+device")) { Write-Warning "Telefono non collegato. APK pronto: $apk"; exit 2 }
& $adb -s $Telefono install -r $apk
if ($LASTEXITCODE -ne 0) { throw "Installazione non riuscita" }
# Play compila l'app all'installazione (baseline-prof.txt), adb no: senza, le prime aperture vanno a scatti solo nella copia TEST.
& $adb -s $Telefono shell cmd package compile -m speed -f $pacchetto | Out-Null
"Copia TEST aggiornata con $Ramo in $([math]::Round(((Get-Date) - $inizio).TotalSeconds)) secondi"
