@echo off
rem Instala a versao mais recente do Treinos JM no celular ligado por USB.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0ferramentas\instalar.ps1" %*
echo.
pause
