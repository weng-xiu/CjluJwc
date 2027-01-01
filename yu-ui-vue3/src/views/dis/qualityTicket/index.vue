<template>
  <div class="app-container">
    <!-- F5 质量看板异常工单化：后端 DisQualityTicketController /dis/qualityTicket（只读写库在本表）。
         异常检测按同步任务失败率现算生成待处理工单，人工可登记/指派/推进状态/回填处置结论。 -->
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="任务名称" prop="taskName"><el-input v-model="queryParams.taskName" placeholder="请输入任务名称" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="异常类型" prop="anomalyType"><el-select v-model="queryParams.anomalyType" placeholder="请选择异常类型" clearable style="width:140px"><el-option v-for="o in anomalyTypes" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item>
      <el-form-item label="严重程度" prop="severity"><el-select v-model="queryParams.severity" placeholder="请选择严重程度" clearable style="width:120px"><el-option v-for="o in severities" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item>
      <el-form-item label="处置状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width:120px"><el-option v-for="o in statuses" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item>
      <el-form-item label="责任人" prop="assignee"><el-input v-model="queryParams.assignee" placeholder="请输入责任人" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['dis:qualityTicket:add']">登记工单</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['dis:qualityTicket:edit']">处置</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['dis:qualityTicket:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['dis:qualityTicket:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="Refresh" size="small" :loading="detecting" @click="handleDetect" v-hasPermi="['dis:qualityTicket:generate']">异常检测</el-button></el-col>
      <el-col :span="3"><el-input-number v-model="threshold" size="small" :min="1" :max="100" :step="5" controls-position="right" style="width:110px" /></el-col>
      <el-col :span="4"><span class="threshold-tip">失败率阈值（%）</span></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !ticketList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !ticketList.length" :rows="6">
    <el-table v-loading="loading" :data="ticketList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="工单号" align="center" prop="ticketId" width="80" />
      <el-table-column label="关联任务" align="center" prop="taskName" min-width="160" show-overflow-tooltip><template #default="scope">{{ scope.row.taskName || (scope.row.taskId ? '任务#' + scope.row.taskId : '人工登记') }}</template></el-table-column>
      <el-table-column label="异常类型" align="center" prop="anomalyType" width="120"><template #default="scope">{{ labelOf(anomalyTypes, scope.row.anomalyType) }}</template></el-table-column>
      <el-table-column label="严重程度" align="center" prop="severity" width="90"><template #default="scope"><el-tag :type="severityTag(scope.row.severity)">{{ labelOf(severities, scope.row.severity) }}</el-tag></template></el-table-column>
      <el-table-column label="异常描述" align="center" prop="anomalyDetail" min-width="200" show-overflow-tooltip />
      <el-table-column label="失败率" align="center" prop="failRate" width="90"><template #default="scope">{{ scope.row.failRate != null ? scope.row.failRate + '%' : '—' }}</template></el-table-column>
      <el-table-column label="处置状态" align="center" prop="status" width="100"><template #default="scope"><el-tag :type="statusTag(scope.row.status)">{{ labelOf(statuses, scope.row.status) }}</el-tag></template></el-table-column>
      <el-table-column label="责任人" align="center" prop="assignee" width="100"><template #default="scope">{{ scope.row.assignee || '—' }}</template></el-table-column>
      <el-table-column label="解决时间" align="center" prop="resolvedTime" width="160"><template #default="scope">{{ parseTime(scope.row.resolvedTime) || '—' }}</template></el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160"><template #default="scope">{{ parseTime(scope.row.createTime) }}</template></el-table-column>
      <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button link size="small" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['dis:qualityTicket:edit']">处置</el-button>
          <el-button link size="small" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['dis:qualityTicket:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !ticketList.length" description="暂无质量异常工单，可点击「异常检测」自动生成或「登记工单」手工录入" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="680px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="关联任务ID"><el-input-number v-model="form.taskId" placeholder="人工登记可留空" :min="1" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="任务名称"><el-input v-model="form.taskName" placeholder="异常任务名称（快照）" maxlength="100" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="异常类型" prop="anomalyType"><el-select v-model="form.anomalyType" placeholder="请选择" style="width:100%"><el-option v-for="o in anomalyTypes" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="严重程度"><el-select v-model="form.severity" placeholder="请选择" style="width:100%"><el-option v-for="o in severities" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="失败率(%)"><el-input-number v-model="form.failRate" :min="0" :max="100" :precision="2" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="处置状态"><el-select v-model="form.status" placeholder="请选择" style="width:100%"><el-option v-for="o in statuses" :key="o.value" :label="o.label" :value="o.value"/></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="责任人"><el-input v-model="form.assignee" placeholder="处置责任人" maxlength="64" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="异常描述"><el-input v-model="form.anomalyDetail" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="例如：近 7 天同步失败率 35%，超出阈值 20%" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="处置结论"><el-input v-model="form.resolution" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="状态推进为「已解决」时由后端自动回填解决时间" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" show-word-limit /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>
  </div>
</template>
<script>
import { listQualityTicket, getQualityTicket, addQualityTicket, updateQualityTicket, delQualityTicket, detectQualityTicket } from '@/api/dis/qualityTicket'
import { reqChange } from '@/utils/validate'
import dialogGuard from '@/utils/dialogGuard'
import crudPage from '@/mixins/crudPage'
export default {
  name: 'DisQualityTicket',
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listQualityTicket, get: getQualityTicket, add: addQualityTicket, update: updateQualityTicket, del: delQualityTicket },
    idKey: 'ticketId',
    listKey: 'ticketList',
    entity: '质量异常工单',
    query: { taskName: null, anomalyType: null, severity: null, status: null, assignee: null },
    form: () => ({ ticketId: null, taskId: null, taskName: null, anomalyType: '0', severity: '0', anomalyDetail: null, failRate: null, status: '0', assignee: null, resolution: null, remark: null }),
    exportUrl: 'dis/qualityTicket/export',
    exportName: 'qualityTicket'
  },
  data() {
    return {
      // 异常检测阈值：与后端 /detect 的默认值一致，可按需在工具栏调整
      threshold: 20,
      detecting: false,
      anomalyTypes: [
        { value: '0', label: '失败率超标' }, { value: '1', label: '连续失败' },
        { value: '2', label: '长时间未同步' }, { value: '3', label: '其他' }
      ],
      severities: [{ value: '0', label: '低' }, { value: '1', label: '中' }, { value: '2', label: '高' }],
      statuses: [
        { value: '0', label: '待处理' }, { value: '1', label: '处理中' },
        { value: '2', label: '已解决' }, { value: '3', label: '已关闭' }
      ],
      rules: { anomalyType: [reqChange('异常类型')] }
    }
  },
  created() { this.getList() },
  methods: {
    /** 异常检测：扫描同步任务失败率，超过阈值的自动生成待处理工单（同一任务同类未关闭工单幂等去重） */
    handleDetect() {
      this.$modal.confirm('将扫描全部数据同步任务的失败率，对超过 ' + this.threshold + '% 的任务生成待处理工单，是否继续？').then(() => {
        this.detecting = true
        return detectQualityTicket(this.threshold)
      }).then(res => {
        this.detecting = false
        this.$modal.msgSuccess((res && res.msg) || '异常检测完成')
        this.getList()
      }).catch(() => { this.detecting = false })
    },
    labelOf(options, value) {
      const hit = options.find(o => o.value === value)
      return hit ? hit.label : (value || '—')
    },
    severityTag(v) { return v === '2' ? 'danger' : v === '1' ? 'warning' : 'info' },
    statusTag(v) { return v === '2' ? 'success' : v === '3' ? 'info' : v === '1' ? 'warning' : 'danger' }
  }
}
</script>
<style scoped>
.threshold-tip { font-size: 12px; color: var(--dt-text-secondary); line-height: 32px; }
</style>
