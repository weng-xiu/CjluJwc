<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="任职岗位" prop="positionTitle"><el-input v-model="queryParams.positionTitle" placeholder="请输入任职岗位" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="是否现任" prop="isCurrent"><el-select v-model="queryParams.isCurrent" placeholder="请选择是否现任" clearable><el-option label="是" value="0"/><el-option label="否" value="1"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['brm:position:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['brm:position:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['brm:position:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['brm:position:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !positionList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !positionList.length" :rows="6">
    <el-table v-loading="loading" :data="positionList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="教师ID" align="center" prop="teacherId" />
      <el-table-column label="任职院系" align="center" prop="deptId" />
      <el-table-column label="任职岗位" align="center" prop="positionTitle" />
      <el-table-column label="开始日期" align="center" prop="startDate" width="180"><template #default="scope"><span>{{ parseTime(scope.row.startDate, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="结束日期" align="center" prop="endDate" width="180"><template #default="scope"><span>{{ parseTime(scope.row.endDate, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="是否现任" align="center" prop="isCurrent"><template #default="scope"><dict-tag :options="dict.type.sys_yes_no" :value="scope.row.isCurrent"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['brm:position:edit']">修改</el-button>
          <el-button size="small" link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['brm:position:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !positionList.length" description="暂无教师任职记录，可调整查询条件或新增任职" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="500px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="教师ID" prop="teacherId"><el-input v-model="form.teacherId" placeholder="请输入教师ID" /></el-form-item>
        <el-form-item label="任职院系" prop="deptId"><el-input v-model="form.deptId" placeholder="请输入任职院系ID" /></el-form-item>
        <el-form-item label="任职岗位" prop="positionTitle"><el-input v-model="form.positionTitle" placeholder="请输入任职岗位" /></el-form-item>
        <el-form-item label="开始日期" prop="startDate"><el-date-picker clearable v-model="form.startDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择开始日期" /></el-form-item>
        <el-form-item label="结束日期" prop="endDate"><el-date-picker clearable v-model="form.endDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择结束日期" /></el-form-item>
        <el-form-item label="是否现任"><el-radio-group v-model="form.isCurrent"><el-radio v-for="dict in dict.type.sys_yes_no" :key="dict.value" :value="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>
  </div>
</template>
<script>
// Vue3 迁移：el-icon-* → 图标组件名；slot-scope → #default；:visible.sync → v-model；.sync → v-model:xxx；
// type="text" → link；el-radio :label → :value；size mini → small；value-format yyyy-MM-dd → YYYY-MM-DD。业务逻辑与 Vue2 保持一致。
import { listPosition, getPosition, delPosition, addPosition, updatePosition } from "@/api/brm/position"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"
export default {
  name: "Position", dicts: ['sys_yes_no'],
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listPosition, get: getPosition, add: addPosition, update: updatePosition, del: delPosition },
    idKey: 'posId',
    listKey: 'positionList',
    entity: '任职',
    titles: { add: '添加教师任职', edit: '修改教师任职' },
    query: { positionTitle: null, isCurrent: null },
    form: () => ({ posId: null, teacherId: null, deptId: null, positionTitle: null, startDate: null, endDate: null, isCurrent: "0" }),
    exportUrl: 'brm/position/export'
  },
  data() { return { rules: { teacherId: [req("教师ID")], positionTitle: [req("任职岗位")] } } },
  created() { this.getList() }
}
</script>
