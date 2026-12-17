@echo off
setlocal
call "%~dp0testar.cmd" "-Dplaywright.headed=true" test %*
exit /b %ERRORLEVEL%
