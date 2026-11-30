# Weather Watch (Android 4.4 手表天气)

一个专为老旧 Android 设备（特别是 Android 4.4 儿童手表）打造的轻量级天气应用。界面针对方形小屏幕做了深度定制，使用和风天气 API 提供实时、逐小时及多日天气预报，并支持气象预警查看。

## 📱 功能特性

*   **当前天气展示**：实时温度、天气状况、今日最高/最低温。
*   **明日预报**：明日天气状况及最高/最低温。
*   **逐小时预报**：点击按钮可查看未来 12 小时的天气与温度变化。
*   **多城市管理**：点击顶部城市名，支持通过和风天气 GeoAPI 搜索并切换全球城市，自动保存选择。
*   **气象预警**：自动获取当前城市的预警信息，并在底部高亮显示。点击可进入详情页查看完整预警描述及防御指南。
*   **极致兼容**：强制通过自定义 `SSLSocketFactory` 启用 TLS 1.2，并使用 `OkHttp 3.12.x` 和原生 `Activity`，确保在 Android 4.4 (API 19) 上稳定运行。

## 🛠️ 技术栈与依赖

*   **语言**：Java
*   **最低支持版本**：Android 4.4 (API 19)
*   **目标 SDK 版本**：API 28
*   **网络请求**：[OkHttp 3.12.13](https://square.github.io/okhttp/) (最后一个支持 Android 4.x 的版本)
*   **JSON 解析**：[Gson 2.8.9](https://github.com/google/gson)
*   **天气数据源**：[和风天气开发者 API](https://dev.qweather.com/) (v1 实时/每日/逐小时/预警，v2 城市搜索)

## 🚀 如何构建

本项目支持两种构建方式：云端自动化构建（推荐）和本地命令行构建。

### 方式一：GitHub Actions 云端构建（推荐）
本项目已配置 GitHub Actions。无需在本地安装任何 Android 开发环境。
1. 进入仓库的 **Actions** 标签页。
2. 在左侧选择 **Build Android 4.4 APK**。
3. 点击右侧的 **Run workflow** 手动触发构建。
4. 构建完成后（约 1-2 分钟），在运行记录底部的 **Artifacts** 中下载 `app-debug.zip`，解压即可获得 APK。

### 方式二：本地命令行构建
如果你不想使用云端，可以在本地配置环境（需自备 JDK 11 和 Android SDK）。
1. 克隆仓库到本地。
2. 确保配置了 `ANDROID_HOME` 指向你的 SDK 目录（需包含 `platforms;android-28` 和 `build-tools;30.0.2`）。
3. 在项目根目录执行：
   ```bash
   # Windows (PowerShell)
   .\gradlew.bat assembleDebug
   # macOS / Linux
   ./gradlew assembleDebug
   ```
4. 打包成功后，APK 生成于 `app/build/outputs/apk/debug/app-debug.apk`。

## ⚙️ 配置与使用

在运行应用前，你需要填入自己的和风天气 API 凭证：
打开 `app/src/main/java/com/example/weatherapp/MainActivity.java`，找到：
```java
public static final String API_HOST = "YOUR_API_HOST";
public static final String API_KEY = "YOUR_API_KEY";
```
将其替换为你在 [和风天气控制台](https://console.qweather.com/) 创建项目后获取的专属 API Host 和 API Key。

## 📂 目录结构简述
*   `MainActivity.java`：主界面，负责聚合实时、今日、明日天气及预警，并处理页面跳转。
*   `SearchActivity.java`：城市搜索界面，调用 GeoAPI 并保存用户选择。
*   `HourlyActivity.java`：未来 12 小时天气列表。
*   `AlertDetailActivity.java`：气象预警详情页。

## 📝 踩坑备忘录 (致开发者)
如果你也打算开发 Android 4.4 应用，请留意：
1.  **TLS 握手失败**：Android 4.4 默认不开启 TLS 1.2，必须手动在 `OkHttpClient` 中注入 `SSLSocketFactory` 和自定义 `TrustManager`。
2.  **OkHttp 版本限制**：请勿使用 4.x 或 3.13+ 版本，否则在 4.4 上会直接抛出 `ClassNotFoundException` 或静默崩溃。
3.  **系统图标弃用**：部分较新的系统图标（如 `ic_menu_cloud`）在 API 19 中不存在，会导致编译失败。需使用 API 19 时代已有的系统图标替代。
4.  **AAPT 资源解析**：较新的 AAPT 在解析旧的 Gradle 项目时，可能会对主题中的颜色硬编码 (`#xxxxxx`) 报错，建议将背景色交由 Java 代码通过 `setBackgroundColor` 处理，绕开 XML 资源检查。
5.  **时区处理**：在请求 API 时加上 `localTime=true`，直接截取返回时间字符串中的 `HH:mm`，避免使用 `SimpleDateFormat` 二次计算时区导致时间错乱。

### 如何提交到 GitHub：

在你的本地项目根目录打开终端（PowerShell 或 cmd），执行以下命令：

```bash
git add README.md
git commit -m "docs: add comprehensive README"
git push origin main
```