param(
    [int]$IntervalMinutes = 30
)

$ScriptPath = Join-Path $PSScriptRoot "wallpaper_engine.py"
$PythonExe = (Get-Command python).Source
$TaskName = "SpotlightStudioWallpaperEngine"

$Action = New-ScheduledTaskAction -Execute $PythonExe -Argument "`"$ScriptPath`" --once"
$Trigger = New-ScheduledTaskTrigger -Once -At (Get-Date) -RepetitionInterval (New-TimeSpan -Minutes $IntervalMinutes)
$Settings = New-ScheduledTaskSettingsSet -AllowStartIfOnBatteries -DontStopIfGoingOnBatteries -StartWhenAvailable

Register-ScheduledTask -TaskName $TaskName -Action $Action -Trigger $Trigger -Settings $Settings -Force | Out-Null
Write-Host "Registered scheduled task '$TaskName' running every $IntervalMinutes minutes."
