<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="校区名称" prop="campusName"><el-input v-model="queryParams.campusName" placeholder="请输入校区名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['brm:campus:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['brm:campus:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['brm:campus:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['brm:campus:export']">导出</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !campusList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !campusList.length" :rows="6">
    <el-table v-loading="loading" :data="campusList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="校区名称" align="center" prop="campusName" />
      <el-table-column label="校区地址" align="center" prop="campusAddress" show-overflow-tooltip />
      <el-table-column label="显示顺序" align="center" prop="orderNum" />
      <el-table-column label="状态" align="center" prop="status"><template slot-scope="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['brm:campus:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['brm:campus:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !campusList.length" description="暂无基础资源数据，可调整筛选条件或新增" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="500px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="校区名称" prop="campusName"><el-input v-model="form.campusName" placeholder="请输入校区名称" /></el-form-item>
        <el-form-item label="校区地址" prop="campusAddress"><el-input v-model="form.campusAddress" placeholder="请输入校区地址" /></el-form-item>
        <el-form-item label="显示顺序"><el-input-number v-model="form.orderNum" :min="0" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listCampus, getCampus, delCampus, addCampus, updateCampus } from "@/api/brm/campus"
import dialogGuard from "@/utils/dialogGuard"
import scrollToError from "@/utils/scrollToError"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"
export default {
  mixins: [dialogGuard, scrollToError, crudPage],
  name: "Campus", dicts: ['sys_normal_disable'],
  crud: {
    api: { list: listCampus, get: getCampus, add: addCampus, update: updateCampus, del: delCampus },
    idKey: 'campusId',
    listKey: 'campusList',
    entity: '校区',
    query: { campusName: null, status: null },
    form: () => ({ campusId: null, campusName: null, campusAddress: null, orderNum: 0, status: "0" }),
    exportUrl: 'brm/campus/export'
  },
  data() { return { rules: { campusName: [req("校区名称")] } } },
  created() { this.getList() }
}
</script>
