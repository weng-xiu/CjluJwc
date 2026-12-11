/**
 * 表单校验规则工厂测试（utils/validateRules.js，E5 统一 rules）。
 *
 * 工厂返回的是 el-form 直接消费的 rule 对象：message 文案、trigger 时机、validator 回调
 * 三样都不能漂移——文案决定用户看到什么，trigger 决定何时打扰，validator 决定保存能不能过。
 * 自定义 validator 一律用回调捕获的方式断言「是否报错、报错文案」。
 */
import {
  required,
  requiredSelect,
  lengthRange,
  email,
  phone,
  idCard,
  password,
  positiveInt,
  nonNegative,
  percent
} from '@/utils/validateRules'

/** 执行 rule.validator，返回 Error（无错则 null） */
function runValidator(rule, value) {
  let captured = null
  rule.validator({}, value, err => {
    captured = err || null
  })
  return captured
}

describe('必填类工厂', () => {
  it('required：默认双触发与默认文案，可被 options 覆盖', () => {
    expect(required('用户名称')).toEqual({
      required: true,
      message: '用户名称不能为空',
      trigger: ['blur', 'change']
    })
    expect(required('学号', { message: '请输入学号', trigger: 'blur' })).toEqual({
      required: true,
      message: '请输入学号',
      trigger: 'blur'
    })
  })

  it('requiredSelect：仅 change 触发，文案为「请选择xxx」', () => {
    expect(requiredSelect('学院')).toEqual({ required: true, message: '请选择学院', trigger: 'change' })
  })

  it('lengthRange：长度区间文案与双触发', () => {
    expect(lengthRange('工号', 2, 20)).toEqual({
      min: 2,
      max: 20,
      message: '工号长度必须介于 2 和 20 之间',
      trigger: ['blur', 'change']
    })
  })
})

describe('格式类工厂', () => {
  it('email / phone / idCard：类型与正则元数据', () => {
    expect(email().type).toBe('email')
    expect(phone().pattern.test('13800138000')).toBe(true)
    expect(phone().pattern.test('12345')).toBe(false)
    expect(idCard().pattern.test('110101199001011234')).toBe(true)
    expect(idCard().pattern.test('11010119900101123X')).toBe(true)
    expect(idCard().pattern.test('123')).toBe(false)
  })

  it('password：返回长度与强度两条，标签进入文案', () => {
    const rules = password('新密码')
    expect(rules).toHaveLength(2)
    expect(rules[0].message).toBe('新密码长度必须介于 8 和 20 之间')
    expect(rules[1].pattern.test('Abc12345')).toBe(true)
    expect(rules[1].pattern.test('abc12345')).toBe(false)
    expect(rules[1].message).toBe('新密码必须包含大小写字母和数字')
  })

  it('password：默认标签为「密码」', () => {
    expect(password()[0].message).toBe('密码长度必须介于 8 和 20 之间')
  })
})

describe('自定义 validator 工厂', () => {
  it('positiveInt：空值放行，非整数/非正数报错', () => {
    const rule = positiveInt('容量')
    expect(runValidator(rule, null)).toBeNull()
    expect(runValidator(rule, '')).toBeNull()
    expect(runValidator(rule, 5)).toBeNull()
    expect(runValidator(rule, 0).message).toBe('容量必须为正整数')
    expect(runValidator(rule, 1.5).message).toBe('容量必须为正整数')
  })

  it('nonNegative：空值放行，负数与非数字报错', () => {
    const rule = nonNegative('分数')
    expect(runValidator(rule, undefined)).toBeNull()
    expect(runValidator(rule, 0)).toBeNull()
    expect(runValidator(rule, 3.5)).toBeNull()
    expect(runValidator(rule, -1).message).toBe('分数不能为负数')
    expect(runValidator(rule, 'abc').message).toBe('分数不能为负数')
  })

  it('percent：0~100 之内放行，越界与非数字报错', () => {
    const rule = percent('权重')
    expect(runValidator(rule, '')).toBeNull()
    expect(runValidator(rule, 0)).toBeNull()
    expect(runValidator(rule, 100)).toBeNull()
    expect(runValidator(rule, 101).message).toBe('权重必须在 0~100 之间')
    expect(runValidator(rule, -5).message).toBe('权重必须在 0~100 之间')
    expect(runValidator(rule, 'x').message).toBe('权重必须在 0~100 之间')
    expect(runValidator(percent(), 200).message).toBe('占比必须在 0~100 之间')
  })
})
