<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="考试ID" prop="examId"><el-input v-model="queryParams.examId" placeholder="请输入考试ID" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="教师ID" prop="teacherId"><el-input v-model="queryParams.teacherId" placeholder="请输入教师ID" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="职责" prop="dutyType"><el-select v-model="queryParams.dutyType" placeholder="请选择职责" clearable><el-option v-for="dict in dict.type.aem_duty_type" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['aem:invigilation:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['aem:invigilation:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['aem:invigilation:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['aem:invigilation:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="Upload" size="small" @click="handleImport" v-hasPermi="['aem:invigilation:import']">导入</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !invigilationList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !invigilationList.length" :rows="6">
    <el-table v-loading="loading" :data="invigilationList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="考试ID" align="center" prop="examId" />
      <el-table-column label="教室ID" align="center" prop="classroomId" />
      <el-table-column label="教师ID" align="center" prop="teacherId" />
      <el-table-column label="考试日期" align="center" prop="examDate" width="180"><template #default="scope"><span>{{ parseTime(scope.row.examDate, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="开始时间" align="center" prop="startTime" />
      <el-table-column label="结束时间" align="center" prop="endTime" />
      <el-table-column label="职责" align="center" prop="dutyType"><template #default="scope"><dict-tag :options="dict.type.aem_duty_type" :value="scope.row.dutyType"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['aem:invigilation:edit']">修改</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['aem:invigilation:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !invigilationList.length" description="暂无监考分配，可调整查询条件或新增分配" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="考试ID" prop="examId"><el-input v-model="form.examId" placeholder="请输入考试ID" /></el-form-item>
        <el-form-item label="教室ID" prop="classroomId"><el-input v-model="form.classroomId" placeholder="请输入教室ID" /></el-form-item>
        <el-form-item label="教师ID" prop="teacherId"><el-input v-model="form.teacherId" placeholder="请输入教师ID" /></el-form-item>
        <el-form-item label="考试日期" prop="examDate"><el-date-picker clearable v-model="form.examDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择考试日期" /></el-form-item>
        <el-form-item label="开始时间" prop="startTime"><el-input v-model="form.startTime" placeholder="请输入开始时间(如14:30)" /></el-form-item>
        <el-form-item label="结束时间" prop="endTime"><el-input v-model="form.endTime" placeholder="请输入结束时间(如16:30)" /></el-form-item>
        <el-form-item label="职责" prop="dutyType"><el-select v-model="form.dutyType" placeholder="请选择职责"><el-option v-for="dict in dict.type.aem_duty_type" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>

    <import-excel-dialog
      ref="importDialog"
      title="监考安排导入"
      tip="请按模板填写考试ID、教室ID、教师ID、考试日期、开始/结束时间。"
      :import-api="importInvigilation"
      template-url="aem/invigilation/importTemplate"
      template-name="invigilation_template"
      @success="getList"/>
  </div>
</template>
<script>
import { listInvigilation, getInvigilation, delInvigilation, addInvigilation, updateInvigilation, importInvigilation } from "@/api/aem/invigilation"
import ImportExcelDialog from "../components/ImportExcelDialog"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
export default {
  name: "Invigilation",
  components: { ImportExcelDialog },
  dicts: ['aem_duty_type'],
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listInvigilation, get: getInvigilation, add: addInvigilation, update: updateInvigilation, del: delInvigilation },
    idKey: 'invigilationId',
    listKey: 'invigilationList',
    entity: '监考分配',
    query: { examId: null, teacherId: null, dutyType: null },
    form: () => ({ invigilationId: null, examId: null, classroomId: null, teacherId: null, examDate: null, startTime: null, endTime: null, dutyType: "0" }),
    exportUrl: 'aem/invigilation/export'
  },
  data() { return { rules: {} } },
  created() { this.getList() },
  methods: {
    // 注册为实例方法，模板才能把导入接口作为 prop 传给子组件
    importInvigilation,
    handleImport() { this.$refs.importDialog.open() }
  }
}
</script>
