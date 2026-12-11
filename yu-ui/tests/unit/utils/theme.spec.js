/**
 * 暗色模式工具测试（utils/theme.js）。
 *
 * 换肤由 <html class="dark"> 驱动（element-dark.scss 与 tokens.scss 都挂在它下面），
 * 所以「类名是否挂上/摘掉」「偏好是否落 localStorage」「变更事件是否广播」缺一不可：
 * 少了事件，echarts 画布会停留在旧主题。
 */
import { isDarkEnabled, initDarkMode, toggleDarkMode, notifyThemeChanged } from '@/utils/theme'

const KEY = 'app-dark-mode'

describe('utils/theme 暗色模式', () => {
  beforeEach(() => {
    window.localStorage.clear()
    document.documentElement.classList.remove('dark')
  })

  it('默认未开启', () => {
    expect(isDarkEnabled()).toBe(false)
  })

  it('toggleDarkMode 切换类名、持久化并返回状态', () => {
    expect(toggleDarkMode()).toBe(true)
    expect(document.documentElement.classList.contains('dark')).toBe(true)
    expect(window.localStorage.getItem(KEY)).toBe('true')

    expect(toggleDarkMode()).toBe(false)
    expect(document.documentElement.classList.contains('dark')).toBe(false)
    expect(window.localStorage.getItem(KEY)).toBe('false')
  })

  it('toggleDarkMode(true/false) 强制指定状态', () => {
    expect(toggleDarkMode(false)).toBe(false)
    expect(toggleDarkMode(true)).toBe(true)
  })

  it('initDarkMode 按已存偏好初始化', () => {
    window.localStorage.setItem(KEY, 'true')
    initDarkMode()
    expect(document.documentElement.classList.contains('dark')).toBe(true)

    window.localStorage.setItem(KEY, 'false')
    initDarkMode()
    expect(document.documentElement.classList.contains('dark')).toBe(false)
  })

  it('切换时广播 app-theme-change 事件', () => {
    const listener = jest.fn()
    window.addEventListener('app-theme-change', listener)
    toggleDarkMode()
    expect(listener).toHaveBeenCalledTimes(1)
    window.removeEventListener('app-theme-change', listener)
    listener.mockClear()

    notifyThemeChanged()
    expect(listener).not.toHaveBeenCalled()
  })
})
