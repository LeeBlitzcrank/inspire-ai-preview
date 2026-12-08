/**
 * 文件：frontend/src/api/inspire.js
 * 所属模块：前端接口请求封装
 * 主要职责：前端 API 模块，统一封装后端接口调用
 * 维护说明：注释解释文件边界和核心意图，具体业务规则以方法、组件和主文档说明为准。
 * INSPIRE_FILE_HEADER
 */
import request, {cachedGet, clearGetCache} from '@/utils/request.js'

// ===== 用户认证 =====
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const getUserInfo = () => request.get('/auth/userinfo')
export const getPublicUserInfo = (id) => request.get(`/auth/user/public/${id}`)
export const updateUserInfo = (data) => request.put('/auth/userinfo', data)
export const changePassword = (data) => request.put('/auth/password', data)
export const doLogout = () => request.post('/auth/logout')

// ===== 灵感核心 =====
export const getInspireList = (params) => cachedGet('/inspire/public/list', params, 60 * 1000)
export const getInspireDetail = (id) => request.get(`/inspire/public/${id}`)
export const getSeriesDetail = (id) => request.get(`/inspire/public/series/${id}`)
export const getMySeries = () => request.get('/inspire/my/series')
export const getMySeriesDetail = (id) => request.get(`/inspire/my/series/${id}`)
export const createSeries = (data) => request.post('/inspire/series', data)
export const updateSeries = (id, data) => request.put(`/inspire/series/${id}`, data)
export const deleteSeries = (id) => request.delete(`/inspire/series/${id}`)
export const addSeriesArticle = (seriesId, inspireId) =>
  request.post(`/inspire/series/${seriesId}/articles`, { inspireId })
export const removeSeriesArticle = (seriesId, inspireId) =>
  request.delete(`/inspire/series/${seriesId}/articles/${inspireId}`)
export const reorderSeriesArticles = (seriesId, articleIds) =>
  request.put(`/inspire/series/${seriesId}/order`, { articleIds })
export const getSeriesCandidates = (seriesId, params = {}) =>
  request.get('/inspire/my/series/candidates', { params: { seriesId, ...params } })
// 注意：这两个接口必须带上 page/size，否则后端会用它自己的默认分页（只返回 5 条），
// 导致「我的发布」只显示几条、且因为没有更多而直接显示「已经到底啦」。
export const getMyInspires = (page = 1, size = 20, cursor = '') =>
  request.get('/inspire/my', { params: { page, size, cursor: cursor || undefined } })
export const getMyDrafts = (page = 1, size = 20) =>
  request.get('/inspire/my/drafts', { params: { page, size } })
export const getMyCollects = (page = 1, size = 20) =>
  request.get('/inspire/my/collects', { params: { page, size } })
const clearPublicCache = (res) => {
  if (res?.code === 200) clearGetCache()
  return res
}
export const createInspire = (data) => request.post('/inspire', data).then(clearPublicCache)
export const updateInspire = (id, data) => request.put(`/inspire/${id}`, data).then(clearPublicCache)
export const deleteInspire = (id) => request.delete(`/inspire/${id}`).then(clearPublicCache)
export const collectInspire = (id) => request.post(`/inspire/${id}/collect`)
export const uncollectInspire = (id) => request.delete(`/inspire/${id}/collect`)
export const likeInspire = (id) => request.post(`/inspire/${id}/like`)
export const unlikeInspire = (id) => request.delete(`/inspire/${id}/like`)

// ===== AI 创作 =====
export const aiGenerate = (data) => request.post('/ai/generate', data)
export const aiSelect = (data) => request.post('/ai/select', data)
export const aiPublish = (data) => request.post('/ai/publish', data).then(clearPublicCache)

// ===== 搜索 =====
export const searchInspires = (params) => request.get('/search/public', { params })

// ===== 忘记密码 =====
export const forgotPassword = (data) => request.post('/auth/forgot-password', data)
export const resetPassword = (data) => request.post('/auth/reset-password', data)

// ===== 管理员 =====
export const adminLogin = (data) => request.post('/admin/login', data)
export const getAdminDashboard = () => request.get('/admin/dashboard')
export const adminInspireList = (params) => request.get('/admin/inspire/list', { params })
export const adminBlockInspire = (id) => request.put(`/admin/inspire/${id}/block`)
export const adminUnblockInspire = (id) => request.put(`/admin/inspire/${id}/unblock`)
export const adminSearchUser = (params) => request.get('/admin/user/search', { params })
export const adminUserDetail = (id) => request.get(`/admin/user/${id}`)
export const adminConfigList = () => request.get('/admin/config/list')
export const adminUpdateConfig = (data) => request.put('/admin/config', data)
export const adminManualPush = (data) => request.post('/admin/config/push', data)

// ===== 文件上传 =====
export const uploadFile = (formData, onUploadProgress) => request.post('/file/upload', formData, {
  headers: { 'Content-Type': 'multipart/form-data' },
  // 视频和原图上传可能超过 15 秒，不能沿用普通接口的全局超时。
  timeout: 180000,
  maxBodyLength: Infinity,
  maxContentLength: Infinity,
  onUploadProgress
})

