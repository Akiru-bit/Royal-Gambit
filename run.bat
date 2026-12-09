@echo off
rem Royal Gambit launcher - always includes the MySQL driver jar.
rem Put this file in the project root (the folder that contains src, bin and lib).

cd /d "%~dp0src"

echo Compiling...
javac -cp ".;..\lib\mysql-connector-j-26.10.0 (1).jar" *.java
if errorlevel 1 (
  echo.
  echo Compile failed - see the errors above.
  pause
  exit /b 1
)

echo Starting Royal Gambit...
java -cp ".;..\lib\mysql-connector-j-26.10.0 (1).jar" RoyalGambit
pause
