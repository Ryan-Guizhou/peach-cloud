---
layout: home

hero:
  name: Peach Cloud
  text: 用户手册
  tagline: 与控制台同一套视觉与信息结构——从登录、机构切换，到授权、文件与日志，按步骤查阅即可。
  actions:
    - theme: brand
      text: 5 分钟快速开始
      link: /guide/getting-started
    - theme: alt
      text: 浏览功能地图
      link: /guide/platform-overview
    - theme: alt
      text: 常见问题
      link: /faq/

features:
  - title: 按任务组织
    details: 每一篇文档围绕「你要完成什么」展开，而不是罗列代码模块名称。
  - title: 与控制台一致
    details: 菜单分组、路径与当前 peach-cloud-front 实现保持同步，减少「文档和界面对不上」的情况。
  - title: 登录后可读
    details: 集成到主应用后，需有效登录会话；本地维护阶段可关闭鉴权独立写作。
---

<script setup>
import { manualLink } from './.vitepress/theme/manual-link'
</script>

<div class="manual-home-section">

## 按角色选择入口

<div class="manual-home-cards">

<a class="manual-home-card" :href="manualLink('/guide/getting-started')">
  <strong>我是新用户</strong>
  <span>从登录、选机构到进入工作台</span>
</a>

<a class="manual-home-card" :href="manualLink('/guide/authorization')">
  <strong>我是管理员</strong>
  <span>用户、角色与授权</span>
</a>

<a class="manual-home-card" :href="manualLink('/guide/file-storage')">
  <strong>我管文件/存储</strong>
  <span>文件记录、对象浏览、存储实例</span>
</a>

<a class="manual-home-card" :href="manualLink('/faq/')">
  <strong>我遇到了问题</strong>
  <span>登录、菜单、权限相关 FAQ</span>
</a>

<a class="manual-home-card" :href="manualLink('/meta/maintenance')">
  <strong>我维护文档</strong>
  <span>改 Markdown、发版、部署流程</span>
</a>

<a class="manual-home-card" :href="manualLink('/changelog/')">
  <strong>我看版本变化</strong>
  <span>每个版本的更新与升级注意</span>
</a>

</div>

</div>

::: tip 说明
本手册面向 **业务用户、实施与运维**。研发向架构设计文档仍在仓库根目录 `docs/`，不在本站发布。
:::
