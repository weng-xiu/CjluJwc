/**
 * 表单防误关 mixin 测试（utils/dialogGuard.js，U3/E7 交互收口）。
 *
 * 该 mixin 的价值全在「不该弹的时候不弹、该弹的时候一定弹」：
 * 未采集快照的只读对话框必须零副作用；改动后关闭必须二次确认；确认被取消时
 * 原关闭逻辑绝不能执行。命名槽位还要额外保证「未声明槽位立刻报错」，
 * 否则会静默退化成「这个框永远不设防」。
 */
import { mount } from '@vue/test-utils'
import dialogGuard from '@/utils/dialogGuard'

const flush = () => new Promise(resolve => setTimeout(resolve, 0))

function mountGuarded(dataOverrides = {}) {
  return mount(
    {
      mixins: [dialogGuard],
      data() {
        return Object.assign(
          {
            form: { name: '张三' },
            extra: { flag: false },
            guardWatch: ['extra'],
            approveForm: { opinion: '同意' },
            auditOpinion: '',
            guardSlots: { approve: ['approveForm', 'auditOpinion'], audit: ['auditOpinion'] }
          },
          dataOverrides
        )
      },
      render: h => h('div')
    },
    { mocks: { $modal: { confirm: jest.fn(() => Promise.resolve()) } } }
  )
}

describe('dialogGuard 主对话框', () => {
  it('未采集快照时恒不脏，关闭直接执行', () => {
    const wrapper = mountGuarded()
    const done = jest.fn()
    expect(wrapper.vm.isDialogDirty()).toBe(false)
    wrapper.vm.guardedBeforeClose(done)
    expect(done).toHaveBeenCalledTimes(1)
    expect(wrapper.vm.$modal.confirm).not.toHaveBeenCalled()
  })

  it('采集后未改动不脏；改动 form 后判脏并弹确认', async () => {
    const wrapper = mountGuarded()
    wrapper.vm.captureDialogSnapshot()
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.isDialogDirty()).toBe(false)

    wrapper.vm.form.name = '李四'
    expect(wrapper.vm.isDialogDirty()).toBe(true)

    const done = jest.fn()
    wrapper.vm.guardedBeforeClose(done)
    expect(wrapper.vm.$modal.confirm).toHaveBeenCalledTimes(1)
    await flush()
    expect(done).toHaveBeenCalledTimes(1)
    expect(wrapper.vm.isDialogDirty()).toBe(false)
  })

  it('guardWatch 声明的附加字段同样参与脏检查', async () => {
    const wrapper = mountGuarded()
    wrapper.vm.captureDialogSnapshot()
    await wrapper.vm.$nextTick()
    wrapper.vm.extra.flag = true
    expect(wrapper.vm.isDialogDirty()).toBe(true)
  })

  it('guardedCancel：用户取消确认时原关闭逻辑不执行', async () => {
    const wrapper = mountGuarded()
    wrapper.vm.captureDialogSnapshot()
    await wrapper.vm.$nextTick()
    wrapper.vm.form.name = '王五'
    wrapper.vm.$modal.confirm.mockImplementation(() => Promise.reject(new Error('cancel')))

    const rawCancel = jest.fn()
    wrapper.vm.guardedCancel(rawCancel)
    await flush()
    expect(rawCancel).not.toHaveBeenCalled()
  })

  it('guardedCancel：不脏时直接执行原关闭逻辑', () => {
    const wrapper = mountGuarded()
    const rawCancel = jest.fn()
    wrapper.vm.guardedCancel(rawCancel)
    expect(rawCancel).toHaveBeenCalledTimes(1)
  })
})

describe('dialogGuard 命名槽位', () => {
  it('槽位采集后未改动不脏，改动标量字段判脏', async () => {
    const wrapper = mountGuarded()
    wrapper.vm.captureSlotSnapshot('approve')
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.isSlotDirty('approve')).toBe(false)

    wrapper.vm.auditOpinion = '同意，请于本周内提交'
    expect(wrapper.vm.isSlotDirty('approve')).toBe(true)
    // 未采集的槽位恒不脏
    expect(wrapper.vm.isSlotDirty('audit')).toBe(false)
  })

  it('guardedSlotBeforeClose 脏则确认后执行，重置快照', async () => {
    const wrapper = mountGuarded()
    wrapper.vm.captureSlotSnapshot('approve')
    await wrapper.vm.$nextTick()
    wrapper.vm.approveForm.opinion = '不同意'

    const done = jest.fn()
    wrapper.vm.guardedSlotBeforeClose('approve', done)
    await flush()
    expect(done).toHaveBeenCalledTimes(1)
    expect(wrapper.vm.isSlotDirty('approve')).toBe(false)
  })

  it('guardedSlotCancel 支持自定义提示文案', async () => {
    const wrapper = mountGuarded()
    wrapper.vm.captureSlotSnapshot('audit')
    await wrapper.vm.$nextTick()
    wrapper.vm.auditOpinion = '待补充'

    const cancel = jest.fn()
    wrapper.vm.guardedSlotCancel('audit', cancel, '审批意见尚未提交，确定关闭吗？')
    expect(wrapper.vm.$modal.confirm).toHaveBeenCalledWith('审批意见尚未提交，确定关闭吗？')
    await flush()
    expect(cancel).toHaveBeenCalledTimes(1)
  })

  it('未声明的槽位在采集时立即报错，不静默降级', () => {
    const wrapper = mountGuarded()
    expect(() => wrapper.vm.captureSlotSnapshot('unknown')).toThrow(/未在组件 guardSlots 中声明/)
    // 未采集过的槽位恒不脏，故查询不报错
    expect(wrapper.vm.isSlotDirty('unknown')).toBe(false)
  })

  it('resetSlotSnapshot 丢弃基线后不再判脏', async () => {
    const wrapper = mountGuarded()
    wrapper.vm.captureSlotSnapshot('approve')
    await wrapper.vm.$nextTick()
    wrapper.vm.auditOpinion = '改了'
    wrapper.vm.resetSlotSnapshot('approve')
    expect(wrapper.vm.isSlotDirty('approve')).toBe(false)
  })
})
