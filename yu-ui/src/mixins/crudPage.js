/**
 * CRUD 页面通用 mixin（D13：把"复制页"的脚本层收敛成一份）。
 *
 * 适用页面形态：查询表单 + 工具栏（新增/修改/删除/导出）+ 表格 + 分页 + 编辑对话框。
 * 这类页面在四端有上百个，脚本几乎逐字相同，差异只有接口名、主键名、列表字段名和
 * 实体中文名。本 mixin 只收编**脚本层**：
 *
 *   - data：loading / loadError / ids / single / multiple / showSearch / total / title / open /
 *           queryParams / form / <listKey>；
 *   - methods：getList / handleQuery / resetQuery / reset / cancel /
 *           handleSelectionChange / handleAdd / handleUpdate / submitForm /
 *           handleDelete / handleExport。
 *
 * 模板保持原样不动（`el-table :data="xxxList"`、工具栏按钮、分页、对话框都照旧引用
 * 这些字段），因此迁移一个页面 = 删掉重复的 data/methods + 补一段 crud 配置，
 * 不存在"改模板引入回归"的面。
 *
 * 用法：
 *   import crudPage from '@/mixins/crudPage'
 *   export default {
 *     mixins: [dialogGuard, scrollToError, crudPage],
 *     crud: {
 *       api: { list: listCreditStruct, get: getCreditStruct, add: addCreditStruct,
 *              update: updateCreditStruct, del: delCreditStruct },
 *       idKey: 'structId',
 *       listKey: 'creditStructList',
 *       entity: '学分结构',
 *       query: { planId: null, creditType: null },
 *       form: () => ({ structId: null, planId: null, status: '0' }),
 *       exportUrl: 'tpm/creditStruct/export'
 *     },
 *     created() { this.getList() }
 *   }
 *
 * 只读列表页（D13 M 级第一批"半 CRUD"）：页面只有查询 + 表格 + 分页（+ 导出），
 * 没有新增/修改对话框，写操作是行内的业务动作（标记已读、作废、去处理）。这类页面
 * 声明 `readOnly: true` 后，crud.api 只需提供 list：
 *
 *   crud: { readOnly: true, api: { list: listMessage }, idKey: 'messageId',
 *           listKey: 'list', entity: '消息', query: { title: null } }
 *
 * readOnly 页面若误调新增/修改/删除，会抛出显式错误而不是发一个 undefined 请求；
 * 导出仍走 exportUrl 配置，和完整 CRUD 页面同一套命名推导。
 *
 * 可覆盖钩子：
 *   - handleValidateFail()：校验不通过时的处理，默认联动 scrollToError mixin
 *     （未接入 scrollToError 的页面自动退化为无操作）；
 *   - afterList()：列表加载成功后回调（如联动刷新未读角标），失败不触发；
 *   - reset()/cancel()/submitForm() 等仍可在页面 methods 中覆盖，mixin 方法会被组件
 *     自带的同名方法覆盖，符合 Vue 选项合并规则。
 *
 * 可选扩展配置（crud 对象内，页面按需声明）：
 *   - formRef / queryRef：表单 ref 名（默认 form / queryForm）；
 *   - exportName：覆盖导出文件名业务名（默认从 exportUrl 推导）；
 *   - titles：自定义添加/修改标题（{ add, edit }）；
 *   - beforeSubmit(form)：校验通过后、发请求前的同步拦截，返回 false 终止提交；
 *   - deleteConfirm(ids)：自定义删除确认文案；
 *   - onOpen(action)：弹窗打开前回调（action 为 'add' | 'edit'），用于联动字段/下拉准备；
 *   - afterReset()：表单重置完成后回调；
 *   - afterSubmit()：新增/修改成功并刷新列表后回调；
 *   - afterDelete()：删除成功并刷新列表后回调；
 *   - buildParams()：自定义列表查询参数（默认使用 queryParams）；
 *   - afterResetQuery()：重置查询条件后、重新加载前回调；返回 true 表示钩子已自行刷新列表
 *     （如调用表格 sort 触发 sort-change），此时跳过默认 handleQuery，避免重置一次发两次列表请求；
 *   - afterSelectionChange(selection)：多选变化时回调（用于同步额外主键集合）。
 *
 * 命名槽位不做假设：页面若还有第二/第三个可编辑对话框（审批、审核意见等），
 * 继续用 dialogGuard 的 guardSlots 机制单独接入，不塞进本 mixin。
 */
import {
  defaultQuery,
  normalizeListResponse,
  pickRowIds,
  resolveId,
  isEditForm,
  exportFileName,
  exportNameFromUrl
} from '@/utils/crudCore'

/** 读取并校验页面的 crud 配置：缺项属于接入错误，必须在初始化时就炸出来 */
function crudConfig(vm) {
  const cfg = vm.$options && vm.$options.crud
  if (!cfg || !cfg.api || !cfg.listKey || !cfg.idKey) {
    throw new Error('crudPage：组件缺少 crud 配置（至少需要 api{list,get,add,update,del}、listKey、idKey）')
  }
  if (!cfg.api.list) {
    throw new Error('crudPage：crud.api 必须提供 list')
  }
  // 只读列表页只有 list；完整 CRUD 页要求五件套齐全
  if (!cfg.readOnly && (!cfg.api.get || !cfg.api.add || !cfg.api.update || !cfg.api.del)) {
    throw new Error('crudPage：crud.api 必须同时提供 list / get / add / update / del（只读列表页请声明 readOnly: true）')
  }
  return cfg
}

