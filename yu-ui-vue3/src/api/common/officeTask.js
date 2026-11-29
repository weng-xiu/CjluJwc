import request from '@/utils/request'

// 查询当前用户最近提交的异步任务
export function listRecentOfficeTasks(limit = 20) {
  return request({ url: '/office/task/recent', method: 'get', params: { limit } })
}

// 查询任务进度与结果摘要
export function getOfficeTask(taskId) {
  return request({ url: '/office/task/' + taskId, method: 'get' })
}

// 下载异步导出的结果文件
export function downloadOfficeTask(taskId) {
  return request({ url: '/office/task/' + taskId + '/download', method: 'get', responseType: 'blob' })
}
