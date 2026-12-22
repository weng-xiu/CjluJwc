/**
 * CRUD 通用 mixin 测试（mixins/crudPage）。
 *
 * 纯函数已由 utils/crudCore.spec.js 覆盖，这里只验"编排是否正确"——尤其是两处
 * 静默失效点：
 *   1. 页面只声明 crud 配置、不写 data，字段必须真的出现在实例上（`$options.crud`
 *      读不到时页面不会报错，只会渲染空表）；
 *   2. 新增/修改走哪条接口由主键是否为 null 决定，判错不报错、只会把新数据写进旧记录。
 * 另验证 dialogGuard 未接入时不因 captureDialogSnapshot 缺失而抛错（opt-in 契约）。
 */
import { mount } from '@vue/test-utils'
import crudPage from '@/mixins/crudPage'

const flush = () => new Promise((resolve) => setTimeout(resolve, 0))

function makeApi() {
  return {
    list: jest.fn(() => Promise.resolve({ rows: [{ structId: 1 }], total: 1 })),
    get: jest.fn(() => Promise.resolve({ data: { structId: 7, creditTypeName: '选修' } })),
    add: jest.fn(() => Promise.resolve()),
    update: jest.fn(() => Promise.resolve()),
    del: jest.fn(() => Promise.resolve())
  }
}

function mountPage(crudOverrides) {
  const api = makeApi()
  // Vue 会把 methods 绑定到实例，实例上的函数拿不到 .mock，断言必须用这里的原始引用
  const resetForm = jest.fn()
  const download = jest.fn()
  const handleValidateFail = jest.fn()
  const Page = {
    mixins: [crudPage],
    crud: {
      api,
      idKey: 'structId',
      listKey: 'creditStructList',
      entity: '学分结构',
      query: { planId: null, status: null },
      form: () => ({ structId: null, planId: null, status: '0' }),
      exportUrl: 'tpm/creditStruct/export',
      ...(crudOverrides || {})
    },
    render: (h) => h('div'),
    methods: {
      resetForm,
      download,
      // 覆盖可覆盖钩子，断言"校验失败有出口"，而不是依赖 scrollToError 是否接入
      handleValidateFail
    }
  }
  const $modal = { msgSuccess: jest.fn(), msgError: jest.fn(), confirm: jest.fn(() => Promise.resolve()) }
  const wrapper = mount(Page, { mocks: { $modal } })
  return { wrapper, api, $modal, resetForm, download, handleValidateFail }
}

