<#
 Repairs "Docker Desktop will not start after the computer's disk filled up".

 SYMPTOM: Docker Desktop shows an error window ("unexpected error ... needs to close", with the options
 Quit / Reset to factory defaults) and its log says:
     preparing block device /dev/sde: formatting disk: running mkfs: exit status 1
 CAUSE: the disk filled up while Docker was writing, leaving the Docker data filesystem with an
 unfinished journal. Docker mistakes that for an unformatted disk and tries to format it.
 DO NOT click "Reset to factory defaults": that erases every image and volume (all your databases).

 WHAT THIS SCRIPT DOES (nothing is deleted):
   1. Quits Docker Desktop and stops WSL (releases the disk file).
   2. Attaches Docker's data disk to WSL as a raw, unmounted device.
   3. Runs a read-only filesystem check, then the standard SAFE repair (e2fsck -p: replays the journal
      and fixes counters; it never guesses).
   4. Stops WSL again (detaches the disk) and starts Docker Desktop.

 HOW TO RUN: right-click this file > "Run with PowerShell", and answer Yes to the Windows prompt.
 Needs administrator rights (attaching a disk to WSL requires them). Close any open WSL/Ubuntu windows first.
 Free some disk space BEFORE running (a few GB), or Docker will just fill the disk again.
#>
$ErrorActionPreference = 'Stop'

# Re-launch as administrator if needed.
$isAdmin = ([Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if (-not $isAdmin) {
    Start-Process powershell -Verb RunAs -ArgumentList '-NoProfile', '-ExecutionPolicy', 'Bypass', '-NoExit', '-File', "`"$PSCommandPath`""
    exit
}

$vhd = Join-Path $env:LOCALAPPDATA 'Docker\wsl\disk\docker_data.vhdx'
if (-not (Test-Path $vhd)) { throw "Docker's data disk was not found at $vhd" }

function Clean([object[]]$lines) { $lines | ForEach-Object { ($_ -replace "`0", '').TrimEnd() } | Where-Object { $_ -ne '' } }

Write-Host "1/5 Quitting Docker Desktop and stopping WSL ..."
Get-Process -Name 'Docker Desktop', 'com.docker.backend', 'com.docker.build', 'docker' -ErrorAction SilentlyContinue | Stop-Process -Force
Start-Sleep 3
wsl --shutdown
Start-Sleep 8

# Use any normal Linux distro (not Docker's own) to run the repair tools.
$distro = Clean (wsl -l -q) | Where-Object { $_ -notmatch '^docker-desktop' } | Select-Object -First 1
if (-not $distro) { throw "No Linux distribution (such as Ubuntu) is installed in WSL, so the repair tools are unavailable. See docs/TROUBLESHOOTING.md." }
Write-Host "    using WSL distro: $distro"
# Windows PowerShell 5.1 turns any stderr line from a native program into a fatal error when
# $ErrorActionPreference is 'Stop' (e2fsck prints its banner to stderr), so relax it for these calls.
function InLinux([string[]]$cmd) {
    $old = $ErrorActionPreference; $ErrorActionPreference = 'Continue'
    try { Clean (& wsl.exe -u root -d $distro -- @cmd 2>&1 | ForEach-Object { "$_" }) }
    finally { $ErrorActionPreference = $old }
}

Write-Host "2/5 Attaching Docker's data disk (raw, not mounted) ..."
$before = InLinux @('lsblk', '-dn', '-o', 'NAME')
wsl --mount --vhd $vhd --bare | Out-Null
Start-Sleep 3
$after = InLinux @('lsblk', '-dn', '-o', 'NAME')
$new = @($after | Where-Object { $_ -notin $before })
if ($new.Count -ne 1) { wsl --shutdown; throw "Expected exactly one new disk device but found $($new.Count). Stopping without touching anything." }
$dev = "/dev/$($new[0].Trim())"
Write-Host "    Docker's data disk appeared as $dev"

Write-Host "3/5 Read-only check (changes nothing) ..."
InLinux @('e2fsck', '-fn', $dev) | Select-Object -Last 8 | ForEach-Object { Write-Host "    $_" }

Write-Host "4/5 Safe repair (replays the journal, fixes counters) ..."
InLinux @('e2fsck', '-fp', $dev) | Select-Object -Last 8 | ForEach-Object { Write-Host "    $_" }

Write-Host "5/5 Detaching the disk and starting Docker Desktop ..."
wsl --shutdown
Start-Sleep 5
Start-Process (Join-Path $env:ProgramFiles 'Docker\Docker\Docker Desktop.exe')
Write-Host "Done. Docker Desktop is starting; give it a minute or two, then run:  docker ps -a" -ForegroundColor Green
