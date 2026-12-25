<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学生ID" prop="studentId"><el-input v-model="queryParams.studentId" placeholder="请输入学生ID" clearable/></el-form-item>
      <el-form-item label="异动类型" prop="changeType"><el-select v-model="queryParams.changeType" placeholder="请选择" clearable><el-option label="休学" value="0"/><el-option label="复学" value="1"/><el-option label="转学" value="2"/><el-option label="退学" value="3"/></el-select></el-form-item>
      <el-form-item label="审批状态" prop="approveStatus"><el-select v-model="queryParams.approveStatus" placeholder="请选择" clearable><el-option label="待审" value="0"/><el-option label="通过" value="1"/><el-option label="驳回" value="2"/><el-option label="已撤销" value="3"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['sam:statusChange:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['sam:statusChange:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['sam:statusChange:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['sam:statusChange:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
<!-- U3 加载失败态：接口异常时提供重试入口 -->
<app-error-state v-if="loadError && !list.length" @retry="getList" />
<app-skeleton v-else :loading="loading && !list.length" :rows="6">
    <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学生ID" align="center" prop="studentId" />
      <el-table-column label="异动类型" align="center" prop="changeType"><template #default="scope"><dict-tag :options="[{dictValue:'0',dictLabel:'休学'},{dictValue:'1',dictLabel:'复学'},{dictValue:'2',dictLabel:'转学'},{dictValue:'3',dictLabel:'退学'}]" :value="scope.row.changeType"/></template></el-table-column>
      <el-table-column label="异动日期" align="center" prop="changeDate" width="180"><template #default="scope"><span>{{ parseTime(scope.row.changeDate, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="审批状态" align="center" prop="approveStatus"><template #default="scope"><dict-tag :options="[{dictValue:'0',dictLabel:'待审',listClass:'warning'},{dictValue:'1',dictLabel:'通过',listClass:'success'},{dictValue:'2',dictLabel:'驳回',listClass:'danger'},{dictValue:'3',dictLabel:'已撤销',listClass:'info'}]" :value="scope.row.approveStatus"/></template></el-table-column>
      <el-table-column label="流程" align="center" width="90"><template #default="scope"><el-tag v-if="scope.row.procInstId" size="small" type="warning">审批中</el-tag><el-tag v-else size="small" type="info">未提交</el-tag></template></el-table-column>
      <el-table-column label="审批人" align="center" prop="approveBy" v-if="!$screen.isNarrow" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="240">
        <template #default="scope">
          <el-button v-if="!scope.row.procInstId && scope.row.approveStatus === '0'" size="small" link icon="Promotion" @click="handleSubmit(scope.row)" v-hasPermi="['sam:statusChange:edit']">提交审批</el-button>
          <el-button v-if="scope.row.procInstId && scope.row.approveStatus === '0'" size="small" link icon="Check" @click="handleApprove(scope.row)" v-hasPermi="['sam:statusChange:approve']">通过</el-button>
          <el-button v-if="scope.row.procInstId && scope.row.approveStatus === '0'" size="small" link icon="Close" @click="handleReject(scope.row)" v-hasPermi="['sam:statusChange:approve']">驳回</el-button>
          <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['sam:statusChange:edit']">修改</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['sam:statusChange:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !list.length" description="暂无学籍异动记录，可调整查询条件或点击「新增」发起异动申请" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="学生ID" prop="studentId"><el-input v-model="form.studentId" placeholder="请输入学生ID" /></el-form-item>
        <el-form-item label="异动类型" prop="changeType"><el-select v-model="form.changeType" placeholder="请选择"><el-option label="休学" value="0"/><el-option label="复学" value="1"/><el-option label="转学" value="2"/><el-option label="退学" value="3"/></el-select></el-form-item>
        <el-form-item label="异动日期" prop="changeDate"><el-date-picker clearable v-model="form.changeDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择" /></el-form-item>
        <el-form-item label="申请原因" prop="reason"><el-input v-model="form.reason" type="textarea" placeholder="请输入申请原因" /></el-form-item>
        <el-form-item label="申请人" prop="applicant"><el-input v-model="form.applicant" placeholder="请输入申请人" /></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>
    <!-- S5：审批意见对话框 -->
    <el-dialog :title="auditTitle" v-model="auditOpen" width="460px" append-to-body :before-close="done => guardedSlotBeforeClose('audit', done, '审批意见尚未提交，确定要关闭吗？')">
      <el-form label-width="80px">
        <el-form-item label="审批意见"><el-input v-model="auditComment" type="textarea" :rows="3" placeholder="请输入审批意见（可选）" /></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" :loading="auditLoading" @click="submitAudit">确 定</el-button><el-button @click="guardedSlotCancel('audit', cancelAudit, '审批意见尚未提交，确定要关闭吗？')">取 消</el-button></div>
      </template>
    </el-dialog>
  </div>
</template>
<script>
import { listStatusChange, getStatusChange, delStatusChange, addStatusChange, updateStatusChange, submitStatusChange, approveStatusChange, rejectStatusChange } from "@/api/sam/statusChange"
import { listTodoTask } from "@/api/oa/workflow"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req, reqChange } from "@/utils/validate"
export default {
  name: "StatusChange",
  mixins: [dialogGuard, crudPage],
  // 审批意见框绑的是裸标量 auditComment，不在主框 form 里，需单独命名槽位采集
  guardSlots: { audit: ['auditComment'] },
  crud: {
    api: { list: listStatusChange, get: getStatusChange, add: addStatusChange, update: updateStatusChange, del: delStatusChange },
    idKey: 'changeId',
    listKey: 'list',
    entity: '学籍异动',
    query: { studentId: null, changeType: null, approveStatus: null },
    form: () => ({ changeId: null, studentId: null, changeType: null, changeDate: null, originalStatus: null, newStatus: null, reason: null, applicant: null, approveStatus: "0", approveBy: null, approveTime: null, approveOpinion: null, status: "0" }),
    titles: { add: "添加学籍异动", edit: "修改学籍异动" },
    deleteConfirm: () => '是否确认删除？',
    exportUrl: 'sam/statusChange/export'
  },
  data() { return {
    auditOpen: false, auditLoading: false, auditTitle: "", auditComment: "", auditAction: "", auditRow: null,
    rules: { studentId: [req("学生ID")], changeType: [reqChange("异动类型")] } }
  },
  created() { this.getList() },
  methods: {
    /** S5：提交异动申请并启动流程 */
    handleSubmit(row) {
      this.$modal.confirm('是否提交该异动申请并启动多级审批流程？').then(() => submitStatusChange(row.changeId)).then(() => {
        this.$modal.msgSuccess("已提交，流程启动成功"); this.getList();
      }).catch(() => {});
    },
    /** S5：根据 procInstId 解析当前待办 taskId */
    resolveTaskId(procInstId) {
      return listTodoTask({ pageNum: 1, pageSize: 500 }).then(res => {
        const rows = res.rows || [];
        const hit = rows.find(t => t.processInstanceId === procInstId);
        return hit ? hit.taskId : null;
      });
    },
    handleApprove(row) { this.openAudit("通过", "approve", row); },
    handleReject(row) { this.openAudit("驳回", "reject", row); },
    openAudit(label, action, row) {
      this.auditTitle = "异动审批 - " + label; this.auditAction = action; this.auditRow = row; this.auditComment = ""; this.auditOpen = true;
      this.captureSlotSnapshot('audit');
    },
    cancelAudit() { this.auditOpen = false; },
    submitAudit() {
      const row = this.auditRow;
      this.auditLoading = true;
      this.resolveTaskId(row.procInstId).then(taskId => {
        if (!taskId) { this.$modal.msgError("未找到当前用户的待办任务，可能已流向下一审批人或非本人审批"); return; }
        const payload = { taskId: taskId, comment: this.auditComment || "" };
        const req = this.auditAction === "approve" ? approveStatusChange(row.changeId, payload) : rejectStatusChange(row.changeId, payload);
        return req.then(() => {
          this.$modal.msgSuccess(this.auditAction === "approve" ? "审批通过（如为末级将自动回写学籍状态）" : "已驳回");
          this.auditOpen = false; this.resetSlotSnapshot('audit'); this.getList();
        });
      }).catch(() => {}).finally(() => { this.auditLoading = false; });
    }
  }
}
</script>
