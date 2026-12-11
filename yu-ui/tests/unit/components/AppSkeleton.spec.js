/**
 * 统一骨架屏测试（components/AppSkeleton，E4/U3）。
 *
 * 骨架屏是首屏 loading 的唯一视觉兜底：加载态必须给出可数的占位块与读屏标签，
 * 非加载态必须原样渲染真实内容（不能把插槽吞掉）。
 */
import { mount } from '@vue/test-utils'
import AppSkeleton from '@/components/AppSkeleton/index.vue'

describe('components/AppSkeleton', () => {
  it('加载态：按 rows × count 渲染占位块，带读屏语义', () => {
    const wrapper = mount(AppSkeleton, {
      propsData: { loading: true, rows: 2, count: 3, title: true, label: '列表加载中' }
    })

    expect(wrapper.findAll('.sk-group')).toHaveLength(3)
    // 每组 = 1 个标题 + 2 行
    expect(wrapper.findAll('.sk-title')).toHaveLength(3)
    expect(wrapper.findAll('.sk-row')).toHaveLength(6)
    expect(wrapper.attributes('role')).toBe('status')
    expect(wrapper.attributes('aria-busy')).toBe('true')
    expect(wrapper.attributes('aria-label')).toBe('列表加载中')
  })

  it('加载态：title 关闭时不渲染标题占位', () => {
    const wrapper = mount(AppSkeleton, { propsData: { loading: true, rows: 1 } })
    expect(wrapper.findAll('.sk-group')).toHaveLength(1)
    expect(wrapper.findAll('.sk-title')).toHaveLength(0)
    expect(wrapper.findAll('.sk-row')).toHaveLength(1)
  })

  it('非加载态：渲染默认插槽内容', () => {
    const wrapper = mount(AppSkeleton, {
      propsData: { loading: false },
      slots: { default: '<p class="real-content">真实内容</p>' }
    })

    expect(wrapper.find('.app-skeleton').exists()).toBe(false)
    expect(wrapper.find('.app-skeleton-content .real-content').text()).toBe('真实内容')
  })

  it('默认 props：非加载、6 行、单组、无标题', () => {
    expect(AppSkeleton.props.loading.default).toBe(false)
    expect(AppSkeleton.props.rows.default).toBe(6)
    expect(AppSkeleton.props.count.default).toBe(1)
    expect(AppSkeleton.props.title.default).toBe(false)
    expect(AppSkeleton.props.label.default).toBe('内容加载中')
  })
})
