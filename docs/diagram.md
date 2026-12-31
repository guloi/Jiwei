# 示意图格式

AI 解释适合配图时，会在正文后追加一个 `jiwei-diagram` 代码块。应用会把代码块里的 JSON
解析成示意图，用 Flutter `CustomPainter` 绘制在 AI 解释下方；正文里的代码块会被移除。

每次回答最多一个示意图；不需要图时可以不输出。解析失败的示意图会被忽略，不会影响正文。

> **仅“自己的 API”模式生成示意图**。把 AI 解释的来源切换到 **B 站翻译** 后，
> 模型只返回纯文本解释，应用不会生成示意图，已有的函数图也会在写入新解释时被清空。
> 如需函数图，请切回“自己的 API”并重新生成。

## AI 输出格式

````markdown
```jiwei-diagram
{
  "xMin": -4,
  "xMax": 4,
  "yMin": -2,
  "yMax": 10,
  "showAxes": true,
  "showGrid": true,
  "commands": [
    {"type":"function","expr":"x^2","xMin":-3,"xMax":3,"color":"#5e7d17","strokeWidth":2},
    {"type":"point","x":0,"y":0,"color":"#b05a7a"},
    {"type":"text","x":0,"y":-0.8,"text":"顶点","align":"center"},
    {"type":"text","x":2.2,"y":5.2,"text":"y = x²","color":"#5e7d17"}
  ]
}
```