/** 写操作入口的守卫：只读页面误调时给出可定位的错误，避免拼出 undefined 请求 */
function writeApi(cfg) {
  if (cfg.readOnly) {
    throw new Error(`crudPage：${cfg.entity || '该页面'}是只读列表页（readOnly: true），不支持新增/修改/删除`)
  }
  return cfg.api
}

export default {
  data() {
    const cfg = crudConfig(this)
    const data = {
      loading: true,
      loadError: false,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      title: '',
      open: false,
      queryParams: defaultQuery(cfg.query),
      form: cfg.form ? cfg.form() : {}
    }
    // 列表字段名由页面决定（模板里写死了 xxxList），用计算键避免再让页面声明一遍
    data[cfg.listKey] = []
    return data
  },
  methods: {
    /** 拉列表：统一归一 rows/total，失败也要放掉 loading，避免骨架屏永久停留 */
    getList() {
      const cfg = crudConfig(this)
      this.loading = true
      this.loadError = false
      const params = cfg.buildParams ? cfg.buildParams.call(this) : this.queryParams
      return cfg.api.list(params)
        .then((response) => {
          const { rows, total } = normalizeListResponse(response)
          this[cfg.listKey] = rows
          this.total = total
          this.loading = false
          if (cfg.afterList) cfg.afterList.call(this)
        })
        .catch(() => { this.loading = false; this.loadError = true })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      const cfg = crudConfig(this)
      this.resetForm(cfg.queryRef || 'queryForm')
      // 钩子返回 true 表示已自行刷新列表（如调用表格 sort 触发 sort-change），跳过默认查询避免重复请求
      const refreshed = cfg.afterResetQuery && cfg.afterResetQuery.call(this) === true
      if (!refreshed) this.handleQuery()
    },
    /** 回到新增初始态：重建 form 并清掉上一次的校验提示 */
    reset() {
      const cfg = crudConfig(this)
      this.form = cfg.form ? cfg.form() : {}
      this.resetForm(cfg.formRef || 'form')
      if (cfg.afterReset) cfg.afterReset.call(this)
    },
    cancel() {
      this.open = false
      this.reset()
    },
    handleSelectionChange(selection) {
      const cfg = crudConfig(this)
      this.ids = pickRowIds(selection, cfg.idKey)
      this.single = selection.length !== 1
      this.multiple = !selection.length
      if (cfg.afterSelectionChange) cfg.afterSelectionChange.call(this, selection)
    },
    handleAdd() {
      const cfg = crudConfig(this)
      writeApi(cfg)
      this.reset()
      if (cfg.onOpen) cfg.onOpen.call(this, 'add')
      this.open = true
      this.title = (cfg.titles && cfg.titles.add) || `添加${cfg.entity || ''}`
      // dialogGuard 为 opt-in：未接入时 captureDialogSnapshot 不存在，直接跳过
      if (typeof this.captureDialogSnapshot === 'function') this.captureDialogSnapshot()
    },
    handleUpdate(row) {
      const cfg = crudConfig(this)
      const api = writeApi(cfg)
      this.reset()
      api.get(resolveId(row, this.ids, cfg.idKey)).then((response) => {
        this.form = response.data
        if (cfg.onOpen) cfg.onOpen.call(this, 'edit')
        this.open = true
        this.title = (cfg.titles && cfg.titles.edit) || `修改${cfg.entity || ''}`
        if (typeof this.captureDialogSnapshot === 'function') this.captureDialogSnapshot()
      })
    },
    submitForm() {
      const cfg = crudConfig(this)
      const api = writeApi(cfg)
      const formRef = this.$refs[cfg.formRef || 'form']
      if (!formRef) return
      formRef.validate((valid) => {
        if (!valid) {
          this.handleValidateFail()
          return
        }
        const edit = isEditForm(this.form, cfg.idKey)
        // 页面可选拦截：返回 false 终止提交（如业务字段联动校验）
        if (cfg.beforeSubmit && cfg.beforeSubmit.call(this, this.form) === false) return
        const request = edit ? api.update(this.form) : api.add(this.form)
        request.then(() => {
          this.$modal.msgSuccess(edit ? '修改成功' : '新增成功')
          this.open = false
          this.getList()
          if (cfg.afterSubmit) cfg.afterSubmit.call(this)
        })
      })
    },
    /** 校验失败默认滚动到第一个错误项；未接入 scrollToError 的页面无副作用 */
    handleValidateFail() {
      if (typeof this.scrollToError === 'function') this.scrollToError()
    },
    handleDelete(row) {
      const cfg = crudConfig(this)
      const api = writeApi(cfg)
      const ids = resolveId(row, this.ids, cfg.idKey)
      const message = cfg.deleteConfirm
        ? cfg.deleteConfirm.call(this, ids)
        : `是否确认删除${cfg.entity || ''}编号为"${ids}"的数据项？`
      this.$modal.confirm(message)
        .then(() => api.del(ids))
        .then(() => {
          this.getList()
          this.$modal.msgSuccess('删除成功')
          if (cfg.afterDelete) cfg.afterDelete.call(this)
        })
        .catch(() => {})
    },
    handleExport() {
      const cfg = crudConfig(this)
      const name = cfg.exportName || exportNameFromUrl(cfg.exportUrl)
      this.download(cfg.exportUrl, { ...this.queryParams }, exportFileName(name))
    }
  }
}
