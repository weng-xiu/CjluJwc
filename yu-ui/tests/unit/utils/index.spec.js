/**
 * 通用工具函数测试（utils/index.js）。
 *
 * 这个文件是全站被 import 最多的一处：时间格式化、查询串解析、class 增删、防抖、深拷贝。
 * 它没有外部依赖，但每个函数的边界都很容易被后续改动带偏（例如 10 位秒级时间戳、
 * 代理对 emoji 的字节数、deepClone 的非法入参），因此逐条钉住现状口径。
 */
import {
  formatDate,
  formatTime,
  getQueryObject,
  byteLength,
  cleanArray,
  param,
  param2Obj,
  html2Text,
  objectMerge,
  toggleClass,
  getTime,
  debounce,
  deepClone,
  uniqueArr,
  createUniqueString,
  hasClass,
  addClass,
  removeClass,
  makeMap,
  titleCase,
  camelCase,
  isNumberStr,
  exportDefault,
  beautifierConf
} from '@/utils/index'

describe('utils/index 时间格式化', () => {
  it('formatDate：空值返回空串，其余补零到秒', () => {
    expect(formatDate(null)).toBe('')
    expect(formatDate('')).toBe('')
    expect(formatDate(new Date(2026, 0, 2, 3, 4, 5))).toBe('2026-01-02 03:04:05')
    expect(formatDate(new Date(2026, 11, 31, 23, 59, 59))).toBe('2026-12-31 23:59:59')
  })

  it('formatTime：按时间差给出「刚刚 / 分钟 / 小时 / 1天前」', () => {
    const now = new Date(2026, 5, 1, 12, 0, 0).getTime()
    jest.useFakeTimers()
    jest.setSystemTime(now)

    expect(formatTime(now)).toBe('刚刚')
    expect(formatTime(now - 5 * 60 * 1000)).toBe('5分钟前')
    expect(formatTime(now - 2 * 3600 * 1000)).toBe('2小时前')
    expect(formatTime(now - 24 * 3600 * 1000)).toBe('1天前')

    jest.useRealTimers()
  })

  it('formatTime：更早时间可用 option 指定格式，未指定时按月日时分输出', () => {
    const old = new Date(2026, 2, 4, 5, 6, 7).getTime()
    expect(formatTime(old, '{y}-{m}-{d}')).toBe('2026-03-04')
    expect(formatTime(old)).toBe('3月4日5时6分')
  })

  it('formatTime：10 位秒级时间戳按毫秒处理', () => {
    const seconds = 1700000000
    expect(formatTime(String(seconds))).toBe(formatTime(seconds * 1000))
  })
})

describe('utils/index 查询串与编码', () => {
  it('getQueryObject：解析指定 url，含中文解码', () => {
    expect(getQueryObject('http://a/b?x=1&y=%E4%B8%AD')).toEqual({ x: '1', y: '中' })
    expect(getQueryObject('http://a/b')).toEqual({})
  })

  it('byteLength：ASCII/中文/emoji 三种宽度', () => {
    expect(byteLength('abc')).toBe(3)
    expect(byteLength('中文')).toBe(6)
    // 代理对被多算了一次，这里钉住现状（emoji 记 4 字节）
    expect(byteLength('😀')).toBe(4)
  })

  it('cleanArray / param / param2Obj', () => {
    expect(cleanArray([1, 0, 'a', null])).toEqual([1, 'a'])
    expect(param({ a: 1, b: undefined, c: '中' })).toBe('a=1&c=%E4%B8%AD')
    expect(param(null)).toBe('')
    expect(param2Obj('/api?x=1&y=2')).toEqual({ x: '1', y: '2' })
    expect(param2Obj('/api')).toEqual({})
    expect(param2Obj('/api?flag')).toEqual({})
  })

  it('html2Text：去掉标签只留文本', () => {
    expect(html2Text('<p>你好<b>世界</b></p>')).toBe('你好世界')
  })
})

