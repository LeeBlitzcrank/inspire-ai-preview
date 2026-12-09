/**
 * 文件：frontend/src/utils/loginPrompt.js
 * 所属模块：前端通用工具和基础能力
 * 主要职责：统一处理未登录操作的跳转确认
 * 维护说明：确认后记录当前页面，登录成功由登录页恢复 redirectPath。
 * INSPIRE_FILE_HEADER
 */
import {ElMessageBox} from 'element-plus'

let promptOpen = false

export async function askLogin(message = '请先登录，是否前往登录页？') {
  if (promptOpen) return false
  promptOpen = true
  try {
    await ElMessageBox.confirm(message, '请登录', {
      confirmButtonText: '前往登录',
      cancelButtonText: '暂不登录',
      type: 'warning',
      closeOnClickModal: false,
      closeOnPressEscape: true
    })
    return true
  } catch {
    return false
  } finally {
    promptOpen = false
  }
}

export async function confirmLogin(router, message = '请先登录，是否前往登录页？') {
  const confirmed = await askLogin(message)
  if (!confirmed) return false
  const current = router.currentRoute.value
  if (current?.fullPath && current.path !== '/login') {
    sessionStorage.setItem('redirectPath', current.fullPath)
  }
  await router.push('/login')
  return true
}
