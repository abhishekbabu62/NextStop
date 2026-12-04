@echo off
title NextStop Full Stack App
cd /d "%~dp0"
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0start_nextstop.ps1"
if errorlevel 1 (
  echo.
  echo NextStop could not start. Read the message above, then press any key to close.
  pause >nul
)
