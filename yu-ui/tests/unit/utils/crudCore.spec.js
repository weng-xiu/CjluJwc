/**
 * CRUD 纯函数测试（utils/crudCore.js）。
 *
 * 这些函数是 D13 复制页收敛后的唯一"算法面"：列表响应归一、多选主键、编辑态判定、
 * 导出命名。它们决定表格是显示数据还是空白、批量删除会不会把 undefined 拼进 URL、
 * 新增会不会误走更新接口——都是不报错只出错数据的静默缺陷，所以逐条给正反例。
 */
import {
  defaultQuery,
  normalizeListResponse,
  pickRowIds,
  resolveId,
  isEditForm,
  exportFileName,
  exportNameFromUrl
} from '@/utils/crudCore'

describe('defaultQuery', () => {
  test('未传筛选条件时只给分页兜底', () => {
    expect(defaultQuery()).toEqual({ pageNum: 1, pageSize: 10 })
    expect(defaultQuery(undefined)).toEqual({ pageNum: 1, pageSize: 10 })
  })

  test('页面筛选条件叠加在分页之后，并可按需覆盖 pageSize', () => {
    expect(defaultQuery({ status: '0', planId: null })).toEqual({
      pageNum: 1, pageSize: 10, status: '0', planId: null
    })
    expect(defaultQuery({ pageSize: 50 }).pageSize).toBe(50)
  })
})

describe('normalizeListResponse', () => {
  test('标准分页响应原样取 rows/total', () => {
    expect(normalizeListResponse({ rows: [{ id: 1 }], total: 3 })).toEqual({ rows: [{ id: 1 }], total: 3 })
  })

  test('缺响应/缺字段时兜成空数组与 0，不抛错', () => {
    expect(normalizeListResponse(null)).toEqual({ rows: [], total: 0 })
    expect(normalizeListResponse(undefined)).toEqual({ rows: [], total: 0 })
    expect(normalizeListResponse({})).toEqual({ rows: [], total: 0 })
    expect(normalizeListResponse({ rows: null, total: null })).toEqual({ rows: [], total: 0 })
  })

  test('total 为字符串数字时归一为数值，脏值归零', () => {
    expect(normalizeListResponse({ rows: [], total: '7' }).total).toBe(7)
    expect(normalizeListResponse({ rows: [], total: 'abc' }).total).toBe(0)
  })

  test('包一层 data 的响应也能取到，直接返回数组时按无分页处理', () => {
    expect(normalizeListResponse({ data: { rows: [1], total: 1 } })).toEqual({ rows: [1], total: 1 })
    expect(normalizeListResponse([{ id: 1 }, { id: 2 }])).toEqual({ rows: [{ id: 1 }, { id: 2 }], total: 2 })
  })
})

describe('pickRowIds', () => {
  test('按主键取值并保持顺序', () => {
    expect(pickRowIds([{ structId: 3 }, { structId: 1 }], 'structId')).toEqual([3, 1])
  })

  test('主键缺失/为 null 的行被丢弃，避免拼出 undefined', () => {
    expect(pickRowIds([{ structId: 1 }, {}, { structId: null }, null], 'structId')).toEqual([1])
  })

  test('主键为 0 时保留，不能被真值判断吞掉', () => {
    expect(pickRowIds([{ id: 0 }], 'id')).toEqual([0])
  })

  test('非数组入参返回空数组', () => {
    expect(pickRowIds(undefined, 'id')).toEqual([])
    expect(pickRowIds({}, 'id')).toEqual([])
  })
})

describe('resolveId', () => {
  test('行内主键优先（操作列按钮）', () => {
    expect(resolveId({ id: 9 }, [1, 2], 'id')).toBe(9)
  })

  test('无行数据时回退到多选 ids（工具栏按钮）', () => {
    expect(resolveId(undefined, [1, 2], 'id')).toEqual([1, 2])
    expect(resolveId({}, [1, 2], 'id')).toEqual([1, 2])
  })

  test('主键为 0 的行也按行内主键处理', () => {
    expect(resolveId({ id: 0 }, [1], 'id')).toBe(0)
  })
})

describe('isEditForm', () => {
  test('主键非空即编辑态', () => {
    expect(isEditForm({ id: 1 }, 'id')).toBe(true)
    expect(isEditForm({ id: 0 }, 'id')).toBe(true)
    expect(isEditForm({ id: '' }, 'id')).toBe(true)
  })

  test('主键为 null/undefined 或表单为空时是新增态', () => {
    expect(isEditForm({ id: null }, 'id')).toBe(false)
    expect(isEditForm({}, 'id')).toBe(false)
    expect(isEditForm(null, 'id')).toBe(false)
  })
})

describe('exportFileName / exportNameFromUrl', () => {
  test('文件名格式与若依页面原有命名一致', () => {
    expect(exportFileName('creditStruct', 1700000000000)).toBe('creditStruct_1700000000000.xlsx')
  })

  test('未注入时间戳时使用当前时间', () => {
    expect(exportFileName('creditStruct')).toMatch(/^creditStruct_\d{13}\.xlsx$/)
  })

  test('从导出接口地址推导业务名，去掉末尾动作段', () => {
    expect(exportNameFromUrl('tpm/creditStruct/export')).toBe('creditStruct')
    expect(exportNameFromUrl('/tpm/creditStruct/export?ids=1')).toBe('creditStruct')
    expect(exportNameFromUrl('a/b')).toBe('b')
    expect(exportNameFromUrl('export')).toBe('export')
    expect(exportNameFromUrl('')).toBe('')
    expect(exportNameFromUrl(undefined)).toBe('')
  })
})
