import request from '@/utils/request'

// 查询教材统计汇总
export function getTextbookStatSummary(query) {
  return request({ url: '/tpm/textbookStat/summary', method: 'get', params: query })
}

// 查询未选用课程清单
export function listTextbookUnused(query) {
  return request({ url: '/tpm/textbookStat/list', method: 'get', params: query })
}
