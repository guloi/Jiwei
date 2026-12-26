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

导入后应用会在英语目录里保存规范化后的 JSON：

```text
data/
  subjects/
    english/
      words.json
      words-2.json
      .index/
        words.json.index.json
  settings/
    setting.json
  progress/
    progress.json
  bookmarks/
    bookmarks.json
```

所以中文、音标、释义、例句、AI 解释、AI 示意图和 `meaning-word` 在下次打开时都还在。
文件写入使用原子替换，避免写到一半时损坏。

`.index` 是只包含单词名和数量的派生索引，删掉会自动重建；首页和搜索只读索引，
完整词条按每次 80 个的窗口读取，写回时再整份保存。
应用启动不会把整份词集 JSON 解析成词条对象。

外部词集可以通过首页的 **导入 JSON** 选择本机文件，也可以填 http/https 链接下载导入。

AI 写入的 `aiDiagram` 是一个 JSON 字符串，内容为示意图描述对象。
外部 JSON 里也可以直接写示意图对象，导入时会被转换。

## 设置文件

设置 JSON 的格式可以理解为：

```json
{
  "appearance": {
    "themeMode": "SYSTEM",
    "colorSpec": "SPEC_2025",
    "colorStyle": "EXPRESSIVE",
    "accent": "LIME",
    "customAccent": 4284382487,
    "dynamicColor": false,
    "bouncePercent": 18,
    "pressPercent": 5,
    "switchBouncePercent": 10,
    "bottomBarMd3": true,
    "floatingBottomBar": false,
    "bottomBarLabels": true,
    "homeGradient": false,
    "tabAnimation": true,
    "pageTransition": true
  },
  "features": {
    "auto_translate": true,
    "ai_explain": true,
    "show_meaning": true,
    "haptic_feedback": true
  },
  "translator": {
    "targetLanguage": "zh-Hans",
    "model": "Index-Translate-35B-A3B",
    "customPrompt": "",
    "useCustomPrompt": false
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
- `translator.customPrompt` 是附加提示词，`useCustomPrompt` 为 true 时才会作为
  system 消息发给翻译模型；它只影响 `meaning-word` 的生成和 B 站翻译模式下的 AI 解释。
- `ai.baseUrl`、`ai.model` 不再有默认值；加载旧设置时，如果仍是旧版默认的
  `https://api.openai.com/v1` 和 `gpt-4o-mini`，会被清空。
- `ai.explanationMode` 可以是 `BRIEF`、`DETAILED`、`CUSTOM`。
- `ai.answerMode` 可以是 `API`、`CLIENT`。
- `ai.customPrompt` 是选择“自定义”风格时追加的要求。
- `ai.explainSource` 可以是 `API`、`BILIBILI`；`BILIBILI` 表示 AI 解释走 B 站翻译
  免费接口，不生成示意图。
- `customAccent` 是自定义强调色的 ARGB 数值，用于“强调色预设 → 自定义”。
- `appearance` 里的 `bouncePercent`、`pressPercent`、`switchBouncePercent` 分别是
  回弹 / 按压 / 开关弹动滑杆的百分比；其余字段控制底栏和页面动画。
- `features.auto_translate` 控制单词页是否自动生成 `meaning-word`。

`progress/progress.json` 是应用自己维护的续读位置，结构大致为：

```json
{
  "lastWords": {
    "english/words.json": 1
  }
}
```

键是 `<type>/<fileName>`，值是词条下标；删除文件或删除词集会同步清掉对应位置。
`bookmarks/bookmarks.json` 保存书签，结构是含 `type`、`fileName`、`wordIndex`、`word`
的条目数组；删除词集时一并清理。

::: warning 密钥
`apiKey` 以明文保存。不要把导出的设置文件发给别人，也不要把带 Key 的设置文件提交到仓库。
:::

## 英语专用

释义和 `meaning-word` 使用 B 站 Index-Translate 免费接口，不需要 API Key；
朗读使用微软 Edge TTS 免费接口，默认音色是 `zh-CN-XiaoxiaoNeural`，可在设置里改音色。
AI 余额目前识别 DeepSeek 和 OpenRouter 的官方域名。