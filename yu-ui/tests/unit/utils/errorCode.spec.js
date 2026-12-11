/**
 * 错误码文案测试（utils/errorCode.js）。
 *
 * request 拦截器用它把 401/403/404 翻译成中文提示，缺一个键就会把
 * "Request failed with status code 403" 直接弹给用户。
 */
import errorCode from '@/utils/errorCode'

describe('utils/errorCode', () => {
  it('四个键的文案齐备', () => {
    expect(errorCode['401']).toBe('认证失败，无法访问系统资源')
    expect(errorCode['403']).toBe('当前操作没有权限')
    expect(errorCode['404']).toBe('访问资源不存在')
    expect(errorCode['default']).toBe('系统未知错误，请反馈给管理员')
  })
})
