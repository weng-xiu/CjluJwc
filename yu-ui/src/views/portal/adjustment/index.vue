<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="课程名称" prop="courseName"><el-input v-model="queryParams.courseName" placeholder="请输入课程名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="审批状态" prop="approveStatus"><el-select v-model="queryParams.approveStatus" placeholder="请选择" clearable><el-option label="待审批" value="0"/><el-option label="已通过" value="1"/><el-option label="已驳回" value="2"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['portal:adjustment:add']">提交申请</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !adjustmentList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !adjustmentList.length" :rows="6">
    <el-table v-loading="loading" :data="adjustmentList">
      <el-table-column label="课程名称" align="center" prop="courseName" />
      <el-table-column label="原上课时间" align="center" prop="originTime" />
      <el-table-column label="调整后时间" align="center" prop="newTime" />
      <el-table-column label="调整类型" align="center" prop="adjustType"><template slot-scope="scope"><dict-tag :options="PORTAL_ADJUST_TYPE" :value="scope.row.adjustType"/></template></el-table-column>
      <el-table-column label="申请日期" align="center" prop="applyDate" width="120"><template slot-scope="scope"><span>{{ parseTime(scope.row.applyDate, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="审批状态" align="center" prop="approveStatus"><template slot-scope="scope"><dict-tag :options="PORTAL_APPROVE_STATUS" :value="scope.row.approveStatus"/></template></el-table-column>
      <el-table-column label="原因" align="center" prop="reason" show-overflow-tooltip />
    </el-table>
    <app-empty v-if="!loading && !adjustmentList.length" description="暂无门户内容，可调整筛选条件或先发布" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" :before-close="guardedBeforeClose" width="550px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="课程" prop="courseName"><el-input v-model="form.courseName" placeholder="请选择课程" /></el-form-item>
        <el-form-item label="原上课时间" prop="originTime"><el-input v-model="form.originTime" placeholder="请输入原上课时间" /></el-form-item>
        <el-form-item label="调整后时间" prop="newTime"><el-input v-model="form.newTime" placeholder="请输入调整后时间" /></el-form-item>
        <el-form-item label="调整类型" prop="adjustType"><el-select v-model="form.adjustType" placeholder="请选择"><el-option label="调课" value="1"/><el-option label="停课" value="2"/><el-option label="补课" value="3"/></el-select></el-form-item>
        <el-form-item label="申请原因" prop="reason"><el-input v-model="form.reason" type="textarea" placeholder="请输入申请原因" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">提 交</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listAdjustment, addAdjustment } from "@/api/portal/adjustment"
// 调停课类型与审批状态沿用前端内置枚举（portal_adjust_type / portal_approve_status 未入库）
import { PORTAL_ADJUST_TYPE, PORTAL_APPROVE_STATUS } from "../dicts"
import dialogGuard from "@/utils/dialogGuard"
import { req } from "@/utils/validate"
import crudPage from "@/mixins/crudPage"
export default {
  mixins: [dialogGuard, crudPage],
  name: "PortalAdjustment",
  // 只读列表页：申请走本页对话框提交（addAdjustment），列表侧只做查询
  crud: {
    readOnly: true,
    api: { list: listAdjustment },
    idKey: "adjustId",
    listKey: "adjustmentList",
    entity: "调停课申请",
    query: { courseName: null, approveStatus: null },
    form: () => ({ courseName: null, originTime: null, newTime: null, adjustType: "1", reason: null })
  },
  data() {
    return { PORTAL_ADJUST_TYPE, PORTAL_APPROVE_STATUS, rules: { courseName: [req("课程")], originTime: [req("原上课时间")], newTime: [req("调整后时间")], reason: [req("申请原因")] } }
  },
  created() { this.getList() },
  methods: {
    handleAdd() { this.reset(); this.open = true; this.captureDialogSnapshot(); this.title = "调停课申请" },
    submitForm() { this.$refs["form"].validate(valid => { if (valid) { addAdjustment(this.form).then(response => { this.$modal.msgSuccess("申请提交成功"); this.open = false; this.getList() }) } }) }
  }
}
</script>
