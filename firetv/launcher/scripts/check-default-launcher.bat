@echo off
rem Tests whether this Fire OS build lets a third-party app be the real default launcher.
rem Changes nothing permanently: it reverts automatically unless you confirm.
setlocal
call "%~dp0_adb.bat" %1 || exit /b 1
set "ALIAS=dev.omni.home/dev.omni.home.HomeAlias"
"%ADB%" %DEV% shell pm enable %ALIAS%
"%ADB%" %DEV% shell cmd package set-home-activity %ALIAS%
echo System now resolves Home to:
"%ADB%" %DEV% shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
echo.
echo Press Home on the remote now (temporarily turn the redirect off first if it is on).
set /p OK="Did Omni Home open DIRECTLY, with no Amazon screen flashing first? (y/N) "
if /i "%OK%"=="y" (
  echo Fire OS allows a default launcher. Keep it; the redirect service can be switched off.
  exit /b 0
)
"%ADB%" %DEV% shell pm disable %ALIAS%
echo Not allowed - reverted. Keep using the Home-button redirect.
