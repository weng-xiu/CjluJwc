<template>
  <div class="page-container">
    <el-card>
      <template #header><div class="card-header"><el-icon><Document /></el-icon> 成绩查询</div></template>
      <el-form :model="queryParams" :inline="true" size="small" label-width="70px">
        <el-form-item label="学期"><el-select v-model="queryParams.semesterId" placeholder="全部学期" clearable><el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId" /></el-select></el-form-item>
        <el-form-item><el-button type="primary" icon="Search" @click="handleQuery">查询</el-button><el-button icon="Refresh" @click="resetQuery">重置</el-button></el-form-item>
      </el-form>
      <app-error-state v-if="loadError && !gradeList.length" @retry="getList" />
      <app-skeleton v-else :loading="loading && !gradeList.length" :rows="6">
      <el-table v-loading="loading" :data="gradeList" border stripe>
        <el-table-column label="课程名称" prop="courseName" min-width="150" />
        <el-table-column label="课程编号" prop="courseCode" width="120" />
        <el-table-column label="学分" prop="credit" width="60" align="center" />
        <el-table-column label="成绩" width="80" align="center">
          <template #default="scope"><el-tag :type="scope.row.score >= 60 ? 'success' : 'danger'">{{ scope.row.score }}</el-tag></template>
        </el-table-column>
        <el-table-column label="绩点" prop="gradePoint" width="60" align="center" />
        <el-table-column label="学期" prop="semesterName" width="140" />
        <el-table-column label="考核方式" prop="examType" width="80" align="center" />
      </el-table>
      <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />
      <!-- 空态：加载完成且无数据时给「暂无」提示，避免只剩空表头 -->
      <app-empty v-if="!loading && !gradeList.length" description="暂无成绩数据" />
      </app-skeleton>
    </el-card>
  </div>
</template>
<script>
import { listGrade } from '@/api/portal/grade'
import listPage from '@/mixins/listPage'
export default {
  name: 'StudentGrade',
  mixins: [listPage],
  listPage: { api: { list: listGrade }, listKey: 'gradeList', query: { semesterId: null } },
  // E2 学期改全局 store 供给（brm_semester 数据），换学期零发版
  computed: { semesterOptions() { return this.$store.getters['semester/semesterOptions'] } },
  created() { this.$store.dispatch('semester/load'); this.getList() }
}
</script>
<style scoped>.page-container { max-width: 1200px; margin: 0 auto; }.card-header { font-size: 16px; font-weight: 600; display: flex; align-items: center; gap: 6px; }</style>
