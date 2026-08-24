@echo off
setlocal
cd /d "%~dp0.."
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0publish.ps1"
set "RICK_RELEASE_EXIT=%ERRORLEVEL%"
if not "%RICK_RELEASE_EXIT%"=="0" (
    echo.
    echo Release failed with exit code %RICK_RELEASE_EXIT%.
    pause
)
exit /b %RICK_RELEASE_EXIT%
