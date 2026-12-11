/**
 * 统一空态测试（components/AppEmpty，U3）。
 *
 * 与 Vue3 栈保持同一 props 契约（只有 description / imageSize，没有 image），
 * 这样双栈页面迁移时不用改调用点；插槽用于放「新建」按钮等引导操作。
 */
import { mount } from '@vue/test-utils'
import AppEmpty from '@/components/AppEmpty/index.vue'

const ElEmptyStub = {
  name: 'ElEmpty',
  props: ['description', 'imageSize'],
  template: '<div class="stub-empty"><span class="stub-desc">{{ description }}</span><span class="stub-size">{{ imageSize }}</span><slot /></div>'
}

describe('components/AppEmpty', () => {
  it('默认文案与尺寸透传给 el-empty', () => {
    const wrapper = mount(AppEmpty, { stubs: { 'el-empty': ElEmptyStub } })

    expect(wrapper.find('.stub-desc').text()).toBe('暂无数据')
    expect(wrapper.find('.stub-size').text()).toBe('120')
    expect(wrapper.attributes('role')).toBe('status')
  })

  it('支持自定义文案、尺寸并透传插槽', () => {
    const wrapper = mount(AppEmpty, {
      propsData: { description: '暂无选课记录', imageSize: 80 },
      stubs: { 'el-empty': ElEmptyStub },
      slots: { default: '<button class="create-btn">去选课</button>' }
    })

    expect(wrapper.find('.stub-desc').text()).toBe('暂无选课记录')
    expect(wrapper.find('.stub-size').text()).toBe('80')
    expect(wrapper.find('.create-btn').text()).toBe('去选课')
  })

  it('props 契约与 Vue3 版一致（不暴露 image 属性）', () => {
    expect(Object.keys(AppEmpty.props).sort()).toEqual(['description', 'imageSize'])
  })
})
