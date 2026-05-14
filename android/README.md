# 社区养老调研 Android App

将 `https://bc108.com/survey/` 打包为 Android APK 的 Capacitor WebView 壳。

## 技术路线

- Capacitor 6 + Android
- WebView 直接加载线上地址 `https://bc108.com/survey/`
- 配置了 SplashScreen、StatusBar

## 快速构建

### 前置条件

- **Node.js** ≥ 18
- **Android Studio**（或 Android SDK Command Line Tools）
- 设置环境变量：
  ```bash
  export ANDROID_HOME=$HOME/Android/Sdk
  export PATH=$PATH:$ANDROID_HOME/tools:$ANDROID_HOME/platform-tools
  ```

### 构建 Debug APK

```bash
cd elderly-survey-android-app
bash build-apk.sh
```

APK 输出位置：`android/app/build/outputs/apk/debug/app-debug.apk`

### 安装到设备

```bash
adb install android/app/build/outputs/apk/debug/app-debug.apk
```

### 发布 Release APK

1. 生成签名密钥：
   ```bash
   keytool -genkey -v -keystore release.keystore -alias key \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. 在 `android/app/build.gradle` 中添加 signingConfigs

3. 构建 Release：
   ```bash
   cd android && ./gradlew assembleRelease
   ```

## 原理

- `capacitor.config.json` 中配置 `server.url: "https://bc108.com/survey/"`
- Capacitor 生成原生 Android 项目，WebView 加载该 URL
- 所有 API 请求同域，无 CORS 问题
- 后端部署不变

## 文件结构

```
elderly-survey-android-app/
├── capacitor.config.json    # Capacitor 配置
├── package.json             # npm 依赖
├── build-apk.sh             # 一键构建脚本
├── README.md                # 本文件
└── dist/
    └── index.html           # WebView 初始页（重定向到线上）
