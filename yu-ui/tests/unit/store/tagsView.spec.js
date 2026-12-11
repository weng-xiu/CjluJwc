/**
 * 标签页 store 测试（store/modules/tagsView.js）。
 *
 * tagsView 是「多页签」的全部状态机：访问/缓存/iframe 三个数组，加 6 种批量关闭。
 * 这里把每个 mutation 的取舍（affix 常驻、cachedViews 同步剔除、iframe 同步清理、
 * 持久化开关）都钉住——漏删 cachedViews 会让 keep-alive 缓存泄漏，关不掉的页签
 * 会越积越多。
 */
jest.mock('@/store', () => ({
  __esModule: true,
  default: { state: { settings: { tagsViewPersist: false } } }
}))

import store from '@/store'
import tagsView from '@/store/modules/tagsView'

const PERSIST_KEY = 'tags-view-visited'

function freshState() {
  return { visitedViews: [], cachedViews: [], iframeViews: [] }
}

function view(path, name, meta = {}, extra = {}) {
  return Object.assign({ path, fullPath: path, name, meta }, extra)
}

describe('store/modules/tagsView 访问记录', () => {
  beforeEach(() => {
    localStorage.clear()
    store.state.settings.tagsViewPersist = false
  })

  it('ADD_VISITED_VIEW 去重并补 title 默认值', () => {
    const state = freshState()
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    expect(state.visitedViews).toHaveLength(1)
    expect(state.visitedViews[0].title).toBe('no-name')
  })

  it('ADD_VISITED_VIEW_FIRST 插入到最前', () => {
    const state = freshState()
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_VISITED_VIEW_FIRST(state, view('/b', 'B', { title: 'B页' }))
    expect(state.visitedViews.map(v => v.path)).toEqual(['/b', '/a'])
    expect(state.visitedViews[0].title).toBe('B页')
  })

  it('ADD_IFRAME_VIEW 去重', () => {
    const state = freshState()
    tagsView.mutations.ADD_IFRAME_VIEW(state, view('/i', 'I'))
    tagsView.mutations.ADD_IFRAME_VIEW(state, view('/i', 'I'))
    expect(state.iframeViews).toHaveLength(1)
    expect(state.iframeViews[0].title).toBe('no-name')
  })

  it('ADD_CACHED_VIEW：去重、noCache 不缓存', () => {
    const state = freshState()
    tagsView.mutations.ADD_CACHED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_CACHED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_CACHED_VIEW(state, view('/b', 'B', { noCache: true }))
    expect(state.cachedViews).toEqual(['A'])
  })

  it('DEL_VISITED_VIEW 同时清理 iframe 记录', () => {
    const state = freshState()
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_IFRAME_VIEW(state, view('/a', 'A'))
    tagsView.mutations.DEL_VISITED_VIEW(state, view('/a', 'A'))
    expect(state.visitedViews).toHaveLength(0)
    expect(state.iframeViews).toHaveLength(0)
  })

  it('DEL_CACHED_VIEW / DEL_IFRAME_VIEW 按名与按路径移除', () => {
    const state = freshState()
    tagsView.mutations.ADD_CACHED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.DEL_CACHED_VIEW(state, view('/a', 'A'))
    expect(state.cachedViews).toHaveLength(0)

    tagsView.mutations.ADD_IFRAME_VIEW(state, view('/i', 'I'))
    tagsView.mutations.DEL_IFRAME_VIEW(state, view('/i', 'I'))
    expect(state.iframeViews).toHaveLength(0)
  })
})

describe('store/modules/tagsView 批量关闭', () => {
  beforeEach(() => {
    localStorage.clear()
    store.state.settings.tagsViewPersist = false
  })

  function seed() {
    const state = freshState()
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/home', 'Home', { affix: true }))
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/b', 'B'))
    tagsView.mutations.ADD_CACHED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_CACHED_VIEW(state, view('/b', 'B'))
    return state
  }

  it('DEL_OTHERS_VISITED_VIEWS 保留 affix 与当前页', () => {
    const state = seed()
    tagsView.mutations.DEL_OTHERS_VISITED_VIEWS(state, view('/a', 'A'))
    expect(state.visitedViews.map(v => v.path)).toEqual(['/home', '/a'])
  })

  it('DEL_OTHERS_CACHED_VIEWS 命中则只留当前，未命中清空', () => {
    const state = seed()
    tagsView.mutations.DEL_OTHERS_CACHED_VIEWS(state, view('/a', 'A'))
    expect(state.cachedViews).toEqual(['A'])

    tagsView.mutations.DEL_OTHERS_CACHED_VIEWS(state, view('/x', 'X'))
    expect(state.cachedViews).toEqual([])
  })

  it('DEL_ALL_VISITED_VIEWS 只留 affix 页签', () => {
    const state = seed()
    tagsView.mutations.DEL_ALL_VISITED_VIEWS(state)
    expect(state.visitedViews.map(v => v.path)).toEqual(['/home'])
    expect(state.iframeViews).toEqual([])
  })

  it('DEL_ALL_CACHED_VIEWS 清空缓存', () => {
    const state = seed()
    tagsView.mutations.DEL_ALL_CACHED_VIEWS(state)
    expect(state.cachedViews).toEqual([])
  })

  it('DEL_RIGHT_VIEWS：保留左侧与 affix，右侧缓存与 iframe 一并清理', () => {
    const state = seed()
    // 外链条目（meta.link）才有对应 iframe 记录
    state.visitedViews.find(v => v.path === '/b').meta.link = 'https://x'
    tagsView.mutations.ADD_IFRAME_VIEW(state, view('/b', 'B', { link: 'https://x' }))
    tagsView.mutations.DEL_RIGHT_VIEWS(state, view('/a', 'A'))
    expect(state.visitedViews.map(v => v.path)).toEqual(['/home', '/a'])
    expect(state.cachedViews).toEqual(['A'])
    expect(state.iframeViews).toHaveLength(0)
  })

  it('DEL_LEFT_VIEWS：保留右侧与 affix，左侧缓存与 iframe 一并清理', () => {
    const state = seed()
    // 被关掉的是非 affix 的 /a，它的外链 iframe 记录必须同步清掉
    state.visitedViews.find(v => v.path === '/a').meta.link = 'https://x'
    tagsView.mutations.ADD_IFRAME_VIEW(state, view('/a', 'A', { link: 'https://x' }))
    tagsView.mutations.DEL_LEFT_VIEWS(state, view('/b', 'B'))
    expect(state.visitedViews.map(v => v.path)).toEqual(['/home', '/b'])
    expect(state.cachedViews).toEqual(['B'])
    expect(state.iframeViews).toHaveLength(0)
  })

  it('DEL_RIGHT_VIEWS / DEL_LEFT_VIEWS：当前页不在列表中时不改动', () => {
    const state = seed()
    tagsView.mutations.DEL_RIGHT_VIEWS(state, view('/x', 'X'))
    tagsView.mutations.DEL_LEFT_VIEWS(state, view('/x', 'X'))
    expect(state.visitedViews).toHaveLength(3)
  })

  it('UPDATE_VISITED_VIEW 覆盖同路径页签', () => {
    const state = seed()
    tagsView.mutations.UPDATE_VISITED_VIEW(state, { path: '/a', title: '新标题' })
    expect(state.visitedViews.find(v => v.path === '/a').title).toBe('新标题')
  })
})

