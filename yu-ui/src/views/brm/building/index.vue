<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="教学楼名称" prop="buildingName"><el-input v-model="queryParams.buildingName" placeholder="请输入教学楼名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="所属校区" prop="campusId"><el-select v-model="queryParams.campusId" placeholder="请选择所属校区" clearable><el-option v-for="item in campusList" :key="item.campusId" :label="item.campusName" :value="item.campusId"/></el-select></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['brm:building:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['brm:building:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['brm:building:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['brm:building:export']">导出</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !buildingList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !buildingList.length" :rows="6">
    <el-table v-loading="loading" :data="buildingList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="教学楼名称" align="center" prop="buildingName" />
      <el-table-column label="教学楼编码" align="center" prop="buildingCode" />
      <el-table-column label="所属校区" align="center" prop="campusName" />
      <el-table-column label="楼层数" align="center" prop="floorCount" />
      <el-table-column label="状态" align="center" prop="status"><template slot-scope="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['brm:building:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['brm:building:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !buildingList.length" description="暂无教学楼数据，可调整查询条件或新增教学楼" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" :before-close="guardedBeforeClose" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="教学楼名称" prop="buildingName"><el-input v-model="form.buildingName" placeholder="请输入教学楼名称" /></el-form-item>
        <el-form-item label="教学楼编码" prop="buildingCode"><el-input v-model="form.buildingCode" placeholder="请输入教学楼编码" /></el-form-item>
        <el-form-item label="所属校区" prop="campusId"><el-select v-model="form.campusId" placeholder="请选择所属校区" style="width:100%"><el-option v-for="item in campusList" :key="item.campusId" :label="item.campusName" :value="item.campusId"/></el-select></el-form-item>
        <el-form-item label="楼层数"><el-input-number v-model="form.floorCount" :min="1" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listBuilding, getBuilding, delBuilding, addBuilding, updateBuilding } from "@/api/brm/building"
import { listCampus } from "@/api/brm/campus"
import { required, requiredSelect } from "@/utils/validateRules"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
export default {
  mixins: [dialogGuard, crudPage],
  name: "Building", dicts: ['sys_normal_disable'],
  crud: {
    api: { list: listBuilding, get: getBuilding, add: addBuilding, update: updateBuilding, del: delBuilding },
    idKey: 'buildingId',
    listKey: 'buildingList',
    entity: '教学楼',
    query: { buildingName: null, campusId: null, status: null },
    form: () => ({ buildingId: null, buildingName: null, buildingCode: null, campusId: null, floorCount: 1, status: "0" }),
    exportUrl: 'brm/building/export'
  },
  data() {
    return {
      campusList: [],
      rules: {
        buildingName: [required("教学楼名称")],
        campusId: [requiredSelect("所属校区")]
      }
    }
  },
  created() { this.getList(); this.loadCampus() },
  methods: {
    loadCampus() { listCampus({ pageNum: 1, pageSize: 999 }).then(response => { this.campusList = response.rows }) }
  }
}
</script>
