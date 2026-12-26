$here = $PSScriptRoot
$dl = Join-Path $env:USERPROFILE "Downloads"
$drive = $env:SystemDrive.TrimEnd(':')
function Free { "{0:N2} GB" -f ((Get-PSDrive $drive).Free / 1GB) }

# Old copies of this mod: ytcraft zips, and ytcraft folders that really contain its build files
$old = @(Get-ChildItem -LiteralPath $dl -Filter "ytcraft*" -ErrorAction SilentlyContinue | Where-Object {
  if (($here + "\").StartsWith($_.FullName + "\", "OrdinalIgnoreCase")) { $false }
  elseif (-not $_.PSIsContainer) { $_.Extension -eq ".zip" }
  else { (Test-Path -LiteralPath "$($_.FullName)\BUILD-ME.bat") -or (Test-Path -LiteralPath "$($_.FullName)\ytcraft\BUILD-ME.bat") }
})
$caches = @("$env:USERPROFILE\.gradle\caches", "$env:USERPROFILE\.gradle\wrapper\dists") | Where-Object { Test-Path -LiteralPath $_ }

Write-Host "Free space now: $(Free)`n"
Write-Host "This will permanently delete:"
$old | ForEach-Object { Write-Host "  $($_.FullName)" }
$caches | ForEach-Object { Write-Host "  $_  (build cache, downloads again)" }
Write-Host "  Temporary files older than 1 day in $env:TEMP"

if ((Read-Host "`nType YES to delete these") -ne "YES") { Write-Host "Nothing was deleted."; return }

foreach ($item in $old) { Remove-Item -LiteralPath $item.FullName -Recurse -Force -ErrorAction SilentlyContinue }
foreach ($c in $caches) { Remove-Item -LiteralPath $c -Recurse -Force -ErrorAction SilentlyContinue }
Get-ChildItem -LiteralPath $env:TEMP -Force -ErrorAction SilentlyContinue |
  Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-1) } |
  ForEach-Object { Remove-Item -LiteralPath $_.FullName -Recurse -Force -ErrorAction SilentlyContinue }

if ((Read-Host "Also empty the Recycle Bin? Everything in it is gone for good. Type YES") -eq "YES") {
  Clear-RecycleBin -Force -ErrorAction SilentlyContinue
}
Write-Host "`nDone. Free space now: $(Free)"