describe('mixins/crudPage', () => {
  it('按 crud 配置初始化状态：查询参数合并分页、列表字段名取自 listKey', () => {
    const { wrapper } = mountPage()
    const vm = wrapper.vm

    expect(vm.creditStructList).toEqual([])
    expect(vm.queryParams).toEqual({ pageNum: 1, pageSize: 10, planId: null, status: null })
    expect(vm.form).toEqual({ structId: null, planId: null, status: '0' })
    expect(vm.total).toBe(0)
    expect(vm.loading).toBe(true)
    expect(vm.single).toBe(true)
    expect(vm.multiple).toBe(true)
    expect(vm.showSearch).toBe(true)
  })

  it('getList 归一响应并释放 loading；失败也要释放 loading 并置 loadError', async () => {
    const { wrapper, api } = mountPage()
    expect(wrapper.vm.loadError).toBe(false)
    const pending = wrapper.vm.getList()
    expect(wrapper.vm.loading).toBe(true)
    await pending
    expect(api.list).toHaveBeenCalledWith(wrapper.vm.queryParams)
    expect(wrapper.vm.creditStructList).toEqual([{ structId: 1 }])
    expect(wrapper.vm.total).toBe(1)
    expect(wrapper.vm.loading).toBe(false)
    expect(wrapper.vm.loadError).toBe(false)

    api.list.mockImplementationOnce(() => Promise.reject(new Error('boom')))
    await wrapper.vm.getList()
    expect(wrapper.vm.loading).toBe(false)
    expect(wrapper.vm.loadError).toBe(true)

    // 再次成功时加载失败态必须复位
    await wrapper.vm.getList()
    expect(wrapper.vm.loadError).toBe(false)
    expect(wrapper.vm.loading).toBe(false)
  })

  it('多选变化驱动 ids/single/multiple', () => {
    const { wrapper } = mountPage()
    wrapper.vm.handleSelectionChange([{ structId: 1 }, { structId: 2 }])
    expect(wrapper.vm.ids).toEqual([1, 2])
    expect(wrapper.vm.single).toBe(true)
    expect(wrapper.vm.multiple).toBe(false)

    wrapper.vm.handleSelectionChange([])
    expect(wrapper.vm.ids).toEqual([])
    expect(wrapper.vm.single).toBe(true)
    expect(wrapper.vm.multiple).toBe(true)
  })

  it('handleAdd 回到新增初始态并给出标题（未接 dialogGuard 不抛错）', () => {
    const { wrapper } = mountPage()
    wrapper.vm.handleAdd()

    expect(wrapper.vm.open).toBe(true)
    expect(wrapper.vm.title).toBe('添加学分结构')
    expect(wrapper.vm.form).toEqual({ structId: null, planId: null, status: '0' })
  })

  it('handleUpdate 按行主键拉详情并切到编辑态', async () => {
    const { wrapper, api } = mountPage()
    wrapper.vm.handleUpdate({ structId: 7 })
    await flush()

    expect(api.get).toHaveBeenCalledWith(7)
    expect(wrapper.vm.form).toEqual({ structId: 7, creditTypeName: '选修' })
    expect(wrapper.vm.open).toBe(true)
    expect(wrapper.vm.title).toBe('修改学分结构')
  })

  it('submitForm：校验失败走 handleValidateFail，不发请求', () => {
    const { wrapper, api, handleValidateFail } = mountPage()
    wrapper.vm.$refs.form = { validate: (cb) => cb(false) }
    wrapper.vm.submitForm()

    expect(handleValidateFail).toHaveBeenCalled()
    expect(api.add).not.toHaveBeenCalled()
    expect(api.update).not.toHaveBeenCalled()
  })

  it('submitForm：无主键走新增、有主键走修改，成功后关框并刷新', async () => {
    const { wrapper, api, $modal } = mountPage()
    wrapper.vm.$refs.form = { validate: (cb) => cb(true) }

    wrapper.vm.reset()
    wrapper.vm.submitForm()
    await flush()
    expect(api.add).toHaveBeenCalledTimes(1)
    expect($modal.msgSuccess).toHaveBeenCalledWith('新增成功')
    expect(wrapper.vm.open).toBe(false)

    wrapper.vm.form = { structId: 7 }
    wrapper.vm.submitForm()
    await flush()
    expect(api.update).toHaveBeenCalledWith({ structId: 7 })
    expect($modal.msgSuccess).toHaveBeenCalledWith('修改成功')
    expect(api.list).toHaveBeenCalledTimes(2)
  })

  it('handleDelete 用行主键删除，成功后刷新并提示', async () => {
    const { wrapper, api, $modal } = mountPage()
    wrapper.vm.handleDelete({ structId: 3 })
    await flush()

    expect($modal.confirm).toHaveBeenCalledWith('是否确认删除学分结构编号为"3"的数据项？')
    expect(api.del).toHaveBeenCalledWith(3)
    expect($modal.msgSuccess).toHaveBeenCalledWith('删除成功')
    expect(api.list).toHaveBeenCalled()
  })

  it('deleteConfirm 可自定义删除确认文案（入参为待删除主键）', async () => {
    const deleteConfirm = jest.fn((ids) => `确认删除选中项（${ids}）？`)
    const { wrapper, api, $modal } = mountPage({ deleteConfirm })
    wrapper.vm.handleDelete({ structId: 9 })
    await flush()

    expect(deleteConfirm).toHaveBeenCalledWith(9)
    expect($modal.confirm).toHaveBeenCalledWith('确认删除选中项（9）？')
    expect(api.del).toHaveBeenCalledWith(9)
  })

  it('beforeSubmit 返回 false 时终止提交，返回 true 时正常提交', async () => {
    const beforeSubmit = jest.fn(() => false)
    const { wrapper, api } = mountPage({ beforeSubmit })
    wrapper.vm.$refs.form = { validate: (cb) => cb(true) }

    wrapper.vm.reset()
    wrapper.vm.submitForm()
    await flush()
    expect(beforeSubmit).toHaveBeenCalledTimes(1)
    expect(beforeSubmit.mock.calls[0][0]).toEqual(wrapper.vm.form)
    expect(api.add).not.toHaveBeenCalled()
    expect(api.update).not.toHaveBeenCalled()

    beforeSubmit.mockReturnValue(true)
    wrapper.vm.submitForm()
    await flush()
    expect(api.add).toHaveBeenCalledTimes(1)
  })

  it('handleExport 以当前查询条件导出，文件名沿用业务名_时间戳', () => {
    const { wrapper, download } = mountPage()
    wrapper.vm.handleExport()

    expect(download).toHaveBeenCalledTimes(1)
    const [url, params, name] = download.mock.calls[0]
    expect(url).toBe('tpm/creditStruct/export')
    expect(params).toEqual(wrapper.vm.queryParams)
    expect(name).toMatch(/^creditStruct_\d{13}\.xlsx$/)
  })

  it('onOpen / afterReset 钩子随新增、修改与重置触发', async () => {
    const onOpen = jest.fn()
    const afterReset = jest.fn()
    const { wrapper } = mountPage({ onOpen, afterReset })

    wrapper.vm.handleAdd()
    expect(afterReset).toHaveBeenCalledTimes(1)
    expect(onOpen).toHaveBeenLastCalledWith('add')

    wrapper.vm.handleUpdate({ structId: 7 })
    await flush()
    expect(onOpen).toHaveBeenLastCalledWith('edit')
    expect(onOpen).toHaveBeenCalledTimes(2)
  })

  it('afterSubmit / afterDelete 在成功路径触发', async () => {
    const afterSubmit = jest.fn()
    const afterDelete = jest.fn()
    const { wrapper } = mountPage({ afterSubmit, afterDelete })
    wrapper.vm.$refs.form = { validate: (cb) => cb(true) }

    wrapper.vm.reset()
    wrapper.vm.submitForm()
    await flush()
    expect(afterSubmit).toHaveBeenCalledTimes(1)

    wrapper.vm.handleDelete({ structId: 3 })
    await flush()
    expect(afterDelete).toHaveBeenCalledTimes(1)
  })

  it('buildParams / afterResetQuery / afterSelectionChange 钩子生效', async () => {
    const buildParams = jest.fn(function () { return { ...this.queryParams, extra: 'x' } })
    const afterResetQuery = jest.fn()
    const afterSelectionChange = jest.fn()
    const { wrapper, api } = mountPage({ buildParams, afterResetQuery, afterSelectionChange })

    await wrapper.vm.getList()
    expect(buildParams).toHaveBeenCalledTimes(1)
    expect(api.list).toHaveBeenLastCalledWith({ ...wrapper.vm.queryParams, extra: 'x' })

    wrapper.vm.handleSelectionChange([{ structId: 5 }])
    expect(afterSelectionChange).toHaveBeenCalledWith([{ structId: 5 }])

    wrapper.vm.resetQuery()
    expect(afterResetQuery).toHaveBeenCalledTimes(1)
    // 钩子未返回 true：仍走默认 handleQuery 加载列表
    expect(api.list).toHaveBeenCalledTimes(2)
    await flush()
  })

  it('afterResetQuery 返回 true 时视为已自行刷新，跳过默认 handleQuery 避免重复请求', () => {
    const afterResetQuery = jest.fn(function () {
      this.getList()
      return true
    })
    const { wrapper, api } = mountPage({ afterResetQuery })

    wrapper.vm.resetQuery()
    expect(afterResetQuery).toHaveBeenCalledTimes(1)
    expect(api.list).toHaveBeenCalledTimes(1)
    expect(wrapper.vm.queryParams.pageNum).toBe(1)
  })
})
