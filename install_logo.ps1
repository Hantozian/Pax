param([string]$ProjectRoot = ".")
$ErrorActionPreference = "Stop"
$ProjectRoot = (Resolve-Path $ProjectRoot).Path
$Manifest = Join-Path $ProjectRoot "app/src/main/AndroidManifest.xml"
$Res = Join-Path $ProjectRoot "app/src/main/res"
if (!(Test-Path (Join-Path $ProjectRoot "settings.gradle.kts")) -or !(Test-Path $Manifest)) {
  throw "Укажи корневую папку Pax, где находится settings.gradle.kts."
}
$PatchRes = Join-Path $PSScriptRoot "app/src/main/res"
New-Item -ItemType Directory -Force -Path $Res | Out-Null
Get-ChildItem -LiteralPath $PatchRes -Force | ForEach-Object {
  Copy-Item -LiteralPath $_.FullName -Destination $Res -Recurse -Force
}
$OldVector = Join-Path $Res "drawable/ic_launcher_foreground.xml"
if (Test-Path $OldVector) { Remove-Item $OldVector -Force }
$ManifestText = Get-Content -LiteralPath $Manifest -Raw
foreach ($Pair in @(@("icon", "@mipmap/ic_launcher"), @("roundIcon", "@mipmap/ic_launcher_round"))) {
  $Attribute = $Pair[0]
  $Value = $Pair[1]
  $Pattern = "android:$Attribute\s*=\s*`"[^`"]*`""
  $Replacement = "android:$Attribute=`"$Value`""
  if ([regex]::IsMatch($ManifestText, $Pattern)) {
    $ManifestText = [regex]::Replace($ManifestText, $Pattern, $Replacement, 1)
  } else {
    $ManifestText = [regex]::Replace($ManifestText, "<application\b", "<application`r`n        $Replacement", 1)
  }
}
Set-Content -LiteralPath $Manifest -Value $ManifestText -Encoding UTF8
Write-Host "Логотип Pax установлен в launcher resources."
Write-Host "Теперь Clean Project, собери новый APK, удали старый Pax с телефона и установи свежий APK."
