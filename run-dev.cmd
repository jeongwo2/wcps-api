@echo off
rem ============================================================================
rem Run the dev profile (dev server, MariaDB)
rem   - loads KEY=VALUE lines of .env.dev (existing environment variables win)
rem   - always runs with SPRING_PROFILES_ACTIVE=dev
rem   usage : run-dev.cmd        (extra arguments are passed to mvnw spring-boot:run)
rem   needs : wcps-api\.env.dev  (template: .env.dev.example)
rem ============================================================================
setlocal EnableExtensions
cd /d "%~dp0"

if not exist ".env.dev" (
  echo [run-dev] ERROR: .env.dev not found. Copy .env.dev.example to .env.dev and fill in the DB settings.
  exit /b 1
)

for /f "usebackq eol=# tokens=1,* delims==" %%A in (".env.dev") do (
  if not defined %%A set "%%A=%%B"
)

set "SPRING_PROFILES_ACTIVE=dev"
echo [run-dev] profile=%SPRING_PROFILES_ACTIVE%  db=%WCP_DB_URL%  user=%WCP_DB_USERNAME%

call "%~dp0mvnw.cmd" spring-boot:run %*
endlocal
