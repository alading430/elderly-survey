#!/bin/bash
# elderly-survey Android APK 构建脚本
# 需要在安装了 Node.js + Android SDK 的机器上执行
# macOS: 安装 Android Studio 后运行
# Linux: 安装 Android SDK Command Line Tools

set -e

echo "=== elderly-survey Android APK 构建 ==="
echo ""

# 检查环境
echo "1. 检查 Node.js..."
node -v || { echo "❌ 需要 Node.js ≥ 18"; exit 1; }

echo "2. 检查 Android SDK..."
if [ -z "$ANDROID_HOME" ] && [ -z "$ANDROID_SDK_ROOT" ]; then
    echo "⚠️  ANDROID_HOME 未设置"
    echo "   请安装 Android Studio 并设置环境变量:"
    echo "   export ANDROID_HOME=\$HOME/Android/Sdk"
    echo "   export PATH=\$PATH:\$ANDROID_HOME/tools:\$ANDROID_HOME/platform-tools"
    exit 1
fi
echo "   ANDROID_HOME=${ANDROID_HOME:-$ANDROID_SDK_ROOT}"

echo ""
echo "3. 安装 npm 依赖..."
npm install

echo ""
echo "4. 添加 Android 平台..."
npx cap add android

echo ""
echo "5. 同步 Capacitor 配置..."
npx cap sync

echo ""
echo "6. 构建 Debug APK..."
cd android
./gradlew assembleDebug

echo ""
echo "=== ✅ APK 构建完成 ==="
echo "APK 位置: android/app/build/outputs/apk/debug/app-debug.apk"
echo "大小: $(du -h android/app/build/outputs/apk/debug/app-debug.apk | cut -f1)"
echo ""
echo "安装到设备: adb install android/app/build/outputs/apk/debug/app-debug.apk"
echo ""
echo "---"
echo "发布版 Release APK 额外步骤:"
echo "1. 生成签名密钥:"
echo "   keytool -genkey -v -keystore release.keystore -alias key -keyalg RSA -keysize 2048 -validity 10000"
echo "2. 配置 signing:"
echo "   编辑 android/app/build.gradle 添加 signingConfigs"
echo "3. 构建: cd android && ./gradlew assembleRelease"
