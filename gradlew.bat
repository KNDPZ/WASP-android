@echo off
setlocal
cd /d "%~dp0"
set "WRAPPER=gradle\wrapper\gradle-wrapper.jar"
if not exist "%WRAPPER%" (
  echo Downloading official Gradle 9.6.0 wrapper...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$ProgressPreference='SilentlyContinue'; Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/v9.6.0/gradle/wrapper/gradle-wrapper.jar' -OutFile '%WRAPPER%' -ErrorAction Stop"
  if errorlevel 1 exit /b 1
)
java -cp "%WRAPPER%" org.gradle.wrapper.GradleWrapperMain %*
endlocal
