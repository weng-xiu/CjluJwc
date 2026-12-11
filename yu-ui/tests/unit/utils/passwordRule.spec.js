/**
 * 密码规则 mixin 测试（utils/passwordRule.js）。
 *
 * 后端参数 pwrChrtype 决定密码强度（纯数字/纯字母/字母+数字/字母+数字+特殊字符），
 * 前端必须同一口径，否则「前端放行、后端 400」的错位会反复出现。
 */
import { mount } from '@vue/test-utils'
import passwordRule from '@/utils/passwordRule'

function mountMixin() {
  return mount({
    mixins: [passwordRule],
    render: h => h('div')
  })
}

describe('utils/passwordRule 密码规则 mixin', () => {
  afterEach(() => {
    sessionStorage.clear()
  })

  it('默认（未配置 chrtype）按任意字符处理，且禁非法字符', () => {
    const wrapper = mountMixin()
    expect(wrapper.vm.pwdChrType).toBe('0')
    const rules = wrapper.vm.pwdValidator
    expect(rules).toHaveLength(3)
    expect(rules[0]).toEqual({ required: true, message: '密码不能为空', trigger: 'blur' })
    expect(rules[1].min).toBe(6)
    expect(rules[1].max).toBe(20)
    expect(rules[2].pattern.test('abc123')).toBe(true)
    expect(rules[2].pattern.test('ab<c')).toBe(false)
  })

  it('chrtype=1 只允许数字、chrtype=2 只允许字母', () => {
    sessionStorage.setItem('pwrChrtype', '1')
    let wrapper = mountMixin()
    expect(wrapper.vm.pwdChrType).toBe('1')
    expect(wrapper.vm.pwdValidator[2].pattern.test('123456')).toBe(true)
    expect(wrapper.vm.pwdValidator[2].pattern.test('abc123')).toBe(false)
    wrapper.destroy()

    sessionStorage.setItem('pwrChrtype', '2')
    wrapper = mountMixin()
    expect(wrapper.vm.pwdValidator[2].pattern.test('abcdef')).toBe(true)
    expect(wrapper.vm.pwdValidator[2].pattern.test('abc123')).toBe(false)
    wrapper.destroy()
  })

  it('chrtype=3 必须同时包含字母与数字，chrtype=4 还要特殊字符', () => {
    sessionStorage.setItem('pwrChrtype', '3')
    let wrapper = mountMixin()
    expect(wrapper.vm.pwdValidator[2].pattern.test('abc123')).toBe(true)
    expect(wrapper.vm.pwdValidator[2].pattern.test('123456')).toBe(false)
    wrapper.destroy()

    sessionStorage.setItem('pwrChrtype', '4')
    wrapper = mountMixin()
    expect(wrapper.vm.pwdValidator[2].pattern.test('abc123!')).toBe(true)
    expect(wrapper.vm.pwdValidator[2].pattern.test('abc123')).toBe(false)
    wrapper.destroy()
  })

  it('未知 chrtype 回落到「任意字符」口径', () => {
    sessionStorage.setItem('pwrChrtype', '9')
    const wrapper = mountMixin()
    expect(wrapper.vm.pwdValidator[2].message).toBe('密码不能包含非法字符：< > " \' \\ |')
  })

  it('pwdPromptValidator：长度与非法字符两类提示', () => {
    const wrapper = mountMixin()
    const validate = wrapper.vm.pwdPromptValidator
    expect(validate('')).toBe('密码长度必须介于 6 和 20 之间')
    expect(validate('12345')).toBe('密码长度必须介于 6 和 20 之间')
    expect(validate('a'.repeat(21))).toBe('密码长度必须介于 6 和 20 之间')
    expect(validate('ab<c12')).toBe('密码不能包含非法字符：< > " \' \\ |')
    expect(validate('abc123')).toBeUndefined()
  })

  it('个人中心与注册页规则文案不同，但强度口径一致', () => {
    const wrapper = mountMixin()
    expect(wrapper.vm.infoPwdValidator[0].message).toBe('新密码不能为空')
    expect(wrapper.vm.infoPwdValidator[1].message).toBe('新密码长度必须介于 6 和 20 之间')
    expect(wrapper.vm.registerPwdValidator[0].message).toBe('请输入您的密码')
    expect(wrapper.vm.registerPwdValidator[1].message).toBe('用户密码长度必须介于 6 和 20 之间')
    expect(wrapper.vm.registerPwdValidator[2].pattern.source).toBe(wrapper.vm.infoPwdValidator[2].pattern.source)
  })
})
