import request from '@/utils/request'

// 查询教材领用台账列表
export function listTextbookReceive(query) {
  return request({ url: '/tpm/textbookReceive/list', method: 'get', params: query })
}

// 查询教材领用详细
export function getTextbookReceive(receiveId) {
  return request({ url: '/tpm/textbookReceive/' + receiveId, method: 'get' })
}

// 登记教材领用
export function addTextbookReceive(data) {
  return request({ url: '/tpm/textbookReceive', method: 'post', data: data })
}

// 修改教材领用
export function updateTextbookReceive(data) {
  return request({ url: '/tpm/textbookReceive', method: 'put', data: data })
}

// 删除教材领用
export function delTextbookReceive(receiveId) {
  return request({ url: '/tpm/textbookReceive/' + receiveId, method: 'delete' })
}

// 撤销教材领用
export function revokeTextbookReceive(receiveId) {
  return request({ url: '/tpm/textbookReceive/revoke/' + receiveId, method: 'post' })
}
