# Only reads and reports. Deletes nothing.
function Size($p) {
  if (-not (Test-Path -LiteralPath $p)) { return 0 }
  (Get-ChildItem -LiteralPath $p -Recurse -Force -File -ErrorAction SilentlyContinue | Measure-Object Length -Sum).Sum
}
function GB($b) { "{0:N2} GB" -f ($b / 1GB) }

$here = $PSScriptRoot
$dl = Join-Path $env:USERPROFILE "Downloads"
$drive = Get-PSDrive ($env:SystemDrive.TrimEnd(':'))
Write-Host "`nFree space on $($env:SystemDrive) $(GB $drive.Free)"

Write-Host "`n--- SAFE TO DELETE ---"
Get-ChildItem -LiteralPath $dl -Filter "ytcraft*" -ErrorAction SilentlyContinue |
  Where-Object { -not ($here + "\").StartsWith($_.FullName + "\", "OrdinalIgnoreCase") } |
  ForEach-Object {
    $s = if ($_.PSIsContainer) { Size $_.FullName } else { $_.Length }
    Write-Host "Old mod download: $($_.FullName)  $(GB $s)"
  }
Write-Host "Temporary files: $env:TEMP  $(GB (Size $env:TEMP))  (skip any that say they are in use)"
Write-Host "Build cache: $env:USERPROFILE\.gradle  $(GB (Size "$env:USERPROFILE\.gradle"))  (downloads again next build)"
Write-Host "Recycle Bin: empty it if you don't need anything in it"

Write-Host "`n--- CHECK BEFORE DELETING: biggest files in Downloads ---"
Get-ChildItem -LiteralPath $dl -Recurse -File -ErrorAction SilentlyContinue |
  Sort-Object Length -Descending | Select-Object -First 10 |
  ForEach-Object { Write-Host "$(GB $_.Length)  $($_.FullName)" }

Write-Host "`nDo NOT delete your .minecraft folder or anything in Windows or Program Files."
