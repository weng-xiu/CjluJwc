/**
 * CRUD 纯函数测试（utils/crudCore.js）。
 *
 * 这些函数是 D13 复制页收敛后的唯一"算法面"：列表响应归一、多选主键、编辑态判定、
 * 导出命名。它们决定表格是显示数据还是空白、批量删除会不会把 undefined 拼进 URL、
 * 新增会不会误走更新接口——都是不报错只出错数据的静默缺陷，所以逐条给正反例。
 */
import assert from 'node:assert/strict'
import test from 'node:test'

const {
  defaultQuery,
  normalizeListResponse,
  pickRowIds,
  resolveId,
  isEditForm,
  exportFileName,
  exportNameFromUrl
} = await import('../src/utils/crudCore.js')

test('defaultQuery：分页兜底，页面筛选条件可按需覆盖 pageSize', () => {
  assert.deepEqual(defaultQuery(), { pageNum: 1, pageSize: 10 })
  assert.deepEqual(defaultQuery({ status: '0', planId: null }), {
    pageNum: 1, pageSize: 10, status: '0', planId: null
  })
  assert.equal(defaultQuery({ pageSize: 50 }).pageSize, 50)
})

test('normalizeListResponse：标准分页响应原样取 rows/total', () => {
  assert.deepEqual(normalizeListResponse({ rows: [{ id: 1 }], total: 3 }), { rows: [{ id: 1 }], total: 3 })
})

test('normalizeListResponse：缺响应/缺字段兜成空数组与 0', () => {
  assert.deepEqual(normalizeListResponse(null), { rows: [], total: 0 })
  assert.deepEqual(normalizeListResponse({}), { rows: [], total: 0 })
  assert.deepEqual(normalizeListResponse({ rows: null, total: null }), { rows: [], total: 0 })
})

test('normalizeListResponse：total 字符串数字归一，脏值归零', () => {
  assert.equal(normalizeListResponse({ rows: [], total: '7' }).total, 7)
  assert.equal(normalizeListResponse({ rows: [], total: 'abc' }).total, 0)
})

test('normalizeListResponse：data 包裹与裸数组两种形态兼容', () => {
  assert.deepEqual(normalizeListResponse({ data: { rows: [1], total: 1 } }), { rows: [1], total: 1 })
  assert.deepEqual(normalizeListResponse([{ id: 1 }, { id: 2 }]), { rows: [{ id: 1 }, { id: 2 }], total: 2 })
})

test('pickRowIds：取主键、丢空值、保留 0', () => {
  assert.deepEqual(pickRowIds([{ structId: 3 }, { structId: 1 }], 'structId'), [3, 1])
  assert.deepEqual(pickRowIds([{ structId: 1 }, {}, { structId: null }, null], 'structId'), [1])
  assert.deepEqual(pickRowIds([{ id: 0 }], 'id'), [0])
  assert.deepEqual(pickRowIds(undefined, 'id'), [])
})

test('resolveId：行内主键优先，否则回退多选 ids', () => {
  assert.equal(resolveId({ id: 9 }, [1, 2], 'id'), 9)
  assert.deepEqual(resolveId(undefined, [1, 2], 'id'), [1, 2])
  assert.deepEqual(resolveId({}, [1, 2], 'id'), [1, 2])
  assert.equal(resolveId({ id: 0 }, [1], 'id'), 0)
})

test('isEditForm：主键非空即编辑态，含 0 与空串', () => {
  assert.equal(isEditForm({ id: 1 }, 'id'), true)
  assert.equal(isEditForm({ id: 0 }, 'id'), true)
  assert.equal(isEditForm({ id: '' }, 'id'), true)
  assert.equal(isEditForm({ id: null }, 'id'), false)
  assert.equal(isEditForm({}, 'id'), false)
  assert.equal(isEditForm(null, 'id'), false)
})

test('exportFileName：名称_时间戳.xlsx，未注入时间戳时用当前时间', () => {
  assert.equal(exportFileName('creditStruct', 1700000000000), 'creditStruct_1700000000000.xlsx')
  assert.match(exportFileName('creditStruct'), /^creditStruct_\d{13}\.xlsx$/)
})

test('exportNameFromUrl：从导出地址推导业务名', () => {
  assert.equal(exportNameFromUrl('tpm/creditStruct/export'), 'creditStruct')
  assert.equal(exportNameFromUrl('/tpm/creditStruct/export?ids=1'), 'creditStruct')
  assert.equal(exportNameFromUrl('a/b'), 'b')
  assert.equal(exportNameFromUrl('export'), 'export')
  assert.equal(exportNameFromUrl(''), '')
  assert.equal(exportNameFromUrl(undefined), '')
})
