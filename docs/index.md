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
    details: 只做英语；每份词集一个 JSON，数据全部从外部导入，应用不内置题库。
  - title: 词义补全
    details: 词条缺少 meaning 时，用微软 Translator API 批量补全，并写回本机 JSON。
  - title: 继续与默写
    details: 记下每个词集最后位置，词集页“继续”；单词页还有“默写”模式检查拼写。
  - title: 微软朗读
    details: 单词页一键调用 Azure AI Speech；Speech Key 可独立填写或复用微软翻译配置。
  - title: AI 解释
    details: 简略/详细/自定义风格；AI 可用函数和文字标注输出示意图；可切换 DeepSeek 客户端跳转。
  - title: AI 余额
    details: 单词页自动显示 DeepSeek / OpenRouter 余额，点按可刷新。
  - title: Material 3 Expressive
    details: SPEC 2021 / 2025 / 2026、莫奈动态取色、多种风格和强调色预设，也支持自定义强调色。
  - title: 轻量动效
    details: 卡片按压、设置折叠和页面过渡带缓动；已启用预测性返回手势。
  - title: 本机存储
    details: 英语词集、设置和续读位置都在本机；导入的 JSON 可在词集页删除，设置可导入导出。
---

## 它是什么

Jiwei 是一个本地的英语学习工具，不做账号、不做云同步，也不替你决定学什么。
你只需要把整理好的英语词集 JSON 导入进来，剩下的词义补全、朗读、默写、AI 解释和外观，交给设置页。

## 导入到界面

1. 在首页点右下角 **导入 JSON**，选择一份英语词集文件。
2. 首页会出现英语词集；点进去可以看到每份词集和词条。
3. 打开词集时，如果已经填好微软翻译 Key，缺失释义会自动补全。
4. 点进单词页，可以翻译、朗读、默写，也可以选择 API 或 DeepSeek 客户端让 AI 解释。

## 数据在哪

```text
data/
  subjects/
    english/
      words.json
  settings/
    setting.json
  progress/
    progress.json
```

这些都是应用内部存储，卸载应用或在系统里清除应用数据会一起删除。
想保留设置，可以在设置页 **导出设置**。
