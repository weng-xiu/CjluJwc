/**
 * CRUD 页面纯函数集合（D13：CRUD 复制页组件化的逻辑底座）。
 *
 * 这批页面（查询表单 + 表格 + 分页 + 编辑对话框 + 增删改导出）的差异几乎只在
 * "接口名 / 主键名 / 列表字段名 / 实体中文名"，其余流程逐字相同。把流程里可测的
 * 计算从 mixin 里剥出来，放成纯函数：输入输出确定、不碰 this、不需要挂载组件，
 * 这样单测能真正覆盖边界（空响应、无选中、主键为 0），mixin 只剩编排。
 *
 * 与 yu-ui/src/utils/crudCore.js 保持同构：改一侧必须同步另一侧。
 */

/**
 * 归一查询参数：先给分页兜底，再叠加页面筛选条件（页面可按需覆盖 pageSize）。
 * @param {Object} [extra] 页面筛选条件
 * @returns {Object}
 */
export function defaultQuery(extra) {
  return Object.assign({ pageNum: 1, pageSize: 10 }, extra || {})
}

/**
 * 归一列表响应：兼容 { rows, total } 与 { data: { rows, total } }，并把缺失值兜成 0/空数组。
 * 若依后端分页固定返回 { rows, total }，但个别接口（导出预览、树表）会包一层 data，
 * 统一在这里收口，页面就不必各写一遍 `response.rows || []`。
 * @param {Object} [response]
 * @returns {{ rows: Array, total: number }}
 */
export function normalizeListResponse(response) {
  const payload = response && response.data && !response.rows ? response.data : response
  // 少数接口直接返回数组（树表/字典列表），按无分页处理，避免表格静默空白
  if (Array.isArray(payload)) return { rows: payload, total: payload.length }
  const rows = payload && Array.isArray(payload.rows) ? payload.rows : []
  const total = payload && Number(payload.total)
  return { rows, total: Number.isFinite(total) ? total : 0 }
}

/**
 * 取多选行主键（批量修改/删除用）。主键缺失的行直接丢弃，避免把 undefined 拼进请求。
 * @param {Array} selection el-table selection
 * @param {string} idKey 主键字段名
 * @returns {Array}
 */
export function pickRowIds(selection, idKey) {
  if (!Array.isArray(selection)) return []
  return selection.map((item) => (item ? item[idKey] : undefined)).filter((id) => id != null)
}

/**
 * 解析本次操作的目标主键：行内主键优先（操作列按钮），否则回退到勾选的 ids（工具栏按钮）。
 * @param {Object} [row] 行数据
 * @param {Array} ids 勾选主键
 * @param {string} idKey 主键字段名
 * @returns {*} 主键，或主键数组
 */
export function resolveId(row, ids, idKey) {
  if (row && row[idKey] != null) return row[idKey]
  return ids
}

/**
 * 是否编辑态：主键非空即编辑。用 != null 而非真值判断，兼容主键为 0 / 空串的旧数据。
 * @param {Object} [form]
 * @param {string} idKey
 * @returns {boolean}
 */
export function isEditForm(form, idKey) {
  return !!form && form[idKey] != null
}

/**
 * 导出文件名：`名称_时间戳.xlsx`，与若依各页面原有命名保持一致。
 * @param {string} name 业务名
 * @param {number} [stamp] 时间戳，默认取当前时间（测试可注入）
 * @returns {string}
 */
export function exportFileName(name, stamp) {
  return `${name}_${stamp == null ? Date.now() : stamp}.xlsx`
}

/**
 * 从导出接口地址推导默认文件名：'tpm/creditStruct/export' -> 'creditStruct'。
 * @param {string} url
 * @returns {string}
 */
export function exportNameFromUrl(url) {
  if (!url) return ''
  const parts = String(url).split('?')[0].split('/').filter(Boolean)
  // 去掉末尾的 export/download 动作段，取业务资源名
  if (parts.length > 1 && /^(export|download|exportData)$/i.test(parts[parts.length - 1])) parts.pop()
  return parts.length ? parts[parts.length - 1] : ''
}
