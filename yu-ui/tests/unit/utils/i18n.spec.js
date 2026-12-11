/**
 * 轻量 i18n 测试（utils/i18n.js，E6 自建取词）。
 *
 * 契约是「字典 → fallback → key」：任何时刻渲染结果都要与改造前的中文原文一致，
 * 字典缺词也不能把 `common.confirm` 这种技术键暴露给用户。这里把三层回退、
 * 语言持久化与 <html lang> 同步全部钉住。
 */
import i18nDefault, { t, getLocale, setLocale, initI18n, SUPPORTED_LOCALES, DEFAULT_LOCALE } from '@/utils/i18n'

describe('i18n 取词回退', () => {
  beforeEach(() => {
    window.localStorage.clear()
    setLocale('zh-CN')
  })

  it('字典命中优先于 fallback', () => {
    expect(t('common.confirm', '确定（兜底）')).toBe('确定')
  })

  it('字典缺词时用 fallback（中文原文即兜底）', () => {
    expect(t('not.exist', '原文文案')).toBe('原文文案')
  })

  it('字典与 fallback 都缺时返回 key，便于发现漏配', () => {
    expect(t('not.exist')).toBe('not.exist')
  })

  it('空 key 返回 fallback 或空串', () => {
    expect(t('', '兜底')).toBe('兜底')
    expect(t(null)).toBe('')
  })

  it('切到 en-US 后取英文，缺词仍用 fallback', () => {
    setLocale('en-US')
    expect(t('common.confirm')).toBe('OK')
    expect(t('not.exist', '中文原文')).toBe('中文原文')
  })
})

describe('i18n 语言持久化', () => {
  beforeEach(() => {
    window.localStorage.clear()
    jest.resetModules()
  })

  it('默认语言为 zh-CN', () => {
    expect(DEFAULT_LOCALE).toBe('zh-CN')
    expect(SUPPORTED_LOCALES).toEqual(['zh-CN', 'en-US'])
  })

  it('setLocale 记忆到 localStorage 并同步 html lang', () => {
    const applied = setLocale('en-US')
    expect(applied).toBe('en-US')
    expect(getLocale()).toBe('en-US')
    expect(window.localStorage.getItem('app-locale')).toBe('en-US')
    expect(document.documentElement.getAttribute('lang')).toBe('en-US')
  })

  it('容忍 zh_cn / ZH-CN 写法', () => {
    expect(setLocale('zh_CN')).toBe('zh-CN')
    expect(setLocale('EN-us')).toBe('en-US')
  })

  it('非法语言不改变现状并返回当前语言', () => {
    setLocale('zh-CN')
    expect(setLocale('fr-FR')).toBe('zh-CN')
    expect(setLocale(null)).toBe('zh-CN')
  })

  it('initI18n 把 html lang 对齐到当前语言', () => {
    setLocale('en-US')
    expect(initI18n()).toBe('en-US')
    expect(document.documentElement.getAttribute('lang')).toBe('en-US')
  })

  it('localStorage 不可用时退回默认语言而不抛错', () => {
    const spy = jest.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw new Error('denied')
    })
    let mod
    jest.isolateModules(() => {
      mod = require('@/utils/i18n')
    })
    spy.mockRestore()
    expect(mod.getLocale()).toBe('zh-CN')
  })

  it('默认导出暴露同一套 API', () => {
    expect(i18nDefault.t).toBe(t)
    expect(i18nDefault.getLocale).toBe(getLocale)
  })
})
