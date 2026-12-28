@echo off
rem Installs Omni Home and turns on the Home-button redirect.
rem Undo everything with uninstall-launcher.bat.
setlocal
call "%~dp0_adb.bat" %1 || exit /b 1
set "SVC=dev.omni.home/dev.omni.home.HomeRedirectService"
set "BK=%~dp0backup"
if not exist "%BK%" mkdir "%BK%"

rem 1. Save the TV's current accessibility settings (only the first time, so a re-run never overwrites the original).
if not exist "%BK%\accessibility_services_before.txt" (
  "%ADB%" %DEV% shell settings get secure enabled_accessibility_services > "%BK%\accessibility_services_before.txt"
  "%ADB%" %DEV% shell settings get secure accessibility_enabled > "%BK%\accessibility_enabled_before.txt"
)

rem 2. Install (or update) the app.
"%ADB%" %DEV% install -r "%~dp0..\dist\OmniHome.apk" || exit /b 1

rem 3. Add our service to whatever accessibility services are already on, keeping theirs.
set "CUR="
"%ADB%" %DEV% shell settings get secure enabled_accessibility_services > "%BK%\current.txt"
for /f "usebackq delims=" %%A in ("%BK%\current.txt") do set "CUR=%%A"
if /i "%CUR%"=="null" set "CUR="
set "NEW=%SVC%"
if defined CUR set "NEW=%CUR%:%SVC%"
echo %CUR% | find /i "%SVC%" >nul && set "NEW=%CUR%"
"%ADB%" %DEV% shell settings put secure enabled_accessibility_services "%NEW%"
"%ADB%" %DEV% shell settings put secure accessibility_enabled 1

rem 4. Open it.
"%ADB%" %DEV% shell am start -n dev.omni.home/.MainActivity
echo.
echo Installed. Press Home on the remote to test. Undo: uninstall-launcher.bat %1
