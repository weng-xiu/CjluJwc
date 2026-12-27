import request from '@/utils/request'

// 服务大厅事项目录（编码/名称/分类/SLA 时效基线）
export function getServiceDeskCatalog() {
  return request({ url: '/system/serviceDesk/catalog', method: 'get' })
}

// 时效看板：全校待办按事项与正常/临期/超时档位分布
export function getServiceDeskDashboard() {
  return request({ url: '/system/serviceDesk/dashboard', method: 'get' })
}

// 触发超时催办，返回被催办事项数量
export function urgeOverdue() {
  return request({ url: '/system/serviceDesk/urge', method: 'post' })
}

// F6：OA 审批任务时效（平均办理时长与退回率）
export function getServiceDeskOaStat() {
  return request({ url: '/system/serviceDesk/oaStat', method: 'get' })
}

// F6：服务大厅好差评统计（总评价数 / 平均分 / 好评率）
export function getServiceDeskRatingStat() {
  return request({ url: '/system/serviceDesk/ratingStat', method: 'get' })
}
