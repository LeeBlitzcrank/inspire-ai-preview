<!--
  文件：frontend/src/pages/admin/AdminOps.vue
  所属模块：后台管理前端页面
  主要职责：展示业务服务、中间件、AI 依赖和控制台状态
  INSPIRE_FILE_HEADER
-->
<template>
  <div class="ops-page">
    <div class="head">
      <div>
        <h3>统一运维</h3>
        <p>集中查看服务、中间件、AI 依赖和外部控制台。状态每 30 秒自动刷新。</p>
      </div>
      <el-button :loading="loading" @click="load">立即刷新</el-button>
    </div>

    <div class="summary">
      <div><b>{{ list.length }}</b><span>组件总数</span></div>
      <div class="up"><b>{{ upCount }}</b><span>在线</span></div>
      <div class="off"><b>{{ offlineCount }}</b><span>离线</span></div>
      <div class="time"><b>{{ lastUpdated }}</b><span>最后检查</span></div>
    </div>

    <section v-for="group in groups" :key="group.name" class="group">
      <div class="group-head">
        <h4>{{ group.name }}</h4>
        <span>{{ group.items.length }} 个组件</span>
      </div>
      <div class="card-grid">
        <article v-for="item in group.items" :key="item.key" class="ops-card">
          <div class="card-top">
            <span class="dot" :class="item.status"></span>
            <b>{{ item.name }}</b>
            <em :class="item.status">{{ statusText(item.status) }}</em>
          </div>
          <p>{{ item.detail || '暂无状态信息' }}</p>
          <div class="card-foot">
            <code>{{ item.internalUrl }}</code>
            <a v-if="item.externalUrl" :href="item.externalUrl" target="_blank" rel="noreferrer">打开控制台</a>
          </div>
        </article>
      </div>
    </section>

    <div v-if="!loading && !list.length" class="empty">暂未获取到运维状态</div>
  </div>
</template>

<script setup>
import {computed, onBeforeUnmount, onMounted, ref} from 'vue'
import {ElMessage} from '@/utils/uiFeedback.js'
import {getOpsOverview} from '@/api/ops.js'

const loading = ref(false)
const list = ref([])
const lastUpdated = ref('-')
let timer = null

const statusText = (status) => ({
  UP: '在线',
  OFFLINE: '离线',
  DOWN: '异常'
}[status] || status)

const groups = computed(() => {
  const map = new Map()
  for (const item of list.value) {
    const category = item.category || '其他'
    if (!map.has(category)) map.set(category, [])
    map.get(category).push(item)
  }
  return Array.from(map, ([name, items]) => ({name, items}))
})

const upCount = computed(() => list.value.filter(item => item.status === 'UP').length)
const offlineCount = computed(() => list.value.filter(item => item.status !== 'UP').length)

const load = async () => {
  loading.value = true
  try {
    const res = await getOpsOverview()
    if (res.code !== 200) throw new Error(res.msg || '运维状态加载失败')
    list.value = res.data || []
    lastUpdated.value = new Date().toLocaleTimeString('zh-CN', {hour12: false})
  } catch (e) {
    ElMessage.error(e?.response?.data?.msg || e?.message || '运维状态加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  load()
  timer = window.setInterval(load, 30000)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})
</script>

<style scoped>
.ops-page { padding:4px 2px; }
.head { display:flex; align-items:flex-start; justify-content:space-between; margin-bottom:18px; }
.head h3 { margin:0; }
.head p { margin:6px 0 0; color:#8a94a6; font-size:12.5px; }
.summary { display:grid; grid-template-columns:repeat(4,minmax(0,1fr)); gap:12px; margin-bottom:20px; }
.summary > div { padding:16px; border-radius:14px; background:#fff; box-shadow:0 1px 4px rgba(0,0,0,.04); }
.summary b { display:block; font-size:24px; color:#1f3b37; }
.summary .up b { color:#2f8a52; }
.summary .off b { color:#c05a4b; }
.summary .time b { font-size:16px; color:#4d6f68; }
.summary span { display:block; margin-top:4px; color:#8a94a6; font-size:12px; }
.group { margin-bottom:22px; }
.group-head { display:flex; align-items:center; justify-content:space-between; margin-bottom:10px; }
.group-head h4 { margin:0; font-size:15px; }
.group-head span { color:#99a4b3; font-size:12px; }
.card-grid { display:grid; grid-template-columns:repeat(auto-fit,minmax(240px,1fr)); gap:12px; }
.ops-card { min-width:0; padding:14px; border:1px solid #e7eeee; border-radius:13px; background:#fff; }
.card-top { display:flex; align-items:center; gap:8px; }
.card-top b { flex:1; min-width:0; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; font-size:14px; }
.card-top em { flex:0 0 auto; padding:3px 7px; border-radius:999px; background:#f0f1f3; color:#7b828d; font-size:10px; font-style:normal; }
.card-top em.UP { background:#e6f6ec; color:#2f8a52; }
.card-top em.OFFLINE,.card-top em.DOWN { background:#fff0ed; color:#b54b3d; }
.dot { width:8px; height:8px; flex:0 0 8px; border-radius:50%; background:#aeb7c2; }
.dot.UP { background:#49b876; }
.dot.OFFLINE,.dot.DOWN { background:#d96b5d; }
.ops-card p { min-height:34px; margin:10px 0; color:#6e7d7a; font-size:12px; line-height:1.55; }
.card-foot { display:flex; align-items:center; justify-content:space-between; gap:8px; }
.card-foot code { overflow:hidden; color:#8a9693; text-overflow:ellipsis; white-space:nowrap; font-size:10px; }
.card-foot a { flex:0 0 auto; color:#24796d; font-size:12px; text-decoration:none; }
.card-foot a:hover { text-decoration:underline; }
.empty { padding:60px 0; color:#9aa5b3; text-align:center; }
@media (max-width:700px) {
  .summary { grid-template-columns:repeat(2,minmax(0,1fr)); }
}
</style>
