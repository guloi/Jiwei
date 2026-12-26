---
layout: home

hero:
  name: "Jiwei"
  text: "积微"
  tagline: 以英语词集 JSON 驱动的 Android 学习应用。把每一个单词，都积成自己的底气。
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
      text: 下载 APK
      link: https://github.com/guloi/Jiwei/releases

features:
  - title: 英语词集 JSON
    details: 只做英语；每份词集一个 JSON，支持文件和 http/https URL 导入，应用不内置题库。
  - title: 懒加载与搜索
    details: 启动只读轻量索引；每次加载 80 个词条，到第 78 个时换下一批并卸载上一批；按单词名搜索。
  - title: 书签
    details: 单词页右上角收藏；词集页和搜索页可以查看、移除书签，书签单独保存在本机 JSON。
  - title: 翻译与单词释义
    details: 用 B 站 Index-Translate 免费接口，可选 35B/9B/2B 模型并填写自定义提示词；自动生成单词旁的中文短释义 meaning-word（含词性和常用词义），不改原 meaning；释义卡片可按需翻译原文。
  - title: 继续与默写
    details: 记下每个词集最后位置，词集页“继续”；单词页还有“默写”模式检查拼写。
  - title: Edge 朗读
    details: 单词页一键调用微软 Edge TTS 免费接口，无需 API Key；设置里可选常用音色。
  - title: AI 解释
    details: 来源可选自己的 API 或 B 站免费翻译；支持简略/详细/自定义风格；API 模式可用函数和文字标注输出示意图；可切换 DeepSeek 客户端跳转。
  - title: AI 余额
    details: 单词页自动显示 DeepSeek / OpenRouter 余额，点按可刷新。
  - title: Material 3 Expressive
    details: 独立外观页；SPEC 2021 / 2025 / 2026、莫奈取色、多种风格、20 色强调色卡和自定义颜色。
  - title: 轻量动效
    details: 首页/设置底栏可切换 MD3/经典/悬浮样式；支持首页渐变、标签切换、页面过渡和回弹/按压/开关弹动滑杆。
  - title: 本机存储
    details: 词集 JSON、轻量索引、设置、续读位置和书签都在本机；词集可在词集页删除，设置可导入导出。
---

## 它是什么

Jiwei 是一个本地的英语学习工具，不做账号、不做云同步，也不替你决定学什么。
你只需要把整理好的英语词集 JSON 导入进来，剩下的词义补全、朗读、默写、AI 解释和外观，交给设置页。

## 导入到界面

1. 在首页点右下角 **导入 JSON**，选择一份英语词集文件，或填写 http/https 链接从 URL 导入。
2. 首页会出现英语词集；点进去可以看到每份词集和词条。
3. 词集页每次按 80 个词条加载；打开单词时如果缺少 `meaning-word`，会自动用 B 站免费翻译生成带词性和常用词义的中文短释义。
4. 点进单词页，可以翻译、朗读、默写，也可以选择自己的 API 或 B 站翻译让 AI 解释。

## 数据在哪

```text
data/
  subjects/
    english/
      words.json
      .index/
        words.json.index.json
  settings/
    setting.json
  progress/
    progress.json
  bookmarks/
    bookmarks.json
```

这些都是应用内部存储，卸载应用或在系统里清除应用数据会一起删除。
想保留设置，可以在设置页 **导出设置**。