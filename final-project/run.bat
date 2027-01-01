@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
javac -encoding UTF-8 -Xlint:all -sourcepath "src;tests" -d out src\bookscrabble\demo\Demo.java src\bookscrabble\demo\Desktop.java tests\bookscrabble\AllTests.java
if errorlevel 1 exit /b 1
if /i "%~1"=="test" goto test
if /i "%~1"=="gui" goto gui
if /i "%~1"=="demo" goto demo
if "%~1"=="" goto demo
echo Usage: run.bat [demo^|test^|gui [book.txt ...]]
exit /b 2
:demo
java -cp out bookscrabble.demo.Demo
exit /b %errorlevel%
:test
java -cp out bookscrabble.AllTests
exit /b %errorlevel%
:gui
java -cp out bookscrabble.demo.Desktop %2 %3 %4 %5 %6 %7 %8 %9
exit /b %errorlevel%
