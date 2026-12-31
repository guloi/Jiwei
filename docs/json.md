# JSON 格式

Jiwei 的英语词集数据全部来自外部 JSON。应用内置的解析器只认字段，不认文件名；
文件名只用来生成默认的词集名。

应用只支持英语词集。`type` 可以省略，省略时按 `english` 处理；
如果填写了其他类型，导入时会报错。

## 最小示例

一个文件只有一个单词：

```json
{
  "word": "apple"
}
```

一个文件是一组单词：

```json
{
  "words": ["apple", "banana", "curious"]
}
```

`words` 里的元素可以是字符串，也可以是带 `word` 的对象。
如果想显式写类型，可以加上 `"type": "english"`。

## 完整示例

```json
{
  "name": "四级核心词",
  "description": "每天背一点，慢慢来。",
  "words": [
    {
      "word": "apply",
      "phonetic": "/əˈplaɪ/",
      "meaning": "申请；应用",
      "example": "Apply for the job before Friday.",
      "note": "apply for 申请；apply to 适用于",
      "aiExplanation": "可选，已经生成过的解释会存在这里"
    },
    {
      "word": "curious",
      "phonetic": "/ˈkjʊəriəs/",
      "example": "Children are naturally curious."
    }
  ]
}
```

下载一份可直接导入的示例：[english.json](/examples/english.json)

## 字段

### 顶层

| 字段 | 必填 | 说明 |
| --- | --- | --- |
| `type` | 否 | 目前只接受 `english`；省略时默认为 `english`，其他值会报错。 |
| `name` | 否 | 词集显示名；不填时用文件名。 |
| `description` | 否 | 词集说明。 |
| `word` | 二选一 | 顶层只有一个词条时使用，和 `words` 二选一。 |
| `words` | 二选一 | 词条数组。数组元素可以是字符串，也可以是对象。 |

### 词条对象

| 字段 | 必填 | 说明 |
| --- | --- | --- |
| `word` | 是 | 英语单词/词条文本。空字符串会被跳过。 |
| `phonetic` | 否 | 音标；也接受 `pronunciation`。 |
| `meaning` | 否 | 原释义；也接受 `translation`、`definition`。不填时可在词集页手动补全，自动翻译不会覆盖它。 |
| `example` | 否 | 例句；也接受 `sentence`。 |
| `note` | 否 | 笔记；也接受 `remark`。 |
| `aiExplanation` | 否 | AI 解释；也接受 `explanation`。 |
| `aiDiagram` | 否 | AI 示意图 JSON；也接受 `diagram`。格式见 [示意图格式](/diagram)。 |
| `meaning-word` | 否 | 单词本身的中文短释义，含词性和常用词义（如 `v. 申请；应用`）；单词页自动生成并保存，不修改 `meaning`。也接受 `meaningWord`。 |
| `grammarNote` | 否 | 语法笔记；也接受 grammar-note、grammar。可在语法笔记页由 AI 生成并写回。|

不在表里的字段会被解析器忽略，不会报错。文件编码必须是 UTF-8。

## 内部存储

导入后应用会把解析结果写入 SQLite 数据库 `jiwei.db`，不再在应用内部保存一份
规范化 JSON 文件。主要表是：

```text
decks      词集（type、file_name、name、description）
words      词条（position、word、phonetic、meaning、example、note、
           ai_explanation、ai_diagram、meaning_word、grammar_note）
```

所以中文、音标、释义、例句、AI 解释、AI 示意图和 `meaning-word` 在下次打开时都还在。
词集导入使用事务写入，单词表带 `(deck_id, position)` 和 `word` 索引。

首页读取词集列表和词条数量；打开词集时按每批 80 条读取，单词页按词条下标查询单个词条。
完整词集不会再被解析成内存中的 JSON 对象。

外部词集可以通过首页的 **导入 JSON** 选择本机文件，也可以填 http/https 链接下载导入。

AI 写入的 `aiDiagram` 是一个 JSON 字符串，内容为示意图描述对象。
外部 JSON 里也可以直接写示意图对象，导入时会被转换。

## 设置文件

设置保存在 SQLite 的 `settings` 表（单行 JSON）。设置页导入、导出的仍是下面这个
兼容 JSON 结构：

```json
{
  "appearance": {
    "themeMode": "SYSTEM",
    "colorSpec": "SPEC_2025",
    "colorStyle": "EXPRESSIVE",
    "accent": "LIME",
    "customAccent": 4284382487,
    "dynamicColor": false
  },
  "features": {
    "auto_translate": true,
    "ai_explain": true,
    "show_meaning": true,
    "haptic_feedback": true,
    "motion": true
  },
  "translator": {
    "targetLanguage": "zh-Hans",
    "model": "Index-Translate-35B-A3B",
    "customPrompt": "",
    "useCustomPrompt": false,
    "explainPrompt": "",
    "useExplainPrompt": false,
    "meaningPrompt": "",
    "useMeaningPrompt": false,
    "notePrompt": "",
    "useNotePrompt": false,
    "grammarPrompt": "",
    "useGrammarPrompt": false
  },
  "ai": {
    "baseUrl": "",
    "model": "",
    "apiKey": "",
    "systemPrompt": "默认提示词",
    "explanationMode": "DETAILED",
    "customPrompt": "",
    "answerMode": "API",
    "explainSource": "API"
  },
  "speech": {
    "voice": ""
  }
}
```

设置页导出的就是这个结构；导入时未知字段会被忽略，缺失字段回退到默认值。

- `translator.model` 是 B 站翻译使用的模型 ID，默认 `Index-Translate-35B-A3B`；
  可选 `Index-Translate-9B`、`Index-Translate-2B`。
- `translator.customPrompt` 是短释义（`meaning-word`）的附加提示词，`useCustomPrompt`
  为 true 时生效；`meaningPrompt`、`notePrompt`、`grammarPrompt`、`explainPrompt` 分别控制
  单词释义、笔记、语法笔记和 B 站解释的补充要求。
- `ai.baseUrl`、`ai.model` 不再有默认值；加载旧设置时，如果仍是旧版默认的
  `https://api.openai.com/v1` 和 `gpt-4o-mini`，会被清空。
- `ai.explanationMode` 可以是 `BRIEF`、`DETAILED`、`CUSTOM`。
- `ai.answerMode` 可以是 `API`、`CLIENT`。
- `ai.customPrompt` 是选择“自定义”风格时追加的要求。
- `ai.explainSource` 可以是 `API`、`BILIBILI`；`BILIBILI` 表示 AI 解释走 B 站翻译
  免费接口，不生成示意图。
- `customAccent` 是自定义强调色的 ARGB 数值，用于“强调色预设 → 自定义”。
- `features.motion` 控制页面过渡和按压回弹；`features.haptic_feedback` 控制触感反馈。
- `features.auto_translate` 控制单词页是否自动生成 `meaning-word`。

续读位置保存在 SQLite 的 `progress(type, file_name, last_index)`；浏览历史保存在
`history(type, file_name, word_index, word, visited_at)`，每个词集最多 30 条；
书签保存在 `bookmarks(type, file_name, word_index, word, created_at)`。
删除词集时这些行会一起清理。

::: warning 密钥
`apiKey` 以明文保存。不要把导出的设置文件发给别人，也不要把带 Key 的设置文件提交到仓库。
:::

## 英语专用

释义和 `meaning-word` 使用 B 站 Index-Translate 免费接口，不需要 API Key；
朗读使用微软 Edge TTS 免费接口，默认音色是 `zh-CN-XiaoxiaoNeural`，可在设置里改音色。
AI 余额目前识别 DeepSeek 和 OpenRouter 的官方域名。
