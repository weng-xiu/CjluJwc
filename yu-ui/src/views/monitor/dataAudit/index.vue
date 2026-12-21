<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="实体类型" prop="entityType">
        <el-select
          v-model="queryParams.entityType"
          placeholder="请选择实体类型"
          clearable
          style="width: 200px"
        >
          <el-option
            v-for="item in entityTypeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="业务主键" prop="bizId">
        <el-input
          v-model="queryParams.bizId"
          placeholder="请输入业务主键"
          clearable
          style="width: 180px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="操作人" prop="operName">
        <el-input
          v-model="queryParams.operName"
          placeholder="请输入操作人"
          clearable
          style="width: 180px"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="变更时间">
        <el-date-picker
          v-model="dateRange"
          style="width: 240px"
          value-format="yyyy-MM-dd HH:mm:ss"
          type="daterange"
          range-separator="-"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :default-time="['00:00:00', '23:59:59']"
        ></el-date-picker>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !list.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !list.length" :rows="6">
    <el-table v-loading="loading" :data="list">
      <el-table-column label="流水号" align="center" prop="auditId" width="90" />
      <el-table-column label="实体名称" align="center" prop="entityTypeLabel" width="110" />
      <el-table-column label="业务主键" align="center" prop="bizId" width="120" :show-overflow-tooltip="true" />
      <el-table-column label="变更字段" align="center" prop="fieldLabel" width="120" :show-overflow-tooltip="true" />
      <el-table-column label="旧值" align="center" prop="oldValue" :show-overflow-tooltip="true" />
      <el-table-column label="新值" align="center" prop="newValue" :show-overflow-tooltip="true" />
      <el-table-column label="操作人" align="center" prop="operName" width="110" />
      <el-table-column label="操作IP" align="center" prop="operIp" width="130" :show-overflow-tooltip="true" />
      <el-table-column label="变更时间" align="center" prop="changeTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.changeTime) }}</span>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !list.length" description="暂无数据变更流水，可调整查询条件或等待业务操作留痕" />
    </app-skeleton>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />
  </div>
</template>

<script>
// 字段级数据变更流水（K1 合规③）只读审计页：流水由后端业务事务自动写入，本页仅供核查，不提供增删改。
// Vue2（element-ui 2.15）约定，与 monitor/logininfor 保持一致：@keyup.enter.native（Vue2 需 .native 才能收到原生 keyup）、
// value-format 用 yyyy-MM-dd HH:mm:ss（element-ui 2.x 基于 fecha 解析，不认大写 YYYY）、:default-time 用 ['00:00:00','23:59:59']、
// right-toolbar/pagination 用 :showSearch.sync / :page.sync / :limit.sync。
import { listDataAudit } from "@/api/monitor/dataAudit"
import crudPage from "@/mixins/crudPage"

export default {
  name: "DataAudit",
  mixins: [crudPage],
  // 只读列表页：流水由后端业务事务自动写入，本页只查询、不提供增删改
  crud: {
    readOnly: true,
    api: { list: listDataAudit },
    idKey: "auditId",
    listKey: "list",
    entity: "数据变更流水",
    query: { entityType: null, bizId: null, operName: null },
    // 查询参数须叠加 dateRange（addDateRange 挂在 Vue.prototype 上）
    buildParams() {
      return this.addDateRange(this.queryParams, this.dateRange)
    },
    afterResetQuery() {
      this.dateRange = []
    }
  },
  data() {
    return {
      // 日期范围
      dateRange: [],
      // 已接入留痕的实体类型（与后端接线保持一致）
      entityTypeOptions: [
        { value: "aem_grade_record", label: "成绩记录" },
        { value: "sam_student", label: "学生学籍" },
        { value: "sys_user", label: "系统用户" }
      ]
    }
  },
  created() {
    this.getList()
  }
}
</script>
