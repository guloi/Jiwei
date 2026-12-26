# Jiwei 积微

一个以英语词集 JSON 驱动的 Android 学习应用。

- 应用名：**Jiwei**（积微）
- 包名：`com.kus.jiwei`
- 仓库：<https://github.com/guloi/Jiwei>
- 技术栈：Kotlin 2.4.10 · AGP 9.4.1 · Gradle 9.6.1 · Jetpack Compose · Material 3
- 最低系统：Android 8.0（API 26）
- 目标/编译 SDK：37

## 当前功能

- 首页英语词集列表：展示词集数和词条数。
- 英语 JSON 导入：通过系统文件选择器或 http/https URL 导入，支持单个 `word` 或 `words` 数组；`type` 可省略，目前只接受 `english`。
- 懒加载与搜索/书签：启动只读取轻量单词索引；单词页和词集列表每次读取 80 个词条，到第 78 个时加载下一批并卸载上一批；支持按单词名搜索和书签。
- 翻译：B 站 Index-Translate 免费接口；自动为当前单词生成 `meaning-word` 中文短释义（含词性和常用词义），不覆盖原 `meaning`；单词页释义卡片可以按需翻译原文释义。
- 单词导航：词集页“继续”回到上次词条；单词页支持“上一个 / 下一个”。
- 删除：词集页右上角可删除导入的 JSON。
- 朗读与默写：单词页支持微软 Edge TTS 免费朗读（无需 Key），以及看释义输入单词的默写模式。
- AI 解释：OpenAI 兼容接口；支持简略/详细/自定义风格；AI 可用函数绘图和文字标注输出示意图；可切换 DeepSeek 客户端跳转；可显示 DeepSeek / OpenRouter 余额。
- 外观：独立外观页；SPEC 2021 / 2025 / 2026、莫奈动态取色、色彩风格、20 色强调色卡与自定义颜色；首页/设置底栏、首页渐变、标签切换和页面过渡、回弹/按压/开关弹动滑杆。
- 设置：功能开关、翻译 / AI / 朗读配置、设置导入导出；AI 的 Base URL 和模型不再预填。
- 数据位置：
  - `data/subjects/english/<file>.json`
  - `data/subjects/english/.index/<file>.index.json`
  - `data/settings/setting.json`
  - `data/progress/progress.json`
  - `data/bookmarks/bookmarks.json`
- 所有 Kotlin 代码都在根目录 `lib/` 下，页面集中在 `lib/pages/`。
- release 构建开启 R8（代码压缩/混淆 + 资源收缩），规则见 `proguard-rules.pro`。

JSON 文档：[docs/json.md](docs/json.md)，示意图 DSL：[docs/diagram.md](docs/diagram.md)，文档站 [docs/](docs/)。

## 目录

```text
lib/
  main/         应用入口、导航、依赖容器
  Activity/     MainActivity
  pages/        各页面与 ViewModel
  ui/           theme + 共享组件
  data/         JSON 存储、设置/英语词集仓库、SAF 读写
  network/      B站翻译、AI、朗读与 AI 余额客户端
  audio/        朗读音频播放
  math/         函数图像表达式解析
  model/        可序列化模型与设置模型
  feature/      声明式功能开关注册
docs/           VitePress 文档
.github/workflows/
  build.yml     软件构建与 CI prerelease
  site.yml      文档站部署
src/main/       AndroidManifest 与资源（非业务代码）
```

`lib` 是 Gradle 自定义的 Kotlin 源码根，功能目录按 `lib/<功能>/` 组织；
包名统一使用 `com.kus.jiwei.<功能>`。

## 本地构建

需要 JDK 17、Android SDK 37 和 Gradle 9.6.1。

```bash
gradle assembleRelease
```

输出在 `build/outputs/apk/release/`。仓库暂未提交 Gradle wrapper，CI 使用
`gradle/actions/setup-gradle` 安装 Gradle 9.6.1。
仓库对象格式是 SHA-256，CI 使用 `actions/checkout@v7`。

## 签名

与 LyricPatch 复用同一把签名 key：

`/sdcard/githubRespon/repo-lyricPatchKey/lyricpatch.jks`

本仓库不提交 `.jks`。CI 使用和 LyricPatch 相同的一组 secrets：

- `KEYSTORE_BASE64`
- `KEYSTORE_PASSWORD`
- `KEY_ALIAS`
- `KEY_PASSWORD`

配置齐全且密钥能通过校验时，`build.yml` 会解码出 `jiwei.jks` 并用它签名 release；
任何一个没配或配置与 JKS 不匹配时，都会回退到 debug 签名，并在 CI 里打 warning，预发布包仍可直接安装。

## CI

- `build.yml`
  - push `main`：构建 `assembleRelease`，删除旧的 `ci` release 后发布新的 `ci` 预发布，正文包含“自动构建”。
  - `workflow_dispatch`：`tag` 输入框可选；填了就按该 tag 发布正式 release，不填就按 CI 预发布处理。
  - 推 tag：按该 tag 发布正式 release。
  - 文档/站点相关路径的 push 不会触发 App 构建。
- `site.yml`
  - 只在 `docs/**` 等路径变化时构建 VitePress 并部署 GitHub Pages。
  - 需要仓库开启 Pages（Source 选 GitHub Actions），并把自定义域名设为
    `docs-jiwei.kusilk.de5.net`（或你之后决定的其他域名）。
  - `docs/public/CNAME` 已按 `docs-jiwei.kusilk.de5.net` 预填。

## 数据格式

详见 [docs/json.md](docs/json.md)。最小文件只需要：

```json
{
  "type": "english",
  "word": "apple"
}
```

或者：

```json
{
  "type": "english",
  "words": ["apple", "banana"]
}
```

App 里导入后会被规范化并保存到 `data/subjects/english/<filename>.json`。
`type` 可以省略，省略时按 `english` 处理；其他类型会被拒绝。
JSON 的导入和整份写入使用 `kotlinx.serialization`；读取索引和 80 词窗口时使用
Android `JsonReader` 流式解析，避免把整个词集加载进内存。
