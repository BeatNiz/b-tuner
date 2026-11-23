param(
    [string]$Destination = (Join-Path (Split-Path $PSScriptRoot -Parent | Split-Path -Parent) "APK's\B-Tuner"),
    [string]$BuildToolsVersion = '36.0.0'
)

$ErrorActionPreference = 'Stop'
$repo = Split-Path $PSScriptRoot -Parent
$sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
$signer = Join-Path $sdk "build-tools\$BuildToolsVersion\apksigner.bat"
$expectedCertificate = '9df32dadfae2c321cabf23db2153e2a2d3e638506ce439ab283c465e5042de8a'
$stage = Join-Path ([IO.Path]::GetTempPath()) ('btuner-release-' + [guid]::NewGuid())
New-Item -ItemType Directory -Path $stage | Out-Null
$editions = @(
    @{ Key=''; Folder=''; Label='Completa' },
    @{ Key='cyc'; Folder='CyC'; Label='CyC' },
    @{ Key='elcentauro'; Folder='El Centauro'; Label='El-Centauro' },
    @{ Key='blsc'; Folder='BLSC'; Label='BLSC' },
    @{ Key='dallas'; Folder='Dallas'; Label='Dallas' },
    @{ Key='pinkfloyd'; Folder='Pink Floyd'; Label='Pink-Floyd' },
    @{ Key='puebla'; Folder='Puebla FC'; Label='Puebla-FC' },
    @{ Key='rgds'; Folder='RG DS'; Label='RG-DS' },
    @{ Key='albedo'; Folder='Albedo'; Label='Albedo' }
)
$built = @()
$version = $null
$versionCode = $null
foreach ($edition in $editions) {
    Write-Host "Compilando $($edition.Label)"
    if ($edition.Key) {
        & "$PSScriptRoot\compilar-release.ps1" -Edition $edition.Key
        $output = Join-Path $repo "app\build\ediciones\$($edition.Key)\outputs\apk\release"
    } else {
        & "$PSScriptRoot\compilar-release.ps1"
        $output = Join-Path $repo 'app\build\outputs\apk\release'
    }
    $metadata = Get-Content -LiteralPath (Join-Path $output 'output-metadata.json') -Raw | ConvertFrom-Json
    $item = $metadata.elements[0]
    $expectedPackage = 'mx.beatniz.btuner' + $(if ($edition.Key) { '.' + $edition.Key } else { '' })
    if ($metadata.applicationId -ne $expectedPackage -or $metadata.elements.Count -ne 1) { throw 'Identificador o salida APK inesperados.' }
    if ($null -eq $version) { $version = $item.versionName; $versionCode = $item.versionCode }
    if ($version -ne $item.versionName -or $versionCode -ne $item.versionCode) { throw 'Las versiones no coinciden.' }
    $name = "B-Tuner-$($edition.Label)-$version.apk"
    $stagedApk = Join-Path $stage $name
    # Gradle can remove previous outputs when the edition changes. Preserve each APK now.
    Copy-Item -LiteralPath (Join-Path $output $item.outputFile) -Destination $stagedApk
    $verification = & $signer verify --verbose --print-certs $stagedApk 2>&1
    if ($LASTEXITCODE -ne 0 -or -not ($verification -match "certificate SHA-256 digest: $expectedCertificate")) {
        throw "Firma incorrecta: $name. Resultados conservados en $stage"
    }
    $folder = if ($edition.Folder) { Join-Path $Destination $edition.Folder } else { $Destination }
    $built += [pscustomobject]@{ Source=$stagedApk; Folder=$folder; Name=$name; SHA256=(Get-FileHash -LiteralPath $stagedApk -Algorithm SHA256).Hash }
    Write-Host "Verificada: $name ($expectedPackage)"
}

# Publish only once all editions have compiled and passed signature verification.
foreach ($apk in $built) {
    New-Item -ItemType Directory -Path $apk.Folder -Force | Out-Null
    $target = Join-Path $apk.Folder $apk.Name
    Copy-Item -LiteralPath $apk.Source -Destination $target -Force
    if ((Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash -ne $apk.SHA256) { throw "Copia incompleta: $target" }
}
foreach ($apk in $built) {
    # Only old B-Tuner APKs in this exact edition directory; never recurse.
    Get-ChildItem -LiteralPath $apk.Folder -File -Filter 'B-Tuner-*.apk' |
        Where-Object Name -ne $apk.Name | ForEach-Object { Remove-Item -LiteralPath $_.FullName }
}
Copy-Item -LiteralPath $built[0].Source -Destination (Join-Path $repo 'apk\B-Tuner-release.apk') -Force
foreach ($apk in $built) { Remove-Item -LiteralPath $apk.Source }
Remove-Item -LiteralPath $stage
$built | Select-Object Name, Folder, SHA256
