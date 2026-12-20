<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学生ID" prop="studentId"><el-input v-model="queryParams.studentId" placeholder="请输入学生ID" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="课程ID" prop="courseId"><el-input v-model="queryParams.courseId" placeholder="请输入课程ID" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="考试类型" prop="examType"><el-select v-model="queryParams.examType" placeholder="请选择考试类型" clearable><el-option v-for="dict in dict.type.aem_grade_exam_type" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item label="是否通过" prop="isPass"><el-select v-model="queryParams.isPass" placeholder="请选择是否通过" clearable><el-option v-for="dict in dict.type.aem_is_pass" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['aem:gradeRecord:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['aem:gradeRecord:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['aem:gradeRecord:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['aem:gradeRecord:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="el-icon-upload2" size="mini" @click="handleImport" v-hasPermi="['aem:gradeRecord:import']">导入</el-button></el-col>
      <el-col v-if="importTaskId" :span="1.5"><el-button type="info" plain icon="el-icon-refresh" size="mini" @click="openGradeImportProgress">导入进度</el-button></el-col>
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-s-promotion" size="mini" :disabled="multiple" @click="handleSubmit" v-hasPermi="['aem:gradeRecord:submit']">提交</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-lock" size="mini" :disabled="multiple" @click="handleAudit(true)" v-hasPermi="['aem:gradeRecord:audit']">审核锁定</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-refresh-left" size="mini" :disabled="multiple" @click="handleAudit(false)" v-hasPermi="['aem:gradeRecord:audit']">驳回</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-unlock" size="mini" :disabled="multiple" @click="handleUnlock" v-hasPermi="['aem:gradeRecord:unlock']">解锁</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-skeleton :loading="loading && !gradeRecordList.length" :rows="6" header :columns="[40, 55, '5%', '5%', '5%', '5%', '5%', '5%', '5%', '5%', '5%', '5%', '5%', '5%', 200]">
    <el-table ref="gradeRecordTable" v-loading="loading" :data="gradeRecordList" @selection-change="handleSelectionChange" :row-key="getRowKey" @expand-change="handleExpandChange">
      <el-table-column type="expand">
        <template slot-scope="props">
          <master-detail-panel
            :master-id="props.row.gradeId"
            foreign-key="gradeId"
            title="成绩复核"
            row-key="reviewId"
            :default-values="{ studentId: props.row.studentId, courseId: props.row.courseId }"
            :loader="loadReviews"
            :add-api="addGradeReview"
            :update-api="updateGradeReview"
            :delete-api="delGradeReview"
            :perms="{ add: ['aem:gradeReview:add'], edit: ['aem:gradeReview:edit'], remove: ['aem:gradeReview:remove'] }"
            :columns="reviewColumns"
          />
        </template>
      </el-table-column>
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学生ID" align="center" prop="studentId" />
      <el-table-column label="课程ID" align="center" prop="courseId" />
      <el-table-column label="学期ID" align="center" prop="semesterId" />
      <el-table-column label="考试类型" align="center" prop="examType"><template slot-scope="scope"><dict-tag :options="dict.type.aem_grade_exam_type" :value="scope.row.examType"/></template></el-table-column>
      <el-table-column label="平时成绩" align="center" prop="regularScore" />
      <el-table-column label="考试成绩" align="center" prop="examScore" />
      <el-table-column label="总成绩" align="center" prop="totalScore" />
      <el-table-column label="绩点" align="center" prop="gradePoint" />
      <el-table-column label="等级" align="center" prop="gradeLevel"><template slot-scope="scope"><dict-tag :options="dict.type.aem_grade_level" :value="scope.row.gradeLevel"/></template></el-table-column>
      <el-table-column label="是否通过" align="center" prop="isPass"><template slot-scope="scope"><dict-tag :options="dict.type.aem_is_pass" :value="scope.row.isPass"/></template></el-table-column>
      <el-table-column label="是否已复核" align="center" prop="isReviewed"><template slot-scope="scope"><dict-tag :options="dict.type.aem_is_reviewed" :value="scope.row.isReviewed"/></template></el-table-column>
      <el-table-column label="提交状态" align="center" prop="submitStatus"><template slot-scope="scope"><el-tag :type="submitStatusTag(scope.row.submitStatus)" size="mini">{{ submitStatusText(scope.row.submitStatus) }}</el-tag></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-view" @click="toggleExpand(scope.row)">明细</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['aem:gradeRecord:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['aem:gradeRecord:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !gradeRecordList.length" description="暂无考核评价数据，可调整筛选条件或先录入成绩/考试" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="650px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="学生ID" prop="studentId"><el-input v-model="form.studentId" placeholder="请输入学生ID" /></el-form-item>
        <el-form-item label="课程ID" prop="courseId"><el-input v-model="form.courseId" placeholder="请输入课程ID" /></el-form-item>
        <el-form-item label="学期ID" prop="semesterId"><el-input v-model="form.semesterId" placeholder="请输入学期ID" /></el-form-item>
        <el-form-item label="考试类型" prop="examType"><el-select v-model="form.examType" placeholder="请选择考试类型" style="width:100%"><el-option v-for="dict in dict.type.aem_grade_exam_type" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
        <el-form-item label="平时成绩" prop="regularScore"><el-input-number v-model="form.regularScore" placeholder="请输入平时成绩" :min="0" :max="100" :precision="1" style="width:100%" @change="autoCalcTotal" /></el-form-item>
        <el-form-item label="考试成绩" prop="examScore"><el-input-number v-model="form.examScore" placeholder="请输入考试成绩" :min="0" :max="100" :precision="1" style="width:100%" @change="autoCalcTotal" /></el-form-item>
        <el-form-item label="总成绩" prop="totalScore"><el-input-number v-model="form.totalScore" placeholder="请输入总成绩" :min="0" :max="100" :precision="1" style="width:100%" /></el-form-item>
        <el-form-item label="绩点" prop="gradePoint"><el-input-number v-model="form.gradePoint" placeholder="请输入绩点" :min="0" :max="5" :precision="1" style="width:100%" /></el-form-item>
        <el-form-item label="等级" prop="gradeLevel"><el-select v-model="form.gradeLevel" placeholder="请选择等级" style="width:100%"><el-option v-for="dict in dict.type.aem_grade_level" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
        <el-form-item label="是否通过" prop="isPass"><el-radio-group v-model="form.isPass"><el-radio v-for="dict in dict.type.aem_is_pass" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio></el-radio-group></el-form-item>
        <!-- S-6：复核结论由复核端点写入，入参已剥离，控件置灰仅作展示 -->
        <el-form-item label="是否已复核" prop="isReviewed"><el-radio-group v-model="form.isReviewed" disabled><el-radio v-for="dict in dict.type.aem_is_reviewed" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>

    <!-- 成绩导入对话框 -->
    <import-excel-dialog
      ref="importDialog"
      title="成绩导入"
      tip="仅允许导入 xls/xlsx 文件，总成绩留空时将按平时30%+考试70%自动计算。"
      :import-api="importGradeAsync"
      template-url="aem/gradeRecord/importTemplate"
      template-name="gradeRecord_template"
      :extra-data="{}"
      @success="handleImportSubmitted"/>

    <!-- U3/E3 批量操作反馈：批量提交/审核/解锁与异步导入进度 -->
    <app-batch-progress
      :visible.sync="batchProgressOpen"
      :title="batchProgressTitle"
      :running="batchRunning"
      :indeterminate="batchRunning && !batchTotal"
      :total="batchTotal"
      :done="batchDone"
      :success="batchSuccess"
      :failed="batchFailed"
      :tip-text="batchProgressTip"
      @cancel="handleImportBackground"
      @closed="getList">
      <template slot="detail">
        <p v-if="batchResultMessage" style="margin:12px 0 0;color:var(--dt-text-secondary);font-size:13px;line-height:1.6;word-break:break-word;">{{ batchResultMessage }}</p>
        <el-button v-if="importTaskId && !batchRunning" type="primary" size="mini" style="margin-top:12px;" @click="resumeGradeImportTask">重试查询</el-button>
      </template>
    </app-batch-progress>
  </div>
