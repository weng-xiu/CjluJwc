<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="环节名称" prop="stepName"><el-input v-model="queryParams.stepName" placeholder="请输入环节名称" clearable style="width:180px" @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择" clearable style="width:120px">
          <el-option label="启用" value="0"/><el-option label="停用" value="1"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['sam:procedureStep:add']">新增环节</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['sam:procedureStep:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['sam:procedureStep:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !list.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !list.length" :rows="6">
    <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center"/>
      <el-table-column label="环节编码" align="center" prop="stepKey" width="150"/>
      <el-table-column label="环节名称" align="center" prop="stepName" :show-overflow-tooltip="true"/>
      <el-table-column label="排序" align="center" prop="orderNum" width="70"/>
      <el-table-column label="是否必办" align="center" prop="requiredFlag" width="90">
        <template #default="scope"><el-tag :type="scope.row.requiredFlag==='1'?'danger':'info'" size="small">{{ scope.row.requiredFlag==='1'?'必办':'可选' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="自动判定数据源" align="center" prop="autoCheckType" width="140">
        <template #default="scope"><dict-tag :options="dict.type.sam_step_auto_check" :value="scope.row.autoCheckType"/></template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="90">
        <template #default="scope"><el-tag :type="scope.row.status==='0'?'success':'info'" size="small">{{ scope.row.status==='0'?'启用':'停用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="150" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['sam:procedureStep:edit']">修改</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['sam:procedureStep:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !list.length" description="暂无离校环节，可调整查询条件或新增环节" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>

    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="环节编码" prop="stepKey"><el-input v-model="form.stepKey" placeholder="如 LIBRARY / 自定义大写字母" :disabled="form.stepId!=null"/></el-form-item>
        <el-form-item label="环节名称" prop="stepName"><el-input v-model="form.stepName" placeholder="请输入环节名称"/></el-form-item>
        <el-form-item label="排序" prop="orderNum"><el-input-number v-model="form.orderNum" :min="0" controls-position="right"/></el-form-item>
        <el-form-item label="是否必办" prop="requiredFlag"><el-radio-group v-model="form.requiredFlag"><el-radio value="1">必办</el-radio><el-radio value="0">可选</el-radio></el-radio-group></el-form-item>
        <el-form-item label="自动判定数据源" prop="autoCheckType">
          <el-select v-model="form.autoCheckType" placeholder="请选择" style="width:100%">
            <el-option v-for="dict in dict.type.sam_step_auto_check" :key="dict.value" :label="dict.label" :value="dict.value"/>
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio value="0">启用</el-radio><el-radio value="1">停用</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" placeholder="请输入备注"/></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
// Vue2→Vue3 迁移：el-icon-* → 图标组件名；slot-scope → #default；:visible.sync → v-model；
// .sync → v-model:xxx；slot="footer" → <template #footer>；type="text" → link；size mini → small；
// el-radio label → value；@keyup.enter.native → @keyup.enter。业务逻辑与 Vue2 保持一致。
import { listProcedureStep, getProcedureStep, addProcedureStep, updateProcedureStep, delProcedureStep } from "@/api/sam/procedureStep"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"

export default {
  name: "ProcedureStep",
  dicts: ['sam_step_auto_check'],
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listProcedureStep, get: getProcedureStep, add: addProcedureStep, update: updateProcedureStep, del: delProcedureStep },
    idKey: 'stepId',
    listKey: 'list',
    entity: '离校环节',
    query: { stepName: null, status: null },
    form: () => ({ stepId: null, stepKey: null, stepName: null, orderNum: 0, requiredFlag: "1", autoCheckType: "NONE", status: "0", remark: null }),
    deleteConfirm() { return '是否确认删除选中的环节？已有办理明细的环节建议改为停用。' },
    exportUrl: 'sam/procedureStep/export'
  },
  data() {
    return {
      rules: {
        stepKey: [req("环节编码")],
        stepName: [req("环节名称")]
      }
    }
  },
  created() { this.getList() }
}
</script>