export const exploreInspiration = (data) => request.post('/ai/explore', data)
export const aiRewrite = (data) => request.post('/ai/rewrite', data)
export const aiTitles = (data) => request.post('/ai/titles', data)
export const saveAiHistory = (data) => request.post('/inspire/ai/history', data)
export const getAiHistory = (limit = 20) => request.get('/inspire/ai/history', { params: { limit } })
export const markAiHistorySelected = (id, data) => request.put(`/inspire/ai/history/${id}/select`, data)
export const deleteAiHistory = (id) => request.delete(`/inspire/ai/history/${id}`)

// AI 配图建议（公开接口）：返回 6 张图片 URL
// page 用于「换一批」翻页，不传即第一页
export const suggestImages = (keyword, page = 1) =>
  request.post('/inspire/public/suggest-images', { keyword, page: String(page) })


// ===== 评论 =====
export const getComments = (id, params) => request.get(`/inspire/${id}/comments`, { params })
export const getCommentReplies = (id, parentId, params) =>
  request.get(`/inspire/${id}/comments/${parentId}/replies`, { params })
export const createComment = (id, data) => request.post(`/inspire/${id}/comment`, data)
export const deleteComment = (id, commentId) => request.delete(`/inspire/${id}/comment/${commentId}`)
export const likeComment = (id, commentId) => request.post(`/inspire/${id}/comment/${commentId}/like`)
export const unlikeComment = (id, commentId) => request.delete(`/inspire/${id}/comment/${commentId}/like`)


// ===== 内容审核 =====
export const adminPendingList = (params) => request.get('/admin/inspire/pending', { params })
export const adminApproveInspire = (id) => request.put(`/admin/inspire/${id}/approve`)
export const adminRejectInspire = (id) => request.put(`/admin/inspire/${id}/reject`)

// 推荐结果对登录用户是私有的，不能走跨用户共享的前端 GET 缓存。
export const getRecommendList = (params) => request.get('/inspire/public/recommend', { params })
export const getFeaturedList = (params) => request.get('/inspire/public/featured', { params })
export const recordRecommendEvent = (data) => request.post('/inspire/recommend/event', data)

// ===== 关注 =====
export const followUser = (userId) => request.post(`/inspire/follow/${userId}`)
export const unfollowUser = (userId) => request.delete(`/inspire/follow/${userId}`)
export const setSpecialFollow = (userId, special) =>
  request.put(`/inspire/follow/${userId}/special`, { special })
export const getFollowing = () => request.get('/inspire/follow/following')
export const getFollowers = () => request.get('/inspire/follow/followers')
export const getFollowingFeed = (params) => request.get('/inspire/follow/feed', { params })
// ===== 消息通知 =====
export const getNotifications = (params) => request.get('/notification/list', { params })
export const getUnreadCount = () => request.get('/notification/unread')
export const markNotificationRead = (notificationId) => request.put('/notification/read', null, { params: { notificationId } })
export const markAllRead = () => request.put('/notification/read')

// ===== 分享裂变 =====
export const shareInspire = (id) => request.post(`/inspire/${id}/share`)

// ===== 版本历史 =====
export const getInspireVersions = (id) => request.get(`/inspire/${id}/versions`)

export const getInspireVersionDetail = (id, versionId) => request.get('/inspire/' + id + '/versions/' + versionId)

// ===== 收藏夹 =====
export const createCollectFolder = (name, icon) => request.post('/inspire/collect/folder', { name, icon })
export const getCollectFolders = () => request.get('/inspire/collect/folders')
export const deleteCollectFolder = (id) => request.delete(`/inspire/collect/folder/${id}`)
export const renameCollectFolder = (id, name) => request.put(`/inspire/collect/folder/${id}`, { name })
export const collectToFolder = (inspireId, folderId) => request.post(`/inspire/collect/${inspireId}/folder`, { folderId })
export const getCollectListByFolder = (folderId, page = 1, size = 20) =>
  request.get('/inspire/collect/list', { params: { folderId, page, size } })

export const moveCollectToFolder = (inspireId, folderId) => request.put(`/inspire/collect/${inspireId}/move`, { folderId })
export const uploadFromUrl = (url) => request.post('/file/upload-from-url', { url })

// ===== 分类（两级）与 AI 探索词云 =====
// 分类与词云基本不变又被多页反复请求，走 5 分钟内存缓存 + 并发去重
export const getCategoryTree = () => cachedGet('/inspire/public/categories')
export const getWordCloud = () => cachedGet('/inspire/public/word-cloud')

export const adminCategoryList = () => request.get('/admin/category/list')
export const adminCreateCategory = (data) => request.post('/admin/category', data)
export const adminUpdateCategory = (data) => request.put('/admin/category', data)
export const adminDeleteCategory = (id) => request.delete(`/admin/category/${id}`)

export const adminWordCloudList = () => request.get('/admin/word-cloud/list')
export const adminCreateWord = (data) => request.post('/admin/word-cloud', data)
export const adminUpdateWord = (data) => request.put('/admin/word-cloud', data)
export const adminDeleteWord = (id) => request.delete(`/admin/word-cloud/${id}`)

// ===== 视频处理（ffmpeg） =====
export const probeVideo = (url) => request.post('/file/video/probe', { url })
export const compressVideo = (url, crf, keepOriginal = true) =>
  request.post('/file/video/compress', { url, crf, keepOriginal: Boolean(keepOriginal) })
export const trimVideo = (url, start, duration, keepOriginal = true) => request.post('/file/video/trim', {
  url,
  start: String(start),
  duration: String(duration),
  keepOriginal: Boolean(keepOriginal)
})
