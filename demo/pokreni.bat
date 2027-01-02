@echo off
setlocal
cd /d "%~dp0"

rem Java 21: JAVA_HOME, zatim .jdks folder, zatim PATH
if not defined JAVA_HOME if exist "%USERPROFILE%\.jdks\temurin-21\bin\java.exe" set "JAVA_HOME=%USERPROFILE%\.jdks\temurin-21"
set "JAVA=java"
if defined JAVA_HOME set "JAVA=%JAVA_HOME%\bin\java.exe"
"%JAVA%" -version >nul 2>&1 || (echo Nije pronadjena Java 21. Videti README.md. & pause & exit /b 1)

if exist server\target\rentacar.jar goto start
echo Prvo pokretanje: preuzimanje biblioteka i pravljenje aplikacije.
pushd klijent
call npm ci || goto greska
call npm run build || goto greska
popd
pushd server
call .\mvnw.cmd -q -DskipTests package || goto greska
popd

:start
echo.
echo Aplikacija: http://localhost:8080   (gasi se sa Ctrl+C)
echo.
if not defined BEZ_PREGLEDACA start "" /b cmd /c "timeout /t 20 /nobreak >nul & start http://localhost:8080"
"%JAVA%" -jar server\target\rentacar.jar
pause
exit /b

:greska
echo Pravljenje aplikacije nije uspelo. Pogledajte poruke iznad.
pause
exit /b 1
