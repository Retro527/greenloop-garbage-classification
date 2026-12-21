@echo off
chcp 65001 >nul
cd /d "%~dp0backend"

echo ============================================
echo   GreenLoop - 垃圾分类与回收多端系统
echo   后端端口: 8081
echo ============================================

where java >nul 2>nul
if errorlevel 1 (
  echo [ERROR] 没有找到 Java，请先安装 JDK 21 并配置 JAVA_HOME。
  pause
  exit /b 1
)

if not exist "target\greenloop.jar" (
  echo [1/2] 首次运行，正在构建后端...
  call mvn -gs ..\scripts\settings.xml -s ..\scripts\settings.xml -q -DskipTests package
  if errorlevel 1 (
    echo [ERROR] Maven 构建失败，请检查网络或 JDK。
    pause
    exit /b 1
  )
)

echo [2/2] 启动服务：http://127.0.0.1:8081/u/login
start "" "http://127.0.0.1:8081/u/login"
java -jar target\greenloop.jar
pause
