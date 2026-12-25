<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学号" prop="studentNo"><el-input v-model="queryParams.studentNo" placeholder="请输入学号" clearable style="width:160px" @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="姓名" prop="studentName"><el-input v-model="queryParams.studentName" placeholder="请输入姓名" clearable style="width:160px" @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="申请状态" prop="applyStatus">
        <el-select v-model="queryParams.applyStatus" placeholder="请选择" clearable style="width:140px">
          <el-option v-for="dict in dict.type.sam_cert_reissue_status" :key="dict.value" :label="dict.label" :value="dict.value"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['sam:certReissue:add']">新增申请</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['sam:certReissue:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['sam:certReissue:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !list.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !list.length" :rows="6">
    <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="学号" align="center" prop="studentNo" width="140"/>
      <el-table-column label="姓名" align="center" prop="studentName" width="100"/>
      <el-table-column label="原证书编号" align="center" prop="origCertNumber" :show-overflow-tooltip="true"/>
      <el-table-column label="原证书类型" align="center" prop="origCertType" width="100">
        <template #default="scope"><span>{{ certTypeFormat(scope.row.origCertType) }}</span></template>
      </el-table-column>
      <el-table-column label="补办原因" align="center" prop="reason" :show-overflow-tooltip="true"/>
      <el-table-column label="申请状态" align="center" prop="applyStatus" width="100">
        <template #default="scope"><dict-tag :options="dict.type.sam_cert_reissue_status" :value="scope.row.applyStatus"/></template>
      </el-table-column>
      <el-table-column label="补办证书编号" align="center" prop="newCertNumber" width="160" :show-overflow-tooltip="true"/>
      <el-table-column label="受理人" align="center" prop="auditBy" width="100"/>
      <el-table-column label="受理时间" align="center" prop="auditTime" width="160"/>
      <el-table-column label="操作" align="center" width="200" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button v-if="scope.row.applyStatus==='0'" size="small" link icon="Check" @click="handleApprove(scope.row)" v-hasPermi="['sam:certReissue:audit']">受理通过</el-button>
          <el-button v-if="scope.row.applyStatus==='0'" size="small" link icon="Close" @click="handleReject(scope.row)" v-hasPermi="['sam:certReissue:audit']">驳回</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['sam:certReissue:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !list.length" description="暂无证书补办申请，可调整查询条件或新增申请" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>

    <!-- 新增补办申请对话框 -->
    <el-dialog title="证书补办申请" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="学生ID" prop="studentId">
          <el-input v-model="form.studentId" placeholder="请输入学生ID后加载其证书" @change="loadCerts">
            <template #append>
              <el-button icon="Search" @click="loadCerts">加载证书</el-button>
            </template>
          </el-input>
        </el-form-item>
        <el-form-item label="原证书" prop="origCertId">
          <el-select v-model="form.origCertId" placeholder="请选择需补办的原证书" style="width:100%" :loading="certLoading">
            <el-option v-for="c in certOptions" :key="c.certId" :label="certTypeFormat(c.certType) + ' · ' + c.certNumber" :value="c.certId"/>
          </el-select>
        </el-form-item>
        <el-form-item label="补办原因" prop="reason">
          <el-input v-model="form.reason" type="textarea" :rows="3" placeholder="请填写补办原因（如遗失、损毁）"/>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>

    <!-- 受理意见对话框 -->
    <el-dialog :title="auditTitle" v-model="auditOpen" width="460px" append-to-body :before-close="done => guardedSlotBeforeClose('audit', done, '受理意见尚未提交，确定要关闭吗？')">
      <el-form label-width="90px">
        <el-form-item label="受理意见">
          <el-input v-model="auditOpinion" type="textarea" :rows="3" placeholder="请填写受理意见（可选）"/>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitAudit">确 定</el-button><el-button @click="guardedSlotCancel('audit', cancelAudit, '受理意见尚未提交，确定要关闭吗？')">取 消</el-button></div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
// Vue2→Vue3 迁移：el-icon-* → 图标组件名；slot-scope → #default；:visible.sync → v-model；
// .sync → v-model:xxx；slot="footer" → <template #footer>；el-input slot="append" → <template #append>；
// type="text" → link；size mini → small；@keyup.enter.native → @keyup.enter。业务逻辑与 Vue2 保持一致。
import { listCertReissue, certsOfStudent, submitCertReissue, approveCertReissue, rejectCertReissue, delCertReissue } from "@/api/sam/certReissue"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"

export default {
  name: "CertReissue",
  dicts: ['sam_cert_reissue_status'],
  mixins: [dialogGuard, crudPage],
  // 列表层只读收编：补办申请没有修改端点，新增申请与受理意见两个对话框仍由页面处理
  crud: {
    readOnly: true,
    api: { list: listCertReissue },
    idKey: 'applyId',
    listKey: 'list',
    entity: '证书补办申请',
    query: { studentNo: null, studentName: null, applyStatus: null },
    form: () => ({ studentId: null, origCertId: null, reason: null }),
    exportUrl: 'sam/certReissue/export',
    // 原证书下拉是页内状态、不在 form 里，重置表单时一并清掉
    afterReset() { this.certOptions = [] }
  },
  // 受理意见框绑的是裸标量 auditOpinion，不在主框 form 里，需单独命名槽位采集
  guardSlots: { audit: ['auditOpinion'] },
  data() {
    return {
      certLoading: false, certOptions: [],
      auditOpen: false, auditTitle: '', auditOpinion: '', auditAction: '', auditId: null,
      rules: {
        studentId: [req("学生ID")],
        origCertId: [{ required: true, message: "请选择原证书", trigger: "change" }],
        reason: [req("补办原因")]
      }
    }
  },
  created() { this.getList() },
  methods: {
    certTypeFormat(t) { return { '0': '毕业证书', '1': '学位证书', '2': '结业证书' }[t] || t },
    // 只读列表页不提供 mixin 的写入口，新增弹窗由页面自己打开
    handleAdd() { this.reset(); this.open = true; this.captureDialogSnapshot() },
    loadCerts() {
      if (!this.form.studentId) { this.$modal.msgError("请先输入学生ID"); return }
      this.certLoading = true; this.form.origCertId = null
      certsOfStudent(this.form.studentId).then(res => { this.certOptions = res.data || []; if (!this.certOptions.length) this.$modal.msgWarning("该学生暂无可补办的原始证书") }).finally(() => { this.certLoading = false })
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (!valid) return
        submitCertReissue(this.form).then(() => { this.$modal.msgSuccess("申请已提交"); this.open = false; this.getList() })
      })
    },
    handleApprove(row) { this.auditAction = 'approve'; this.auditId = row.applyId; this.auditTitle = '受理通过（将自动生成补办证书）'; this.auditOpinion = ''; this.auditOpen = true; this.captureSlotSnapshot('audit') },
    handleReject(row) { this.auditAction = 'reject'; this.auditId = row.applyId; this.auditTitle = '驳回申请'; this.auditOpinion = ''; this.auditOpen = true; this.captureSlotSnapshot('audit') },
    cancelAudit() { this.auditOpen = false; },
    submitAudit() {
      const payload = { applyId: this.auditId, auditOpinion: this.auditOpinion }
      const fn = this.auditAction === 'approve' ? approveCertReissue : rejectCertReissue
      fn(payload).then(() => { this.$modal.msgSuccess("操作成功"); this.auditOpen = false; this.resetSlotSnapshot('audit'); this.getList() })
    },
    // 删除接口按主键数组接收，行内删除也要包成数组交给后端
    handleDelete(row) {
      const applyIds = row.applyId ? [row.applyId] : this.ids
      this.$modal.confirm('是否确认删除选中的补办申请？').then(() => delCertReissue(applyIds)).then(() => { this.getList(); this.$modal.msgSuccess("删除成功") }).catch(() => {})
    }
  }
}
</script>
