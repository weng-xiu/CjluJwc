/**
 * 权限指令判定测试（utils/permission.js）。
 *
 * v-hasPermi / v-hasRole 的判定基座：`*:*:*` 与 `admin` 是超管通配，
 * 其余按「用户权限集合 ∩ 指令声明」求交。入参不合法时必须只告警不抛错——
 * 指令写错不该让整个页面白屏。
 */
jest.mock('@/store', () => ({
  __esModule: true,
  default: { getters: { permissions: [], roles: [] } }
}))

import store from '@/store'
import { checkPermi, checkRole } from '@/utils/permission'

describe('checkPermi 字符权限', () => {
  let errorSpy

  beforeEach(() => {
    errorSpy = jest.spyOn(console, 'error').mockImplementation(() => {})
    store.getters.permissions = []
  })

  afterEach(() => {
    errorSpy.mockRestore()
  })

  it('超管通配 *:*:* 放行任意权限', () => {
    store.getters.permissions = ['*:*:*']
    expect(checkPermi(['system:user:add'])).toBe(true)
  })

  it('命中声明中的任一权限即放行', () => {
    store.getters.permissions = ['system:user:add', 'system:user:edit']
    expect(checkPermi(['system:user:edit'])).toBe(true)
    expect(checkPermi(['system:role:add'])).toBe(false)
  })

  it('无权限集合时不放行', () => {
    expect(checkPermi(['system:user:add'])).toBe(false)
  })

  it('入参不是非空数组时告警并返回 false', () => {
    expect(checkPermi(null)).toBe(false)
    expect(checkPermi('system:user:add')).toBe(false)
    expect(checkPermi([])).toBe(false)
    expect(errorSpy).toHaveBeenCalled()
  })
})

describe('checkRole 角色权限', () => {
  let errorSpy

  beforeEach(() => {
    errorSpy = jest.spyOn(console, 'error').mockImplementation(() => {})
    store.getters.roles = []
  })

  afterEach(() => {
    errorSpy.mockRestore()
  })

  it('admin 角色放行任意声明', () => {
    store.getters.roles = ['admin']
    expect(checkRole(['editor'])).toBe(true)
  })

  it('命中声明角色即放行', () => {
    store.getters.roles = ['teacher']
    expect(checkRole(['teacher', 'student'])).toBe(true)
    expect(checkRole(['student'])).toBe(false)
  })

  it('入参不是非空数组时告警并返回 false', () => {
    store.getters.roles = ['admin']
    expect(checkRole(undefined)).toBe(false)
    expect(checkRole([])).toBe(false)
    expect(errorSpy).toHaveBeenCalled()
  })
})
