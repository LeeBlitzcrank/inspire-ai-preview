import request from '@/utils/request.js'

export const getOpsOverview = () => request.get('/admin/ops/overview')
