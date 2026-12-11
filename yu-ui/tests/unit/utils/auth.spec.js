/**
 * 令牌 Cookie 测试（utils/auth.js）。
 *
 * 登录态落在 Cookie 上，安全属性（SameSite=Lax，https 下 Secure）是 CSRF 防护的一部分：
 * 这里钉住读写删除三件事与属性口径，防止有人为了「调试方便」把 sameSite 去掉。
 */
import { getToken, setToken, removeToken, safeCookieOptions } from '@/utils/auth'

describe('utils/auth 令牌 Cookie', () => {
  afterEach(() => {
    removeToken()
  })

  it('setToken/getToken/removeToken 往返', () => {
    setToken('abc-token')
    expect(getToken()).toBe('abc-token')
    expect(document.cookie).toContain('Admin-Token=abc-token')

    removeToken()
    expect(getToken()).toBeUndefined()
  })

  it('写 Cookie 时带 sameSite=Lax；http 环境下不加 Secure', () => {
    expect(safeCookieOptions.sameSite).toBe('Lax')
    expect(safeCookieOptions.secure).toBe(false)
    setToken('t')
    expect(document.cookie).toContain('Admin-Token=t')
  })
})
