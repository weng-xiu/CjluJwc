<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学期" prop="semesterId">
        <el-select v-model="queryParams.semesterId" placeholder="请选择学期" clearable filterable>
          <el-option v-for="item in semesterOptions" :key="item.semesterId" :label="item.semesterName" :value="item.semesterId" />
        </el-select>
      </el-form-item>
      <el-form-item label="课程" prop="courseId">
        <remote-select v-model="queryParams.courseId" :api="apiListCourseLib" search-key="courseName" value-key="courseId" :formatter="fmtCourse" placeholder="输入课程名搜索" />
      </el-form-item>
      <el-form-item label="教师" prop="teacherId">
        <remote-select v-model="queryParams.teacherId" :api="apiListTeacher" search-key="teacherName" value-key="teacherId" :formatter="fmtTeacher" placeholder="输入教师名搜索" />
      </el-form-item>
      <el-form-item label="开课状态" prop="offeringStatus">
        <el-select v-model="queryParams.offeringStatus" placeholder="请选择开课状态" clearable>
          <el-option v-for="dict in dict.type.tpm_offering_status" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['tpm:offering:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['tpm:offering:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['tpm:offering:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['tpm:offering:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="el-icon-magic-stick" size="mini" @click="handleBatchGenerate" v-hasPermi="['tpm:offering:add']">批量生成</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-skeleton :loading="loading && !offeringList.length" :rows="6" header :columns="[55, '8%', '16%', 90, 100, 80, 80, 90, 80, 140, 180]">
    <el-table v-loading="loading" :data="offeringList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学期" align="center" prop="semesterName" :show-overflow-tooltip="true" />
      <el-table-column label="课程" align="center" prop="courseName" min-width="140" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          {{ scope.row.courseName }}<span v-if="scope.row.courseCode" style="color:var(--dt-text-secondary)">（{{ scope.row.courseCode }}）</span>
        </template>
      </el-table-column>
      <el-table-column label="教师" align="center" prop="teacherName" width="100" />
      <el-table-column label="校区" align="center" prop="campusName" width="120" />
      <el-table-column label="教学班数" align="center" prop="classCount" width="90" />
      <el-table-column label="容量上限" align="center" prop="maxStudents" width="90" />
      <el-table-column label="开课状态" align="center" prop="offeringStatus" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.tpm_offering_status" :value="scope.row.offeringStatus" />
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="80"><template slot-scope="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160">
        <template slot-scope="scope"><span>{{ parseTime(scope.row.createTime) }}</span></template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="240">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['tpm:offering:edit']">修改</el-button>
          <el-button v-if="scope.row.offeringStatus !== '1'" size="mini" type="text" icon="el-icon-check" @click="handleConfirm(scope.row)" v-hasPermi="['tpm:offering:edit']">确认开课</el-button>
          <el-button v-if="scope.row.offeringStatus !== '2'" size="mini" type="text" icon="el-icon-close" @click="handleCancel(scope.row)" v-hasPermi="['tpm:offering:edit']">取消开课</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['tpm:offering:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !offeringList.length" description="暂无开课计划，可新增或使用「批量生成」按培养方案生成" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="学期" prop="semesterId">
              <el-select v-model="form.semesterId" placeholder="请选择学期" filterable clearable style="width:100%">
                <el-option v-for="item in semesterOptions" :key="item.semesterId" :label="item.semesterName" :value="item.semesterId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程" prop="courseId">
              <remote-select v-model="form.courseId" :api="apiListCourseLib" search-key="courseName" value-key="courseId" :formatter="fmtCourse" :initial-option="courseInitial" placeholder="输入课程名搜索" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="教师" prop="teacherId">
              <remote-select v-model="form.teacherId" :api="apiListTeacher" search-key="teacherName" value-key="teacherId" :formatter="fmtTeacher" :initial-option="teacherInitial" placeholder="输入教师名搜索" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="校区" prop="campusId">
              <el-select v-model="form.campusId" placeholder="请选择校区" filterable clearable style="width:100%">
                <el-option v-for="item in campusOptions" :key="item.campusId" :label="item.campusName" :value="item.campusId" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="教学班数" prop="classCount"><el-input-number v-model="form.classCount" :min="1" :max="500" controls-position="right" style="width:100%" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="容量上限" prop="maxStudents"><el-input-number v-model="form.maxStudents" :min="1" :max="1000" controls-position="right" style="width:100%" /></el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="弹性扩容"><el-switch aria-label="是否弹性扩容" v-model="form.elasticEnabled" active-value="1" inactive-value="0"/></el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item v-if="form.elasticEnabled === '1'" label="扩容上限" prop="elasticMax"><el-input-number v-model="form.elasticMax" :min="0" :max="2000" controls-position="right" placeholder="为空取默认上限" style="width:100%" /></el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item v-if="form.elasticEnabled === '1'" label="单次步长" prop="elasticStep"><el-input-number v-model="form.elasticStep" :min="1" :max="100" controls-position="right" placeholder="默认5" style="width:100%" /></el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="开课状态" prop="offeringStatus">
          <el-radio-group v-model="form.offeringStatus">
            <el-radio v-for="dict in dict.type.tpm_offering_status" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>
    <!-- T4：按培养方案批量生成开课 -->
    <el-dialog title="批量生成开课计划" :visible.sync="batchOpen" width="620px" append-to-body :before-close="done => guardedSlotBeforeClose('batch', done, '生成参数已修改但尚未提交，确定要关闭吗？')">
      <el-form ref="batchForm" :model="batchForm" :rules="batchRules" label-width="120px">
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="培养方案" prop="planId"><el-select v-model="batchForm.planId" placeholder="请选择培养方案" filterable clearable style="width:100%"><el-option v-for="item in planOptions" :key="item.planId" :label="item.planName + (item.planYear ? '（' + item.planYear + '）' : '')" :value="item.planId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="学期" prop="semesterId"><el-select v-model="batchForm.semesterId" placeholder="请选择学期" filterable clearable style="width:100%"><el-option v-for="item in semesterOptions" :key="item.semesterId" :label="item.semesterName" :value="item.semesterId" /></el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="修读学期序号"><el-input-number v-model="batchForm.semesterOrder" :min="1" :max="12" controls-position="right" placeholder="为空则全部" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="校区"><el-select v-model="batchForm.campusId" placeholder="请选择校区" filterable clearable style="width:100%"><el-option v-for="item in campusOptions" :key="item.campusId" :label="item.campusName" :value="item.campusId" /></el-select></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="教师预分配院系"><el-select v-model="batchForm.teacherDeptId" placeholder="为空则全部在职教师" filterable clearable style="width:100%"><el-option v-for="item in deptOptions" :key="item.deptId" :label="item.deptName" :value="item.deptId" /></el-select></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="默认容量"><el-input-number v-model="batchForm.defaultCapacity" :min="1" :max="1000" controls-position="right" placeholder="为空取系统默认" style="width:100%" /></el-form-item></el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="12"><el-form-item label="每门课班数"><el-input-number v-model="batchForm.classCount" :min="1" :max="50" controls-position="right" style="width:100%" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="跳过已存在"><el-switch aria-label="跳过已存在" v-model="batchForm.skipExisting" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <el-alert v-if="batchResult" :closable="false" type="success" class="mb8"
        :title="'扫描课程 ' + batchResult.scanned + ' 门，生成 ' + batchResult.generated + ' 条，跳过已存在 ' + batchResult.skippedExisting + ' 条，教师预分配 ' + batchResult.teacherAssigned + ' 条（教师池 ' + batchResult.teacherPoolSize + ' 人）'"/>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="batchLoading" @click="submitBatchGenerate">开始生成</el-button>
        <el-button @click="guardedSlotCancel('batch', cancelBatch, '生成参数已修改但尚未提交，确定要关闭吗？')">关 闭</el-button>
      </div>
    </el-dialog>

    <!-- U3/E3 批量操作反馈：批量生成开课进度与结果汇总 -->
    <app-batch-progress
      :visible.sync="batchProgressOpen"
      title="批量生成开课计划"
      :running="batchRunning"
      :indeterminate="batchRunning"
      :total="batchTotal"
      :success="batchSuccess"
      :failed="batchFailed"
      tip-text="正在按培养方案扫描课程并生成开课计划，请勿关闭窗口…"
      @closed="getList">
      <template slot="detail" v-if="batchResult">
        <p style="text-align:center;color:var(--dt-text-secondary);font-size:13px">教师预分配 {{ batchResult.teacherAssigned }} 条（教师池 {{ batchResult.teacherPoolSize }} 人）</p>
      </template>
    </app-batch-progress>
  </div>
</template>
<script>
import { listOffering, getOffering, delOffering, addOffering, updateOffering, confirmOffering, cancelOffering, batchGenerateOffering } from "@/api/tpm/offering"
import { listSemester } from "@/api/brm/semester"
import { listCourseLib } from "@/api/tpm/courseLib"
import { listTeacher } from "@/api/brm/teacher"
import { listCampus } from "@/api/brm/campus"
import { listPlan } from "@/api/tpm/plan"
import { listDept } from "@/api/brm/dept"
import RemoteSelect from "@/components/RemoteSelect"
import dialogGuard from "@/utils/dialogGuard"
import { reqChange } from "@/utils/validate"
export default {
  name: "Offering", dicts: ['sys_normal_disable', 'tpm_offering_status'],
  components: { RemoteSelect },
  mixins: [dialogGuard],
  // 批量生成框绑 batchForm 与主框 form 无关：单独一个命名槽位
  guardSlots: { batch: ['batchForm'] },
  data() { return {
    loading: true, ids: [], single: true, multiple: true, showSearch: true, total: 0, offeringList: [], title: "", open: false,
    semesterOptions: [], campusOptions: [], apiListCourseLib: listCourseLib, apiListTeacher: listTeacher,
    planOptions: [], deptOptions: [],
    batchOpen: false, batchLoading: false, batchResult: null,
    // U3/E3 批量生成进度反馈
    batchProgressOpen: false, batchRunning: false, batchTotal: 0, batchSuccess: 0, batchFailed: 0,
    batchForm: { planId: null, semesterId: null, semesterOrder: null, campusId: null, teacherDeptId: null, defaultCapacity: null, classCount: 1, skipExisting: true },
    batchRules: { planId: [reqChange("培养方案")], semesterId: [reqChange("学期")] },
    queryParams: { pageNum: 1, pageSize: 10, semesterId: null, courseId: null, teacherId: null, offeringStatus: null, status: null },
    form: {}, rules: { semesterId: [reqChange("学期")], courseId: [reqChange("课程")] }
  } },
  computed: {
    courseInitial() { return this.form && this.form.courseId != null ? { value: this.form.courseId, label: this.fmtCourse(this.form) } : null },
    teacherInitial() { return this.form && this.form.teacherId != null ? { value: this.form.teacherId, label: this.fmtTeacher(this.form) } : null }
  },
  created() { this.getList(); this.loadOptions() },
  methods: {
    fmtCourse(row) { return (row.courseName || '') + (row.courseCode ? '（' + row.courseCode + '）' : '') },
    fmtTeacher(row) { return (row.teacherName || '') + (row.teacherCode ? '（' + row.teacherCode + '）' : '') },
    loadOptions() {
      listSemester({ pageNum: 1, pageSize: 1000 }).then(res => { this.semesterOptions = res.rows || [] })
      listCampus({ pageNum: 1, pageSize: 1000 }).then(res => { this.campusOptions = res.rows || [] })
      listPlan({ pageNum: 1, pageSize: 1000 }).then(res => { this.planOptions = res.rows || [] })
      listDept().then(res => { this.deptOptions = res.data || [] })
    },
    getList() { this.loading = true; listOffering(this.queryParams).then(response => { this.offeringList = response.rows; this.total = response.total; this.loading = false }).catch(() => { this.loading = false }) },
    cancel() { this.open = false; this.reset() },
    reset() { this.form = { offeringId: null, semesterId: null, courseId: null, teacherId: null, campusId: null, classCount: 1, maxStudents: 30, elasticEnabled: "0", elasticMax: null, elasticStep: null, offeringStatus: "0", status: "0" }; this.resetForm("form") },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm("queryForm"); this.handleQuery() },
    handleSelectionChange(selection) { this.ids = selection.map(item => item.offeringId); this.single = selection.length !== 1; this.multiple = !selection.length },
    handleAdd() { this.reset(); this.open = true; this.title = "添加开课计划"; this.captureDialogSnapshot() },
    handleUpdate(row) { this.reset(); const offeringId = row.offeringId || this.ids; const src = row.offeringId ? row : (this.offeringList.find(o => String(o.offeringId) === String(this.ids)) || {}); getOffering(offeringId).then(response => { this.form = response.data; this.form.courseName = this.form.courseName || src.courseName; this.form.courseCode = this.form.courseCode || src.courseCode; this.form.teacherName = this.form.teacherName || src.teacherName; this.form.teacherCode = this.form.teacherCode || src.teacherCode; this.open = true; this.title = "修改开课计划"; this.captureDialogSnapshot() }) },
    submitForm() { this.$refs["form"].validate(valid => { if (valid) { if (this.form.offeringId != null) { updateOffering(this.form).then(response => { this.$modal.msgSuccess("修改成功"); this.open = false; this.getList() }) } else { addOffering(this.form).then(response => { this.$modal.msgSuccess("新增成功"); this.open = false; this.getList() }) } } }) },
    handleDelete(row) { const offeringIds = row.offeringId || this.ids; this.$modal.confirm('是否确认删除开课计划编号为"' + offeringIds + '"的数据项？').then(function() { return delOffering(offeringIds) }).then(() => { this.getList(); this.$modal.msgSuccess("删除成功") }).catch(() => {}) },
    handleConfirm(row) {
      this.$modal.confirm('是否确认开课编号为"' + row.offeringId + '"的开课计划？确认后状态将置为"已确认"。').then(() => confirmOffering(row.offeringId)).then(() => { this.getList(); this.$modal.msgSuccess("确认开课成功") }).catch(() => {})
    },
    handleCancel(row) {
      this.$modal.confirm('是否取消开课编号为"' + row.offeringId + '"的开课计划？取消后状态将置为"已取消"。').then(() => cancelOffering(row.offeringId)).then(() => { this.getList(); this.$modal.msgSuccess("取消开课成功") }).catch(() => {})
    },
    handleExport() { this.download('tpm/offering/export', { ...this.queryParams }, `offering_${new Date().getTime()}.xlsx`) },
    /** T4：打开批量生成对话框 */
    handleBatchGenerate() {
      this.batchResult = null;
      this.batchForm = { planId: null, semesterId: this.queryParams.semesterId, semesterOrder: null, campusId: null, teacherDeptId: null, defaultCapacity: null, classCount: 1, skipExisting: true };
      this.batchOpen = true;
      // 生成框的候选数据在 created 阶段就已就绪，打开即采集
      this.captureSlotSnapshot('batch');
    },
    cancelBatch() { this.batchOpen = false },
    /** T4：提交批量生成 */
    submitBatchGenerate() {
      this.$refs["batchForm"].validate(valid => {
        if (!valid) return;
        this.batchLoading = true;
        // U3/E3 批量反馈：同步扫描接口用不定模式进度层，结果回填汇总态
        this.batchRunning = true;
        this.batchTotal = 0; this.batchSuccess = 0; this.batchFailed = 0;
        this.batchProgressOpen = true;
        batchGenerateOffering(this.batchForm).then(response => {
          this.resetSlotSnapshot('batch');
          this.batchResult = response.data;
          this.batchOpen = false;
          if (this.batchForm.semesterId) { this.queryParams.semesterId = this.batchForm.semesterId; }
          // 后端契约：data 含 scanned/generated/skippedExisting 统计，转入结果汇总态
          const r = this.batchResult || {};
          this.batchTotal = Number(r.scanned) || 0;
          this.batchSuccess = Number(r.generated) || 0;
          this.batchFailed = Number(r.skippedExisting) || 0;
          this.batchRunning = false;
        }).catch(() => {
          // 失败提示由全局拦截器 toast，这里直接收起进度层
          this.batchRunning = false;
          this.batchProgressOpen = false;
        }).finally(() => { this.batchLoading = false; });
      });
    }
  }
}
</script>