</template>
<script>
import { listGradeRecord, getGradeRecord, delGradeRecord, addGradeRecord, updateGradeRecord, submitGrade, auditGrade, unlockGrade, importGradeAsync } from "@/api/aem/gradeRecord"
import { getOfficeTask } from "@/api/common/officeTask"
import { listGradeReview, addGradeReview, updateGradeReview, delGradeReview } from "@/api/aem/gradeReview"
import MasterDetailPanel from "../components/MasterDetailPanel"
import ImportExcelDialog from "../components/ImportExcelDialog"
import dialogGuard from "@/utils/dialogGuard"
export default {
  name: "GradeRecord",
  components: { MasterDetailPanel, ImportExcelDialog },
  mixins: [dialogGuard],
  dicts: ['aem_grade_exam_type', 'aem_grade_level', 'aem_is_pass', 'aem_is_reviewed', 'aem_review_type', 'aem_approve_status'],
  data() { return { loading: true, ids: [], single: true, multiple: true, showSearch: true, total: 0, gradeRecordList: [], title: "", open: false,
    queryParams: { pageNum: 1, pageSize: 10, studentId: null, courseId: null, examType: null, isPass: null },
    form: {}, rules: {},
    // U3/E3 批量操作进度反馈（提交/审核/解锁共用一个进度层）
    batchProgressOpen: false, batchProgressTitle: "批量处理", batchRunning: false, batchTotal: 0, batchDone: 0, batchSuccess: 0, batchFailed: 0,
    batchProgressTip: "正在处理，请勿关闭窗口…", batchResultMessage: "",
    importTaskId: null, importTimer: null, importPollFailures: 0,
    reviewColumns: [
      { prop: 'originalScore', label: '原成绩', width: 100, type: 'number', min: 0, max: 100, precision: 1, required: true },
      { prop: 'newScore', label: '新成绩', width: 100, type: 'number', min: 0, max: 100, precision: 1, required: true },
      { prop: 'reviewType', label: '复核类型', width: 110, type: 'dict', dict: 'aem_review_type', defaultValue: '1' },
      { prop: 'reviewReason', label: '复核原因', required: true },
      { prop: 'approveStatus', label: '审批状态', width: 100, type: 'dict', dict: 'aem_approve_status', defaultValue: '0' },
      { prop: 'approveOpinion', label: '审批意见', editable: false }
    ]
  }},
  created() { this.getList() },
  beforeDestroy() { this.clearImportPolling() },
  methods: {
    // 注册为实例方法，模板才能把 API 作为 prop 传给子组件
    addGradeReview,
    updateGradeReview,
    delGradeReview,
    importGradeAsync,
    getList() { this.loading = true; listGradeRecord(this.queryParams).then(response => { this.gradeRecordList = response.rows; this.total = response.total; this.loading = false }).catch(() => { this.loading = false }) },
    getRowKey(row) { return row.gradeId },
    handleExpandChange() { /* 子表自加载 */ },
    toggleExpand(row) { this.$refs.gradeRecordTable && this.$refs.gradeRecordTable.toggleRowExpansion(row) },
    loadReviews(gradeId) {
      return listGradeReview({ gradeId, pageNum: 1, pageSize: 1000 }).then(res => res.rows)
    },
    cancel() { this.open = false; this.reset() },
    reset() { this.form = { gradeId: null, studentId: null, courseId: null, semesterId: null, examType: "0", regularScore: null, examScore: null, totalScore: null, gradePoint: null, gradeLevel: null, isPass: "1", isReviewed: "0" }; this.resetForm("form") },
    // 平时/考试成绩变化时自动按30/70计算总成绩
    autoCalcTotal() {
      const r = this.form.regularScore == null ? 0 : Number(this.form.regularScore)
      const e = this.form.examScore == null ? 0 : Number(this.form.examScore)
      if (this.form.regularScore != null || this.form.examScore != null) {
        this.$set(this.form, 'totalScore', Math.round((r * 0.3 + e * 0.7) * 100) / 100)
      }
    },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm("queryForm"); this.handleQuery() },
    handleSelectionChange(selection) { this.ids = selection.map(item => item.gradeId); this.single = selection.length !== 1; this.multiple = !selection.length },
    handleAdd() { this.reset(); this.open = true; this.title = "添加成绩记录"; this.captureDialogSnapshot() },
    handleUpdate(row) { this.reset(); const gradeId = row.gradeId || this.ids; getGradeRecord(gradeId).then(response => { this.form = response.data; this.open = true; this.title = "修改成绩记录"; this.captureDialogSnapshot() }) },
    submitForm() { this.$refs["form"].validate(valid => { if (valid) { if (this.form.gradeId != null) { updateGradeRecord(this.form).then(response => { this.$modal.msgSuccess("修改成功"); this.open = false; this.getList() }) } else { addGradeRecord(this.form).then(response => { this.$modal.msgSuccess("新增成功"); this.open = false; this.getList() }) } } }) },
    handleDelete(row) { const gradeIds = row.gradeId || this.ids; this.$modal.confirm('是否确认删除成绩记录编号为"' + gradeIds + '"的数据项？').then(function() { return delGradeRecord(gradeIds) }).then(() => { this.getList(); this.$modal.msgSuccess("删除成功") }).catch(() => {}) },
    handleExport() { this.download('aem/gradeRecord/export', { ...this.queryParams }, `gradeRecord_${new Date().getTime()}.xlsx`) },
    handleImport() { this.$refs.importDialog.open() },
    submitStatusText(s) { return { '0': '未提交', '1': '已提交待审', '2': '已锁定', '3': '已驳回' }[s || '0'] || '未提交' },
    submitStatusTag(s) { return { '0': 'info', '1': 'warning', '2': 'success', '3': 'danger' }[s || '0'] || 'info' },
    handleSubmit() {
      const gradeIds = this.ids;
      this.$modal.confirm('确认提交选中的 ' + gradeIds.length + ' 条成绩待审核？').then(() => {
        this.startBatchProgress("批量提交成绩", gradeIds.length)
        return submitGrade(gradeIds)
      }).then(() => { this.finishBatchProgress() }).catch(() => { this.failBatchProgress() });
    },
    handleAudit(approved) {
      const gradeIds = this.ids;
      const tip = approved ? '确认审核通过并锁定选中的 ' + gradeIds.length + ' 条成绩？锁定后仅可通过成绩复核流程修改。' : '确认驳回选中的 ' + gradeIds.length + ' 条成绩？';
      this.$modal.confirm(tip).then(() => {
        this.startBatchProgress(approved ? "批量审核通过" : "批量驳回成绩", gradeIds.length)
        return auditGrade(gradeIds, approved)
      }).then(() => { this.finishBatchProgress() }).catch(() => { this.failBatchProgress() });
    },
    handleUnlock() {
      const gradeIds = this.ids;
      this.$modal.confirm('确认解锁选中的 ' + gradeIds.length + ' 条已锁定成绩？解锁后转为驳回状态，需重新提交。').then(() => {
        this.startBatchProgress("批量解锁成绩", gradeIds.length)
        return unlockGrade(gradeIds)
      }).then(() => { this.finishBatchProgress() }).catch(() => { this.failBatchProgress() });
    },
    /** 异步导入提交成功：打开进度层并轮询通用任务端点。 */
    handleImportSubmitted(response) {
      const task = response && response.data
      if (!task || task.taskId == null) { this.getList(); return }
      this.clearImportPolling()
      this.importTaskId = task.taskId
      this.importPollFailures = 0
      this.startBatchProgress("成绩异步导入", 0)
      this.pollGradeImportTask()
    },
    /** 后台运行后重新打开当前任务进度；查询暂停时自动恢复轮询。 */
    openGradeImportProgress() {
      if (this.importTaskId == null) return
      if (this.batchRunning) {
        this.batchProgressOpen = true
        return
      }
      this.resumeGradeImportTask()
    },
    handleImportBackground() { this.batchProgressOpen = false },
    /** 网络查询连续失败后保留 taskId，允许用户原地重试。 */
    resumeGradeImportTask() {
      if (this.importTaskId == null) return
      this.stopImportPollingTimer()
      this.importPollFailures = 0
      this.batchRunning = true
      this.batchFailed = 0
      this.batchProgressOpen = true
      this.batchResultMessage = ""
      this.batchProgressTip = this.batchTotal > 0
        ? `已处理 ${this.batchDone}/${this.batchTotal} 条成绩`
        : '正在重新查询任务状态…'
      this.pollGradeImportTask()
    },
    pollGradeImportTask() {
      const taskId = this.importTaskId
      if (taskId == null) return
      getOfficeTask(taskId).then(response => {
        if (this.importTaskId !== taskId) return
        const task = response.data || {}
        const terminal = task.terminal === true || task.taskStatus === '2' || task.taskStatus === '3'
        this.batchTotal = Number(task.totalCount) || 0
        this.batchDone = Number(task.processedCount) || 0
        this.batchRunning = !terminal
        this.batchProgressTip = this.batchTotal > 0
          ? `已处理 ${this.batchDone}/${this.batchTotal} 条成绩`
          : '正在解析并校验成绩文件…'
        this.importPollFailures = 0
        if (!terminal) {
          this.importTimer = setTimeout(() => this.pollGradeImportTask(), 1000)
          return
        }
        const payload = this.parseImportResult(task.resultJson)
        this.batchResultMessage = payload.message || task.errorMsg || (task.taskStatus === '2' ? '成绩导入完成' : '成绩导入失败')
        if (task.taskStatus === '2') {
          this.batchSuccess = Number(payload.processed) || 0
          this.batchFailed = 0
          if ((Number(payload.skipped) || 0) > 0) { this.$modal.msgWarning(this.batchResultMessage) }
          else { this.$modal.msgSuccess(this.batchResultMessage) }
        } else {
          this.batchSuccess = 0
          this.batchFailed = Math.max(1, this.batchTotal)
          this.$modal.msgError(task.errorMsg || '成绩导入失败，请查看任务详情')
        }
        this.clearImportPolling()
        this.getList()
      }).catch(() => {
        if (this.importTaskId !== taskId) return
        this.importPollFailures += 1
        if (this.importPollFailures < 3) {
          this.importTimer = setTimeout(() => this.pollGradeImportTask(), 2000)
          return
        }
        this.stopImportPollingTimer()
        this.batchRunning = false
        this.batchSuccess = 0
        this.batchFailed = 1
        this.batchProgressOpen = true
        this.batchProgressTip = '任务状态查询失败'
        this.batchResultMessage = '暂时无法获取任务状态，后台任务可能仍在执行。请点击“重试查询”或稍后通过“导入进度”继续查看。'
      })
    },
    parseImportResult(json) {
      if (!json) return {}
      try { return JSON.parse(json) } catch (e) { return {} }
    },
    stopImportPollingTimer() {
      if (this.importTimer) clearTimeout(this.importTimer)
      this.importTimer = null
    },
    clearImportPolling() {
      this.stopImportPollingTimer()
      this.importTaskId = null
      this.importPollFailures = 0
    },
    /** U3/E3 批量反馈：开进度层（单请求同步接口用不定模式） */
    startBatchProgress(title, total) {
      this.batchProgressTitle = title
      this.batchTotal = total; this.batchDone = 0; this.batchSuccess = 0; this.batchFailed = 0
      this.batchProgressTip = "正在处理，请勿关闭窗口…"
      this.batchResultMessage = ""
      this.batchRunning = true; this.batchProgressOpen = true
    },
    /** U3/E3 批量反馈：全部成功计入汇总（后端要么全成要么抛错，failed 恒为 0） */
    finishBatchProgress() { this.batchDone = this.batchTotal; this.batchSuccess = this.batchTotal; this.batchRunning = false },
    /** U3/E3 批量反馈：取消确认或接口失败时收起进度层，失败提示由全局拦截器 toast */
    failBatchProgress() { this.batchRunning = false; this.batchProgressOpen = false }
  }
}
</script>
