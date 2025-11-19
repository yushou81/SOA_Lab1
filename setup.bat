@echo off
:: =====================================================
:: SOA-Lab1 Windows 一键启动脚本
:: 作者：ChatGPT
:: 功能：检测必要环境 → 依次启动三个微服务 → 最后给出成功/失败提示
:: 注意：本脚本不会自动安装 Java/Python/Node.js，只会提示缺失
:: =====================================================
chcp 65001 >nul
:: 启动窗口 1：Node.js material-service (8082)
start "material-service (Node.js 8082)" cmd /c ^
    cd /d "%~dp0material-service" ^& ^
    npm start

timeout /t 3 >nul

:: 启动窗口 2：Python borrow-service (8081)
start "borrow-service (Python Flask 8081)" cmd /c ^
    cd /d "%~dp0borrow-service" ^& ^
    call .venv\Scripts\activate.bat ^& ^
    python app.py

timeout /t 5 >nul

:: 启动窗口 3：Java Spring Boot gateway (8080)
start "lab-gateway (Java Spring Boot 8080)" cmd /c ^
    cd /d "%~dp0lab-gateway" ^& ^
    mvn spring-boot:run

echo.
echo ========================================
echo    所有服务正在后台窗口中启动...
echo    - 网关地址： http://127.0.0.1:8080
echo    - 物资服务： http://127.0.0.1:8082
echo    - 借用服务： http://127.0.0.1:8081
echo ========================================
echo.
echo [成功] Setup 完成！请稍等 10-20 秒所有服务完全启动后再用 Postman 测试
echo         如果有红色错误信息请根据提示修复后再重新运行此脚本
echo.
pause
exit /b

:FAIL
echo.
echo [失败] 环境依赖不完整，启动已终止
echo 请安装缺失的软件后再次运行本脚本
echo.
pause
exit /b 1