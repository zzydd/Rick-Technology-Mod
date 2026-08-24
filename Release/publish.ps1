[CmdletBinding()]
param(
    [string]$Config = ''
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

if ([string]::IsNullOrWhiteSpace($Config)) {
    $Config = Join-Path $PSScriptRoot 'release.properties'
}

function Stop-Release([string]$Message) {
    throw "Release failed: $Message"
}

function Resolve-ProjectPath([string]$Value, [string]$ProjectRoot) {
    if ([System.IO.Path]::IsPathRooted($Value)) {
        return [System.IO.Path]::GetFullPath($Value)
    }
    return [System.IO.Path]::GetFullPath((Join-Path $ProjectRoot $Value))
}

function Read-Properties([string]$Path) {
    if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) {
        Stop-Release "configuration file not found: $Path"
    }
    $table = @{}
    foreach ($line in Get-Content -LiteralPath $Path -Encoding UTF8) {
        $trimmed = $line.Trim()
        if ($trimmed.Length -eq 0 -or $trimmed.StartsWith('#')) { continue }
        $separator = $trimmed.IndexOf('=')
        if ($separator -lt 1) { Stop-Release "invalid configuration line: $line" }
        $key = $trimmed.Substring(0, $separator).Trim()
        $value = $trimmed.Substring($separator + 1).Trim()
        $table[$key] = $value
    }
    return $table
}

function Require-Property([hashtable]$Properties, [string]$Name) {
    if (-not $Properties.ContainsKey($Name) -or [string]::IsNullOrWhiteSpace($Properties[$Name])) {
        Stop-Release "required setting '$Name' is missing"
    }
    return $Properties[$Name]
}

function Find-JdkTool([string]$Name) {
    if (-not [string]::IsNullOrWhiteSpace($env:JAVA_HOME)) {
        $candidate = Join-Path $env:JAVA_HOME "bin\$Name.exe"
        if (Test-Path -LiteralPath $candidate -PathType Leaf) { return $candidate }
    }
    $command = Get-Command $Name -ErrorAction SilentlyContinue
    if ($null -eq $command) { Stop-Release "$Name was not found; use the Java 21 JDK used by this project" }
    return $command.Source
}

$ProjectRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$Properties = Read-Properties $Config
$GradleProperties = Read-Properties (Join-Path $ProjectRoot 'gradle.properties')

$ModId = Require-Property $GradleProperties 'mod_id'
$ModVersion = Require-Property $GradleProperties 'mod_version'
$OutputDirectory = Resolve-ProjectPath (Require-Property $Properties 'outputDirectory') $ProjectRoot
$WorkDirectory = Resolve-ProjectPath (Require-Property $Properties 'workDirectory') $ProjectRoot
$MappingDirectory = Resolve-ProjectPath (Require-Property $Properties 'mappingDirectory') $ProjectRoot
$Keystore = Resolve-ProjectPath (Require-Property $Properties 'keystore') $ProjectRoot
$KeyAlias = Require-Property $Properties 'keyAlias'
$StorePassword = Require-Property $Properties 'storePassword'
$KeyPassword = Require-Property $Properties 'keyPassword'
$CertificateDn = Require-Property $Properties 'certificateDn'
$ValidityDays = Require-Property $Properties 'certificateValidityDays'

if ($StorePassword -like 'REPLACE_*' -or $KeyPassword -like 'REPLACE_*') {
    Stop-Release 'replace the placeholder signing passwords in release.properties'
}
if ($StorePassword -ne $KeyPassword) {
    Stop-Release 'PKCS12 requires storePassword and keyPassword to be identical'
}

$ConfiguredInput = if ($Properties.ContainsKey('inputJar')) { $Properties['inputJar'] } else { '' }
if ([string]::IsNullOrWhiteSpace($ConfiguredInput)) {
    $LibDirectory = Join-Path $ProjectRoot 'build\libs'
    $Candidates = @(Get-ChildItem -LiteralPath $LibDirectory -Filter '*.jar' -File -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch '-(sources|javadoc|dev|release|obfuscated)\.jar$' } |
        Sort-Object LastWriteTime -Descending)
    if ($Candidates.Count -eq 0) {
        Stop-Release 'no normal JAR was found in build/libs; run gradlew build first'
    }
    $InputJar = $Candidates[0].FullName
} else {
    $InputJar = Resolve-ProjectPath $ConfiguredInput $ProjectRoot
}

if (-not (Test-Path -LiteralPath $InputJar -PathType Leaf)) {
    Stop-Release "input JAR not found: $InputJar"
}

