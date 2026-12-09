<!--
  文件：frontend/src/components/base/DemoEnvironmentNotice.vue
  所属模块：可复用 Vue 组件
  主要职责：在登录页和首页提示个人演示环境的网络波动
  维护说明：仅承载演示环境状态提示，不参与业务登录或页面导航。
  INSPIRE_FILE_HEADER
-->
<template>
  <div class="demo-env-notice" role="status">
    <span class="notice-icon" aria-hidden="true">i</span>
    <span>个人演示环境受网络影响，可能会有波动；</span>
  </div>
</template>

<style scoped>
.demo-env-notice {
  width: 100%;
  min-height: 34px;
  padding: 8px 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  border: 1px solid #ecd9ad;
  border-radius: 10px;
  background: #fff9eb;
  color: #8a6422;
  font-size: 11px;
  font-weight: 650;
  line-height: 1.5;
  text-align: center;
}

.notice-icon {
  width: 16px;
  height: 16px;
  flex: 0 0 16px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #d79a2b;
  color: #fff;
  font-family: Georgia, serif;
  font-size: 11px;
  font-weight: 800;
}
</style>
