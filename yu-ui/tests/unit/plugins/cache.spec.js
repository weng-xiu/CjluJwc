/**
 * 本地缓存封装测试（plugins/cache.js）。
 *
 * 全站偏好（侧边栏状态、标签页持久化、密码强度、锁屏路径）都走这层：
 * 它把 sessionStorage/localStorage 的 JSON 序列化与「key/value 为空不写」收敛在一处。
 */
import cache from '@/plugins/cache'

describe('plugins/cache session 缓存', () => {
  afterEach(() => {
    sessionStorage.clear()
  })

  it('set/get 往返，key 或 value 为 null 时不写', () => {
    cache.session.set('k', 'v')
    expect(cache.session.get('k')).toBe('v')
    expect(sessionStorage.getItem('k')).toBe('v')

    cache.session.set(null, 'v')
    cache.session.set('k2', null)
    expect(cache.session.get('k2')).toBeNull()
    expect(cache.session.get(null)).toBeNull()
  })

  it('setJSON/getJSON 序列化往返，null 不写', () => {
    cache.session.setJSON('obj', { a: 1 })
    expect(cache.session.getJSON('obj')).toEqual({ a: 1 })
    cache.session.setJSON('obj2', null)
    expect(cache.session.getJSON('obj2')).toBeNull()
  })

  it('remove 清除键值', () => {
    cache.session.set('tmp', 'x')
    cache.session.remove('tmp')
    expect(cache.session.get('tmp')).toBeNull()
  })
})

describe('plugins/cache local 缓存', () => {
  afterEach(() => {
    localStorage.clear()
  })

  it('set/get 与 JSON 往返', () => {
    cache.local.set('k', 'v')
    expect(cache.local.get('k')).toBe('v')
    expect(cache.local.get('missing')).toBeNull()

    cache.local.setJSON('list', [1, 2])
    expect(cache.local.getJSON('list')).toEqual([1, 2])
    expect(cache.local.getJSON('missing-json')).toBeNull()
  })

  it('remove 清除键值', () => {
    cache.local.set('k', 'v')
    cache.local.remove('k')
    expect(cache.local.get('k')).toBeNull()
  })
})
