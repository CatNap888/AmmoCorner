@echo off
setlocal
set GRADLE_VERSION=9.9
where gradle >nul 2>nul
if %ERRORLEVEL%==0 (
  for /f "tokens=2" %%V in ('gradle --version ^| findstr /R /C:"^Gradle [0-9]"') do set INSTALLED=%%V
  if "%INSTALLED%"=="%GRADLE_VERSION%" (gradle %* & exit /b %ERRORLEVEL%)
)
if "%GRADLE_USER_HOME%"=="" set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set BASE=%GRADLE_USER_HOME%\wrapper\dists\ammo-corner\gradle-%GRADLE_VERSION%
set GH=%BASE%\gradle-%GRADLE_VERSION%
if not exist "%GH%\bin\gradle.bat" (
  if not exist "%BASE%" mkdir "%BASE%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%BASE%\gradle.zip'; Expand-Archive -Force '%BASE%\gradle.zip' '%BASE%'"
  if errorlevel 1 exit /b %ERRORLEVEL%
)
call "%GH%\bin\gradle.bat" %*
exit /b %ERRORLEVEL%
