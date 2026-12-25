<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="问卷ID" prop="questionnaireId"><el-input v-model="queryParams.questionnaireId" placeholder="请输入问卷ID" clearable @keyup.enter="handleQuery"/></el-form-item>
      <el-form-item label="问题类型" prop="questionType"><el-select v-model="queryParams.questionType" placeholder="请选择问题类型" clearable><el-option v-for="dict in dict.type.aem_question_type" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['aem:question:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['aem:question:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['aem:question:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['aem:question:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="Upload" size="small" @click="handleImport" v-hasPermi="['aem:question:import']">导入</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !questionList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !questionList.length" :rows="6">
    <el-table v-loading="loading" :data="questionList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="问卷ID" align="center" prop="questionnaireId" />
      <el-table-column label="问题类型" align="center" prop="questionType"><template #default="scope"><dict-tag :options="dict.type.aem_question_type" :value="scope.row.questionType"/></template></el-table-column>
      <el-table-column label="问题内容" align="center" prop="questionContent" :show-overflow-tooltip="true" />
      <el-table-column label="排序号" align="center" prop="sortOrder" />
      <el-table-column label="最高评分" align="center" prop="maxScore" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['aem:question:edit']">修改</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['aem:question:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !questionList.length" description="暂无评教题目，可调整查询条件、新增或导入题目" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="问卷ID" prop="questionnaireId"><el-input v-model="form.questionnaireId" placeholder="请输入问卷ID" /></el-form-item>
        <el-form-item label="问题类型" prop="questionType"><el-select v-model="form.questionType" placeholder="请选择问题类型" style="width:100%"><el-option v-for="dict in dict.type.aem_question_type" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
        <el-form-item label="问题内容" prop="questionContent"><el-input v-model="form.questionContent" type="textarea" placeholder="请输入问题内容" /></el-form-item>
        <el-form-item label="排序号" prop="sortOrder"><el-input-number v-model="form.sortOrder" placeholder="请输入排序号" :min="0" style="width:100%" /></el-form-item>
        <el-form-item label="最高评分" prop="maxScore"><el-input-number v-model="form.maxScore" placeholder="请输入最高评分" :min="0" :precision="1" style="width:100%" /></el-form-item>
        <el-form-item label="选项JSON" prop="optionsJson"><el-input v-model="form.optionsJson" type="textarea" placeholder='请输入选项JSON,如[{"label":"A","value":"A"}]' /></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>

    <import-excel-dialog
      ref="importDialog"
      title="评教题目导入"
      tip="请按模板填写问卷ID、问题类型(0单选/1多选/2评分/3文本)、问题内容等。"
      :import-api="importQuestion"
      template-url="aem/question/importTemplate"
      template-name="question_template"
      @success="getList"/>
  </div>
</template>
<script>
import { listQuestion, getQuestion, delQuestion, addQuestion, updateQuestion, importQuestion } from "@/api/aem/evaluationQuestion"
import { req } from "@/utils/validate"
import ImportExcelDialog from "../components/ImportExcelDialog"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
export default {
  name: "Question",
  components: { ImportExcelDialog },
  dicts: ['aem_question_type'],
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listQuestion, get: getQuestion, add: addQuestion, update: updateQuestion, del: delQuestion },
    idKey: 'questionId',
    listKey: 'questionList',
    entity: '评教问题',
    query: { questionnaireId: null, questionType: null },
    form: () => ({ questionId: null, questionnaireId: null, questionType: "0", questionContent: null, sortOrder: null, maxScore: null, optionsJson: null }),
    exportUrl: 'aem/question/export'
  },
  data() { return { rules: { questionContent: [req("问题内容")] } } },
  created() { this.getList() },
  methods: {
    // 注册为实例方法，模板才能把导入接口作为 prop 传给子组件
    importQuestion,
    handleImport() { this.$refs.importDialog.open() }
  }
}
</script>
