---
layout: home

hero:
  name: "Jiwei"
  text: "积微"
  tagline: 以英语词集 JSON 驱动的 Flutter 跨平台学习应用。把每一个单词，都积成自己的底气。
  image:
    src: /logo.svg
    alt: Jiwei
  actions:
    - theme: brand
      text: 使用说明
      link: /guide
    - theme: alt
      text: JSON 格式
      link: /json
    - theme: alt
      text: 示意图格式
      link: /diagram
    - theme: alt
      text: 下载应用
      link: https://github.com/guloi/Jiwei/releases

features:
  - title: Flutter · Material UI
    details: 使用 Flutter 官方 Material UI 包构建 Material 3 界面，手机底栏与桌面导航栏随宽度自适应。
  - title: Android · Windows · Linux
    details: 同一套 Dart 代码构建三端；Android 拆分 ABI，Linux 同时提供 x64 与 arm64。
  - title: 英语词集 JSON
    details: 只做英语；词集一个 JSON，支持文件和 http/https URL 导入，应用不内置题库。
  - title: SQLite 本地存储
    details: 词库、单词、设置、继续位置、浏览历史和书签统一保存在应用内 SQLite 数据库，不上传云端。
  - title: 搜索、书签与历史
    details: 按单词名搜索当前词集；书签和最近浏览记录保存在 SQLite，可随时筛选、移除。
  - title: 翻译与短释义
    details: 用 B 站 Index-Translate 免费接口自动生成单词旁的中文短释义 meaning-word（含词性和常用词义），不改原 meaning；释义卡片可按需翻译原文。
  - title: Edge 朗读与默写
    details: 一键调用微软 Edge TTS 免费接口，无需 API Key；默写模式检查拼写并显示结果。
  - title: AI 解释与示意图
    details: 来源可选自己的 API 或 B 站免费翻译；API 模式支持函数图和文字标注，可切换 DeepSeek 客户端。
  - title: AI 余额
    details: 单词页自动显示 DeepSeek / OpenRouter 余额，点按可刷新。
  - title: 外观
    details: 浅色 / 深色 / 系统主题，SPEC 2021 / 2025 / 2026、色彩风格、强调色预设与自定义颜色，支持系统动态取色。
---

## 它是什么

Jiwei 是一个本地的英语学习工具，不做账号、不做云同步，也不替你决定学什么。
你只需要把整理好的英语词集 JSON 导入进来，剩下的词义补全、朗读、默写、AI 解释和外观，交给设置页。

界面和业务逻辑全部使用 Dart 编写；Android 的系统入口、Windows/Linux 的窗口壳只保留 Flutter 平台模板所需的最少代码。

## 导入到界面

1. 在首页点右下角 **导入 JSON**，选择一份英语词集文件，或填写 http/https 链接从 URL 导入。
2. 首页会出现英语科目；点进去可以看到每份词集和词条。
3. 词集页按每批 80 个词条加载；打开单词时如果缺少 `meaning-word`，会自动用 B 站免费翻译生成带词性和常用词义的中文短释义。
4. 点进单词页，可以翻译、朗读、默写，也可以选择自己的 API 或 B 站翻译让 AI 解释。

## 数据在哪

内部持久化只有一个 SQLite 数据库：`jiwei.db`。Android 位于应用私有数据库目录；
Windows/Linux 位于应用支持目录。

主要表：

```text
decks      词集
words      单词及其释义、笔记、AI 解释、示意图
settings   设置 JSON（导入导出的兼容格式）
progress   每个词集的继续位置
history    最近浏览记录（每个词集最多 30 条）
bookmarks  书签
```

数据库随应用卸载或清除应用数据一起删除。想保留设置，可以在设置页 **导出设置**。
Android 导出走系统分享面板，Windows/Linux 导出走系统保存对话框。

## 平台

- Android 8.0（API 26）及以上；CI 分别生成 `armeabi-v7a`、`arm64-v8a`、`x86_64` 三个 APK。
- Windows 10/11 x64。
- Linux x64 与 Linux arm64。

## 开发

- Flutter 3.50.4 / Dart 3.14.4
- 状态管理：Provider + ChangeNotifier
- 数据库：sqflite（Android）+ sqflite_common_ffi（Windows/Linux）
- 文件选择、分享、朗读、音频播放、Markdown、系统动态取色见 `pubspec.yaml`

```bash
flutter pub get
flutter test
flutter run -d windows   # 或 linux / Android 设备
```

构建与发布脚本在 `.github/workflows/build.yml`，文档站在 `.github/workflows/site.yml`。
