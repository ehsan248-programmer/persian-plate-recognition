# Plakyab - make Android Studio builds lighter on Windows
# Run: right-click PowerShell > Run as administrator, then:
#   powershell -ExecutionPolicy Bypass -File .\speedup_windows.ps1 -Project "C:\dev\Plakyab"
# It only adds Windows Defender exclusions (so real-time scanning stops slowing Gradle) and prints a few checks.
# Remove later with: Remove-MpPreference -ExclusionPath "<path>"
param([Parameter(Mandatory=$true)][string]$Project)

$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if (-not $isAdmin) { Write-Host "Run this window as Administrator." -ForegroundColor Red; exit 1 }

$paths = @(
  $Project,
  "$env:USERPROFILE\.gradle",
  "$env:USERPROFILE\.android",
  "$env:LOCALAPPDATA\Android\Sdk"
) | Where-Object { Test-Path $_ }

foreach ($p in $paths) {
  Add-MpPreference -ExclusionPath $p
  Write-Host "Defender exclusion added: $p" -ForegroundColor Green
}

if ($Project -match "OneDrive" -or $Project -match "\\Desktop\\" -or $Project -match "\\Documents\\") {
  Write-Host "WARNING: project is in a folder that OneDrive may sync. Move it to something like C:\dev\Plakyab." -ForegroundColor Yellow
}

$c = Get-PSDrive C
$freeGb = [math]::Round($c.Free / 1GB, 1)
Write-Host "Free space on C: $freeGb GB (keep at least 20 GB)" -ForegroundColor Cyan
if ($freeGb -lt 20) { Write-Host "Low disk space slows Gradle a lot." -ForegroundColor Yellow }

$os = Get-CimInstance Win32_OperatingSystem
$freeMem = [math]::Round($os.FreePhysicalMemory / 1MB, 1)
Write-Host "Free RAM right now: $freeMem GB (close Chrome tabs if this is under 4 GB while building)" -ForegroundColor Cyan
