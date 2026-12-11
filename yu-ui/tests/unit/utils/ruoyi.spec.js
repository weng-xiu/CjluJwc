/**
 * 通用方法测试（utils/ruoyi.js）：时间格式化、字典回显、参数拼装、树构造。
 *
 * 这些函数被 200+ 页面直接调用，且都是「无异常分支、只靠边界口径」的类型：
 * 一旦 selectDictLabel 对 undefined 处理不当，列表页会整列显示 undefined；
 * handleTree 认错父子字段，菜单/部门树会直接丢节点。故逐条钉住。
 */
import {
  parseTime,
  resetForm,
  addDateRange,
  selectDictLabel,
  selectDictLabels,
  sprintf,
  parseStrEmpty,
  mergeRecursive,
  handleTree,
  tansParams,
  getNormalPath,
  blobValidate
} from '@/utils/ruoyi'

describe('parseTime', () => {
  it('无参与空值返回 null', () => {
    expect(parseTime()).toBeNull()
    expect(parseTime(null)).toBeNull()
    expect(parseTime(0)).toBeNull()
  })

  it('Date 对象按默认模板补零', () => {
    expect(parseTime(new Date(2026, 0, 2, 3, 4, 5))).toBe('2026-01-02 03:04:05')
  })

  it('支持自定义模板与星期', () => {
    const date = new Date(2026, 4, 6) // 2026-05-06 周三
    expect(parseTime(date, '{y}/{m}/{d}')).toBe('2026/05/06')
    expect(parseTime(date, '{a}')).toBe('三')
  })

  it('10 位秒级时间戳按毫秒处理，13 位原样使用', () => {
    expect(parseTime(1700000000)).toBe(parseTime(1700000000000))
  })

  it('数字字符串按整型时间戳解析', () => {
    expect(parseTime('1700000000000')).toBe(parseTime(1700000000000))
  })

  it('日期字符串把 - 归一成 / 并去掉毫秒与时区字母', () => {
    expect(parseTime('2026-01-02 03:04:05')).toBe('2026-01-02 03:04:05')
    expect(parseTime('2026-01-02T03:04:05.123')).toBe('2026-01-02 03:04:05')
  })
})

describe('resetForm', () => {
  it('存在 ref 时调用 resetFields，不存在时静默返回', () => {
    const resetFields = jest.fn()
    resetForm.call({ $refs: { form: { resetFields } } }, 'form')
    expect(resetFields).toHaveBeenCalled()

    expect(() => resetForm.call({ $refs: {} }, 'form')).not.toThrow()
  })
})

describe('addDateRange', () => {
  it('默认键为 beginTime/endTime，params 非对象时重置为空对象', () => {
    const result = addDateRange({ params: 'x' }, ['2026-01-01', '2026-01-31'])
    expect(result.params).toEqual({ beginTime: '2026-01-01', endTime: '2026-01-31' })
  })

  it('指定 propName 时拼 beginXxx/endXxx，且复用已有 params', () => {
    const result = addDateRange({ params: { a: 1 } }, ['s', 'e'], 'Apply')
    expect(result.params).toEqual({ a: 1, beginApply: 's', endApply: 'e' })
  })

  it('dateRange 非数组时按空数组处理', () => {
    const result = addDateRange({}, 'not-array', 'Date')
    expect(result.params).toEqual({ beginDate: undefined, endDate: undefined })
  })
})

describe('字典回显', () => {
  const datas = [
    { value: '0', label: '正常' },
    { value: '1', label: '停用' }
  ]

  it('selectDictLabel：命中返回 label，未命中回显原值，undefined 返回空串', () => {
    expect(selectDictLabel(datas, '0')).toBe('正常')
    expect(selectDictLabel(datas, 1)).toBe('停用')
    expect(selectDictLabel(datas, '9')).toBe('9')
    expect(selectDictLabel(datas, undefined)).toBe('')
  })

  it('selectDictLabels：字符串、数组与自定义分隔符', () => {
    expect(selectDictLabels(datas, '0,1')).toBe('正常,停用')
    expect(selectDictLabels(datas, ['0', '1'])).toBe('正常,停用')
    expect(selectDictLabels(datas, '0|9', '|')).toBe('正常|9')
    expect(selectDictLabels(datas, '')).toBe('')
    expect(selectDictLabels(datas, undefined)).toBe('')
  })
})

describe('字符串与对象工具', () => {
  it('sprintf：按顺序替换 %s，缺参整体返回空串', () => {
    expect(sprintf('%s-%s', 'a', 'b')).toBe('a-b')
    expect(sprintf('%s-%s', 'a')).toBe('')
    expect(sprintf('no-placeholder')).toBe('no-placeholder')
  })

  it('parseStrEmpty：null/undefined 字面量统一空串', () => {
    expect(parseStrEmpty(null)).toBe('')
    expect(parseStrEmpty('undefined')).toBe('')
    expect(parseStrEmpty('null')).toBe('')
    expect(parseStrEmpty('abc')).toBe('abc')
  })

  it('mergeRecursive：对象递归合并，非对象值覆盖', () => {
    const source = { a: { b: 1 }, c: 1 }
    const target = { a: { d: 2 }, c: 2, e: [1] }
    expect(mergeRecursive(source, target)).toEqual({ a: { b: 1, d: 2 }, c: 2, e: [1] })
  })

  it('mergeRecursive：目标值为 null 时走 catch 分支直接覆盖', () => {
    expect(mergeRecursive({ a: 1 }, { a: null })).toEqual({ a: null })
  })
})

describe('handleTree', () => {
  it('按 id/parentId 组装树，无父节点的作为根', () => {
    const data = [
      { id: 1, parentId: 0, name: 'root' },
      { id: 2, parentId: 1, name: 'child' },
      { id: 3, parentId: 2, name: 'grand' }
    ]
    const tree = handleTree(data, 'id', 'parentId', 'children')
    expect(tree).toHaveLength(1)
    expect(tree[0].children[0].children[0].name).toBe('grand')
  })

  it('支持自定义字段名且保留已有 children', () => {
    const data = [
      { key: 'a', pid: null, children: [{ key: 'x' }] },
      { key: 'b', pid: 'a' }
    ]
    const tree = handleTree(data, 'key', 'pid')
    expect(tree).toHaveLength(1)
    expect(tree[0].children).toHaveLength(2)
  })
})

describe('tansParams / getNormalPath / blobValidate', () => {
  it('tansParams：跳过 null/空串/undefined，嵌套对象展开为 a[b]=v', () => {
    const result = tansParams({ a: 1, b: '', c: null, d: { x: 1, y: undefined, z: '' }, e: '中' })
    expect(result).toBe('a=1&d%5Bx%5D=1&e=%E4%B8%AD&')
  })

  it('getNormalPath：空值原样返回，双斜杠归一，去掉结尾斜杠', () => {
    expect(getNormalPath('')).toBe('')
    expect(getNormalPath('a//b')).toBe('a/b')
    expect(getNormalPath('a/b/')).toBe('a/b')
    expect(getNormalPath('a/b')).toBe('a/b')
  })

  it('blobValidate：非 application/json 视为二进制', () => {
    expect(blobValidate({ type: 'application/json' })).toBe(false)
    expect(blobValidate({ type: 'application/vnd.ms-excel' })).toBe(true)
  })
})
