<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="问卷标题" prop="title"><el-input v-model="queryParams.title" placeholder="请输入问卷标题" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择" clearable><el-option label="未完成" value="0"/><el-option label="已完成" value="1"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <app-error-state v-if="loadError && !questionnaireList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !questionnaireList.length" :rows="6">
    <el-table v-loading="loading" :data="questionnaireList">
      <el-table-column label="问卷标题" align="center" prop="title" />
      <el-table-column label="被评教师" align="center" prop="teacherName" />
      <el-table-column label="课程名称" align="center" prop="courseName" />
      <el-table-column label="开始时间" align="center" prop="startTime" width="120"><template slot-scope="scope"><span>{{ parseTime(scope.row.startTime, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="结束时间" align="center" prop="endTime" width="120"><template slot-scope="scope"><span>{{ parseTime(scope.row.endTime, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="状态" align="center" prop="status"><template slot-scope="scope"><dict-tag :options="PORTAL_EVAL_STATUS" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="primary" icon="el-icon-edit" @click="handleEvaluate(scope.row)" v-hasPermi="['portal:evaluation:submit']">去评教</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !questionnaireList.length" description="暂无门户内容，可调整筛选条件或先发布" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
  </div>
</template>
<script>
import { listQuestionnaire } from "@/api/portal/evaluation"
// 问卷完成状态用门户内置枚举（未完成/已完成），不复用 sys_normal_disable（正常/停用语义错位）
import { PORTAL_EVAL_STATUS } from "../dicts"
import crudPage from "@/mixins/crudPage"
export default {
  name: "PortalEvaluation",
  mixins: [crudPage],
  // 只读列表页：评教提交在行内入口完成，列表侧只做查询
  crud: {
    readOnly: true,
    api: { list: listQuestionnaire },
    idKey: "questionnaireId",
    listKey: "questionnaireList",
    entity: "评教问卷",
    query: { title: null, status: null }
  },
  data() { return { PORTAL_EVAL_STATUS } },
  created() { this.getList() },
  methods: {
    handleEvaluate(row) { this.$modal.msgSuccess("正在进入评教页面，问卷：" + row.title) }
  }
}
</script>
