import request from '@/utils/request'

// 查询班级教材征订列表
export function listTextbookOrder(query) {
  return request({ url: '/tpm/textbookOrder/list', method: 'get', params: query })
}

// 查询班级教材征订详细
export function getTextbookOrder(orderId) {
  return request({ url: '/tpm/textbookOrder/' + orderId, method: 'get' })
}

// 新增班级教材征订
export function addTextbookOrder(data) {
  return request({ url: '/tpm/textbookOrder', method: 'post', data: data })
}

// 修改班级教材征订
export function updateTextbookOrder(data) {
  return request({ url: '/tpm/textbookOrder', method: 'put', data: data })
}

// 删除班级教材征订
export function delTextbookOrder(orderId) {
  return request({ url: '/tpm/textbookOrder/' + orderId, method: 'delete' })
}