$ExpectedName = "$ModId-$ModVersion.jar"
if ([System.IO.Path]::GetFileName($InputJar) -ne $ExpectedName) {
    Stop-Release "build/libs is stale: selected '$([System.IO.Path]::GetFileName($InputJar))', but the current project expects '$ExpectedName'; run build again"
}

New-Item -ItemType Directory -Force -Path $OutputDirectory, $WorkDirectory, $MappingDirectory, ([System.IO.Path]::GetDirectoryName($Keystore)) | Out-Null

$ObfuscatedJar = Join-Path $WorkDirectory "$ModId-$ModVersion-obfuscated.jar"
$SignedJar = Join-Path $OutputDirectory "$ModId-$ModVersion-release.jar"
$MappingFile = Join-Path $MappingDirectory "$ModId-$ModVersion-mapping.txt"
$ChecksumFile = "$SignedJar.sha256"
$PublicCertificate = Join-Path $OutputDirectory "$ModId-signing-certificate.pem"

Remove-Item -LiteralPath $ObfuscatedJar, $SignedJar, $MappingFile, $ChecksumFile, $PublicCertificate -Force -ErrorAction SilentlyContinue

Write-Host "[1/5] Obfuscating $([System.IO.Path]::GetFileName($InputJar))..." -ForegroundColor Cyan
$GradleWrapper = Join-Path $ProjectRoot 'gradlew.bat'
& $GradleWrapper obfuscateReleaseJar "-PreleaseInputJar=$InputJar" "-PreleaseOutputJar=$ObfuscatedJar" "-PreleaseMappingFile=$MappingFile" --no-configuration-cache
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $ObfuscatedJar)) {
    Stop-Release 'ProGuard did not produce the obfuscated JAR'
}

$Keytool = Find-JdkTool 'keytool'
$Jarsigner = Find-JdkTool 'jarsigner'

if (-not (Test-Path -LiteralPath $Keystore -PathType Leaf)) {
    Write-Host '[2/5] Creating the local signing key...' -ForegroundColor Cyan
    & $Keytool -genkeypair -noprompt -alias $KeyAlias -keyalg RSA -keysize 3072 -sigalg SHA256withRSA -validity $ValidityDays -dname $CertificateDn -storetype PKCS12 -keystore $Keystore -storepass $StorePassword -keypass $KeyPassword
    if ($LASTEXITCODE -ne 0) { Stop-Release 'keytool could not create the signing key' }
} else {
    Write-Host '[2/5] Reusing the configured signing key.' -ForegroundColor Cyan
}

Write-Host '[3/5] Signing the obfuscated JAR...' -ForegroundColor Cyan
$SignArguments = @(
    '-keystore', $Keystore,
    '-storetype', 'PKCS12',
    '-storepass', $StorePassword,
    '-keypass', $KeyPassword,
    '-digestalg', 'SHA-256',
    '-sigalg', 'SHA256withRSA',
    '-signedjar', $SignedJar
)
if ($Properties.ContainsKey('timestampUrl') -and -not [string]::IsNullOrWhiteSpace($Properties['timestampUrl'])) {
    $SignArguments += @('-tsa', $Properties['timestampUrl'])
}
$SignArguments += @($ObfuscatedJar, $KeyAlias)
& $Jarsigner @SignArguments
if ($LASTEXITCODE -ne 0 -or -not (Test-Path -LiteralPath $SignedJar)) {
    Stop-Release 'jarsigner did not produce the signed JAR'
}

Write-Host '[4/5] Verifying signature and exporting the public certificate...' -ForegroundColor Cyan
& $Jarsigner -verify -verbose:summary $SignedJar
if ($LASTEXITCODE -ne 0) { Stop-Release 'the signed JAR failed verification' }
& $Keytool -exportcert -rfc -noprompt -alias $KeyAlias -keystore $Keystore -storetype PKCS12 -storepass $StorePassword -file $PublicCertificate
if ($LASTEXITCODE -ne 0) { Stop-Release 'the public certificate could not be exported' }

Write-Host '[5/5] Writing SHA-256 checksum...' -ForegroundColor Cyan
$Hash = (Get-FileHash -LiteralPath $SignedJar -Algorithm SHA256).Hash.ToLowerInvariant()
Set-Content -LiteralPath $ChecksumFile -Value "$Hash  $([System.IO.Path]::GetFileName($SignedJar))" -Encoding UTF8

Write-Host ''
Write-Host 'Release completed.' -ForegroundColor Green
Write-Host "Signed JAR : $SignedJar"
Write-Host "SHA-256   : $ChecksumFile"
Write-Host "Certificate: $PublicCertificate"
Write-Host "Private map: $MappingFile"
Write-Host ''
Write-Warning 'Before a real release, change the test passwords and delete the test keystore so a new permanent key is generated.'
