# 示意图格式

AI 解释适合配图时，会在正文后追加一个 `jiwei-diagram` 代码块。应用会把代码块里的 JSON
解析成示意图，用 Compose Canvas 绘制在 AI 解释下方；正文里的代码块会被移除。

每次回答最多一个示意图；不需要图时可以不输出。解析失败的示意图会被忽略，不会影响正文。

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
````

这些绘图指令由应用自动追加到 AI 系统提示词里，使用 AI 解释时无需手动填写。

## 顶层字段

| 字段 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `xMin` / `xMax` | number | -5 / 5 | 可视范围的 x 坐标 |
| `yMin` / `yMax` | number | -5 / 5 | 可视范围的 y 坐标 |
| `showAxes` | boolean | true | 画坐标轴和箭头；坐标轴会自动使用最新范围 |
| `showGrid` | boolean | false | 画网格线 |
| `commands` | array | [] | 绘图命令列表 |

坐标系是数学坐标：x 向右，y 向上。文字和箭头的坐标都使用这个坐标系。

## 命令

所有命令都有 `type` 字段。坐标/尺寸用数学坐标，`color` 为可选的 `#RRGGBB`，
`strokeWidth` 是线宽，`size` 是字号；颜色和线宽省略时使用主题默认值。

| type | 字段 | 说明 |
| --- | --- | --- |
| `function` | `expr`，可选 `xMin`、`xMax` | 画 y=f(x)；可只覆盖这条曲线的 x 范围 |
| `line` | `x1`、`y1`、`x2`、`y2` | 线段 |
| `arrow` | `x1`、`y1`、`x2`、`y2` | 带箭头的线段 |
| `circle` | `cx`、`cy`、`r`，可选 `fill` | 椭圆/圆；`fill` 为 true 时填充 |
| `rect` | `x`、`y`、`width`、`height`，可选 `fill` | 矩形；`x`/`y` 是左下角 |
| `polygon` | `points`，可选 `closed`、`fill` | 多边形；`closed` 默认 true |
| `point` | `x`、`y`，可选 `r` | 点；`r` 是半径 |
| `text` | `x`、`y`、`text`，可选 `size`、`align` | 在坐标处显示文字；`align` 为 `left`/`center`/`right`，默认居中 |

`polygon` 的 `points` 是 `[{"x":0,"y":0}, ...]` 形式的数组。
文字坐标 `x`/`y` 是文字中心；`align` 控制水平对齐方式。

## 函数表达式

`function.expr` 支持：

- 变量 `x`、常量 `pi`/`e`、数字；
- `+`、`-`、`*`、`/`、`^`（乘方）和括号；
- 隐式乘法也可解析，但建议写成 `2*x`；
- 函数 `sin`、`cos`、`tan`、`asin`、`acos`、`atan`、`sinh`、`cosh`、`tanh`、
  `sqrt`、`abs`、`exp`、`ln`、`log`（以 10 为底）、`log10`、`log2`、
  `floor`、`ceil`、`round`、`sign`。

每条曲线采样 360 个点；无定义或超出可视范围很多的点会断开，不会把整张图弄崩。

## 文字

`text` 命令可以给函数图、几何图或流程示意图加标注。例如：

```json
{"type":"text","x":0,"y":2,"text":"顶点","size":15,"color":"#5e7d17","align":"center"}
```

文字会最后绘制，避免被后面的点、线和矩形盖住。
