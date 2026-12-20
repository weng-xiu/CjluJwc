<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="88px">
      <el-form-item label="配置名称" prop="configName"><el-input v-model="queryParams.configName" placeholder="请输入配置名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>

    <el-alert v-if="effective" :title="'当前生效口径：' + effective.configName + '（GPA≥' + effective.gpaThreshold + '，学位课' + yn(effective.requireDegreeCourse) + '，外语' + yn(effective.requireForeignLanguage) + '，论文' + yn(effective.requireThesis) + '，成果' + yn(effective.requireAchievement) + '）'" type="info" :closable="false" show-icon style="margin-bottom:12px" />

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['sam:degreeConfig:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['sam:degreeConfig:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['sam:degreeConfig:remove']">删除</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !configList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !configList.length" :rows="6">
    <el-table v-loading="loading" :data="configList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="配置名称" align="center" prop="configName" :show-overflow-tooltip="true" />
      <el-table-column label="GPA门槛" align="center" prop="gpaThreshold" width="90" />
      <el-table-column label="学位课" align="center" prop="requireDegreeCourse" width="80"><template slot-scope="scope"><el-tag :type="scope.row.requireDegreeCourse==='1'?'danger':'info'" size="mini">{{ yn(scope.row.requireDegreeCourse) }}</el-tag></template></el-table-column>
      <el-table-column label="外语" align="center" prop="requireForeignLanguage" width="80"><template slot-scope="scope"><el-tag :type="scope.row.requireForeignLanguage==='1'?'danger':'info'" size="mini">{{ yn(scope.row.requireForeignLanguage) }}</el-tag></template></el-table-column>
      <el-table-column label="论文" align="center" prop="requireThesis" width="80"><template slot-scope="scope"><el-tag :type="scope.row.requireThesis==='1'?'danger':'info'" size="mini">{{ yn(scope.row.requireThesis) }}</el-tag></template></el-table-column>
      <el-table-column label="学术成果" align="center" prop="requireAchievement" width="90"><template slot-scope="scope"><el-tag :type="scope.row.requireAchievement==='1'?'danger':'info'" size="mini">{{ yn(scope.row.requireAchievement) }}</el-tag></template></el-table-column>
      <el-table-column label="默认" align="center" prop="isDefault" width="70"><template slot-scope="scope"><el-tag v-if="scope.row.isDefault==='1'" type="success" size="mini">默认</el-tag></template></el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="70"><template slot-scope="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['sam:degreeConfig:edit']">修改</el-button>
          <el-button v-if="scope.row.isDefault!=='1'" size="mini" type="text" icon="el-icon-star-off" @click="handleSetDefault(scope.row)" v-hasPermi="['sam:degreeConfig:edit']">设为默认</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['sam:degreeConfig:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !configList.length" description="暂无学籍学位数据，可调整筛选条件或先发起对应业务" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>

    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="120px">
        <el-form-item label="配置名称" prop="configName"><el-input v-model="form.configName" placeholder="请输入配置名称" /></el-form-item>
        <el-form-item label="GPA门槛" prop="gpaThreshold"><el-input-number v-model="form.gpaThreshold" :min="0" :max="5" :step="0.1" :precision="2" controls-position="right" /></el-form-item>
        <el-form-item label="要求学位课"><el-radio-group v-model="form.requireDegreeCourse"><el-radio label="1">强制</el-radio><el-radio label="0">不强制</el-radio></el-radio-group></el-form-item>
        <el-form-item label="要求外语"><el-radio-group v-model="form.requireForeignLanguage"><el-radio label="1">强制</el-radio><el-radio label="0">不强制</el-radio></el-radio-group></el-form-item>
        <el-form-item label="要求论文"><el-radio-group v-model="form.requireThesis"><el-radio label="1">强制</el-radio><el-radio label="0">不强制</el-radio></el-radio-group></el-form-item>
        <el-form-item label="要求学术成果"><el-radio-group v-model="form.requireAchievement"><el-radio label="1">强制</el-radio><el-radio label="0">不强制</el-radio></el-radio-group></el-form-item>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" placeholder="请输入备注" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>
  </div>
</template>

<script>
import { listDegreeConfig, getDegreeConfig, delDegreeConfig, addDegreeConfig, updateDegreeConfig, setDefaultDegreeConfig, getEffectiveDegreeConfig } from "@/api/sam/degreeConfig"
import dialogGuard from "@/utils/dialogGuard"
import scrollToError from "@/utils/scrollToError"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"
export default {
  mixins: [dialogGuard, scrollToError, crudPage],
  name: "DegreeConfig",
  dicts: ['sys_normal_disable'],
  crud: {
    api: { list: listDegreeConfig, get: getDegreeConfig, add: addDegreeConfig, update: updateDegreeConfig, del: delDegreeConfig },
    idKey: 'configId',
    listKey: 'configList',
    entity: '学位审核条件',
    query: { configName: null, status: null },
    form: () => ({ configId: null, configName: null, gpaThreshold: 2.0, requireDegreeCourse: "1", requireForeignLanguage: "0", requireThesis: "0", requireAchievement: "0", isDefault: "0", status: "0", remark: null }),
    deleteConfirm() { return '是否确认删除选中的学位审核条件配置？默认配置不可删除。' },
    afterSubmit() { this.getEffective() },
    afterDelete() { this.getEffective() }
  },
  data() {
    return {
      effective: null,
      rules: {
        configName: [req("配置名称")],
        gpaThreshold: [req("GPA门槛")]
      }
    }
  },
  created() { this.getList(); this.getEffective() },
  methods: {
    yn(v) { return v === '1' ? '需合格' : '不强制' },
    getEffective() { getEffectiveDegreeConfig().then(res => { this.effective = res.data }) },
    handleSetDefault(row) {
      this.$modal.confirm('确认将「' + row.configName + '」设为默认生效配置？').then(() => setDefaultDegreeConfig(row.configId))
        .then(() => { this.$modal.msgSuccess("设置成功"); this.getList(); this.getEffective() }).catch(() => {})
    }
  }
}
</script>
