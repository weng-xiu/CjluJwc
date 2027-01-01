import request from '@/utils/request'

// 查询课程教材选用列表
export function listTextbookSelection(query) {
  return request({ url: '/tpm/textbookSelection/list', method: 'get', params: query })
}

// 查询课程教材选用详细
export function getTextbookSelection(selectionId) {
  return request({ url: '/tpm/textbookSelection/' + selectionId, method: 'get' })
}

// 新增教材选用
export function addTextbookSelection(data) {
  return request({ url: '/tpm/textbookSelection', method: 'post', data: data })
}

// 修改教材选用
export function updateTextbookSelection(data) {
  return request({ url: '/tpm/textbookSelection', method: 'put', data: data })
}

// 删除教材选用
export function delTextbookSelection(selectionId) {
  return request({ url: '/tpm/textbookSelection/' + selectionId, method: 'delete' })
}

// 提交院系审核
export function submitTextbookSelection(selectionId) {
  return request({ url: '/tpm/textbookSelection/submit/' + selectionId, method: 'post' })
}

// 院系初审
export function deptAuditTextbookSelection(data) {
  return request({ url: '/tpm/textbookSelection/deptAudit', method: 'post', data: data })
}

// 教务处审定
export function eduAuditTextbookSelection(data) {
  return request({ url: '/tpm/textbookSelection/eduAudit', method: 'post', data: data })
}
