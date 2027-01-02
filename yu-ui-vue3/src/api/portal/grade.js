import request from '@/utils/request'

// 查询成绩列表（学生端）
export function listGrade(query) {
  return request({ url: '/portal/grade/list', method: 'get', params: query })
}

// 查询成绩录入列表（教师端）
export function listGradeEntry(query) {
  return request({ url: '/portal/grade/entryList', method: 'get', params: query })
}

// 录入成绩
export function addGradeEntry(data) {
  return request({ url: '/portal/grade/entry', method: 'post', data: data })
}

// 修改成绩
export function updateGradeEntry(data) {
  return request({ url: '/portal/grade/entry', method: 'put', data: data })
}

// 学期下拉（/portal/common/semesters 为登录即可读的门户公共字典，无需 brm:semester:list）
export function listSemesterOptions() {
  return request({ url: '/portal/common/semesters', method: 'get' })
}

// 单条录入下拉：不传 offeringId 回本人教学班，传 offeringId 再回该班学生名单
export function gradeEntryOptions(params) {
  return request({ url: '/portal/grade/entryOptions', method: 'get', params: params })
}
