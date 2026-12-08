@echo off
rem Minimal Maven wrapper for Windows: uses mvn from PATH if present, otherwise downloads Apache Maven once into %USERPROFILE%\.m2\wrapper.
setlocal
set MAVEN_VERSION=3.9.9
where mvn >nul 2>nul
if %ERRORLEVEL%==0 ( mvn %* & exit /b %ERRORLEVEL% )
set DIR=%USERPROFILE%\.m2\wrapper\apache-maven-%MAVEN_VERSION%
if not exist "%DIR%\bin\mvn.cmd" (
  echo Downloading Apache Maven %MAVEN_VERSION%...
  powershell -NoProfile -Command "New-Item -ItemType Directory -Force '%USERPROFILE%\.m2\wrapper' | Out-Null; Invoke-WebRequest 'https://archive.apache.org/dist/maven/maven-3/%MAVEN_VERSION%/binaries/apache-maven-%MAVEN_VERSION%-bin.zip' -OutFile '%TEMP%\maven.zip'; Expand-Archive -Force '%TEMP%\maven.zip' '%USERPROFILE%\.m2\wrapper'"
)
"%DIR%\bin\mvn.cmd" %*
