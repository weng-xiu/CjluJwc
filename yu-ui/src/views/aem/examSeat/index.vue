<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="考试ID" prop="examId"><el-input v-model="queryParams.examId" placeholder="请输入考试ID" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="教室ID" prop="classroomId"><el-input v-model="queryParams.classroomId" placeholder="请输入教室ID" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="学生ID" prop="studentId"><el-input v-model="queryParams.studentId" placeholder="请输入学生ID" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['aem:examSeat:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['aem:examSeat:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['aem:examSeat:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['aem:examSeat:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="el-icon-upload2" size="mini" @click="handleImport" v-hasPermi="['aem:examSeat:import']">导入</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !examSeatList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !examSeatList.length" :rows="6" header :columns="[55, '11%', '11%', '11%', '11%', '11%', '11%', '11%', 180]">
    <el-table v-loading="loading" :data="examSeatList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="考试ID" align="center" prop="examId" />
      <el-table-column label="教室ID" align="center" prop="classroomId" />
      <el-table-column label="学生ID" align="center" prop="studentId" />
      <el-table-column label="座位号" align="center" prop="seatNumber" />
      <el-table-column label="行号" align="center" prop="rowNumber" />
      <el-table-column label="列号" align="center" prop="colNumber" />
      <el-table-column label="状态" align="center" prop="status"><template slot-scope="scope"><dict-tag :options="dict.type.aem_seat_status" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['aem:examSeat:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['aem:examSeat:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !examSeatList.length" description="暂无考核评价数据，可调整筛选条件或先录入成绩/考试" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" :before-close="guardedBeforeClose" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="考试ID" prop="examId"><el-input v-model="form.examId" placeholder="请输入考试ID" /></el-form-item>
        <el-form-item label="教室ID" prop="classroomId"><el-input v-model="form.classroomId" placeholder="请输入教室ID" /></el-form-item>
        <el-form-item label="学生ID" prop="studentId"><el-input v-model="form.studentId" placeholder="请输入学生ID" /></el-form-item>
        <el-form-item label="座位号" prop="seatNumber"><el-input-number v-model="form.seatNumber" placeholder="请输入座位号" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="行号" prop="rowNumber"><el-input-number v-model="form.rowNumber" placeholder="请输入行号" :min="1" style="width:100%" /></el-form-item>
        <el-form-item label="列号" prop="colNumber"><el-input-number v-model="form.colNumber" placeholder="请输入列号" :min="1" style="width:100%" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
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
  mixins: [dialogGuard, crudPage],
  name: "ExamSeat",
  components: { ImportExcelDialog },
  dicts: ['aem_seat_status'],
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
    // 注册为实例方法，模板才能把导入 API 作为 prop 传给子组件（模块级 import 对模板不可见）
    importExamSeat,
    handleImport() { this.$refs.importDialog.open() }
  }
}
</script>
