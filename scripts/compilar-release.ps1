param(
    [string]$SigningDirectory = (Join-Path $env:LOCALAPPDATA 'BeatNiz\B-Tuner\signing'),
    [ValidateSet('cyc','elcentauro','blsc','dallas','pinkfloyd','puebla','rgds','albedo')][string]$Edition
)

$ErrorActionPreference = 'Stop'
$keyFile = Join-Path $SigningDirectory 'b-tuner.p12'
$secretFile = Join-Path $SigningDirectory 'password.dpapi'
$oldStore = $env:BTUNER_KEYSTORE
$oldPassword = $env:BTUNER_STORE_PASSWORD
Push-Location (Join-Path $PSScriptRoot '..')
try {
    if (-not $env:BTUNER_KEYSTORE) {
        $env:BTUNER_KEYSTORE = (Resolve-Path -LiteralPath $keyFile).Path
        $secure = Get-Content -Raw -LiteralPath $secretFile | ConvertTo-SecureString
        $env:BTUNER_STORE_PASSWORD = [Net.NetworkCredential]::new('', $secure).Password
    }
    if (-not $env:BTUNER_STORE_PASSWORD) { throw 'Falta la contraseña del almacén de firma.' }
    $options = @(':app:assembleRelease')
    if ($Edition) { $options += "-PbtunerEdition=$Edition" }
    & .\gradlew.bat @options
    if ($LASTEXITCODE -ne 0) { throw 'Falló la compilación firmada.' }
} finally {
    $env:BTUNER_KEYSTORE = $oldStore
    $env:BTUNER_STORE_PASSWORD = $oldPassword
    Pop-Location
}
