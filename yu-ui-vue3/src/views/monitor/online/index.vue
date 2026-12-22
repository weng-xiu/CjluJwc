<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" label-width="68px">
      <el-form-item label="登录地址" prop="ipaddr">
        <el-input
          v-model="queryParams.ipaddr"
          placeholder="请输入登录地址"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="用户名称" prop="userName">
        <el-input
          v-model="queryParams.userName"
          placeholder="请输入用户名称"
          clearable
          @keyup.enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>

    </el-form>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !list.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !list.length" :rows="6">
    <!-- 在线用户列表接口一次返回全集，分页沿用前端切片；分页变量统一到 queryParams 以接入 crudPage 只读形态 -->
    <el-table
      v-loading="loading"
      :data="list.slice((queryParams.pageNum-1)*queryParams.pageSize,queryParams.pageNum*queryParams.pageSize)"
      style="width: 100%;"
    >
      <el-table-column label="序号" type="index" align="center">
        <template #default="scope">
          <span>{{(queryParams.pageNum - 1) * queryParams.pageSize + scope.$index + 1}}</span>
        </template>
      </el-table-column>
      <el-table-column label="会话编号" align="center" prop="tokenId" :show-overflow-tooltip="true" />
      <el-table-column label="登录名称" align="center" prop="userName" :show-overflow-tooltip="true" />
      <el-table-column label="部门名称" align="center" prop="deptName" />
      <el-table-column label="主机" align="center" prop="ipaddr" :show-overflow-tooltip="true" />
      <el-table-column label="登录地点" align="center" prop="loginLocation" :show-overflow-tooltip="true" />
      <el-table-column label="浏览器" align="center" prop="browser" />
      <el-table-column label="操作系统" align="center" prop="os" />
      <el-table-column label="登录时间" align="center" prop="loginTime" width="180">
        <template #default="scope">
          <span>{{ parseTime(scope.row.loginTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button
            size="small"
            link
            type="primary"
            icon="Delete"
            @click="handleForceLogout(scope.row)"
            v-hasPermi="['monitor:online:forceLogout']"
          >强退</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !list.length" description="当前无在线用户，可调整查询条件后重试" />
    </app-skeleton>

    <pagination v-show="total>0" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" :total="total" />
  </div>
</template>

<script>
// Vue2→Vue3 迁移：@keyup.enter.native → @keyup.enter；slot-scope → #default；
// el-icon-* → 图标组件名；type="text" → link + type="primary"；size mini → small；
// pagination .sync → v-model:page/limit。在线用户列表前端分页逻辑不变。
import { list, forceLogout } from "@/api/monitor/online"
import crudPage from '@/mixins/crudPage'

export default {
  name: "Online",
  mixins: [crudPage],
  // 只读列表页：在线会话由登录态维护，强退是页面自有业务动作
  crud: {
    readOnly: true,
    api: { list },
    idKey: 'tokenId',
    listKey: 'list',
    entity: '在线用户',
    query: { ipaddr: undefined, userName: undefined }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 强退按钮操作 */
    handleForceLogout(row) {
      this.$modal.confirm('是否确认强退名称为"' + row.userName + '"的用户？').then(function() {
        return forceLogout(row.tokenId)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("强退成功")
      }).catch(() => {})
    }
  }
}
</script>
