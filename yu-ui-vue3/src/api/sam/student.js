import request from '@/utils/request'

// 查询学生学籍列表
export function listStudent(query) {
  return request({ url: '/sam/student/list', method: 'get', params: query })
}

// 查询学生学籍详细
export function getStudent(studentId) {
  return request({ url: '/sam/student/' + studentId, method: 'get' })
}

// 新增学生学籍
export function addStudent(data) {
  return request({ url: '/sam/student', method: 'post', data: data })
}

// 修改学生学籍
export function updateStudent(data) {
  return request({ url: '/sam/student', method: 'put', data: data })
}

// 删除学生学籍
export function delStudent(studentId) {
  return request({ url: '/sam/student/' + studentId, method: 'delete' })
}

// 批量导入学生学籍（同步兼容入口）
export function importStudent(data) {
  return request({ url: '/sam/student/importData', method: 'post', headers: { 'Content-Type': 'multipart/form-data' }, data: data })
}

// 异步导入学生学籍，返回 taskId
export function importStudentAsync(data) {
  return request({ url: '/sam/student/importDataAsync', method: 'post', headers: { 'Content-Type': 'multipart/form-data' }, data: data })
}