describe('store/modules/tagsView 持久化与 actions', () => {
  beforeEach(() => {
    localStorage.clear()
    store.state.settings.tagsViewPersist = false
  })

  it('持久化开启时保存非 affix 页签，关闭时不写', () => {
    const state = freshState()
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/home', 'Home', { affix: true }))
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A', { title: 'A页' }))
    expect(localStorage.getItem(PERSIST_KEY)).toBeNull()

    store.state.settings.tagsViewPersist = true
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/b', 'B'))
    const saved = JSON.parse(localStorage.getItem(PERSIST_KEY))
    expect(saved.map(v => v.path)).toEqual(['/a', '/b'])
  })

  it('loadPersistedViews 把记忆页签逐个 commit', () => {
    store.state.settings.tagsViewPersist = true
    const state = freshState()
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    const saved = localStorage.getItem(PERSIST_KEY)

    const commit = jest.fn()
    store.state.settings.tagsViewPersist = true
    tagsView.actions.loadPersistedViews({ commit })
    expect(commit).toHaveBeenCalledWith('ADD_VISITED_VIEW', expect.objectContaining({ path: '/a' }))
    expect(JSON.parse(saved)[0].path).toBe('/a')
  })

  it('addView 同时登记访问与缓存；delView 返回剩余快照', async () => {
    const state = freshState()
    const commit = jest.fn((type, payload) => tagsView.mutations[type](state, payload))
    const dispatch = jest.fn((type, payload) => tagsView.actions[type]({ commit, state }, payload))

    tagsView.actions.addView({ dispatch }, view('/a', 'A'))
    expect(dispatch).toHaveBeenCalledWith('addVisitedView', expect.objectContaining({ path: '/a' }))
    expect(dispatch).toHaveBeenCalledWith('addCachedView', expect.objectContaining({ path: '/a' }))

    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_CACHED_VIEW(state, view('/a', 'A'))
    const result = await tagsView.actions.delView({ dispatch, state }, view('/a', 'A'))
    expect(result.visitedViews).toEqual([])
    expect(result.cachedViews).toEqual([])
  })

  it('批量关闭类 action 返回剩余列表', async () => {
    const state = freshState()
    const commit = jest.fn((type, payload) => tagsView.mutations[type](state, payload))
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/a', 'A'))
    tagsView.mutations.ADD_VISITED_VIEW(state, view('/b', 'B'))

    const result = await tagsView.actions.delAllViews({ dispatch: jest.fn(), state }, view('/a', 'A'))
    expect(result.visitedViews).toHaveLength(2)

    const dispatchAllVisited = jest.fn(() => tagsView.actions.delAllVisitedViews({ commit, state }))
    const left = await tagsView.actions.delAllViews({ dispatch: dispatchAllVisited, state }, view('/a', 'A'))
    expect(Array.isArray(left.visitedViews)).toBe(true)
  })

  it('updateVisitedView / addAffixView 转发', () => {
    const commit = jest.fn()
    tagsView.actions.updateVisitedView({ commit }, { path: '/a' })
    tagsView.actions.addAffixView({ commit }, view('/a', 'A'))
    tagsView.actions.addIframeView({ commit }, view('/i', 'I'))
    expect(commit).toHaveBeenNthCalledWith(1, 'UPDATE_VISITED_VIEW', { path: '/a' })
    expect(commit).toHaveBeenNthCalledWith(2, 'ADD_VISITED_VIEW_FIRST', expect.objectContaining({ path: '/a' }))
    expect(commit).toHaveBeenNthCalledWith(3, 'ADD_IFRAME_VIEW', expect.objectContaining({ path: '/i' }))
  })
})
