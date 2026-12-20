<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" label-width="68px">
      <el-form-item label="标题" prop="title"><el-input v-model="queryParams.title" placeholder="请输入待办标题" clearable @keyup.enter="handleQuery" /></el-form-item>
      <el-form-item label="类型" prop="todoType"><el-select v-model="queryParams.todoType" placeholder="请选择" clearable><el-option v-for="item in todoTypeOptions" :key="item.value" :label="item.value === '1' ? '审批' : item.label" :value="item.value" /></el-select></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择" clearable><el-option label="待办" value="0" /><el-option label="已办" value="1" /></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <app-error-state v-if="loadError && !list.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !list.length" :rows="6">
    <el-table v-loading="loading" :data="list">
      <el-table-column label="待办标题" align="center" prop="title" :show-overflow-tooltip="true" />
      <el-table-column label="类型" align="center" prop="todoType" width="90"><template #default="scope"><dict-tag :options="todoTypeOptions" :value="scope.row.todoType" /></template></el-table-column>
      <el-table-column label="关联业务" align="center" width="160"><template #default="scope">{{ businessLabel(scope.row.businessType) }}<span v-if="scope.row.businessId" style="color:var(--dt-text-secondary)"> #{{ scope.row.businessId }}</span></template></el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="80"><template #default="scope"><el-tag :type="scope.row.status === '0' ? 'warning' : 'success'" size="small">{{ scope.row.status === '0' ? '待办' : '已办' }}</el-tag></template></el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160"><template #default="scope"><span>{{ parseTime(scope.row.createTime) }}</span></template></el-table-column>
      <el-table-column label="完成时间" align="center" prop="completeTime" width="160"><template #default="scope"><span>{{ parseTime(scope.row.completeTime) }}</span></template></el-table-column>
      <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link type="primary" icon="Position" @click="handleGo(scope.row)" v-if="scope.row.businessType">去处理</el-button>
          <el-button v-if="scope.row.status === '0'" size="small" link type="primary" icon="Check" @click="handleComplete(scope.row)" v-hasPermi="['system:todo:edit']">完成</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !list.length" description="暂无待办" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
  </div>
</template>
<script>
// Vue2→Vue3 迁移：el-icon-* → 图标组件名；slot-scope → #default；.sync → v-model:xxx；
// type="text" → link；size mini → small。业务类型路由映射逻辑不变。
import { listTodo, completeTodo } from '@/api/system/msgCenter'
import crudPage from '@/mixins/crudPage'
export default {
  name: 'MyTodo',
  mixins: [crudPage],
  // 只读列表页：待办由各业务流转产生，前端只查询、办结与跳转处理
  crud: {
    readOnly: true,
    api: { list: listTodo },
    idKey: 'todoId',
    listKey: 'list',
    entity: '待办',
    query: { title: null, todoType: null, status: null }
  },
  data() { return {
    todoTypeOptions: [{ value: '0', label: '预警' }, { value: '1', label: '审批' }, { value: '2', label: '变更' }, { value: '3', label: '通知' }],
    // 业务类型 → 前端路由映射（用于"去处理"跳转）
    routeMap: { statusChange: '/sam/statusChange' }
  } },
  created() { this.getList() },
  methods: {
    businessLabel(bt) { const map = { statusChange: '学籍异动' }; return map[bt] || (bt || '—') },
    handleGo(row) {
      const path = this.routeMap[row.businessType];
      if (path) { this.$router.push(path).catch(() => {}); }
      else { this.$modal.msgWarning('暂不支持跳转到该业务，请在对应菜单处理'); }
    },
    handleComplete(row) { this.$modal.confirm('是否确认办结该待办？').then(() => completeTodo(row.todoId)).then(() => { this.$modal.msgSuccess('已办结'); this.getList() }).catch(() => {}) }
  }
}
</script>
