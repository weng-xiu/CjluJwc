/**
 * 布局状态 store 测试（store/modules/app.js）。
 *
 * sidebarStatus / size 都要同步落到 Cookie，才能在刷新后保持用户选择；
 * sidebar.hide 是「锁屏/全屏」态，此时切换按钮必须无效。
 */
import app from '@/store/modules/app'

function freshState() {
  return {
    sidebar: { opened: true, withoutAnimation: false, hide: false },
    device: 'desktop',
    size: 'medium'
  }
}

describe('store/modules/app', () => {
  afterEach(() => {
    document.cookie = 'sidebarStatus=; expires=Thu, 01 Jan 1970 00:00:00 GMT'
    document.cookie = 'size=; expires=Thu, 01 Jan 1970 00:00:00 GMT'
  })

  it('初始 state 口径', () => {
    expect(app.namespaced).toBe(true)
    expect(app.state.device).toBe('desktop')
    expect(['medium', 'small', 'mini']).toContain(app.state.size)
  })

  it('TOGGLE_SIDEBAR 切换开合并写 Cookie', () => {
    const state = freshState()
    app.mutations.TOGGLE_SIDEBAR(state)
    expect(state.sidebar.opened).toBe(false)
    expect(document.cookie).toContain('sidebarStatus=0')

    app.mutations.TOGGLE_SIDEBAR(state)
    expect(state.sidebar.opened).toBe(true)
    expect(document.cookie).toContain('sidebarStatus=1')
  })

  it('TOGGLE_SIDEBAR 在 hide 状态下不生效', () => {
    const state = freshState()
    state.sidebar.hide = true
    expect(app.mutations.TOGGLE_SIDEBAR(state)).toBe(false)
    expect(state.sidebar.opened).toBe(true)
  })

  it('CLOSE_SIDEBAR 关闭侧栏并记录是否禁用动画', () => {
    const state = freshState()
    app.mutations.CLOSE_SIDEBAR(state, true)
    expect(state.sidebar.opened).toBe(false)
    expect(state.sidebar.withoutAnimation).toBe(true)
    expect(document.cookie).toContain('sidebarStatus=0')
  })

  it('TOGGLE_DEVICE / SET_SIZE / SET_SIDEBAR_HIDE', () => {
    const state = freshState()
    app.mutations.TOGGLE_DEVICE(state, 'mobile')
    expect(state.device).toBe('mobile')

    app.mutations.SET_SIZE(state, 'small')
    expect(state.size).toBe('small')
    expect(document.cookie).toContain('size=small')

    app.mutations.SET_SIDEBAR_HIDE(state, true)
    expect(state.sidebar.hide).toBe(true)
  })

  it('actions 逐个转发到对应 mutation', () => {
    const commit = jest.fn()
    app.actions.toggleSideBar({ commit })
    app.actions.closeSideBar({ commit }, { withoutAnimation: true })
    app.actions.toggleDevice({ commit }, 'mobile')
    app.actions.setSize({ commit }, 'mini')
    app.actions.toggleSideBarHide({ commit }, true)

    expect(commit).toHaveBeenNthCalledWith(1, 'TOGGLE_SIDEBAR')
    expect(commit).toHaveBeenNthCalledWith(2, 'CLOSE_SIDEBAR', true)
    expect(commit).toHaveBeenNthCalledWith(3, 'TOGGLE_DEVICE', 'mobile')
    expect(commit).toHaveBeenNthCalledWith(4, 'SET_SIZE', 'mini')
    expect(commit).toHaveBeenNthCalledWith(5, 'SET_SIDEBAR_HIDE', true)
  })
})
