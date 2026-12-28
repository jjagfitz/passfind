@echo off
rem Shared helper: finds adb (installs Google's platform-tools if missing) and connects to the TV.
rem Sets ADB and DEV for the calling script. Usage: call "%~dp0_adb.bat" TV_IP
if "%~1"=="" (
  echo Usage: %~nx0 TV_IP    ^(TV: Settings ^> My Fire TV ^> About ^> Network^)
  exit /b 1
)
set "ADB=adb"
where adb >nul 2>nul && goto :found
set "ADB=%LOCALAPPDATA%\platform-tools\adb.exe"
if exist "%ADB%" goto :found
echo adb not found - downloading Google's platform-tools to %LOCALAPPDATA%\platform-tools
powershell -NoProfile -Command "Invoke-WebRequest https://dl.google.com/android/repository/platform-tools-latest-windows.zip -OutFile $env:TEMP\pt.zip; Expand-Archive $env:TEMP\pt.zip -DestinationPath $env:LOCALAPPDATA -Force" || exit /b 1
:found
set "DEV=-s %~1:5555"
"%ADB%" connect %~1:5555
"%ADB%" %DEV% wait-for-device
exit /b 0
