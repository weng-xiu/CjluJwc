<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="考试ID" prop="examId"><el-input v-model="queryParams.examId" placeholder="请输入考试ID" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="教室ID" prop="classroomId"><el-input v-model="queryParams.classroomId" placeholder="请输入教室ID" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="学生ID" prop="studentId"><el-input v-model="queryParams.studentId" placeholder="请输入学生ID" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['aem:examSeat:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['aem:examSeat:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['aem:examSeat:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['aem:examSeat:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="Upload" size="small" @click="handleImport" v-hasPermi="['aem:examSeat:import']">导入</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !examSeatList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !examSeatList.length" :rows="6">
    <el-table v-loading="loading" :data="examSeatList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="考试ID" align="center" prop="examId" />
      <el-table-column label="教室ID" align="center" prop="classroomId" />
      <el-table-column label="学生ID" align="center" prop="studentId" />
      <el-table-column label="座位号" align="center" prop="seatNumber" />
      <el-table-column label="行号" align="center" prop="rowNumber" />
      <el-table-column label="列号" align="center" prop="colNumber" />
      <el-table-column label="状态" align="center" prop="status"><template #default="scope"><dict-tag :options="dict.type.aem_seat_status" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['aem:examSeat:edit']">修改</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['aem:examSeat:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !examSeatList.length" description="暂无考场座位，可调整查询条件、新增或导入座位编排" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="考试ID" prop="examId"><el-input v-model="form.examId" placeholder="请输入考试ID" /></el-form-item>
        <el-form-item label="教室ID" prop="classroomId"><el-input v-model="form.classroomId" placeholder="请输入教室ID" /></el-form-item>
        <el-form-item label="学生ID" prop="studentId"><el-input v-model="form.studentId" placeholder="请输入学生ID" /></el-form-item>
        <el-form-item label="座位号" prop="seatNumber"><el-input-number v-model="form.seatNumber" placeholder="请输入座位号" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="行号" prop="rowNumber"><el-input-number v-model="form.rowNumber" placeholder="请输入行号" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="列号" prop="colNumber"><el-input-number v-model="form.colNumber" placeholder="请输入列号" :min="1" style="width:100%" /></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>

    <import-excel-dialog
      ref="importDialog"
      title="考场座位导入"
      tip="请按模板填写考试ID、教室ID、学生ID、座位号等信息。"
      :import-api="importExamSeat"
      template-url="aem/examSeat/importTemplate"
      template-name="examSeat_template"
      @success="getList"/>
  </div>
</template>
<script>
import { listExamSeat, getExamSeat, delExamSeat, addExamSeat, updateExamSeat, importExamSeat } from "@/api/aem/examSeat"
import ImportExcelDialog from "../components/ImportExcelDialog"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
export default {
  name: "ExamSeat",
  components: { ImportExcelDialog },
  dicts: ['aem_seat_status'],
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listExamSeat, get: getExamSeat, add: addExamSeat, update: updateExamSeat, del: delExamSeat },
    idKey: 'seatId',
    listKey: 'examSeatList',
    entity: '座位编排',
    query: { examId: null, classroomId: null, studentId: null },
    form: () => ({ seatId: null, examId: null, classroomId: null, studentId: null, seatNumber: null, rowNumber: null, colNumber: null }),
    exportUrl: 'aem/examSeat/export'
  },
  data() { return { rules: {} } },
  created() { this.getList() },
  methods: {
    // 注册为实例方法，模板才能把导入接口作为 prop 传给子组件
    importExamSeat,
    handleImport() { this.$refs.importDialog.open() }
  }
}
</script>
