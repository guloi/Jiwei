# JSON 格式

Jiwei 的科目数据全部来自外部 JSON。应用内置的解析器只认字段，不认文件名；
文件名只用来生成默认的词集名。

## 最小示例

一个文件只有一个单词：

```json
{
  "type": "english",
  "word": "apple"
}
```

一个文件是一组单词：

```json
{
  "type": "english",
  "words": ["apple", "banana", "curious"]
}
```

`words` 里的元素可以是字符串，也可以是带 `word` 的对象。

## 完整示例

```json
{
  "type": "english",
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
| `type` | 是 | 科目类型，例如 `english`。会转成小写和安全目录名。 |
| `name` | 否 | 词集显示名；不填时用文件名。 |
| `description` | 否 | 词集说明。 |
| `word` | 二选一 | 顶层只有一个词条时使用，和 `words` 二选一。 |
| `words` | 二选一 | 词条数组。数组元素可以是字符串，也可以是对象。 |

### 词条对象

| 字段 | 必填 | 说明 |
| --- | --- | --- |
| `word` | 是 | 单词/词条文本。空字符串会被跳过。 |
| `phonetic` | 否 | 音标；也接受 `pronunciation`。 |
| `meaning` | 否 | 释义；也接受 `translation`、`definition`。不填则尝试用微软翻译补全。 |
| `example` | 否 | 例句；也接受 `sentence`。 |
| `note` | 否 | 笔记；也接受 `remark`。 |
| `aiExplanation` | 否 | AI 解释；也接受 `explanation`。 |

不在表里的字段会被解析器忽略，不会报错。文件编码必须是 UTF-8。

## 内部存储

导入后应用会按 `type` 建目录，并在里面保存规范化后的 JSON：

```text
data/
  subjects/
    english/
      words.json
      words-2.json
  settings/
    setting.json
  progress/
    progress.json
```

所以中文、音标、释义、例句和 AI 解释在下次打开时都还在。
文件写入使用原子替换，避免写到一半时损坏。

## 设置文件

设置 JSON 的格式可以理解为：

```json
{
  "appearance": {
    "themeMode": "SYSTEM",
    "colorSpec": "SPEC_2025",
    "colorStyle": "EXPRESSIVE",
    "accent": "LIME",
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
    "apiKey": "",
    "region": "",
    "targetLanguage": "zh-Hans"
  },
  "ai": {
    "baseUrl": "",
    "model": "",
    "apiKey": "",
    "systemPrompt": "默认提示词"
  },
  "speech": {
    "apiKey": "",
    "region": "",
    "voice": ""
  }
}
```

设置页导出的就是这个结构；导入时未知字段会被忽略，缺失字段回退到默认值。
`ai.baseUrl` 和 `ai.model` 不再有默认值；加载旧设置时，如果仍是旧版默认的
`https://api.openai.com/v1` 和 `gpt-4o-mini`，会被清空。

`progress/progress.json` 是应用自己维护的续读位置，结构大致为：

```json
{
  "lastWords": {
    "english/words.json": 1
  }
}
```

键是 `<type>/<fileName>`，值是词条下标；删除文件或删除词集会同步清掉对应位置。

::: warning 密钥
`apiKey` 以明文保存。不要把导出的设置文件发给别人，也不要把带 Key 的设置文件提交到仓库。
:::

## 类型

目前只对 `english` 向微软翻译传入 `from=en`；其他 `type` 不指定源语言。
朗读默认音色会按类型选择（`english` 用英语，其他类型用中文），也可在设置里自定义。
以后新增科目类型时，只需要在这里补充对应说明。
