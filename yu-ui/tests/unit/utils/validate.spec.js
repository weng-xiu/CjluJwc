/**
 * 校验工具测试（utils/validate.js）：路径匹配、空值判定、格式校验、必填工厂。
 *
 * isPathMatch 是白名单/免登录路由的判定基座，`**`、`*`、`?` 三种通配的语义错一个，
 * 就可能把 `/system/user` 放行成公开接口，所以这里对每种通配都给出正反例。
 */
import {
  isPathMatch,
  isEmpty,
  isHttp,
  isExternal,
  validUsername,
  validURL,
  validLowerCase,
  validUpperCase,
  validAlphabets,
  validEmail,
  isString,
  isArray,
  req,
  reqChange
} from '@/utils/validate'

describe('isPathMatch 路径通配', () => {
  it('普通路径精确匹配', () => {
    expect(isPathMatch('/system/user', '/system/user')).toBe(true)
    expect(isPathMatch('/system/user', '/system/user/list')).toBe(false)
  })

  it('* 只匹配单段，** 匹配多段', () => {
    expect(isPathMatch('/system/*', '/system/user')).toBe(true)
    expect(isPathMatch('/system/*', '/system/user/list')).toBe(false)
    expect(isPathMatch('/system/**', '/system/user/list')).toBe(true)
  })

  it('? 匹配单个非斜杠字符', () => {
    expect(isPathMatch('/a?c', '/abc')).toBe(true)
    expect(isPathMatch('/a?c', '/a/c')).toBe(false)
  })

  it('正则元字符按字面量处理', () => {
    expect(isPathMatch('/a.b', '/a.b')).toBe(true)
    expect(isPathMatch('/a.b', '/axb')).toBe(false)
    expect(isPathMatch('/a+(b)', '/a+(b)')).toBe(true)
  })
})

describe('空值与类型判定', () => {
  it('isEmpty：null/空串/undefined/字符串 undefined 为真', () => {
    expect(isEmpty(null)).toBe(true)
    expect(isEmpty('')).toBe(true)
    expect(isEmpty(undefined)).toBe(true)
    expect(isEmpty('undefined')).toBe(true)
    expect(isEmpty('0')).toBe(false)
  })

  it('isHttp / isExternal', () => {
    expect(isHttp('http://a.com')).toBe(true)
    expect(isHttp('https://a.com')).toBe(true)
    expect(isHttp('/api')).toBe(false)
    expect(isExternal('https://a.com')).toBe(true)
    expect(isExternal('mailto:a@b.c')).toBe(true)
    expect(isExternal('tel:123')).toBe(true)
    expect(isExternal('/api')).toBe(false)
  })

  it('isString / isArray 覆盖包装对象与数组', () => {
    expect(isString('a')).toBe(true)
    // eslint-disable-next-line no-new-wrappers
    expect(isString(new String('a'))).toBe(true)
    expect(isString(1)).toBe(false)
    expect(isArray([])).toBe(true)
    expect(isArray({ length: 0 })).toBe(false)
  })
})

describe('格式校验', () => {
  it('validUsername：仅 admin/editor 且忽略首尾空格', () => {
    expect(validUsername('admin')).toBe(true)
    expect(validUsername(' editor ')).toBe(true)
    expect(validUsername('user')).toBe(false)
  })

  it('validURL：http/https/ftp 合法域名通过', () => {
    expect(validURL('https://www.example.com')).toBe(true)
    expect(validURL('ftp://127.0.0.1:21/file')).toBe(true)
    expect(validURL('www.example.com')).toBe(false)
  })

  it('字母类校验', () => {
    expect(validLowerCase('abc')).toBe(true)
    expect(validLowerCase('Abc')).toBe(false)
    expect(validUpperCase('ABC')).toBe(true)
    expect(validUpperCase('ABc')).toBe(false)
    expect(validAlphabets('AbC')).toBe(true)
    expect(validAlphabets('Ab1')).toBe(false)
  })

  it('validEmail：常规邮箱通过，缺域名/缺 @ 拒绝', () => {
    expect(validEmail('a.b@c.com')).toBe(true)
    expect(validEmail('a@b')).toBe(false)
    expect(validEmail('ab.com')).toBe(false)
  })
})

describe('必填规则工厂', () => {
  it('req：默认 blur 触发，文案为「xxx不能为空」', () => {
    expect(req('用户名称')).toEqual({ required: true, message: '用户名称不能为空', trigger: 'blur' })
    expect(req('编码', 'change').trigger).toBe('change')
  })

  it('reqChange：固定 change 触发', () => {
    expect(reqChange('部门')).toEqual({ required: true, message: '部门不能为空', trigger: 'change' })
  })
})
