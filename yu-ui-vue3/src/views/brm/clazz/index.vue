<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="班级名称" prop="className"><el-input v-model="queryParams.className" placeholder="请输入班级名称" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="所属院系" prop="deptId"><el-select v-model="queryDeptId" placeholder="请选择院系" clearable filterable @change="handleQueryDeptChange"><el-option v-for="d in deptList" :key="d.deptId" :label="d.deptName" :value="d.deptId"/></el-select></el-form-item>
      <el-form-item label="所属专业" prop="majorId"><el-select v-model="queryParams.majorId" placeholder="请选择专业" clearable filterable><el-option v-for="m in queryMajorList" :key="m.majorId" :label="m.majorName" :value="m.majorId"/></el-select></el-form-item>
      <el-form-item label="年级" prop="grade"><el-select v-model="queryParams.grade" placeholder="请选择年级" clearable><el-option v-for="dict in dict.type.brm_grade" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['brm:class:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['brm:class:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['brm:class:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['brm:class:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !clazzList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !clazzList.length" :rows="6">
    <el-table v-loading="loading" :data="clazzList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="班级编码" align="center" prop="classCode" />
      <el-table-column label="班级名称" align="center" prop="className" />
      <el-table-column label="所属院系" align="center" prop="deptName" />
      <el-table-column label="所属专业" align="center" prop="majorName" />
      <el-table-column label="年级" align="center" prop="grade"><template #default="scope"><dict-tag :options="dict.type.brm_grade" :value="scope.row.grade"/></template></el-table-column>
      <el-table-column label="学生人数" align="center" prop="studentCount" />
      <el-table-column label="状态" align="center" prop="status"><template #default="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['brm:class:edit']">修改</el-button>
          <el-button size="small" link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['brm:class:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !clazzList.length" description="暂无班级数据，可调整查询条件或新增班级" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="500px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="班级编码" prop="classCode"><el-input v-model="form.classCode" placeholder="请输入班级编码" /></el-form-item>
        <el-form-item label="班级名称" prop="className"><el-input v-model="form.className" placeholder="请输入班级名称" /></el-form-item>
        <el-form-item label="所属院系">
          <el-select v-model="selectedDeptId" placeholder="请选择院系" clearable filterable @change="handleDeptChange">
            <el-option v-for="d in deptList" :key="d.deptId" :label="d.deptName" :value="d.deptId"/>
          </el-select>
        </el-form-item>
        <el-form-item label="所属专业" prop="majorId">
          <el-select v-model="form.majorId" placeholder="请先选择院系" clearable filterable :disabled="!selectedDeptId">
            <el-option v-for="m in majorList" :key="m.majorId" :label="m.majorName" :value="m.majorId"/>
          </el-select>
        </el-form-item>
        <el-form-item label="年级" prop="grade"><el-select v-model="form.grade" placeholder="请选择年级" style="width:100%"><el-option v-for="dict in dict.type.brm_grade" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
        <el-form-item label="学生人数"><el-input-number v-model="form.studentCount" :min="0" /></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :value="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>
  </div>
</template>
<script>
// Vue3 迁移：el-icon-* → 图标组件名；slot-scope → #default；:visible.sync → v-model；.sync → v-model:xxx；
// type="text" → link；el-radio :label → :value；size mini → small。业务逻辑与 Vue2 保持一致。
import { listClazz, getClazz, delClazz, addClazz, updateClazz } from "@/api/brm/clazz"
import { listDept } from "@/api/brm/dept"
import { listMajor, getMajor } from "@/api/brm/major"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"
export default {
  name: "Clazz", dicts: ['sys_normal_disable', 'brm_grade'],
  mixins: [dialogGuard, crudPage],
  guardWatch: ['selectedDeptId'],
  crud: {
    api: { list: listClazz, get: getClazz, add: addClazz, update: updateClazz, del: delClazz },
    idKey: 'classId',
    listKey: 'clazzList',
    entity: '班级',
    query: { className: null, majorId: null, grade: null, status: null },
    form: () => ({ classId: null, classCode: null, className: null, majorId: null, grade: null, studentCount: 0, status: "0" }),
    exportUrl: 'brm/clazz/export',
    // 院系/专业联动下拉不随 queryParams 重置，需单独清空
    afterResetQuery() { this.queryDeptId = null; this.queryMajorList = [] },
    onOpen() { this.selectedDeptId = null; this.majorList = [] }
  },
  data() { return { deptList: [], majorList: [], queryMajorList: [], selectedDeptId: null, queryDeptId: null,
    rules: { classCode: [req("班级编码")], className: [req("班级名称")], majorId: [{ required: true, message: "请选择专业", trigger: "change" }] } }
  },
  created() { this.loadDepts(); this.getList() },
  methods: {
    loadDepts() { listDept({ pageNum: 1, pageSize: 200 }).then(response => { this.deptList = response.data }) },
    handleQueryDeptChange(deptId) {
      this.queryParams.majorId = null
      this.queryMajorList = []
      if (deptId) {
        listMajor({ deptId: deptId, pageNum: 1, pageSize: 200 }).then(response => { this.queryMajorList = response.rows })
      }
    },
    handleDeptChange(deptId) {
      this.form.majorId = null
      this.majorList = []
      if (deptId) {
        listMajor({ deptId: deptId, pageNum: 1, pageSize: 200 }).then(response => { this.majorList = response.rows })
      }
    },
    // 专业是院系的下级：回填表单后要按专业反查院系并重载专业下拉，故覆盖 mixin 默认实现
    handleUpdate(row) {
      this.reset(); this.selectedDeptId = null; this.majorList = [];
      const classId = row.classId || this.ids;
      getClazz(classId).then(response => {
        this.form = response.data;
        if (this.form.majorId) {
          getMajor(this.form.majorId).then(majorRes => {
            this.selectedDeptId = majorRes.data.deptId;
            listMajor({ deptId: this.selectedDeptId, pageNum: 1, pageSize: 200 }).then(r => {
              this.majorList = r.rows;
              this.open = true; this.title = "修改班级";
              this.captureDialogSnapshot();
            });
          });
        } else {
          this.open = true; this.title = "修改班级";
          this.captureDialogSnapshot();
        }
      });
    }
  }
}
</script>
