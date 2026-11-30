<#
.SYNOPSIS
  Signs the ADRENALIN release bundle (.aab) with the upload key of every earlier Google Play upload, then checks it.

.DESCRIPTION
  jarsigner asks for the keystore password itself (and the key password if it differs); nothing is stored or
  printed. The signed bundle is checked: the signature must verify, and its certificate must be the one of the
  published app (SHA-256 C6:B6:6A:2C:...:4C:1C, CN=Iqrasys). Any other key is refused, because Google Play would
  reject the upload.

  Run it in a PowerShell window:
    powershell -ExecutionPolicy Bypass -File .\sign-release.ps1 -Bundle <unsigned .aab> [-Output <signed .aab>]

  Build the unsigned bundle first:  gradlew bundleRelease   (app\build\outputs\bundle\release\app-release.aab)
#>
param(
    [Parameter(Mandatory = $true)][string]$Bundle,
    [string]$Output = '',
    [string]$Keystore = 'E:\Project\Running\DVEC\Key Store Path\Key Store Path\drnln_keystore.jks',
    [string]$Alias = 'adrenalin',
    [string]$Jdk = 'C:\Program Files\Android\Android Studio\jbr'
)
$ErrorActionPreference = 'Stop'
$expected = 'C6:B6:6A:2C:6D:30:FD:9D:F2:FB:64:A8:01:9F:E3:98:D6:E0:82:E6:7E:27:11:82:1D:FF:3B:CC:D3:04:4C:1C'
$jarsigner = Join-Path $Jdk 'bin\jarsigner.exe'
$keytool = Join-Path $Jdk 'bin\keytool.exe'

if (-not (Test-Path $Bundle)) { throw "Bundle not found: $Bundle" }
if (-not (Test-Path $Keystore)) { throw "Keystore not found: $Keystore" }
if (-not $Output) { $Output = [IO.Path]::Combine([IO.Path]::GetDirectoryName((Resolve-Path $Bundle)), 'ADRENALIN-signed.aab') }

Add-Type -AssemblyName System.IO.Compression.FileSystem
function Get-SignatureEntries([string]$path) {
    $zip = [IO.Compression.ZipFile]::OpenRead($path)
    try { return @($zip.Entries | Where-Object { $_.FullName -match '^META-INF/[^/]+\.(RSA|EC|DSA)$' } | ForEach-Object { $_.FullName }) }
    finally { $zip.Dispose() }
}
if (@(Get-SignatureEntries (Resolve-Path $Bundle)).Count -gt 0) { throw "The bundle is already signed: $Bundle" }

Copy-Item $Bundle $Output -Force
Write-Host "Signing $Output with key '$Alias' of $Keystore"
& $jarsigner -keystore $Keystore -sigalg SHA256withRSA -digestalg SHA-256 $Output $Alias
if ($LASTEXITCODE -ne 0) { Remove-Item $Output -Force; throw 'jarsigner could not sign the bundle (wrong password?)' }

& $jarsigner -verify $Output | Out-Host
if ($LASTEXITCODE -ne 0) { throw 'The signature does not verify' }

# The certificate in the bundle must be the one of the published app
$entries = @(Get-SignatureEntries (Resolve-Path $Output))
if ($entries.Count -ne 1) { throw "Expected one signature in the bundle, found $($entries.Count)" }
$tmp = [IO.Path]::Combine([IO.Path]::GetTempPath(), 'adrenalin-cert-' + [Guid]::NewGuid().ToString('N') + '.rsa')
$zip = [IO.Compression.ZipFile]::OpenRead((Resolve-Path $Output))
try { [IO.Compression.ZipFileExtensions]::ExtractToFile(($zip.Entries | Where-Object { $_.FullName -eq $entries[0] }), $tmp, $true) }
finally { $zip.Dispose() }
$printed = & $keytool -printcert -file $tmp
Remove-Item $tmp -Force
$sha = ($printed | Where-Object { $_ -match 'SHA256:' } | Select-Object -First 1) -replace '.*SHA256:\s*', ''
if ($sha.Trim() -ne $expected) {
    Remove-Item $Output -Force
    throw "WRONG KEY: the certificate is $sha, the published app uses $expected. The signed file was deleted."
}
Write-Host ''
Write-Host "OK: $Output is signed with the upload key of the published app." -ForegroundColor Green
Write-Host "    Certificate SHA-256: $sha"
Write-Host "    Size: $((Get-Item $Output).Length) bytes"
