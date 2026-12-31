# Jiwei 积微

一个以英语词集 JSON 驱动的本地优先学习应用。原 Android Jetpack Compose 版本已重构为
**Flutter + Dart**，界面使用 Flutter 官方 **Material UI** 包（`material_ui`，Material 3）。

- 应用名：**Jiwei / 积微**
- 包名：`com.kus.jiwei`
- 仓库：<https://github.com/guloi/Jiwei>
- 技术栈：Flutter 3.50.4 · Dart 3.14.4 · Material UI 1.14 · Provider · SQLite
- 平台：Android 8.0+、Windows x64、Linux x64 / arm64
- 文档：<https://docs-jiwei.kusilk.de5.net/>

## 功能

- 首页英语词库：展示词集数、词条数；支持从本机 JSON 或 http/https URL 导入，最大 20MB。
- SQLite 本地存储：词库、单词、设置、继续位置、浏览历史和书签都在 `jiwei.db` 里，
  不再使用内部 JSON 文件。
- 词集页：标题、说明、释义补全进度、继续学习、补全缺失释义、搜索、书签、浏览历史、删除。
- 单词页：上一个/下一个、短释义 `meaning-word`、释义翻译与 AI 重写、例句、笔记、
  语法笔记、AI 解释与函数图、朗读、默写、书签。
- 翻译：B 站 Index-Translate 免费接口，支持 35B/9B/2B 模型和自定义提示词。
- AI 解释：OpenAI 兼容接口或 B 站免费接口；支持简略/详细/自定义、DeepSeek 客户端提示词；
  DeepSeek / OpenRouter 余额显示。
- 朗读：微软 Edge TTS，无需 API Key；Android/Windows/Linux 使用本地音频播放。
- 外观：系统/浅色/深色、SPEC 2021/2025/2026、5 种色彩风格、7 个强调色预设、
  自定义 HSL 强调色，以及系统动态取色。
- 功能开关：自动翻译、AI 解释、列表显示词义、触感反馈、界面动效。
- 响应式 Material 3：手机底部导航栏，平板/桌面侧边导航栏；桌面内容限制宽度。
- 设置导入导出：兼容原 `setting.json` 结构；Android 导出走系统分享，桌面端走保存对话框。

## 平台与构建产物

| 平台 | Runner | 产物 |
| --- | --- | --- |
| Android `armeabi-v7a` | `ubuntu-latest` + JDK 17 + Android SDK | `Jiwei-<版本>-android-armeabi-v7a.apk` |
| Android `arm64-v8a` | 同上 | `Jiwei-<版本>-android-arm64-v8a.apk` |
| Android `x86_64` | 同上 | `Jiwei-<版本>-android-x86_64.apk` |
| Windows x64 | `windows-latest` | `Jiwei-<版本>-windows-x64.zip` |
| Linux x64 | `ubuntu-latest` | `Jiwei-<版本>-linux-x64.tar.gz` |
| Linux arm64 | `ubuntu-24.04-arm` | `Jiwei-<版本>-linux-arm64.tar.gz` |

Linux arm64 使用 Flutter 官方 x64 SDK 归档作为基础，替换为官方 arm64 Dart SDK 与
linux-arm64 引擎产物，并在 arm64 runner 上重建 `flutter_tools` 快照；
这样不需要等待稳定版发布 Linux arm64 的主机 SDK 归档。

## 数据存储

```text
decks      词集（type、file_name、name、description）
words      词条（word、phonetic、meaning、example、note、
           ai_explanation、ai_diagram、meaning_word、grammar_note）
settings   设置 JSON（与旧版 setting.json 兼容的导入/导出结构）
progress   每个词集的继续位置
history    浏览历史（每个词集最多 30 条）
bookmarks  书签
```

- Android：应用私有数据库目录。
- Windows/Linux：`path_provider` 提供的应用支持目录。
- 导入的词集解析后直接进入 SQLite，不保留内部 JSON 副本；对外的 JSON 导入/导出格式不变。
- 删除词集会级联删除单词、继续位置、历史和书签。

## 项目结构

```text
lib/
  main.dart                 启动、数据库加载、错误页
  app.dart                  Provider 容器、MaterialApp、路由
  app_routes.dart           路由参数
  data/
    models.dart             设置、词条、词集、示意图模型
    app_database.dart       SQLite schema 与所有查询
    subject_parser.dart     外部英语词集 JSON 解析
    settings_codec.dart     设置 JSON 导入导出与旧默认值迁移
  state/                    Settings / Library / Progress / Bookmark / AiBalance
  network/                  B 站翻译、AI、余额、Edge TTS
  services/app_services.dart 手写依赖容器
  math/                     函数图表达式解析
  pages/                    Home / Subject / Deck / Word / Search / Settings / Shell
  ui/                       主题、共享组件、函数图绘制、Markdown、提示词弹窗
docs/                       VitePress 文档站（与原仓库保持一致并更新为 Flutter 说明）
test/                       JSON 解析、表达式、设置编解码、SQLite 数据层测试
.github/workflows/
  build.yml                 Android（拆分 ABI）/ Windows / Linux（x64 + arm64）/ 测试 / 发布
  site.yml                  文档站 GitHub Pages
```

## 本地开发

需要 Flutter 3.50.4、Dart 3.14.4、JDK 17 和对应平台工具链。

```bash
flutter pub get
flutter test
flutter run -d windows   # 或 linux / Android 设备
```

Android release 构建会读取环境变量作为可选签名配置：

```text
KEYSTORE_FILE
KEYSTORE_PASSWORD
KEY_ALIAS
KEY_PASSWORD
```

四项齐全时使用 release signing，否则回退 debug signing。CI 会先验证密钥，
验证失败会在日志里给出 warning 并回退 debug。

Linux 额外依赖（CI 已安装）：

```bash
sudo apt-get install -y clang cmake ninja-build pkg-config libgtk-3-dev \
  liblzma-dev libgstreamer1.0-dev libgstreamer-plugins-base1.0-dev
```

## CI / 发布

`.github/workflows/build.yml`：

- 触发：push `main`、push tag、`workflow_dispatch`（可选 `tag` 输入）。
- 先跑 `flutter analyze`（warning/info 非致命）和 `flutter test`。
- Android 使用矩阵分别构建 `armeabi-v7a`、`arm64-v8a`、`x86_64`，
  使用 `--split-per-abi` 和对应的 `--target-platform`。
- Windows 构建 zip；Linux 同时构建 x64 与 arm64，并各自打包。
- 所有平台通过后统一发布：
  - push `main` / 手动运行不填 tag：删除旧 `ci` release 后发布新的 `ci` 预发布，名称/正文含“自动构建”。
  - push tag / 手动填 tag：按该 tag 发布正式 release。
- 旧版 LyricPatch 签名 secrets 继续复用：`KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、
  `KEY_ALIAS`、`KEY_PASSWORD`。

`.github/workflows/site.yml` 在 `docs/**` 等路径变化时构建 VitePress 并部署 GitHub Pages。

## 文档

- [使用说明](docs/guide.md)
- [JSON 格式](docs/json.md)
- [示意图格式](docs/diagram.md)
- 文档站：<https://docs-jiwei.kusilk.de5.net/>

## 如何从旧 JSON 数据迁移

外部英语词集 JSON 不需要修改，直接在首页导入即可。旧版本导出的 `setting.json`
可以直接导入；旧版本默认写入的 `https://api.openai.com/v1` 和 `gpt-4o-mini`
会在导入时被清空，自定义过的值保留。
