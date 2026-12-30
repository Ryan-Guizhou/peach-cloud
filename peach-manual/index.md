---
layout: home

title: 用户手册
---

<script setup>
import { manualLink } from './.vitepress/theme/manual-link'
</script>

<div class="manual-home-section">

<div class="manual-intro">
  <h1>Peach Cloud 用户手册</h1>
  <p>了解如何登录、切换机构、配置权限和排查任务执行问题。</p>
  <div class="manual-intro__actions">
    <a :href="manualLink('/guide/getting-started')">快速开始</a>
    <a :href="manualLink('/guide/platform-overview')">功能概览</a>
    <a :href="manualLink('/faq/')">常见问题</a>
  </div>
</div>

## 按任务查阅

<div class="manual-home-cards">

<a class="manual-home-card" :href="manualLink('/guide/login-and-context')">
  <strong>登录与机构切换</strong>
  <span>从登录、选机构到进入工作台</span>
</a>

<a class="manual-home-card" :href="manualLink('/guide/authorization')">
  <strong>授权管理</strong>
  <span>用户、角色与授权</span>
</a>

<a class="manual-home-card" :href="manualLink('/guide/file-storage')">
  <strong>文件与存储</strong>
  <span>文件记录、对象浏览、存储实例</span>
</a>

<a class="manual-home-card" :href="manualLink('/guide/scheduler')">
  <strong>任务调度</strong>
  <span>检查处理器心跳、任务分发和执行结果</span>
</a>

<a class="manual-home-card" :href="manualLink('/meta/maintenance')">
  <strong>手册维护</strong>
  <span>改 Markdown、发版、部署流程</span>
</a>

<a class="manual-home-card" :href="manualLink('/changelog/')">
  <strong>版本记录</strong>
  <span>每个版本的更新与升级注意</span>
</a>

</div>

</div>
