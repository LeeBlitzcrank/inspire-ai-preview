<!--
  文件：frontend/src/components/base/DemoEnvironmentNotice.vue
  所属模块：可复用 Vue 组件
  主要职责：在登录页和首页短暂提示个人演示环境的网络波动
  维护说明：进入页面后显示约 3 秒自动消失，不阻挡用户操作。
  INSPIRE_FILE_HEADER
-->
<template>
  <Transition name="demo-notice-fade">
    <div v-if="visible" class="demo-notice-mask" role="status" aria-live="polite">
      <div class="demo-env-notice">
        <span class="notice-icon" aria-hidden="true">i</span>
        <span>个人演示环境受网络影响，可能会有波动</span>
      </div>
    </div>
  </Transition>
</template>

<script setup>
import {onBeforeUnmount, onMounted, ref} from 'vue'

const visible = ref(true)
let timer = null

onMounted(() => {
  timer = window.setTimeout(() => {
    visible.value = false
  }, 3000)
})

onBeforeUnmount(() => {
  if (timer) window.clearTimeout(timer)
})
</script>

<style scoped>
.demo-notice-mask {
  position: fixed;
  inset: 0;
  z-index: 13000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  pointer-events: none;
  background: rgba(20, 35, 31, .12);
}

.demo-env-notice {
  width: min(300px, 100%);
  min-height: 70px;
  padding: 16px 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  border: 1px solid #ecd9ad;
  border-radius: 16px;
  background: #fff9eb;
  color: #8a6422;
  font-size: 13px;
  font-weight: 700;
  line-height: 1.65;
  text-align: center;
  box-shadow: 0 18px 48px rgba(96, 70, 20, .2);
}

.notice-icon {
  width: 22px;
  height: 22px;
  flex: 0 0 22px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: #d79a2b;
  color: #fff;
  font-family: Georgia, serif;
  font-size: 14px;
  font-weight: 800;
}

.demo-notice-fade-enter-active,
.demo-notice-fade-leave-active {
  transition: opacity .22s ease;
}

.demo-notice-fade-enter-active .demo-env-notice,
.demo-notice-fade-leave-active .demo-env-notice {
  transition: transform .22s ease;
}

.demo-notice-fade-enter-from,
.demo-notice-fade-leave-to {
  opacity: 0;
}

.demo-notice-fade-enter-from .demo-env-notice,
.demo-notice-fade-leave-to .demo-env-notice {
  transform: translateY(8px) scale(.98);
}
</style>
