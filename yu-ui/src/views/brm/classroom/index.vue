<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="教室名称" prop="classroomName"><el-input v-model="queryParams.classroomName" placeholder="请输入教室名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="所属校区" prop="campusId"><el-select v-model="queryParams.campusId" placeholder="请选择校区" clearable @change="handleQueryCampusChange"><el-option v-for="item in campusList" :key="item.campusId" :label="item.campusName" :value="item.campusId"/></el-select></el-form-item>
      <el-form-item label="教学楼" prop="buildingId"><el-select v-model="queryParams.buildingId" placeholder="请选择教学楼" clearable><el-option v-for="item in queryBuildingList" :key="item.buildingId" :label="item.buildingName" :value="item.buildingId"/></el-select></el-form-item>
      <el-form-item label="教室类型" prop="typeId"><el-select v-model="queryParams.typeId" placeholder="请选择教室类型" clearable><el-option v-for="item in typeList" :key="item.typeId" :label="item.typeName" :value="item.typeId"/></el-select></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['brm:classroom:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['brm:classroom:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['brm:classroom:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['brm:classroom:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="el-icon-upload2" size="mini" @click="handleImport" v-hasPermi="['brm:classroom:import']">导入</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !classroomList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !classroomList.length" :rows="6">
    <el-table v-loading="loading" :data="classroomList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="教室名称" align="center" prop="classroomName" />
      <el-table-column label="所属教学楼" align="center" prop="buildingName" />
      <el-table-column label="教室类型" align="center" prop="typeName" />
      <el-table-column label="容纳人数" align="center" prop="capacity" />
      <el-table-column label="状态" align="center" prop="status"><template slot-scope="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['brm:classroom:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['brm:classroom:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !classroomList.length" description="暂无基础资源数据，可调整筛选条件或新增" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="500px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="教室名称" prop="classroomName"><el-input v-model="form.classroomName" placeholder="请输入教室名称" /></el-form-item>
        <el-form-item label="所属校区" prop="campusId"><el-select v-model="form.campusId" placeholder="请选择所属校区" style="width:100%" @change="handleFormCampusChange"><el-option v-for="item in campusList" :key="item.campusId" :label="item.campusName" :value="item.campusId"/></el-select></el-form-item>
        <el-form-item label="所属教学楼" prop="buildingId"><el-select v-model="form.buildingId" placeholder="请选择所属教学楼" style="width:100%"><el-option v-for="item in formBuildingList" :key="item.buildingId" :label="item.buildingName" :value="item.buildingId"/></el-select></el-form-item>
        <el-form-item label="教室类型" prop="typeId"><el-select v-model="form.typeId" placeholder="请选择教室类型" style="width:100%"><el-option v-for="item in typeList" :key="item.typeId" :label="item.typeName" :value="item.typeId"/></el-select></el-form-item>
        <el-form-item label="容纳人数"><el-input-number v-model="form.capacity" :min="0" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>

    <!-- P7：教室导入对话框 -->
    <excel-import-dialog
      ref="importClassroomRef"
      title="教室导入"
      action="/brm/classroom/importData"
      template-action="/brm/classroom/importTemplate"
      template-file-name="classroom_template"
      update-support-label="是否更新已存在的教室（按教学楼+教室名称匹配）"
      @success="getList" />
  </div>
</template>
<script>
import { listClassroom, getClassroom, delClassroom, addClassroom, updateClassroom } from "@/api/brm/classroom"
import { listCampus } from "@/api/brm/campus"
import { listBuilding } from "@/api/brm/building"
import { listRoomtype } from "@/api/brm/roomtype"
import ExcelImportDialog from "@/components/ExcelImportDialog"
import dialogGuard from "@/utils/dialogGuard"
import scrollToError from "@/utils/scrollToError"
import crudPage from "@/mixins/crudPage"
import { req, reqChange } from "@/utils/validate"
export default {
  mixins: [dialogGuard, scrollToError, crudPage],
  name: "Classroom", dicts: ['sys_normal_disable'],
  components: { ExcelImportDialog },
  crud: {
    api: { list: listClassroom, get: getClassroom, add: addClassroom, update: updateClassroom, del: delClassroom },
    idKey: 'classroomId',
    listKey: 'classroomList',
    entity: '教室',
    query: { classroomName: null, campusId: null, buildingId: null, typeId: null, status: null },
    form: () => ({ classroomId: null, classroomName: null, campusId: null, buildingId: null, typeId: null, capacity: 0, status: "0" }),
    exportUrl: 'brm/classroom/export',
    afterReset() { this.formBuildingList = [] },
    onOpen(action) {
      if (action === 'edit') {
        const b = this.allBuildingList.find(x => x.buildingId === this.form.buildingId)
        if (b) {
          this.form.campusId = b.campusId
          this.formBuildingList = this.allBuildingList.filter(x => x.campusId === b.campusId)
        }
      }
    }
  },
  data() {
    return {
      campusList: [], allBuildingList: [], queryBuildingList: [], formBuildingList: [], typeList: [],
      rules: { classroomName: [req("教室名称")], buildingId: [reqChange("所属教学楼")], typeId: [reqChange("教室类型")] }
    }
  },
  created() { this.getList(); this.loadBaseData() },
  methods: {
    loadBaseData() {
      listCampus({ pageNum: 1, pageSize: 999 }).then(response => { this.campusList = response.rows })
      listRoomtype({ pageNum: 1, pageSize: 999 }).then(response => { this.typeList = response.rows })
      listBuilding({ pageNum: 1, pageSize: 999 }).then(response => { this.allBuildingList = response.rows })
    },
    handleQueryCampusChange(campusId) { this.queryParams.buildingId = null; this.queryBuildingList = this.allBuildingList.filter(b => b.campusId === campusId) },
    handleFormCampusChange(campusId) { this.form.buildingId = null; this.formBuildingList = this.allBuildingList.filter(b => b.campusId === campusId) },
    /** P7：打开导入对话框 */
    handleImport() { this.$refs.importClassroomRef.open() }
  }
}
</script>
