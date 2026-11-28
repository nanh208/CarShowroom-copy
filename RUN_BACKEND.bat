@echo off
title ARES Backend (Spring Boot - Port 8080)
cd /d "%~dp0\backend"
echo ====================================================
echo   DANG KHOI CHAY ARES BACKEND (SPRING BOOT - PORT 8080)
echo ====================================================
if exist "%~dp0\.env.mssql" (
  for /f "usebackq tokens=1,* delims==" %%A in ("%~dp0\.env.mssql") do (
    echo %%A | findstr /b "#" >nul || (
      if not "%%A"=="" set "%%A=%%B"
    )
  )
)
if exist "%~dp0\.env.payment.sandbox" (
  for /f "usebackq tokens=1,* delims==" %%A in ("%~dp0\.env.payment.sandbox") do (
    echo %%A | findstr /b "#" >nul || (
      if not "%%A"=="" set "%%A=%%B"
    )
  )
)
where mvn >nul 2>nul
if %errorlevel%==0 (
  mvn spring-boot:run
) else if exist "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" (
  "C:\Program Files\Apache NetBeans\java\maven\bin\mvn.cmd" spring-boot:run
) else (
  echo Khong tim thay Maven (mvn). Vui long cai dat Maven hoac them vao PATH.
)
pause
