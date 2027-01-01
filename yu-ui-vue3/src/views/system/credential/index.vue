<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="凭证类型" prop="bizType">
        <el-select v-model="queryParams.bizType" placeholder="凭证类型" clearable>
          <el-option v-for="dict in dict.type.sys_print_biz_type" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="凭证标题" prop="title">
        <el-input v-model="queryParams.title" placeholder="请输入凭证标题" clearable style="width: 200px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="凭证编号" prop="serialNo">
        <el-input v-model="queryParams.serialNo" placeholder="请输入凭证编号" clearable style="width: 200px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="接收人" prop="receiveName">
        <el-input v-model="queryParams.receiveName" placeholder="请输入接收人名称" clearable style="width: 160px" @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable>
          <el-option label="有效" value="0" />
          <el-option label="已作废" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Promotion" size="small" @click="openIssue" v-hasPermi="['system:credential:issue']">发放凭证</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="Finished" size="small" @click="openBatch" v-hasPermi="['system:credential:issue']">批量发放</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['system:credential:export']">导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="info" plain icon="Search" size="small" @click="openVerify">凭证验真</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <app-error-state v-if="loadError && !recordList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !recordList.length" :rows="6">
    <el-table v-loading="loading" :data="recordList">
      <el-table-column label="凭证ID" align="center" prop="recordId" width="70" />
      <el-table-column label="类型" align="center" prop="bizType" width="100">
        <template #default="scope">
          <dict-tag :options="dict.type.sys_print_biz_type" :value="scope.row.bizType" />
        </template>
      </el-table-column>
      <el-table-column label="标题" align="center" prop="title" :show-overflow-tooltip="true" />
      <el-table-column label="凭证编号" align="center" prop="serialNo" width="190" :show-overflow-tooltip="true" />
      <el-table-column label="验证码" align="center" prop="verifyCode" width="150" :show-overflow-tooltip="true" />
      <el-table-column label="接收人" align="center" prop="receiveName" width="100" />
      <el-table-column label="渠道" align="center" prop="issueChannel" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.issueChannel === '1' ? 'primary' : 'info'" size="small">{{ scope.row.issueChannel === '1' ? '门户' : '管理端' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发放人" align="center" prop="issueBy" width="100" />
      <el-table-column label="发放时间" align="center" prop="issueTime" width="150">
        <template #default="scope"><span>{{ parseTime(scope.row.issueTime) }}</span></template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template #default="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'danger'" size="small">{{ scope.row.status === '0' ? '有效' : '已作废' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="180" fixed="right">
        <template #default="scope">
          <el-button size="small" link type="primary" icon="Printer" @click="handlePrint(scope.row)" v-hasPermi="['system:credential:query']">打印</el-button>
          <el-button v-if="scope.row.status === '0'" size="small" link type="primary" icon="CircleClose" @click="handleRevoke(scope.row)" v-hasPermi="['system:credential:revoke']">作废</el-button>
        </template>
      </el-table-column>
    </el-table>
      <app-empty v-if="!loading && !recordList.length" description="暂无凭证发放记录，可调整查询条件或稍后再试" />
    </app-skeleton>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 单张发放对话框 -->
    <el-dialog :close-on-click-modal="false" title="发放电子凭证" v-model="issueOpen" width="560px" append-to-body :before-close="done => guardedSlotBeforeClose('issue', done)">
      <el-form ref="issueFormRef" :model="issueForm" :rules="issueRules" label-width="90px" size="small">
        <el-form-item label="凭证类型" prop="bizType">
          <el-select v-model="issueForm.bizType" placeholder="请选择凭证类型" style="width: 100%">
            <el-option v-for="dict in dict.type.sys_print_biz_type" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="业务主键" prop="bizId">
          <el-input v-model="issueForm.bizId" :placeholder="bizIdPlaceholder" />
          <div class="tip-text">{{ bizIdTip }}</div>
        </el-form-item>
        <el-form-item label="学期" prop="semesterId" v-if="['GRADE', 'SCHEDULE'].includes(issueForm.bizType)">
          <el-select v-model="issueForm.semesterId" placeholder="不限学期" clearable filterable style="width: 100%">
            <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button size="small" @click="handleIssuePreview" :loading="previewLoading">预览</el-button>
          <el-button type="primary" @click="handleIssue" :loading="issueLoading">发放并打印</el-button>
          <el-button @click="guardedSlotCancel('issue', () => issueOpen = false)">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 批量发放对话框 -->
    <el-dialog :close-on-click-modal="false" title="批量发放电子凭证" v-model="batchOpen" width="520px" append-to-body :before-close="done => guardedSlotBeforeClose('batch', done)">
      <el-form ref="batchFormRef" :model="batchForm" :rules="batchRules" label-width="90px" size="small">
        <el-form-item label="凭证类型" prop="bizType">
          <el-select v-model="batchForm.bizType" placeholder="请选择凭证类型" style="width: 100%">
            <el-option label="成绩证明单（按学期全体学生）" value="GRADE" />
            <el-option label="准考证（按考试全体考生）" value="EXAM_TICKET" />
          </el-select>
        </el-form-item>
        <el-form-item label="发放范围" prop="scopeId">
          <el-select v-if="batchForm.bizType === 'GRADE'" v-model="batchForm.scopeId" placeholder="请选择学期" filterable style="width: 100%">
            <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId" />
          </el-select>
          <el-select v-else v-model="batchForm.scopeId" placeholder="请选择考试" filterable style="width: 100%">
            <el-option v-for="e in examOptions" :key="e.examId" :label="e.examName" :value="e.examId" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="handleBatchIssue" :loading="batchLoading">开始发放</el-button>
          <el-button @click="guardedSlotCancel('batch', () => batchOpen = false)">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 凭证预览对话框 -->
    <el-dialog title="凭证预览" v-model="previewOpen" width="900px" append-to-body>
      <iframe :srcdoc="previewHtml" style="width: 100%; height: 560px; border: 1px solid var(--dt-border-color-light);"></iframe>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="previewOpen = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 凭证验真对话框 -->
    <el-dialog title="电子凭证验真" v-model="verifyOpen" width="520px" append-to-body>
      <el-form :model="verifyForm" label-width="90px" size="small">
        <el-form-item label="凭证编号"><el-input v-model="verifyForm.serialNo" placeholder="如 PG20260925..." /></el-form-item>
        <el-form-item label="验证码"><el-input v-model="verifyForm.verifyCode" placeholder="凭证页脚 16 位验证码" /></el-form-item>
      </el-form>
      <el-alert v-if="verifyResult != null" :title="verifyResult.message" :type="verifyResult.valid ? 'success' : 'error'" :closable="false" show-icon>
        <div v-if="verifyResult.valid" style="font-size: 12px; margin-top: 6px;">
          类型：{{ verifyResult.bizTypeName }}&emsp;接收人：{{ verifyResult.receiveName }}<br />
          标题：{{ verifyResult.title }}&emsp;发放时间：{{ parseTime(verifyResult.issueTime) }}
        </div>
      </el-alert>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="handleVerify" :loading="verifyLoading">验 真</el-button>
          <el-button @click="verifyOpen = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
