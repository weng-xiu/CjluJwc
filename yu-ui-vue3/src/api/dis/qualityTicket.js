import request from '@/utils/request'

// ===== 数据对接质量异常工单（F5）——对应后端 DisQualityTicketController /dis/qualityTicket =====

// 查询质量异常工单列表
export function listQualityTicket(query) {
  return request({ url: '/dis/qualityTicket/list', method: 'get', params: query })
}

// 查询质量异常工单详细
export function getQualityTicket(ticketId) {
  return request({ url: '/dis/qualityTicket/' + ticketId, method: 'get' })
}

// 新增质量异常工单（人工登记）
export function addQualityTicket(data) {
  return request({ url: '/dis/qualityTicket', method: 'post', data: data })
}

// 修改质量异常工单（指派责任人 / 推进状态 / 回填处置结论）
export function updateQualityTicket(data) {
  return request({ url: '/dis/qualityTicket', method: 'put', data: data })
}

// 删除质量异常工单
export function delQualityTicket(ticketIds) {
  return request({ url: '/dis/qualityTicket/' + ticketIds, method: 'delete' })
}

// 导出质量异常工单
export function exportQualityTicket(query) {
  return request({ url: '/dis/qualityTicket/export', method: 'post', params: query })
}

// 异常检测：扫描全部同步任务，对失败率达到阈值的任务自动生成待处理工单（幂等）
export function detectQualityTicket(threshold) {
  return request({ url: '/dis/qualityTicket/detect', method: 'post', params: { threshold } })
}
