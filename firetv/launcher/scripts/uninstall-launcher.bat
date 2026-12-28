@echo off
rem Removes Omni Home and puts the accessibility settings back exactly as they were.
setlocal
call "%~dp0_adb.bat" %1 || exit /b 1
set "BK=%~dp0backup"

if exist "%BK%\accessibility_services_before.txt" (
  set "OLD="
  for /f "usebackq delims=" %%A in ("%BK%\accessibility_services_before.txt") do set "OLD=%%A"
  set "OLDON=0"
  for /f "usebackq delims=" %%A in ("%BK%\accessibility_enabled_before.txt") do set "OLDON=%%A"
  call :restore
) else (
  echo No backup found - removing the app only.
)

"%ADB%" %DEV% uninstall dev.omni.home
"%ADB%" %DEV% shell input keyevent KEYCODE_HOME
echo Stock Amazon home screen restored.
exit /b 0

:restore
if "%OLD%"=="" set "OLD=null"
if /i "%OLD%"=="null" (
  "%ADB%" %DEV% shell settings delete secure enabled_accessibility_services
) else (
  "%ADB%" %DEV% shell settings put secure enabled_accessibility_services "%OLD%"
)
if /i "%OLDON%"=="null" set "OLDON=0"
"%ADB%" %DEV% shell settings put secure accessibility_enabled %OLDON%
exit /b 0
