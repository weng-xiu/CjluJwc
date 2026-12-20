<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学号" prop="studentNo"><el-input v-model="queryParams.studentNo" placeholder="请输入学号" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="姓名" prop="studentName"><el-input v-model="queryParams.studentName" placeholder="请输入姓名" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="学籍状态" prop="studentStatus"><el-select v-model="queryParams.studentStatus" placeholder="请选择学籍状态" clearable><el-option label="在读" value="0"/><el-option label="休学" value="1"/><el-option label="退学" value="2"/><el-option label="毕业" value="3"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['sam:student:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['sam:student:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['sam:student:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['sam:student:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="el-icon-upload2" size="mini" @click="handleImport" v-hasPermi="['sam:student:import']">导入</el-button></el-col>
      <el-col v-if="importTaskId" :span="1.5"><el-button type="info" plain icon="el-icon-refresh" size="mini" @click="openStudentImportProgress">导入进度</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-skeleton :loading="loading && !studentList.length" :rows="6" header :columns="[55, '12%', '10%', '8%', '12%', '12%', '12%', 180]">
    <el-table v-loading="loading" :data="studentList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学号" align="center" prop="studentNo" />
      <el-table-column label="姓名" align="center" prop="studentName" />
      <el-table-column label="性别" align="center" prop="gender"><template slot-scope="scope"><span>{{ scope.row.gender == '0' ? '男' : '女' }}</span></template></el-table-column>
      <el-table-column label="入学年份" align="center" prop="enrollmentYear" />
      <el-table-column label="学历层次" align="center" prop="educationLevel" />
      <el-table-column label="学籍状态" align="center" prop="studentStatus"><template slot-scope="scope"><dict-tag :options="[{dictValue:'0',dictLabel:'在读'},{dictValue:'1',dictLabel:'休学'},{dictValue:'2',dictLabel:'退学'},{dictValue:'3',dictLabel:'毕业'}]" :value="scope.row.studentStatus"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['sam:student:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['sam:student:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !studentList.length" description="暂无学籍数据，可调整查询条件或使用「导入」批量录入" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" :before-close="guardedBeforeClose" width="700px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="学号" prop="studentNo"><el-input v-model="form.studentNo" placeholder="请输入学号" /></el-form-item>
        <el-form-item label="姓名" prop="studentName"><el-input v-model="form.studentName" placeholder="请输入姓名" /></el-form-item>
        <el-form-item label="性别"><el-radio-group v-model="form.gender"><el-radio label="0">男</el-radio><el-radio label="1">女</el-radio></el-radio-group></el-form-item>
        <el-form-item label="出生日期" prop="birthDate"><el-date-picker clearable v-model="form.birthDate" type="date" value-format="yyyy-MM-dd" placeholder="请选择出生日期" /></el-form-item>
        <el-form-item label="身份证号" prop="idCard"><el-input v-model="form.idCard" placeholder="请输入身份证号" /></el-form-item>
        <el-form-item label="专业ID" prop="majorId"><el-input v-model="form.majorId" placeholder="请输入专业ID" /></el-form-item>
        <el-form-item label="院系ID" prop="deptId"><el-input v-model="form.deptId" placeholder="请输入院系ID" /></el-form-item>
        <el-form-item label="班级ID" prop="classId"><el-input v-model="form.classId" placeholder="请输入班级ID" /></el-form-item>
        <el-form-item label="入学年份" prop="enrollmentYear"><el-input v-model="form.enrollmentYear" placeholder="请输入入学年份" /></el-form-item>
        <el-form-item label="学历层次" prop="educationLevel"><el-input v-model="form.educationLevel" placeholder="请输入学历层次" /></el-form-item>
        <el-form-item label="学籍状态"><el-select v-model="form.studentStatus" placeholder="请选择"><el-option label="在读" value="0"/><el-option label="休学" value="1"/><el-option label="退学" value="2"/><el-option label="毕业" value="3"/></el-select></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>

    <!-- P7：学籍导入对话框 -->
    <excel-import-dialog
      ref="importStudentRef"
      title="学籍导入"
      action="/sam/student/importDataAsync"
      template-action="/sam/student/importTemplate"
      template-file-name="student_template"
      update-support-label="是否更新已存在的学籍（按学号匹配，已毕业学生不覆盖）"
      @success="handleImportSubmitted" />
    <app-batch-progress
      :visible.sync="batchProgressOpen"
      title="学籍异步导入"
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
        <el-button v-if="importTaskId && !batchRunning" type="primary" size="mini" style="margin-top:12px;" @click="resumeStudentImportTask">重试查询</el-button>
      </template>
    </app-batch-progress>
  </div>
</template>
<script>
import { listStudent, getStudent, delStudent, addStudent, updateStudent } from "@/api/sam/student"
import ExcelImportDialog from "@/components/ExcelImportDialog"
import { getOfficeTask } from "@/api/common/officeTask"
import dialogGuard from "@/utils/dialogGuard"
import { req } from "@/utils/validate"
export default {
  mixins: [dialogGuard],
  name: "Student", dicts: ['sys_normal_disable'],
  components: { ExcelImportDialog },
  data() { return { loading: true, ids: [], single: true, multiple: true, showSearch: true, total: 0, studentList: [], title: "", open: false,
    queryParams: { pageNum: 1, pageSize: 10, studentNo: null, studentName: null, studentStatus: null },
    form: {}, rules: { studentNo: [req("学号")], studentName: [req("姓名")] },
    batchProgressOpen: false, batchRunning: false, batchTotal: 0, batchDone: 0, batchSuccess: 0, batchFailed: 0,
    batchProgressTip: "正在处理，请勿关闭窗口…", batchResultMessage: "",
    importTaskId: null, importTimer: null, importPollFailures: 0 }
  },
  created() { this.getList() },
  beforeDestroy() { this.clearStudentImportPolling() },
  methods: {
    getList() { this.loading = true; listStudent(this.queryParams).then(response => { this.studentList = response.rows; this.total = response.total; this.loading = false }).catch(() => { this.loading = false }) },
    cancel() { this.open = false; this.reset() },
    reset() { this.form = { studentId: null, studentNo: null, studentName: null, gender: "0", birthDate: null, idCard: null, majorId: null, deptId: null, classId: null, enrollmentYear: null, educationLevel: null, studentStatus: "0", status: "0" }; this.resetForm("form") },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm("queryForm"); this.handleQuery() },
    handleSelectionChange(selection) { this.ids = selection.map(item => item.studentId); this.single = selection.length !== 1; this.multiple = !selection.length },
    handleAdd() { this.reset(); this.open = true; this.captureDialogSnapshot(); this.title = "添加学生学籍" },
    handleUpdate(row) { this.reset(); const studentId = row.studentId || this.ids; getStudent(studentId).then(response => { this.form = response.data; this.open = true; this.captureDialogSnapshot(); this.title = "修改学生学籍" }) },
    submitForm() { this.$refs["form"].validate(valid => { if (valid) { if (this.form.studentId != null) { updateStudent(this.form).then(response => { this.$modal.msgSuccess("修改成功"); this.open = false; this.getList() }) } else { addStudent(this.form).then(response => { this.$modal.msgSuccess("新增成功"); this.open = false; this.getList() }) } } }) },
    handleDelete(row) { const studentIds = row.studentId || this.ids; this.$modal.confirm('是否确认删除学籍编号为"' + studentIds + '"的数据项？').then(function() { return delStudent(studentIds) }).then(() => { this.getList(); this.$modal.msgSuccess("删除成功") }).catch(() => {}) },
    handleExport() { this.download('sam/student/export', { ...this.queryParams }, `student_${new Date().getTime()}.xlsx`) },
    /** P7：打开导入对话框 */
    handleImport() { this.$refs.importStudentRef.open() },
    /** 异步导入提交成功：打开进度层并轮询通用任务端点。 */
    handleImportSubmitted(response) {
      const task = response && response.data
      if (!task || task.taskId == null) { this.getList(); return }
      this.clearStudentImportPolling()
      this.importTaskId = task.taskId
      this.importPollFailures = 0
      this.batchTotal = 0; this.batchDone = 0; this.batchSuccess = 0; this.batchFailed = 0
      this.batchProgressTip = "正在解析并校验学籍文件…"
      this.batchResultMessage = ""
      this.batchRunning = true; this.batchProgressOpen = true
      this.pollStudentImportTask()
    },
    openStudentImportProgress() {
      if (this.importTaskId == null) return
      if (this.batchRunning) { this.batchProgressOpen = true; return }
      this.resumeStudentImportTask()
    },
    handleImportBackground() { this.batchProgressOpen = false },
    /** 网络查询连续失败后保留 taskId，允许用户原地重试。 */
    resumeStudentImportTask() {
      if (this.importTaskId == null) return
      this.stopStudentImportTimer()
      this.importPollFailures = 0
      this.batchRunning = true
      this.batchFailed = 0
      this.batchProgressOpen = true
      this.batchResultMessage = ""
      this.batchProgressTip = this.batchTotal > 0
        ? `已处理 ${this.batchDone}/${this.batchTotal} 条学籍`
        : '正在重新查询任务状态…'
      this.pollStudentImportTask()
    },
    pollStudentImportTask() {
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
          ? `已处理 ${this.batchDone}/${this.batchTotal} 条学籍`
          : '正在解析并校验学籍文件…'
        this.importPollFailures = 0
        if (!terminal) {
          this.importTimer = setTimeout(() => this.pollStudentImportTask(), 1000)
          return
        }
        const payload = this.parseStudentImportResult(task.resultJson)
        this.batchResultMessage = payload.message || task.errorMsg || (task.taskStatus === '2' ? '学籍导入完成' : '学籍导入失败')
        if (task.taskStatus === '2') {
          this.batchFailed = Number(payload.failed) || 0
          this.batchSuccess = (Number(payload.inserted) || 0) + (Number(payload.updated) || 0)
          if (this.batchFailed > 0) { this.$modal.msgWarning(this.batchResultMessage) }
          else { this.$modal.msgSuccess(this.batchResultMessage) }
        } else {
          this.batchSuccess = 0
          this.batchFailed = Math.max(1, this.batchTotal)
          this.$modal.msgError(task.errorMsg || '学籍导入失败，请查看任务详情')
        }
        this.clearStudentImportPolling()
        this.getList()
      }).catch(() => {
        if (this.importTaskId !== taskId) return
        this.importPollFailures += 1
        if (this.importPollFailures < 3) {
          this.importTimer = setTimeout(() => this.pollStudentImportTask(), 2000)
          return
        }
        this.stopStudentImportTimer()
        this.batchRunning = false
        this.batchSuccess = 0
        this.batchFailed = 1
        this.batchProgressOpen = true
        this.batchProgressTip = '任务状态查询失败'
        this.batchResultMessage = '暂时无法获取任务状态，后台任务可能仍在执行。请点击“重试查询”或稍后通过“导入进度”继续查看。'
      })
    },
    parseStudentImportResult(json) {
      if (!json) return {}
      try { return JSON.parse(json) } catch (e) { return {} }
    },
    stopStudentImportTimer() {
      if (this.importTimer) clearTimeout(this.importTimer)
      this.importTimer = null
    },
    clearStudentImportPolling() {
      this.stopStudentImportTimer()
      this.importTaskId = null
      this.importPollFailures = 0
    }
  }
}
</script>
