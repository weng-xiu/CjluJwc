import request from '@/utils/request'

// ===== 专业质量档案一页纸（F3）——对应后端 SamProgramQualityController /sam/programQuality =====

// 可选专业清单（档案页专业下拉，含院系与培养层次）
export function listProgramMajors() {
  return request({ url: '/sam/programQuality/majors', method: 'get' })
}

// 生成指定专业的质量档案（师资/课程/学分/评教/督导/OBE 达成度只读聚合）
export function getProgramQuality(majorId) {
  return request({ url: '/sam/programQuality/' + majorId, method: 'get' })
}
