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
      <el-form-item label="周次" prop="weekNo"><el-input v-model="queryParams.weekNo" placeholder="请输入周次" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-skeleton :loading="loading && !scheduleList.length" :rows="6">
    <el-table v-loading="loading" :data="scheduleList">
      <el-table-column label="课程名称" align="center" prop="courseName" />
      <el-table-column label="教师" align="center" prop="teacherName" />
      <el-table-column label="教室" align="center" prop="classroomName" />
      <el-table-column label="星期" align="center" prop="weekDay" />
      <el-table-column label="节次" align="center" prop="periodStart">
        <template slot-scope="scope"><span>{{ scope.row.periodStart }} - {{ scope.row.periodEnd }}节</span></template>
      </el-table-column>
      <el-table-column label="周次" align="center" prop="weekNo" />
    </el-table>
    <app-empty v-if="!loading && !scheduleList.length" description="暂无门户内容，可调整筛选条件或先发布" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
  </div>
</template>
<script>
import { listSchedule } from "@/api/portal/schedule"
import { listYear } from "@/api/brm/year"
import { listSemester } from "@/api/brm/semester"
import crudPage from '@/mixins/crudPage'
export default {
  name: "PortalSchedule",
  mixins: [crudPage],
  // 只读列表页：课表由教务排课产生，门户端只做查询
  crud: {
    readOnly: true,
    api: { list: listSchedule },
    idKey: 'scheduleId',
    listKey: 'scheduleList',
    entity: '课表',
    query: { semesterId: null, weekNo: null },
    // 学年不在 queryParams 里（仅用于联动学期下拉），resetForm 清不掉，需单独复位
    afterResetQuery() {
      this.selectedYearId = null
      this.semesterList = []
    }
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
    }
  }
}
</script>