// Vue2→Vue3 迁移：el-icon-* → 图标组件名；slot-scope → #default；:visible.sync → v-model；
// .sync → v-model:xxx；slot="footer" → <template #footer>；type="text" → link；size mini → small；
// this.$alert → ElMessageBox.alert；ref issueForm/batchForm → issueFormRef/batchFormRef（避免与 data 字段同名）。
// Velocity 凭证渲染/打印窗口回退等业务逻辑与 Vue2 一致。
import { ElMessageBox } from 'element-plus'
import { listCredential, renderCredential, issueCredential, batchIssueCredential, printCredential, revokeCredential, verifyCredential } from '@/api/system/credential'
import { listSemester } from '@/api/brm/semester'
import { listExamPlan } from '@/api/aem/examPlan'
import { req, reqChange } from '@/utils/validate'
import crudPage from '@/mixins/crudPage'
import dialogGuard from '@/utils/dialogGuard'

export default {
  name: 'Credential',
  mixins: [dialogGuard, crudPage],
  // 单张发放 / 批量发放是两个独立的可编辑对话框，各自快照槽位
  guardSlots: { issue: ['issueForm'], batch: ['batchForm'] },
  // 只读列表页：凭证由发放动作产生，列表只查询/导出；作废、打印、验真是独立业务动作
  crud: {
    readOnly: true,
    api: { list: listCredential },
    idKey: 'recordId',
    listKey: 'recordList',
    entity: '凭证',
    query: { bizType: null, title: null, serialNo: null, receiveName: null, status: null },
    exportUrl: 'system/credential/export'
  },
  dicts: ['sys_print_biz_type'],
  data() {
    return {
      semesterOptions: [],
      examOptions: [],
      // 单张发放
      issueOpen: false,
      issueLoading: false,
      previewLoading: false,
      issueForm: { bizType: null, bizId: null, semesterId: null },
      issueRules: {
        bizType: [reqChange('凭证类型')],
        bizId: [req('业务主键')]
      },
      // 批量发放
      batchOpen: false,
      batchLoading: false,
      batchForm: { bizType: 'GRADE', scopeId: null },
      batchRules: {
        bizType: [reqChange('凭证类型')],
        scopeId: [reqChange('发放范围')]
      },
      // 预览
      previewOpen: false,
      previewHtml: '',
      // 验真
      verifyOpen: false,
      verifyLoading: false,
      verifyForm: { serialNo: null, verifyCode: null },
      verifyResult: null
    }
  },
  computed: {
    bizIdPlaceholder() {
      const map = {
        GRADE: '学生用户ID', SCHEDULE: '学生/教师用户ID', CERTIFICATE: '证书ID', EXAM_TICKET: '考场座位ID', INVIGILATION: '监考安排ID'
      }
      return map[this.issueForm.bizType] || '请先选择凭证类型'
    },
    bizIdTip() {
      const map = {
        GRADE: '成绩单按学生用户ID装配其全部/所选学期成绩',
        SCHEDULE: '课表按用户ID装配，教师与学生自动识别',
        CERTIFICATE: '毕业/学位/结业证书记录的 certId',
        EXAM_TICKET: '考场座位分配记录的 seatId',
        INVIGILATION: '监考安排记录的 invigilationId'
      }
      return map[this.issueForm.bizType] || ''
    }
  },
  created() {
    this.getList()
    listSemester({ pageNum: 1, pageSize: 1000 }).then(res => { this.semesterOptions = res.rows || [] })
    listExamPlan({ pageNum: 1, pageSize: 1000 }).then(res => { this.examOptions = res.rows || [] })
  },
  methods: {
    openIssue() {
      this.issueForm = { bizType: null, bizId: null, semesterId: null }
      this.issueOpen = true
      this.captureSlotSnapshot('issue')
    },
    validateIssueForm() {
      let valid = false
      this.$refs.issueFormRef.validate(v => { valid = v })
      return valid
    },
    handleIssuePreview() {
      if (!this.validateIssueForm()) return
      this.previewLoading = true
      renderCredential(this.issueForm.bizType, this.issueForm.bizId, this.issueForm.semesterId).then(res => {
        this.previewHtml = res.data
        this.previewOpen = true
      }).finally(() => { this.previewLoading = false })
    },
    handleIssue() {
      if (!this.validateIssueForm()) return
      this.issueLoading = true
      issueCredential(this.issueForm.bizType, this.issueForm.bizId, this.issueForm.semesterId).then(res => {
        this.$modal.msgSuccess('发放成功')
        this.issueOpen = false
        this.openPrintWindow(res.data)
        this.getList()
      }).finally(() => { this.issueLoading = false })
    },
    openBatch() {
      this.batchForm = { bizType: 'GRADE', scopeId: null }
      this.batchOpen = true
      this.captureSlotSnapshot('batch')
    },
    handleBatchIssue() {
      this.$refs.batchFormRef.validate(valid => {
        if (!valid) return
        this.batchLoading = true
        batchIssueCredential(this.batchForm.bizType, this.batchForm.scopeId).then(res => {
          const d = res.data || {}
          ElMessageBox.alert('共 ' + (d.total || 0) + ' 条，成功发放 ' + (d.issued || 0) + ' 条，失败 ' + (d.failed || 0) + ' 条', '批量发放结果', { type: (d.failed > 0 ? 'warning' : 'success') })
          this.batchOpen = false
          this.getList()
        }).finally(() => { this.batchLoading = false })
      })
    },
    handlePrint(row) {
      printCredential(row.recordId).then(res => {
        this.openPrintWindow(res.data)
      })
    },
    openPrintWindow(html) {
      const win = window.open('', '_blank')
      if (!win) {
        // 弹窗被拦截时回退到页内 iframe 预览，不阻断使用
        this.previewHtml = html
        this.previewOpen = true
        this.$modal.msgWarning('浏览器拦截了新窗口，已在页内打开预览，可在预览框内右键打印')
        return
      }
      win.document.write(html)
      win.document.close()
      win.focus()
      setTimeout(() => { win.print() }, 300)
    },
    handleRevoke(row) {
      this.$modal.confirm('是否确认作废凭证"' + row.serialNo + '"？作废后验真将提示凭证已失效。').then(() => {
        return revokeCredential(row.recordId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('作废成功')
      }).catch(() => {})
    },
    openVerify() {
      this.verifyForm = { serialNo: null, verifyCode: null }
      this.verifyResult = null
      this.verifyOpen = true
    },
    handleVerify() {
      if (!this.verifyForm.serialNo || !this.verifyForm.verifyCode) {
        this.$modal.msgError('请输入凭证编号与验证码')
        return
      }
      this.verifyLoading = true
      verifyCredential(this.verifyForm.serialNo, this.verifyForm.verifyCode).then(res => {
        this.verifyResult = res.data
      }).finally(() => { this.verifyLoading = false })
    }
  }
}
</script>

<style scoped>
.tip-text { font-size: 12px; color: var(--dt-text-secondary); line-height: 1.6; }
</style>
