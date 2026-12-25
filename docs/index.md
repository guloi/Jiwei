---
layout: home

hero:
  name: "Jiwei"
  text: "积微"
  tagline: 以科目 JSON 驱动的 Android 学习应用。把每一门科目，都积成自己的底气。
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
      text: 下载 APK
      link: https://github.com/guloi/Jiwei/releases

features:
  - title: 科目 JSON
    details: 每门科目一个文件夹，每份词集一个 JSON；数据全部从外部导入，应用不内置题库。
  - title: 词义补全
    details: 词条缺少 meaning 时，用微软 Translator API 批量补全，并写回本机 JSON。
  - title: 继续上次
    details: 记下每个词集最后位于哪条；单词页支持上一个/下一个，词集页一键继续。
  - title: 微软朗读
    details: 单词页一键调用 Azure AI Speech；Speech Key 可独立填写或复用微软翻译配置。
  - title: AI 解释
    details: 接口兼容 OpenAI；Base URL、模型、Key 和默认提示词都可改，不再预填默认地址和模型。
  - title: Material 3 Expressive
    details: SPEC 2021 / 2025 / 2026 色彩标准，莫奈动态取色，以及多种风格和强调色预设。
  - title: 缓动与弹动
    details: 页面过渡、卡片按压、内容展开和设置折叠都带缓动；已启用预测性返回手势。
  - title: 本机存储
    details: 科目、设置和续读位置都在本机；导入的 JSON 词集可在词集页删除，设置可导入导出。
---

## 它是什么

Jiwei 是一个本地的学习工具，不做账号、不做云同步，也不替你决定学什么。
你只需要把整理好的科目 JSON 导入进来，剩下的词义补全、AI 解释和外观，交给设置页。

## 导入到界面

1. 在首页点右下角 **导入 JSON**，选择一份科目文件。
2. 首页会出现对应科目；点进去可以看到词集和词条。
3. 打开词集时，如果已经填好微软翻译 Key，缺失释义会自动补全。
4. 点进单词页，可以单独翻译，也可以让 AI 解释这个单词。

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
