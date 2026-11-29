@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

rem 准备仓库内置的 Android SDK（asdk/）：缺什么装什么，组件版本与 build.gradle 的 compileSdk 对齐。
rem asdk/ 不入库，换机器或清理后跑一次即可复原。

set "ROOT=%~dp0"
set "SDK=%ROOT%asdk"
set "SDKMANAGER=%SDK%\cmdline-tools\bin\sdkmanager.bat"
set "CMDLINE_URL=https://dl.google.com/android/repository/commandlinetools-win-16111833_latest.zip"
set "TAR=%SystemRoot%\System32\tar.exe"

rem 临时工作目录：从 MSYS/Git Bash 启动时 TEMP 是 /tmp 这类非 Windows 路径，改用 LOCALAPPDATA
set "WORK=%LOCALAPPDATA%\Temp"
if not exist "%WORK%" set "WORK=%TEMP%"
set "TMPZIP=%WORK%\asdk-cmdline-tools.zip"
set "TMPNAME=asdk-cmdline-unzip"
set "INSTALLED=%WORK%\asdk-installed.txt"

rem 与 build.gradle 的 appAndroidCompileSDK 保持一致
set "PKG_PLATFORM=platforms;android-36"
set "PKG_BUILDTOOLS=build-tools;36.0.0"

if exist "%SDKMANAGER%" goto check_packages

echo [INFO] 下载 Android SDK 命令行工具...
curl -L --fail --output "%TMPZIP%" "%CMDLINE_URL%"
if errorlevel 1 (
    echo [ERROR] 命令行工具下载失败，请检查网络后重试。
    exit /b 1
)

rem 用系统自带的 bsdtar：PATH 里的 tar 可能被 MSYS 的覆盖，不认盘符路径
if exist "%WORK%\%TMPNAME%" rmdir /s /q "%WORK%\%TMPNAME%"
mkdir "%WORK%\%TMPNAME%"
"%TAR%" -xf "%TMPZIP%" -C "%WORK%\%TMPNAME%"
if not exist "%WORK%\%TMPNAME%\cmdline-tools\bin\sdkmanager.bat" (
    echo [ERROR] 命令行工具解压失败。
    exit /b 1
)
if not exist "%SDK%" mkdir "%SDK%"
rem move 跨盘搬目录在 exFAT 上会报 Access is denied，改用 xcopy
xcopy /E /I /H /Y "%WORK%\%TMPNAME%\cmdline-tools" "%SDK%\cmdline-tools" >nul
if not exist "%SDKMANAGER%" (
    echo [ERROR] 命令行工具安装失败。
    exit /b 1
)
rmdir /s /q "%WORK%\%TMPNAME%"
del "%TMPZIP%"
echo [INFO] 命令行工具就绪。

:check_packages
call "%SDKMANAGER%" --sdk_root="%SDK%" --list_installed >"%INSTALLED%" 2>nul
findstr /C:"%PKG_PLATFORM%" "%INSTALLED%" >nul
if errorlevel 1 goto install_packages
findstr /C:"%PKG_BUILDTOOLS%" "%INSTALLED%" >nul
if errorlevel 1 goto install_packages
findstr /C:"platform-tools" "%INSTALLED%" >nul
if errorlevel 1 goto install_packages
goto write_props

:install_packages
if not exist "%SDK%\licenses\android-sdk-license" (
    echo [INFO] 接受 Android SDK 许可证...
    for /l %%i in (1,1,20) do @echo y| call "%SDKMANAGER%" --sdk_root="%SDK%" --licenses >nul
)

echo [INFO] 安装缺少的组件...
call "%SDKMANAGER%" --sdk_root="%SDK%" "platform-tools" "%PKG_PLATFORM%" "%PKG_BUILDTOOLS%"
if errorlevel 1 (
    echo [ERROR] SDK 组件安装失败。
    exit /b 1
)

:write_props
rem local.properties 已 gitignore；gradle 要求 Windows 路径用正斜杠
set "SDK_FWD=%SDK:\=/%"
> "%ROOT%local.properties" echo sdk.dir=!SDK_FWD!
echo [INFO] Android SDK 就绪：%SDK%
endlocal
