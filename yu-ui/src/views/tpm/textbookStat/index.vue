<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学期" prop="semesterId">
        <el-select v-model="queryParams.semesterId" placeholder="请选择学期" clearable filterable>
          <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId"/>
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">查询</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>

    <el-row :gutter="12" class="mb8">
      <el-col :span="4"><el-card shadow="never"><div class="stat-label">教材种类</div><div class="stat-value">{{ summary.textbookCount || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-label">选用记录</div><div class="stat-value">{{ summary.selectionCount || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-label">已生效选用</div><div class="stat-value">{{ summary.effectiveSelectionCount || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-label">征订册数</div><div class="stat-value">{{ summary.orderTotal || 0 }}</div></el-card></el-col>
      <el-col :span="4"><el-card shadow="never"><div class="stat-label">领用册数</div><div class="stat-value">{{ summary.receiveTotal || 0 }}</div></el-card></el-col>
    </el-row>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><span class="section-title">未选用课程清单（该学期无已生效教材选用）</span></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !unusedList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !unusedList.length" :rows="6">
    <el-table v-loading="loading" :data="unusedList">
      <el-table-column label="课程编码" align="center" prop="courseCode" width="140" />
      <el-table-column label="课程名称" align="center" prop="courseName" min-width="200" :show-overflow-tooltip="true" />
      <el-table-column label="学分" align="center" prop="credit" width="100" />
    </el-table>
    <app-empty v-if="!loading && !unusedList.length" description="所选学期暂未选用教材课程为空或已全部选用" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
  </div>
</template>
<script>
import { listTextbookUnused, getTextbookStatSummary } from "@/api/tpm/textbookStat"
import { listSemester } from "@/api/brm/semester"
import crudPage from "@/mixins/crudPage"
export default {
  mixins: [crudPage],
  name: "TextbookStat",
  crud: {
    readOnly: true,
    api: { list: listTextbookUnused },
    idKey: 'courseId',
    listKey: 'unusedList',
    entity: '未选用课程',
    query: { semesterId: null }
  },
  data() {
    return {
      semesterOptions: [],
      summary: { textbookCount: 0, selectionCount: 0, effectiveSelectionCount: 0, orderTotal: 0, receiveTotal: 0 }
    }
  },
  created() {
    this.init()
  },
  methods: {
    init() {
      listSemester({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.semesterOptions = res.rows || []
        if (!this.queryParams.semesterId && this.semesterOptions.length) {
          const normal = this.semesterOptions.find(s => s.status === '0') || this.semesterOptions[0]
          this.queryParams.semesterId = normal.semesterId
        }
        this.handleQuery()
      }).catch(() => { this.handleQuery() })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
      this.loadSummary()
    },
    loadSummary() {
      getTextbookStatSummary({ semesterId: this.queryParams.semesterId }).then(res => {
        this.summary = res.data || {}
      })
    }
  }
}
</script>
<style scoped>
.stat-label { color: #909399; font-size: 13px; }
.stat-value { font-size: 22px; font-weight: 600; margin-top: 6px; }
.section-title { font-size: 14px; font-weight: 600; line-height: 36px; }
</style>
