<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="算法代码" prop="algorithmCode"><el-input v-model="queryParams.algorithmCode" placeholder="请输入算法代码" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="算法名称" prop="algorithmName"><el-input v-model="queryParams.algorithmName" placeholder="请输入算法名称" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['aem:gpaConfig:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['aem:gpaConfig:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['aem:gpaConfig:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['aem:gpaConfig:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !gpaConfigList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !gpaConfigList.length" :rows="6">
    <el-table v-loading="loading" :data="gpaConfigList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="配置ID" align="center" prop="configId" width="80" />
      <el-table-column label="算法代码" align="center" prop="algorithmCode" />
      <el-table-column label="算法名称" align="center" prop="algorithmName" />
      <el-table-column label="是否默认" align="center" prop="isDefault"><template #default="scope"><dict-tag :options="dict.type.sys_yes_no" :value="scope.row.isDefault"/></template></el-table-column>
      <el-table-column label="状态" align="center" prop="status"><template #default="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="280">
        <template #default="scope">
          <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['aem:gpaConfig:edit']">修改</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['aem:gpaConfig:remove']">删除</el-button>
          <el-button size="small" link icon="Star" @click="handleSetDefault(scope.row)" v-hasPermi="['aem:gpaConfig:edit']">设为默认</el-button>
          <el-button size="small" link icon="Operation" @click="handleMapping(scope.row)" v-hasPermi="['aem:gpaConfig:edit']">配置映射</el-button>
          <el-button size="small" link icon="Refresh" @click="handleRecalculate(scope.row)" v-hasPermi="['aem:gpaConfig:edit']">重算GPA</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !gpaConfigList.length" description="暂无GPA算法配置，可调整查询条件或新增算法" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="算法代码" prop="algorithmCode"><el-input v-model="form.algorithmCode" placeholder="请输入算法代码" /></el-form-item>
        <el-form-item label="算法名称" prop="algorithmName"><el-input v-model="form.algorithmName" placeholder="请输入算法名称" /></el-form-item>
        <el-form-item label="算法描述" prop="description"><el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入算法描述" /></el-form-item>
        <el-form-item label="状态" prop="status"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio></el-radio-group></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>
    <mapping-dialog v-model:visible="mappingOpen" :configId="mappingConfigId" @success="getList" />
  </div>
</template>
<script>
import { ElMessageBox } from 'element-plus'
import { listGpaConfig, getGpaConfig, delGpaConfig, addGpaConfig, updateGpaConfig, setDefault, recalculateGpa } from "@/api/aem/gpaConfig"
import MappingDialog from "./mappingDialog"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"
export default {
  name: "GpaConfig",
  dicts: ['sys_yes_no', 'sys_normal_disable'],
  components: { MappingDialog },
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listGpaConfig, get: getGpaConfig, add: addGpaConfig, update: updateGpaConfig, del: delGpaConfig },
    idKey: 'configId',
    listKey: 'gpaConfigList',
    entity: 'GPA算法配置',
    query: { algorithmCode: null, algorithmName: null, status: null },
    form: () => ({ configId: null, algorithmCode: null, algorithmName: null, description: null, isDefault: "0", status: "0" }),
    exportUrl: 'aem/gpaConfig/export'
  },
  data() {
    return {
      mappingOpen: false,
      mappingConfigId: null,
      rules: {
        algorithmCode: [req("算法代码")],
        algorithmName: [req("算法名称")]
      }
    }
  },
  created() { this.getList() },
  methods: {
    handleSetDefault(row) {
      this.$modal.confirm('是否确认将"' + row.algorithmName + '"设为默认算法？').then(function() { return setDefault(row.configId) }).then(() => { this.getList(); this.$modal.msgSuccess("设置成功") }).catch(() => {})
    },
    handleMapping(row) {
      this.mappingConfigId = row.configId;
      this.mappingOpen = true;
    },
    handleRecalculate(row) {
      ElMessageBox.prompt('请输入学期ID', '重算GPA', { confirmButtonText: '确定', cancelButtonText: '取消', inputPattern: /^\d+$/, inputErrorMessage: '学期ID必须为数字' }).then(({ value }) => {
        recalculateGpa({ semesterId: value, algorithmCode: row.algorithmCode }).then(() => { this.$modal.msgSuccess("重算完成") })
      }).catch(() => {})
    }
  }
}
</script>
