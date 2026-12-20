/**
 * 门户只读列表页公共逻辑（D13「半 CRUD」页面的门户版）。
 *
 * yu-ui / yu-ui-vue3 的 crudPage 面向后台管理页（新增/修改/删除对话框五件套）；
 * 门户两端的 M 级页面则统一是「查询条件 + 表格 + 分页」的只读列表，实体级增删改
 * 不存在，写操作都是业务动作（提交调停课申请、撤销借用、暂存成绩）。若把这些页面
 * 硬套 crudPage，会引入一批永远调不到的 open/title/form/ids 字段，也会让「门户页
 * 出现实体 CRUD」这类形态变化失去信号。故本 mixin 只收编列表部分，且**刻意不提供**
 * 新增/修改/删除方法：门户页面一旦需要实体 CRUD，说明页面形态变了，应当改用 crudPage。
 *
 * 收编范围：
 *   - data：loading / loadError / total / queryParams / <listKey>；
 *   - methods：getList / handleQuery / resetQuery。
 * 模板保持原样（`el-table :data="xxxList"`、`pagination` 照旧引用这些字段）。
 *
 * 用法：
 *   import listPage from '@/mixins/listPage'
 *   export default {
 *     mixins: [listPage],
 *     listPage: {
 *       api: { list: listExam },
 *       listKey: 'examList',
 *       query: { examType: null }
 *     },
 *     created() { this.getList() }
 *   }
 *
 * 可选配置：
 *   - pageSize：默认每页条数，缺省 10；
 *   - buildParams()：自定义列表查询参数（默认使用 queryParams）；
 *   - afterList()：列表加载成功后回调（如联动刷新统计卡片），失败不触发；
 *   - afterResetQuery()：重置查询条件后、重新加载前回调。
 *
 * 与 yu-portal-ui-vue3/src/mixins/listPage.js 保持同构：改一侧必须同步另一侧。
 */
/** 读取并校验页面的 listPage 配置：缺项属于接入错误，必须在初始化时就炸出来 */
function listConfig(vm) {
  const cfg = vm.$options && vm.$options.listPage
  if (!cfg || !cfg.api || !cfg.api.list || !cfg.listKey) {
    throw new Error('listPage：组件缺少 listPage 配置（至少需要 api.list 与 listKey）')
  }
  return cfg
}

export default {
  data() {
    const cfg = listConfig(this)
    const data = {
      loading: true,
      loadError: false,
      total: 0,
      queryParams: Object.assign({ pageNum: 1, pageSize: cfg.pageSize || 10 }, cfg.query || {})
    }
    // 列表字段名由页面决定（模板里写死了 xxxList），用计算键避免再让页面声明一遍
    data[cfg.listKey] = []
    return data
  },
  methods: {
    /** 拉列表：统一归一 rows/total，失败也要放掉 loading 并置错误态，避免骨架屏永久停留 */
    getList() {
      const cfg = listConfig(this)
      this.loading = true
      this.loadError = false
      const params = cfg.buildParams ? cfg.buildParams.call(this) : this.queryParams
      return cfg.api.list(params)
        .then((response) => {
          const res = response || {}
          // 门户接口有的返回 rows/total，有的直接返回 data 数组，两种都收
          const rows = res.rows || res.data || []
          this[cfg.listKey] = rows
          this.total = res.total == null ? rows.length : res.total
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
      const cfg = listConfig(this)
      this.queryParams = Object.assign(
        { pageNum: 1, pageSize: this.queryParams.pageSize || cfg.pageSize || 10 },
        cfg.query || {}
      )
      if (cfg.afterResetQuery) cfg.afterResetQuery.call(this)
      this.getList()
    }
  }
}
