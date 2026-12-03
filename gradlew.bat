@echo off
setlocal
set GRADLE_VERSION=9.9.1
if not defined GRADLE_USER_HOME set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set INSTALL_DIR=%GRADLE_USER_HOME%\dayflow-distributions\gradle-%GRADLE_VERSION%
set GRADLE_BIN=%INSTALL_DIR%\bin\gradle.bat
if not exist "%GRADLE_BIN%" (
  if not exist "%GRADLE_USER_HOME%\dayflow-distributions" mkdir "%GRADLE_USER_HOME%\dayflow-distributions"
  set ARCHIVE=%GRADLE_USER_HOME%\dayflow-distributions\gradle-%GRADLE_VERSION%-bin.zip
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%GRADLE_VERSION%-bin.zip' -OutFile '%GRADLE_USER_HOME%\dayflow-distributions\gradle-%GRADLE_VERSION%-bin.zip'; Expand-Archive -Path '%GRADLE_USER_HOME%\dayflow-distributions\gradle-%GRADLE_VERSION%-bin.zip' -DestinationPath '%GRADLE_USER_HOME%\dayflow-distributions' -Force; Remove-Item '%GRADLE_USER_HOME%\dayflow-distributions\gradle-%GRADLE_VERSION%-bin.zip'"
)
call "%GRADLE_BIN%" %*
endlocal
