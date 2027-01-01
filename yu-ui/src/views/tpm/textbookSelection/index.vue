<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学期" prop="semesterId">
        <el-select v-model="queryParams.semesterId" placeholder="请选择学期" clearable filterable>
          <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="课程名称" prop="courseName"><el-input v-model="queryParams.courseName" placeholder="请输入课程名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="教材名称" prop="textbookTitle"><el-input v-model="queryParams.textbookTitle" placeholder="请输入教材名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="选用类型" prop="selectType">
        <el-select v-model="queryParams.selectType" placeholder="请选择" clearable>
          <el-option label="主选" value="1"/><el-option label="备选" value="2"/>
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value"/>
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['tpm:textbookSelection:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['tpm:textbookSelection:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['tpm:textbookSelection:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['tpm:textbookSelection:export']">导出</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !textbookSelectionList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !textbookSelectionList.length" :rows="6">
    <el-table v-loading="loading" :data="textbookSelectionList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学期" align="center" prop="semesterName" width="120" />
      <el-table-column label="课程编码" align="center" prop="courseCode" width="110" />
      <el-table-column label="课程名称" align="center" prop="courseName" min-width="140" :show-overflow-tooltip="true" />
      <el-table-column label="教材名称" align="center" prop="textbookTitle" min-width="150" :show-overflow-tooltip="true" />
      <el-table-column label="选用类型" align="center" prop="selectType" width="80"><template slot-scope="scope"><span>{{ selectTypeText(scope.row.selectType) }}</span></template></el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100"><template slot-scope="scope"><span>{{ statusText(scope.row.status) }}</span></template></el-table-column>
      <el-table-column label="选用理由" align="center" prop="applyReason" min-width="140" :show-overflow-tooltip="true" />
      <el-table-column label="提交人" align="center" prop="submitBy" width="90" />
      <el-table-column label="提交时间" align="center" prop="submitTime" width="160"><template slot-scope="scope"><span>{{ parseTime(scope.row.submitTime) }}</span></template></el-table-column>
      <el-table-column label="院系审核人" align="center" prop="deptAuditBy" width="100" />
      <el-table-column label="教务处审定人" align="center" prop="eduAuditBy" width="110" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="280">
        <template slot-scope="scope">
          <el-button v-if="editable(scope.row.status)" size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['tpm:textbookSelection:edit']">修改</el-button>
          <el-button v-if="editable(scope.row.status)" size="mini" type="text" icon="el-icon-position" @click="handleSubmit(scope.row)" v-hasPermi="['tpm:textbookSelection:submit']">提交</el-button>
          <el-button v-if="scope.row.status === '1'" size="mini" type="text" icon="el-icon-s-check" @click="handleAudit(scope.row, 'dept')" v-hasPermi="['tpm:textbookSelection:deptAudit']">院系审核</el-button>
          <el-button v-if="scope.row.status === '2'" size="mini" type="text" icon="el-icon-s-check" @click="handleAudit(scope.row, 'edu')" v-hasPermi="['tpm:textbookSelection:eduAudit']">教务处审定</el-button>
          <el-button v-if="editable(scope.row.status)" size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['tpm:textbookSelection:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !textbookSelectionList.length" description="暂无教材选用记录，可调整查询条件或新增选用" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="680px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-row>
          <el-col :span="12"><el-form-item label="学期" prop="semesterId">
            <el-select v-model="form.semesterId" placeholder="请选择学期" filterable style="width:100%">
              <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId"/>
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="开课计划" prop="offeringId"><el-input-number v-model="form.offeringId" :min="1" :controls="false" placeholder="可选" style="width:100%"/></el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="课程" prop="courseId">
            <el-select v-model="form.courseId" placeholder="请选择课程" filterable style="width:100%">
              <el-option v-for="c in courseOptions" :key="c.courseId" :label="c.courseCode + ' · ' + c.courseName" :value="c.courseId"/>
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="教材" prop="textbookId">
            <el-select v-model="form.textbookId" placeholder="请选择教材" filterable style="width:100%">
              <el-option v-for="b in textbookOptions" :key="b.textbookId" :label="b.textbookCode + ' · ' + b.title" :value="b.textbookId"/>
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="选用类型" prop="selectType">
          <el-radio-group v-model="form.selectType"><el-radio label="1">主选</el-radio><el-radio label="2">备选</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="选用理由" prop="applyReason"><el-input v-model="form.applyReason" type="textarea" :rows="3" placeholder="请输入选用理由" /></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>

    <el-dialog :close-on-click-modal="false" :title="auditTitle" :visible.sync="auditOpen" width="460px" append-to-body :before-close="done => guardedSlotBeforeClose('audit', done, '审核意见尚未提交，确定要关闭吗？')">
      <el-form label-width="90px">
        <el-form-item label="审核结论">
          <el-select v-model="auditApproved" style="width:100%">
            <el-option label="通过" :value="true"/><el-option label="退回" :value="false"/>
          </el-select>
        </el-form-item>
        <el-form-item label="审核意见">
          <el-input v-model="auditRemark" type="textarea" :rows="3" placeholder="请填写审核意见（可选）"/>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitAudit">确 定</el-button><el-button @click="guardedSlotCancel('audit', cancelAudit, '审核意见尚未提交，确定要关闭吗？')">取 消</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listTextbookSelection, getTextbookSelection, delTextbookSelection, addTextbookSelection, updateTextbookSelection, submitTextbookSelection, deptAuditTextbookSelection, eduAuditTextbookSelection } from "@/api/tpm/textbookSelection"
import { listSemester } from "@/api/brm/semester"
import { listTextbook } from "@/api/tpm/textbook"
import { listCourseLib } from "@/api/tpm/courseLib"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { reqChange } from "@/utils/validate"
export default {
  mixins: [dialogGuard, crudPage],
  name: "TextbookSelection",
  crud: {
    api: { list: listTextbookSelection, get: getTextbookSelection, add: addTextbookSelection, update: updateTextbookSelection, del: delTextbookSelection },
    idKey: 'selectionId',
    listKey: 'textbookSelectionList',
    entity: '教材选用',
    query: { semesterId: null, courseName: null, textbookTitle: null, selectType: null, status: null },
    form: () => ({ selectionId: null, semesterId: null, offeringId: null, courseId: null, textbookId: null, selectType: "1", applyReason: null, remark: null }),
    exportUrl: 'tpm/textbookSelection/export'
  },
  guardSlots: { audit: ['auditApproved', 'auditRemark'] },
  data() {
    return {
      semesterOptions: [], courseOptions: [], textbookOptions: [],
      statusOptions: [
        { value: '0', label: '草稿' }, { value: '1', label: '待院系审核' }, { value: '2', label: '待教务处审定' },
        { value: '3', label: '已生效' }, { value: '4', label: '已退回' }
      ],
      auditOpen: false, auditTitle: '', auditAction: '', auditId: null, auditApproved: true, auditRemark: '',
      rules: {
        semesterId: [reqChange("学期")],
        courseId: [reqChange("课程")],
        textbookId: [reqChange("教材")]
      }
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    loadOptions() {
      listSemester({ pageNum: 1, pageSize: 1000 }).then(res => { this.semesterOptions = res.rows || [] })
      listCourseLib({ pageNum: 1, pageSize: 1000 }).then(res => { this.courseOptions = res.rows || [] })
      listTextbook({ pageNum: 1, pageSize: 1000, status: '0' }).then(res => { this.textbookOptions = res.rows || [] })
    },
    editable(status) { return status === '0' || status === '4' },
    selectTypeText(t) { return { '1': '主选', '2': '备选' }[t] || t },
    statusText(s) { return { '0': '草稿', '1': '待院系审核', '2': '待教务处审定', '3': '已生效', '4': '已退回' }[s] || s },
    handleSubmit(row) {
      this.$modal.confirm('确认提交该教材选用记录至院系审核？').then(() => submitTextbookSelection(row.selectionId)).then(() => {
        this.$modal.msgSuccess('提交成功')
        this.getList()
      }).catch(() => {})
    },
    handleAudit(row, action) {
      this.auditAction = action
      this.auditId = row.selectionId
      this.auditTitle = action === 'dept' ? '院系初审' : '教务处审定'
      this.auditApproved = true
      this.auditRemark = ''
      this.auditOpen = true
      this.captureSlotSnapshot('audit')
    },
    cancelAudit() { this.auditOpen = false },
    submitAudit() {
      const payload = { selectionId: this.auditId, approved: this.auditApproved, remark: this.auditRemark }
      const fn = this.auditAction === 'dept' ? deptAuditTextbookSelection : eduAuditTextbookSelection
      fn(payload).then(() => {
        this.$modal.msgSuccess('操作成功')
        this.auditOpen = false
        this.resetSlotSnapshot('audit')
        this.getList()
      })
    }
  }
}
</script>
