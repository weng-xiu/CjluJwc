<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="学年">
        <el-select v-model="selectedYearId" placeholder="请选择学年" clearable size="small" @change="handleYearChange" style="width: 180px">
          <el-option v-for="y in yearList" :key="y.yearId" :label="y.yearName" :value="y.yearId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="学期" prop="semesterId">
        <el-select v-model="queryParams.semesterId" placeholder="请先选择学年" clearable size="small" :disabled="!selectedYearId" style="width: 180px">
          <el-option v-for="s in semesterList" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="课程名称" prop="courseName"><el-input v-model="queryParams.courseName" placeholder="请输入课程名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !gradeList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !gradeList.length" :rows="6">
    <el-table v-loading="loading" :data="gradeList" show-summary :summary-method="getSummaries">
      <el-table-column label="课程名称" align="center" prop="courseName" />
      <el-table-column label="课程代码" align="center" prop="courseCode" />
      <el-table-column label="学分" align="center" prop="credit" />
      <el-table-column label="成绩" align="center" prop="score" />
      <el-table-column label="绩点" align="center" prop="gradePoint" />
      <el-table-column label="学期" align="center" prop="semesterName" />
      <el-table-column label="考试类型" align="center" prop="examTypeName" />
      <el-table-column label="备注" align="center" prop="remark" />
    </el-table>
    <app-empty v-if="!loading && !gradeList.length" description="暂无门户内容，可调整筛选条件或先发布" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
  </div>
</template>
<script>
import { listGrade } from "@/api/portal/grade"
import { listYear } from "@/api/brm/year"
import { listSemester } from "@/api/brm/semester"
import crudPage from "@/mixins/crudPage"
export default {
  name: "PortalGrade",
  mixins: [crudPage],
  // 只读列表页：成绩由教师录入，门户只做查询与统计
  crud: {
    readOnly: true,
    api: { list: listGrade },
    idKey: "gradeId",
    listKey: "gradeList",
    entity: "个人成绩",
    query: { semesterId: null, courseName: null },
    // 学年下拉不参与 queryParams，重置时单独清空联动学期列表
    afterResetQuery() { this.selectedYearId = null; this.semesterList = [] }
  },
  data() { return { yearList: [], semesterList: [], selectedYearId: null } },
  created() { this.loadYears(); this.getList() },
  methods: {
    loadYears() {
      listYear({ pageNum: 1, pageSize: 100 }).then(r => { this.yearList = r.rows })
    },
    handleYearChange(yearId) {
      this.semesterList = []
      this.queryParams.semesterId = null
      if (yearId) {
        listSemester({ academicYearId: yearId, pageNum: 1, pageSize: 50 }).then(r => { this.semesterList = r.rows })
      }
    },
    getSummaries(param) { const { columns, data } = param; const sums = []; columns.forEach((col, idx) => { if (idx === 0) { sums[idx] = '合计'; return } const values = data.map(item => Number(item[col.property])); if (!values.every(v => isNaN(v))) { sums[idx] = values.reduce((prev, curr) => prev + curr, 0) } else { sums[idx] = '' } }); return sums }
  }
}
</script>
