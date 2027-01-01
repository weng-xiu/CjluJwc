import request from '@/utils/request'

// 查询教材目录列表
export function listTextbook(query) {
  return request({ url: '/tpm/textbook/list', method: 'get', params: query })
}

// 查询教材目录详细
export function getTextbook(textbookId) {
  return request({ url: '/tpm/textbook/' + textbookId, method: 'get' })
}

// 新增教材
export function addTextbook(data) {
  return request({ url: '/tpm/textbook', method: 'post', data: data })
}

// 修改教材
export function updateTextbook(data) {
  return request({ url: '/tpm/textbook', method: 'put', data: data })
}

// 删除教材
export function delTextbook(textbookId) {
  return request({ url: '/tpm/textbook/' + textbookId, method: 'delete' })
}
