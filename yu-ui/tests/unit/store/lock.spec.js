/**
 * 锁屏 store 测试（store/modules/lock.js）。
 *
 * 锁屏必须同时记住「锁没锁」和「锁之前的路径」，否则解锁后用户回不到原页面；
 * 两件事都要落 localStorage，刷新后仍保持锁定。
 */
import lock from '@/store/modules/lock'

describe('store/modules/lock', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('默认未锁定，路径回落到 /index', () => {
    expect(lock.namespaced).toBe(true)
    expect(lock.state.isLock).toBe(false)
    expect(lock.state.lockPath).toBe('/index')
  })

  it('SET_LOCK / SET_LOCK_PATH 写 state 与 localStorage', () => {
    const state = { isLock: false, lockPath: '/index' }
    lock.mutations.SET_LOCK(state, true)
    lock.mutations.SET_LOCK_PATH(state, '/system/user')

    expect(state.isLock).toBe(true)
    expect(state.lockPath).toBe('/system/user')
    expect(localStorage.getItem('screen-lock')).toBe('true')
    expect(localStorage.getItem('screen-lock-path')).toBe('/system/user')
  })

  it('lockScreen 记录当前路径并锁定；空路径回落 /index', () => {
    const state = { isLock: false, lockPath: '/index' }
    const commit = jest.fn((type, payload) => {
      if (type === 'SET_LOCK') state.isLock = payload
      if (type === 'SET_LOCK_PATH') state.lockPath = payload
    })

    lock.actions.lockScreen({ commit }, '/monitor/online')
    expect(commit).toHaveBeenNthCalledWith(1, 'SET_LOCK_PATH', '/monitor/online')
    expect(commit).toHaveBeenNthCalledWith(2, 'SET_LOCK', true)

    commit.mockClear()
    lock.actions.lockScreen({ commit }, undefined)
    expect(commit).toHaveBeenNthCalledWith(1, 'SET_LOCK_PATH', '/index')
  })

  it('unlockScreen 解锁并复位路径', () => {
    const state = { isLock: true, lockPath: '/monitor/online' }
    const commit = jest.fn((type, payload) => {
      if (type === 'SET_LOCK') state.isLock = payload
      if (type === 'SET_LOCK_PATH') state.lockPath = payload
    })

    lock.actions.unlockScreen({ commit })
    expect(state.isLock).toBe(false)
    expect(state.lockPath).toBe('/index')
  })
})
