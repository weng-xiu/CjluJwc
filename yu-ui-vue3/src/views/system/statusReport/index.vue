<template>
  <div class="app-container">
    <el-tabs v-model="activeTab" @tab-click="handleTabClick">
      <!-- ==================== 报盘数据 ==================== -->
      <el-tab-pane label="数据预览与生成" name="preview">
        <el-form :model="previewQuery" ref="previewForm" size="small" :inline="true" label-width="80px">
          <el-form-item label="上报类型">
            <el-select v-model="previewQuery.reportType" placeholder="请选择上报类型" @change="handleTypeChange">
              <el-option
                v-for="dict in dict.type.sys_status_report_type"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="上报年度">
            <el-select v-model="previewQuery.reportYear" placeholder="请选择年度" clearable>
              <el-option v-for="year in yearOptions" :key="year" :label="year + ' 年'" :value="year" />
            </el-select>
          </el-form-item>
          <el-form-item label="院系范围">
            <el-select v-model="previewQuery.deptId" placeholder="全校" clearable filterable>
              <el-option
                v-for="item in deptOptions"
                :key="item.deptId"
                :label="item.deptName"
                :value="item.deptId"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" size="small" @click="handlePreview">数据核对</el-button>
            <el-button
              type="success"
              icon="Finished"
              size="small"
              @click="handleGenerate"
              v-hasPermi="['system:statusReport:generate']"
            >生成上报批次</el-button>
            <el-button
              type="warning"
              icon="Download"
              size="small"
              :disabled="exportRunning"
              @click="handleDirectExport"
              v-hasPermi="['system:statusReport:export']"
            >直接导出报盘</el-button>
            <el-button
              v-if="exportTaskId"
              type="info"
              icon="Refresh"
              size="small"
              @click="openExportProgress"
            >导出进度</el-button>
          </el-form-item>
        </el-form>

        <el-alert
          v-if="previewQuery.reportType"
          :title="currentTypeName + '：共 ' + previewTotal + ' 条待上报记录，标准字段 ' + fieldList.length + ' 项。身份证、手机号等敏感字段预览已脱敏，导出报盘为原始值。'"
          type="info"
          :closable="false"
          show-icon
          style="margin-bottom: 12px"
        />

        <el-table v-loading="previewLoading" :data="previewRows" border size="small">
          <el-table-column type="index" label="序号" width="55" align="center" />
          <el-table-column
            v-for="col in previewColumns"
            :key="col.prop"
            :prop="col.prop"
            :label="col.label"
            :show-overflow-tooltip="true"
            min-width="120"
          >
            <template #default="scope">
              <span>{{ formatCell(scope.row[col.prop]) }}</span>
            </template>
          </el-table-column>
          <template #empty>
            <span v-if="!previewQuery.reportType">请先选择上报类型</span>
            <span v-else>暂无数据</span>
          </template>
        </el-table>
        <pagination
          v-show="previewTotal > 0"
          v-model:page="previewQuery.pageNum"
          v-model:limit="previewQuery.pageSize"
          :total="previewTotal"
          @pagination="loadPreview"
        />
      </el-tab-pane>

      <!-- ==================== 批次管理 ==================== -->
      <el-tab-pane label="上报批次管理" name="batch">
        <el-form :model="batchQuery" ref="batchForm" size="small" :inline="true">
          <el-form-item label="上报类型">
            <el-select v-model="batchQuery.reportType" placeholder="全部" clearable>
              <el-option
                v-for="dict in dict.type.sys_status_report_type"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="上报年度">
            <el-select v-model="batchQuery.reportYear" placeholder="全部" clearable>
              <el-option v-for="year in yearOptions" :key="year" :label="year + ' 年'" :value="year" />
            </el-select>
          </el-form-item>
          <el-form-item label="批次状态">
            <el-select v-model="batchQuery.batchStatus" placeholder="全部" clearable>
              <el-option
                v-for="dict in dict.type.sys_status_report_status"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="批次名称">
            <el-input v-model="batchQuery.reportName" placeholder="请输入批次名称" clearable @keyup.enter="handleBatchQuery" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" size="small" @click="handleBatchQuery">搜索</el-button>
            <el-button icon="Refresh" size="small" @click="resetBatchQuery">重置</el-button>
          </el-form-item>
        </el-form>

        <app-error-state v-if="batchError && !batchList.length" @retry="loadBatch" />
        <app-skeleton v-else :loading="batchLoading && !batchList.length" :rows="6">
        <el-table v-loading="batchLoading" :data="batchList" border size="small">
          <el-table-column label="批次号" prop="batchId" width="80" align="center" />
          <el-table-column label="上报类型" width="120" align="center">
            <template #default="scope">
              <dict-tag :options="dict.type.sys_status_report_type" :value="scope.row.reportType" />
            </template>
          </el-table-column>
          <el-table-column label="批次名称" prop="reportName" :show-overflow-tooltip="true" min-width="200" />
          <el-table-column label="年度" prop="reportYear" width="80" align="center" />
          <el-table-column label="上报范围" prop="scopeDeptName" width="150" :show-overflow-tooltip="true" />
          <el-table-column label="数据行数" prop="rowCount" width="90" align="center" />
          <el-table-column label="批次状态" width="90" align="center">
            <template #default="scope">
              <dict-tag :options="dict.type.sys_status_report_status" :value="scope.row.batchStatus" />
            </template>
          </el-table-column>
          <el-table-column label="生成时间" prop="genTime" width="150" align="center" />
          <el-table-column label="导出时间" prop="exportTime" width="150" align="center">
            <template #default="scope">{{ formatCell(scope.row.exportTime) }}</template>
          </el-table-column>
          <el-table-column label="上报时间" prop="submitTime" width="150" align="center">
            <template #default="scope">{{ formatCell(scope.row.submitTime) }}</template>
          </el-table-column>
          <el-table-column label="操作" align="center" width="260" class-name="small-padding fixed-width">
            <template #default="scope">
              <el-button
                size="small"
                link
                type="primary"
                icon="Download"
                :disabled="exportRunning"
                @click="handleExport(scope.row)"
                v-hasPermi="['system:statusReport:export']"
              >导出</el-button>
              <el-button
                v-if="scope.row.batchStatus !== '2' && scope.row.batchStatus !== '3'"
                size="small"
                link
                type="primary"
                icon="Promotion"
                @click="handleSubmit(scope.row)"
                v-hasPermi="['system:statusReport:generate']"
              >标记已上报</el-button>
              <el-button
                v-if="scope.row.batchStatus !== '2' && scope.row.batchStatus !== '3'"
                size="small"
                link
                type="primary"
                icon="Close"
                @click="handleCancel(scope.row)"
                v-hasPermi="['system:statusReport:remove']"
              >作废</el-button>
              <el-button
                v-if="scope.row.batchStatus !== '2'"
                size="small"
                link
                type="primary"
                icon="Delete"
                @click="handleDeleteBatch(scope.row)"
                v-hasPermi="['system:statusReport:remove']"
              >删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <app-empty v-if="!batchLoading && !batchList.length" description="暂无上报批次，可在「数据预览与生成」页签生成上报批次" />
        </app-skeleton>
        <pagination
          v-show="batchTotal > 0"
          v-model:page="batchQuery.pageNum"
          v-model:limit="batchQuery.pageSize"
          :total="batchTotal"
          @pagination="loadBatch"
        />
      </el-tab-pane>

      <!-- ==================== 字段映射 ==================== -->
      <el-tab-pane label="标准字段映射" name="field">
        <el-form size="small" :inline="true">
          <el-form-item label="上报类型">
            <el-select v-model="fieldQueryType" placeholder="请选择上报类型" @change="loadFieldTable">
              <el-option
                v-for="dict in dict.type.sys_status_report_type"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
        </el-form>
        <el-table v-loading="fieldTableLoading" :data="fieldTableList" border size="small">
          <el-table-column label="序号" prop="orderNum" width="60" align="center" />
          <el-table-column label="标准字段代码" prop="stdCode" width="130" align="center" />
          <el-table-column label="标准字段名称" prop="stdName" width="150" :show-overflow-tooltip="true" />
          <el-table-column label="数据类型" prop="dataType" width="90" align="center">
            <template #default="scope">
              <el-tag size="small" type="info">{{ dataTypeLabel(scope.row.dataType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="必填" prop="required" width="70" align="center">
            <template #default="scope">
              <el-tag v-if="scope.row.required === '1'" size="small" type="danger">必填</el-tag>
              <span v-else>否</span>
            </template>
          </el-table-column>
          <el-table-column label="数据来源" prop="sourceExpr" min-width="200" :show-overflow-tooltip="true" />
          <el-table-column label="值域转换规则" prop="convertRule" min-width="260" :show-overflow-tooltip="true" />
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <app-batch-progress
      v-model="exportProgressOpen"
      title="报盘异步导出"
      :running="exportRunning"
      :indeterminate="exportRunning && !exportTotal"
      :total="exportTotal"
      :done="exportDone"
      :success="exportSucceeded ? exportTotal : 0"
      :failed="exportTaskId && !exportRunning && !exportSucceeded ? 1 : 0"
      :tip-text="exportProgressTip"
      @cancel="handleExportBackground"
      @closed="handleExportProgressClosed">
      <template #detail>
        <p v-if="exportResultMessage" style="margin:12px 0 0;color:var(--dt-text-secondary);font-size:13px;line-height:1.6;word-break:break-word;">{{ exportResultMessage }}</p>
        <el-button v-if="exportTaskId && !exportRunning && !exportSucceeded" type="primary" size="small" style="margin-top:12px;" @click="resumeExportTask">重试查询</el-button>
        <el-button v-if="exportSucceeded" type="success" size="small" style="margin-top:12px;" @click="downloadExportFile">下载报盘</el-button>
      </template>
    </app-batch-progress>
  </div>
</template>

<script>
// Vue2→Vue3 迁移：slot-scope → #default；<template slot="empty"> → <template #empty>；
// pagination .sync → v-model:page/limit；el-icon-* → 图标组件名；type="text" → link + type="primary"；
// size mini → small；@keyup.enter.native → @keyup.enter；
// el-tabs tab-click 回调参数 element-plus 中取 tab.paneName（原 tab.name）。
// 状态上报（教育部报盘）数据预览/批次/字段映射业务逻辑不变。
import { saveAs } from 'file-saver'
import { listReportFields, getDeptOptions, previewReportData, listReportBatch, generateReport, exportReportAsync, submitReport, cancelReport, delReportBatch } from '@/api/system/statusReport'
import { getOfficeTask, downloadOfficeTask } from '@/api/common/officeTask'

export default {
  name: 'StatusReport',
  dicts: ['sys_status_report_type', 'sys_status_report_status'],
  data() {
    const nowYear = new Date().getFullYear()
    return {
      activeTab: 'preview',
      // 年度候选：近 6 年
      yearOptions: Array.from({ length: 6 }, (v, i) => String(nowYear - i)),
      deptOptions: [],
      // 预览
      previewLoading: false,
      previewRows: [],
      previewTotal: 0,
      previewQuery: {
        pageNum: 1,
        pageSize: 10,
        reportType: '01',
        reportYear: String(nowYear),
        deptId: undefined
      },
      // 字段映射（驱动预览列，跟随上报类型）
      fieldLoading: false,
      fieldList: [],
      // 字段映射页签独立数据，避免与预览列互相干扰
      fieldTableLoading: false,
      fieldTableList: [],
      fieldQueryType: '01',
      // 批次
      batchLoading: false,
      // U3 加载失败态
      batchError: false,
      batchList: [],
      batchTotal: 0,
      batchQuery: {
        pageNum: 1,
        pageSize: 10,
        reportType: undefined,
        reportYear: undefined,
        batchStatus: undefined,
        reportName: undefined
      },
      // 报盘异步导出
      exportTaskId: null,
      exportTimer: null,
      exportPollFailures: 0,
      exportProgressOpen: false,
      exportRunning: false,
      exportSucceeded: false,
      exportFileName: '',
      exportTotal: 0,
      exportDone: 0,
      exportProgressTip: '正在生成报盘文件…',
      exportResultMessage: ''
    }
  },
  computed: {
    currentTypeName() {
      const list = (this.dict.type.sys_status_report_type || []).filter(d => d.value === this.previewQuery.reportType)
      return list.length ? list[0].label : '上报数据'
    },
    /** 预览列由标准字段映射驱动，保证页面口径与上报口径一致 */
    previewColumns() {
      return this.fieldList.map(f => ({
        prop: String(f.stdCode || '').toLowerCase(),
        label: f.stdName + '（' + f.stdCode + '）'
      }))
    }
  },
  created() {
    this.loadDeptOptions()
    this.loadFields()
    this.loadPreview()
    this.loadFieldTable()
  },
  beforeUnmount() {
    this.stopExportPolling()
  },
  methods: {
    handleTabClick(tab) {
      if (tab.paneName === 'batch') {
        this.loadBatch()
      }
    },
    loadDeptOptions() {
      getDeptOptions().then(res => {
        this.deptOptions = res.data || []
      })
    },
    handleTypeChange() {
      this.previewQuery.pageNum = 1
      this.fieldQueryType = this.previewQuery.reportType
      this.loadFields()
      this.loadFieldTable()
      this.loadPreview()
    },
    /** 加载标准字段映射（同时驱动预览列） */
    loadFields() {
      this.fieldLoading = true
      return listReportFields(this.fieldQueryType).then(res => {
        this.fieldList = res.data || []
      }).finally(() => {
        this.fieldLoading = false
      })
    },
    /** 字段映射页签列表 */
    loadFieldTable() {
      this.fieldTableLoading = true
      listReportFields(this.fieldQueryType).then(res => {
        this.fieldTableList = res.data || []
      }).finally(() => {
        this.fieldTableLoading = false
      })
    },
    loadPreview() {
      if (!this.previewQuery.reportType) {
        this.$modal.msgError('请先选择上报类型')
        return
      }
      this.previewLoading = true
      previewReportData(this.previewQuery).then(res => {
        this.previewRows = res.rows || []
        this.previewTotal = res.total || 0
      }).finally(() => {
        this.previewLoading = false
      })
    },
    handlePreview() {
      this.previewQuery.pageNum = 1
      this.loadPreview()
    },
    /** 一键生成上报批次 */
    handleGenerate() {
      if (!this.previewQuery.reportType) {
        this.$modal.msgError('请先选择上报类型')
        return
      }
      const tip = '将按「' + this.currentTypeName + ' / ' + (this.previewQuery.reportYear || '全部年度') + ' / '
        + (this.deptNameOf(this.previewQuery.deptId) || '全校') + '」抽取 ' + this.previewTotal + ' 条数据生成上报批次，是否继续？'
      this.$modal.confirm(tip).then(() => {
        return generateReport({
          reportType: this.previewQuery.reportType,
          reportYear: this.previewQuery.reportYear,
          scopeDeptId: this.previewQuery.deptId,
          scopeDeptName: this.deptNameOf(this.previewQuery.deptId)
        })
      }).then(res => {
        const batch = res.data || {}
        this.$modal.msgSuccess('批次「' + (batch.reportName || '') + '」生成成功，共 ' + (batch.rowCount || 0) + ' 条')
        this.activeTab = 'batch'
        this.batchQuery.pageNum = 1
        this.loadBatch()
      }).catch(() => {})
    },
    deptNameOf(deptId) {
      if (!deptId) return ''
      const hit = this.deptOptions.filter(d => d.deptId === deptId)
      return hit.length ? hit[0].deptName : ''
    },
    /** 未生成批次时按当前条件直接异步导出 */
    handleDirectExport() {
      if (!this.previewQuery.reportType) {
        this.$modal.msgError('请先选择上报类型')
        return
      }
      this.submitExport({
        reportType: this.previewQuery.reportType,
        reportYear: this.previewQuery.reportYear,
        deptId: this.previewQuery.deptId
      })
    },
    handleExport(row) {
      this.submitExport({ batchId: row.batchId })
    },
    submitExport(request) {
      if (this.exportRunning) return
      this.stopExportPolling()
      this.exportRunning = true
      exportReportAsync(request).then(res => {
        const task = res.data || {}
        if (task.taskId == null) {
          this.exportRunning = false
          this.$modal.msgError('报盘导出任务提交失败')
          return
        }
        this.exportTaskId = task.taskId
        this.exportPollFailures = 0
        this.exportSucceeded = false
        this.exportFileName = ''
        this.exportTotal = 0
        this.exportDone = 0
        this.exportProgressTip = '正在查询数据并生成报盘文件…'
        this.exportResultMessage = ''
        this.exportProgressOpen = true
        this.pollExportTask()
      }).catch(() => {
        this.exportRunning = false
      })
    },
    openExportProgress() {
      if (this.exportTaskId == null) return
      if (this.exportSucceeded) {
        this.exportProgressOpen = true
        return
      }
      if (this.exportRunning) {
        this.exportProgressOpen = true
        return
      }
      this.resumeExportTask()
    },
    handleExportBackground() {
      this.exportProgressOpen = false
    },
    handleExportProgressClosed() {
      if (this.activeTab === 'batch') this.loadBatch()
    },
    resumeExportTask() {
      if (this.exportTaskId == null) return
      this.stopExportPolling()
      this.exportPollFailures = 0
      this.exportRunning = true
      this.exportSucceeded = false
      this.exportProgressOpen = true
      this.exportResultMessage = ''
      this.exportProgressTip = '正在重新查询任务状态…'
      this.pollExportTask()
    },
    pollExportTask() {
      const taskId = this.exportTaskId
      if (taskId == null) return
      getOfficeTask(taskId).then(res => {
        if (this.exportTaskId !== taskId) return
        const task = res.data || {}
        const terminal = task.terminal === true || task.taskStatus === '2' || task.taskStatus === '3'
        this.exportTotal = Number(task.totalCount) || 0
        this.exportDone = Number(task.processedCount) || 0
        this.exportRunning = !terminal
        this.exportProgressTip = this.exportTotal > 0
          ? `已生成 ${this.exportDone}/${this.exportTotal} 行`
          : '正在查询数据并生成报盘文件…'
        this.exportPollFailures = 0
        if (!terminal) {
          this.exportTimer = setTimeout(() => this.pollExportTask(), 1000)
          return
        }
        const payload = this.parseExportResult(task.resultJson)
        this.exportFileName = task.resultFileName || '报盘.xlsx'
        this.exportResultMessage = payload.message || task.errorMsg || (task.taskStatus === '2' ? '报盘导出完成' : '报盘导出失败')
        if (task.taskStatus === '2') {
          this.exportSucceeded = true
          this.exportProgressTip = '报盘已生成，可下载文件'
          this.downloadExportFile()
          this.$modal.msgSuccess(this.exportResultMessage)
        } else {
          this.exportSucceeded = false
          this.exportProgressTip = '报盘导出失败'
          this.$modal.msgError(task.errorMsg || '报盘导出失败，请查看任务详情')
        }
        this.stopExportPolling()
        if (this.activeTab === 'batch') this.loadBatch()
      }).catch(() => {
        if (this.exportTaskId !== taskId) return
        this.exportPollFailures += 1
        if (this.exportPollFailures < 3) {
          this.exportTimer = setTimeout(() => this.pollExportTask(), 2000)
          return
        }
        this.stopExportPolling()
        this.exportRunning = false
        this.exportSucceeded = false
        this.exportProgressOpen = true
        this.exportProgressTip = '任务状态查询失败'
        this.exportResultMessage = '暂时无法获取任务状态，后台任务可能仍在执行。请点击“重试查询”继续查看。'
      })
    },
    downloadExportFile() {
      if (!this.exportTaskId || !this.exportSucceeded) return
      downloadOfficeTask(this.exportTaskId).then(res => {
        const blob = res.data instanceof Blob ? res.data : new Blob([res.data], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
        saveAs(blob, this.exportFileName || '报盘.xlsx')
      }).catch(() => {})
    },
    parseExportResult(json) {
      if (!json) return {}
      try { return JSON.parse(json) } catch (e) { return {} }
    },
    stopExportPolling() {
      if (this.exportTimer) clearTimeout(this.exportTimer)
      this.exportTimer = null
    },
    loadBatch() {
      this.batchLoading = true
      this.batchError = false
      listReportBatch(this.batchQuery).then(res => {
        this.batchList = res.rows || []
        this.batchTotal = res.total || 0
      }).catch(() => {
        this.batchError = true
      }).finally(() => {
        this.batchLoading = false
      })
    },
    handleBatchQuery() {
      this.batchQuery.pageNum = 1
      this.loadBatch()
    },
    resetBatchQuery() {
      this.batchQuery = {
        pageNum: 1,
        pageSize: this.batchQuery.pageSize,
        reportType: undefined,
        reportYear: undefined,
        batchStatus: undefined,
        reportName: undefined
      }
      this.loadBatch()
    },
    handleSubmit(row) {
      this.$modal.confirm('确认批次「' + row.reportName + '」已向上级平台完成上报？标记后将不可作废或删除。').then(() => {
        return submitReport(row.batchId)
      }).then(() => {
        this.$modal.msgSuccess('已标记为上报完成')
        this.loadBatch()
      }).catch(() => {})
    },
    handleCancel(row) {
      this.$modal.confirm('确认作废批次「' + row.reportName + '」？作废后仅可留痕查看。').then(() => {
        return cancelReport(row.batchId)
      }).then(() => {
        this.$modal.msgSuccess('批次已作废')
        this.loadBatch()
      }).catch(() => {})
    },
    handleDeleteBatch(row) {
      this.$modal.confirm('确认删除批次「' + row.reportName + '」的留痕记录？').then(() => {
        return delReportBatch(row.batchId)
      }).then(() => {
        this.$modal.msgSuccess('删除成功')
        this.loadBatch()
      }).catch(() => {})
    },
    dataTypeLabel(type) {
      const map = { S: '字符', N: '数值', D: '日期' }
      return map[type] || type || '-'
    },
    formatCell(value) {
      if (value === null || value === undefined || value === '') return '-'
      return value
    }
  }
}
</script>
