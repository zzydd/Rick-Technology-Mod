@echo off
setlocal enabledelayedexpansion
chcp 65001 >nul
cd /d "%~dp0.."

echo ============================================
echo   Rick Technology 自动化测试（一键运行）
echo ============================================
echo.

echo [1/3] 单元测试 + JaCoCo 覆盖率 ...
call gradlew.bat test jacocoTestReport --console=plain > build-unit.log 2>&1
set UNIT=!ERRORLEVEL!

echo [2/3] 准备 GameTest 结构 ...
if not exist "run\gameteststructures" mkdir "run\gameteststructures"
copy /y "自动化代码测试\gametest\src\main\resources\gameteststructures\*.snbt" "run\gameteststructures\" >nul 2>&1

echo [3/3] GameTest 集成测试（启动测试服务器，约 30 秒）...
call gradlew.bat runGameTestServer --console=plain > build-gametest.log 2>&1
set GT=!ERRORLEVEL!

echo.

echo [4/4] 汇总报告到 自动化代码测试\报告 ...
if not exist "自动化代码测试\报告" mkdir "自动化代码测试\报告"
if exist "build\reports\tests\test" xcopy /e /i /y "build\reports\tests\test" "自动化代码测试\报告\单元测试" >nul 2>&1
if exist "build\reports\jacoco\test\html" xcopy /e /i /y "build\reports\jacoco\test\html" "自动化代码测试\报告\覆盖率" >nul 2>&1
copy /y "build-gametest.log" "自动化代码测试\报告\集成测试日志.log" >nul 2>&1
copy /y "build-unit.log" "自动化代码测试\报告\单元测试日志.log" >nul 2>&1
echo ============================================
echo   测试汇总
echo ============================================
if "!UNIT!"=="0" (echo   单元测试 : PASS) else (echo   单元测试 : FAIL)
if "!GT!"=="0" (echo   GameTest : PASS) else (echo   GameTest : FAIL)
echo.
echo   报告文件：
echo     单元测试 : build\reports\tests\test\index.html
echo     覆盖率   : build\reports\jacoco\test\html\index.html
echo     集成日志 : build-gametest.log
echo     单元日志 : build-unit.log
echo ============================================

start "" "自动化代码测试\测试报告说明.html"
if "!UNIT!"=="0" if "!GT!"=="0" (echo   全部通过！) else (echo   存在失败项，请查看日志)
if not "!UNIT!"=="0" (echo   单元测试失败，请查看 build-unit.log)
if not "!GT!"=="0" (echo   GameTest 失败，请查看 build-gametest.log)

echo.
pause