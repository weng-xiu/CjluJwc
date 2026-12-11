/**
 * 动态标题测试（utils/dynamicTitle.js）。
 *
 * 标题只在 settings.dynamicTitle 打开时才拼「页面名 - 系统名」，关掉则回落到系统名。
 * 这条分支被路由守卫每个页面调用一次，写反了全站标题会变成 "undefined - ..."。
 */
jest.mock('@/store', () => ({
  __esModule: true,
  default: { state: { settings: { dynamicTitle: true, title: '用户管理' } } }
}))
jest.mock('@/settings', () => ({
  __esModule: true,
  default: { title: '长江大学教务处' }
}))

import store from '@/store'
import { useDynamicTitle } from '@/utils/dynamicTitle'

describe('utils/dynamicTitle', () => {
  afterEach(() => {
    store.state.settings.dynamicTitle = true
    store.state.settings.title = '用户管理'
    document.title = ''
  })

  it('开启动态标题时拼「页面名 - 系统名」', () => {
    useDynamicTitle()
    expect(document.title).toBe('用户管理 - 长江大学教务处')
  })

  it('关闭动态标题时只显示系统名', () => {
    store.state.settings.dynamicTitle = false
    useDynamicTitle()
    expect(document.title).toBe('长江大学教务处')
  })
})
