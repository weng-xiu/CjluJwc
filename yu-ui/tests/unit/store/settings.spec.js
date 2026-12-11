/**
 * 布局设置 store 测试（store/modules/settings.js）。
 *
 * 主题/导航/标签页这些偏好既来自 settings.js 默认值，也来自 localStorage 记忆值，
 * 优先级写反就会出现「用户选了深色，刷新又变浅色」。CHANGE_SETTING 还必须
 * 拒绝未声明键，避免脏字段被写进 store 后到处传。
 */
jest.mock('@/utils/dynamicTitle', () => ({ useDynamicTitle: jest.fn() }))

import settings from '@/store/modules/settings'
import { useDynamicTitle } from '@/utils/dynamicTitle'

describe('store/modules/settings', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('默认主题与 settings.js 默认值一致', () => {
    expect(settings.namespaced).toBe(true)
    expect(settings.state.theme).toBe('#007ab8')
    expect(settings.state.sideTheme).toBe('theme-dark')
    expect(settings.state.tagsViewStyle).toBe('card')
    expect(settings.state.footerContent).toContain('长江大学教务处')
  })

  it('CHANGE_SETTING：已声明键可改，未声明键被忽略', () => {
    const state = { theme: '#007ab8', sideTheme: 'theme-dark' }
    settings.mutations.CHANGE_SETTING(state, { key: 'theme', value: '#ff0000' })
    expect(state.theme).toBe('#ff0000')

    settings.mutations.CHANGE_SETTING(state, { key: 'notExists', value: 1 })
    expect(state.notExists).toBeUndefined()
  })

  it('SET_TITLE 写入页面标题', () => {
    const state = { title: '' }
    settings.mutations.SET_TITLE(state, '用户管理')
    expect(state.title).toBe('用户管理')
  })

  it('setTitle action 提交后刷新文档标题', () => {
    const commit = jest.fn()
    settings.actions.setTitle({ commit }, '角色管理')
    expect(commit).toHaveBeenCalledWith('SET_TITLE', '角色管理')
    expect(useDynamicTitle).toHaveBeenCalled()
  })

  it('changeSetting action 转发', () => {
    const commit = jest.fn()
    settings.actions.changeSetting({ commit }, { key: 'theme', value: '#123456' })
    expect(commit).toHaveBeenCalledWith('CHANGE_SETTING', { key: 'theme', value: '#123456' })
  })
})