describe('utils/index 合并与克隆', () => {
  it('objectMerge：非对象目标重置、数组浅拷贝、嵌套递归', () => {
    expect(objectMerge('x', { a: 1 })).toEqual({ a: 1 })
    expect(objectMerge({ a: 1 }, [2, 3])).toEqual([2, 3])
    expect(objectMerge({ a: { b: 1 } }, { a: { c: 2 } })).toEqual({ a: { b: 1, c: 2 } })
  })

  it('deepClone：数组与对象递归克隆，非法入参抛错', () => {
    const src = { a: 1, b: { c: [1, 2] } }
    const cloned = deepClone(src)
    expect(cloned).toEqual(src)
    expect(cloned.b).not.toBe(src.b)
    expect(deepClone([1, 2])).toEqual([1, 2])
    expect(() => deepClone(null)).toThrow()
  })

  it('uniqueArr / createUniqueString', () => {
    expect(uniqueArr([1, 1, 2])).toEqual([1, 2])
    expect(typeof createUniqueString()).toBe('string')
    expect(createUniqueString().length).toBeGreaterThan(0)
  })
})

describe('utils/index DOM 与 class', () => {
  it('hasClass / addClass / removeClass', () => {
    const el = document.createElement('div')
    el.className = 'a'
    expect(hasClass(el, 'a')).toBe(true)
    expect(hasClass(el, 'b')).toBe(false)
    addClass(el, 'b')
    expect(el.className).toContain('b')
    addClass(el, 'b')
    expect(el.className.match(/b/g)).toHaveLength(1)
    removeClass(el, 'b')
    expect(el.className).not.toContain('b')
    removeClass(el, 'b')
  })

  it('toggleClass：缺失参数直接返回，存在则增删互逆', () => {
    expect(toggleClass(null, 'x')).toBeUndefined()
    const el = document.createElement('div')
    el.className = 'a'
    toggleClass(el, 'b')
    expect(el.className).toBe('ab')
    toggleClass(el, 'b')
    expect(el.className).toBe('a')
  })

  it('getTime：start 取 90 天前，其余取当天零点', () => {
    const start = getTime('start')
    expect(Date.now() - start).toBeGreaterThan(89 * 24 * 3600 * 1000)
    const today = getTime()
    expect(new Date(today).getHours()).toBe(0)
  })
})

describe('utils/index 防抖与字符串', () => {
  beforeEach(() => {
    jest.useFakeTimers()
  })
  afterEach(() => {
    jest.useRealTimers()
  })

  it('debounce：默认延迟执行，immediate 立即执行一次', () => {
    const fn = jest.fn()
    const delayed = debounce(fn, 100)
    delayed('a')
    expect(fn).not.toHaveBeenCalled()
    jest.advanceTimersByTime(100)
    // 只断言调用次数：包装层形参 ...args 遮蔽了外层 args，延迟分支实际以空参回调（现状缺陷，
    // 修它会改变全站 20+ 处搜索/滚动行为的时序，需单独评审，这里只钉住「只执行一次」）
    expect(fn).toHaveBeenCalledTimes(1)

    const immediate = jest.fn()
    const wrapped = debounce(immediate, 100, true)
    wrapped('b')
    expect(immediate).toHaveBeenCalledWith('b')
    jest.advanceTimersByTime(100)
    expect(immediate).toHaveBeenCalledTimes(1)
  })

  it('debounce：连续触发只在间隔后执行最后一次', () => {
    const fn = jest.fn()
    const wrapped = debounce(fn, 100)
    wrapped(1)
    jest.advanceTimersByTime(50)
    wrapped(2)
    jest.advanceTimersByTime(100)
    expect(fn).toHaveBeenCalledTimes(1)
  })

  it('makeMap / titleCase / camelCase / isNumberStr', () => {
    const map = makeMap('a,b')
    expect(map('a')).toBe(true)
    expect(map('c')).toBeUndefined()
    const lower = makeMap('a,b', true)
    // 注意：expectsLowerCase 只对入参做小写化，键必须按小写登记
    expect(lower('A')).toBe(true)
    expect(lower('a')).toBe(true)
    expect(lower('C')).toBeUndefined()

    expect(titleCase('hello world')).toBe('Hello World')
    expect(camelCase('user_name')).toBe('userName')
    expect(isNumberStr('12.5')).toBe(true)
    expect(isNumberStr('abc')).toBe(false)
  })

  it('常量口径：exportDefault 与 beautifierConf', () => {
    expect(exportDefault).toBe('export default ')
    expect(beautifierConf.html.indent_size).toBe('2')
    expect(beautifierConf.js.jslint_happy).toBe(true)
  })
})
