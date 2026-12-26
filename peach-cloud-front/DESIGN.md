---
name: Peach Cloud
---

# Peach Cloud 控制台设计

面向频繁查询、授权和排查问题的管理员。以品牌图标的三条轨道和节点为线索，侧栏用线连接同组菜单，实心节点标出当前位置。登录页沿用相同的线和节点。数据区用对齐、明度与字重区分层级，留出主操作和错误提示的位置。

## 主题来源

[useAppearance.ts](src/composables/useAppearance.ts) 是主题值的唯一来源。[App.vue](src/App.vue) 把同一份配置交给 Ant Design Vue 和根元素，[style.css](src/style.css) 负责派生表面、文字和交互状态。新增风格时同步后端中英文资源、预览与本表。

| 风格 | 强调色 | 画布 | 导航 | 控件与卡片圆角 |
| --- | --- | --- | --- | --- |
| 云蓝 cloud | #2359cd | #f3f6fb | #ffffff | 8 / 14 px |
| 松墨 pine | #006e62 | #eef4f3 | #112e32 | 5 / 8 px |
| 桃霞 peach | #a73757 | #faf4f3 | #fffafa | 12 / 20 px |

- 主操作、选中与焦点使用 `--color-accent`，对应组件库的 colorPrimary。深色侧栏使用独立的 `--rail-active`。成功和失败保留语义色与文字。
- 表格、标题和正文从 `--color-text-primary` 派生，卡片使用 `--card-radius` 与 `--shadow-raised`。图表按强调色、`--series-two` 和 `--series-three` 排列，图例与线条共用颜色。
- 标题使用 Segoe UI Variable Display，正文使用 Segoe UI，中文优先苹方和微软雅黑。页面标题 20 至 24 px，正文 14 px，辅助文字 12 至 13 px。表格与指标使用等宽数字。
- 桌面固定导航与顶栏，主区上限 1920 px。640 px 及以下收起导航和机构切换，工具栏保留图标。宽表格局部滚动。动效限于状态切换，尊重减少动态效果偏好。

行为规则见 [UX-CONTRACT.md](UX-CONTRACT.md)。
