<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="考试名称" prop="examName"><el-input v-model="queryParams.examName" placeholder="请输入考试名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="日期" prop="examDate"><el-date-picker clearable v-model="queryParams.examDate" type="date" value-format="yyyy-MM-dd" placeholder="请选择日期" /></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <app-error-state v-if="loadError && !invigilationList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !invigilationList.length" :rows="6">
    <el-table v-loading="loading" :data="invigilationList">
      <el-table-column label="考试名称" align="center" prop="examName" />
      <el-table-column label="教室" align="center" prop="classroomName" />
      <el-table-column label="考试日期" align="center" prop="examDate" width="120"><template slot-scope="scope"><span>{{ parseTime(scope.row.examDate, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="时间" align="center" prop="startTime"><template slot-scope="scope"><span>{{ scope.row.startTime }} - {{ scope.row.endTime }}</span></template></el-table-column>
      <el-table-column label="职责" align="center" prop="dutyType"><template slot-scope="scope"><dict-tag :options="PORTAL_DUTY_TYPE" :value="scope.row.dutyType"/></template></el-table-column>
    </el-table>
    <app-empty v-if="!loading && !invigilationList.length" description="暂无门户内容，可调整筛选条件或先发布" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
  </div>
</template>
<script>
import { listInvigilation } from "@/api/portal/exam"
// 监考职责沿用 Vue3 口径的前端内置枚举（portal_duty_type 未入库）
import { PORTAL_DUTY_TYPE } from "../dicts"
import crudPage from "@/mixins/crudPage"
export default {
  name: "PortalInvigilation",
  mixins: [crudPage],
  // 只读列表页：监考安排由教务发布，门户只做查询
  crud: {
    readOnly: true,
    api: { list: listInvigilation },
    idKey: "invigilationId",
    listKey: "invigilationList",
    entity: "监考安排",
    query: { examName: null, examDate: null }
  },
  data() { return { PORTAL_DUTY_TYPE } },
  created() { this.getList() }
}
</script>
