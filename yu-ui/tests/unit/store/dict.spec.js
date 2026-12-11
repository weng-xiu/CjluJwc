/**
 * 字典缓存 store 测试（store/modules/dict.js）。
 *
 * 页面通过 getDicts 把字典塞进这个数组，下拉/标签再按 key 反查；
 * 因此空 key 不能入数组（否则列表里出现 {key:'',value:...}），移除必须按 key 精确匹配。
 */
import dict from '@/store/modules/dict'

function freshState() {
  return { dict: [] }
}

describe('store/modules/dict', () => {
  it('SET_DICT：正常入栈，空/null key 忽略', () => {
    const state = freshState()
    dict.mutations.SET_DICT(state, { key: 'sys_normal_disable', value: [{ label: '正常', value: '0' }] })
    expect(state.dict).toHaveLength(1)
    expect(state.dict[0].key).toBe('sys_normal_disable')

    dict.mutations.SET_DICT(state, { key: '', value: [] })
    dict.mutations.SET_DICT(state, { key: null, value: [] })
    expect(state.dict).toHaveLength(1)
  })

  it('REMOVE_DICT：命中即删并返回 true，未命中不报错', () => {
    const state = freshState()
    dict.mutations.SET_DICT(state, { key: 'a', value: 1 })
    dict.mutations.SET_DICT(state, { key: 'b', value: 2 })

    expect(dict.mutations.REMOVE_DICT(state, 'a')).toBe(true)
    expect(state.dict.map(d => d.key)).toEqual(['b'])
    expect(dict.mutations.REMOVE_DICT(state, 'missing')).toBeUndefined()
  })

  it('CLEAN_DICT 清空', () => {
    const state = freshState()
    dict.mutations.SET_DICT(state, { key: 'a', value: 1 })
    dict.mutations.CLEAN_DICT(state)
    expect(state.dict).toEqual([])
  })

  it('actions 转发', () => {
    const commit = jest.fn()
    dict.actions.setDict({ commit }, { key: 'a', value: 1 })
    dict.actions.removeDict({ commit }, 'a')
    dict.actions.cleanDict({ commit })
    expect(commit).toHaveBeenNthCalledWith(1, 'SET_DICT', { key: 'a', value: 1 })
    expect(commit).toHaveBeenNthCalledWith(2, 'REMOVE_DICT', 'a')
    expect(commit).toHaveBeenNthCalledWith(3, 'CLEAN_DICT')
  })
})
