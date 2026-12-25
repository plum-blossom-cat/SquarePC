@echo off
rem Builds Square for Windows. Writes everything to build.log beside this file
rem (or to the log named by SQUARE_LOG).
setlocal
cd /d "%~dp0"
call :findjava
if not defined SQUARE_LOG set "SQUARE_LOG=build.log"
echo Building Square... (details in %SQUARE_LOG%)
call gradlew.bat --console=plain %* > "%SQUARE_LOG%" 2>&1
echo EXIT %ERRORLEVEL% >> "%SQUARE_LOG%"
goto :eof

:findjava
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" goto :eof
for %%D in ("%ProgramFiles%\Android\Android Studio\jbr" "%ProgramFiles%\Android\Android Studio1\jbr" "%LOCALAPPDATA%\Programs\Android Studio\jbr" "%ProgramFiles%\Android\Android Studio Preview\jbr") do (
  if exist "%%~D\bin\java.exe" set "JAVA_HOME=%%~D"& goto :eof
)
goto :eof
