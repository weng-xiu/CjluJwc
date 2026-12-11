/**
 * 全局 getters 测试（store/getters.js）。
 *
 * 页面里到处都是 `this.$store.getters.xxx`，getter 名或路径写错不会报错，
 * 只会静默拿到 undefined（最典型是权限/角色空掉导致按钮全消失），
 * 所以这里逐条对齐 state 结构。
 */
import getters from '@/store/getters'

describe('store/getters', () => {
  const state = {
    app: { sidebar: { opened: true }, size: 'medium', device: 'desktop' },
    dict: { dict: [{ key: 'a' }] },
    lock: { isLock: true, lockPath: '/x' },
    tagsView: { visitedViews: [{ path: '/a' }], cachedViews: ['A'] },
    user: {
      token: 'tk',
      avatar: 'a.png',
      id: 1,
      name: 'admin',
      nickName: '管理员',
      introduction: 'hi',
      roles: ['admin'],
      permissions: ['*:*:*']
    },
    permission: {
      routes: ['r'],
      topbarRouters: ['t'],
      defaultRoutes: ['d'],
      sidebarRouters: ['s']
    }
  }

  it('app / dict / lock / tagsView 映射', () => {
    expect(getters.sidebar(state)).toBe(state.app.sidebar)
    expect(getters.size(state)).toBe('medium')
    expect(getters.device(state)).toBe('desktop')
    expect(getters.dict(state)).toBe(state.dict.dict)
    expect(getters.isLock(state)).toBe(true)
    expect(getters.lockPath(state)).toBe('/x')
    expect(getters.visitedViews(state)).toEqual([{ path: '/a' }])
    expect(getters.cachedViews(state)).toEqual(['A'])
  })

  it('user 映射', () => {
    expect(getters.token(state)).toBe('tk')
    expect(getters.avatar(state)).toBe('a.png')
    expect(getters.id(state)).toBe(1)
    expect(getters.name(state)).toBe('admin')
    expect(getters.nickName(state)).toBe('管理员')
    expect(getters.introduction(state)).toBe('hi')
    expect(getters.roles(state)).toEqual(['admin'])
    expect(getters.permissions(state)).toEqual(['*:*:*'])
  })

  it('permission 映射', () => {
    expect(getters.permission_routes(state)).toEqual(['r'])
    expect(getters.topbarRouters(state)).toEqual(['t'])
    expect(getters.defaultRoutes(state)).toEqual(['d'])
    expect(getters.sidebarRouters(state)).toEqual(['s'])
  })
})
