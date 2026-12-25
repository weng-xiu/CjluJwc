<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学生ID" prop="studentId"><el-input v-model="queryParams.studentId" placeholder="请输入学生ID" clearable/></el-form-item>
      <el-form-item label="学位类型" prop="degreeType"><el-input v-model="queryParams.degreeType" placeholder="请输入学位类型" clearable/></el-form-item>
      <el-form-item label="审核状态" prop="reviewStatus"><el-select v-model="queryParams.reviewStatus" placeholder="请选择" clearable><el-option label="待审" value="0"/><el-option label="通过" value="1"/><el-option label="不通过" value="2"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button><el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['sam:degreeReview:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['sam:degreeReview:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['sam:degreeReview:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['sam:degreeReview:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="Cpu" size="small" @click="handleBatchReview" v-hasPermi="['sam:degreeReview:audit']">批量审核</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !list.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !list.length" :rows="6">
    <el-table v-loading="loading" :data="list" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学生ID" align="center" prop="studentId" />
      <el-table-column label="平均绩点" align="center" prop="gpa" />
      <el-table-column label="学位类型" align="center" prop="degreeType" />
      <el-table-column label="学位学科门类" align="center" prop="degreeField" />
      <el-table-column label="审核状态" align="center" prop="reviewStatus"><template #default="scope"><dict-tag :options="[{dictValue:'0',dictLabel:'待审'},{dictValue:'1',dictLabel:'通过'},{dictValue:'2',dictLabel:'不通过'}]" :value="scope.row.reviewStatus"/></template></el-table-column>
      <el-table-column label="审核日期" align="center" prop="reviewDate" width="180"><template #default="scope"><span>{{ parseTime(scope.row.reviewDate, '{y}-{m}-{d}') }}</span></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link icon="Cpu" @click="handleAutoReview(scope.row)" v-hasPermi="['sam:degreeReview:audit']">自动审核</el-button>
          <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['sam:degreeReview:edit']">修改</el-button>
          <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['sam:degreeReview:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !list.length" description="暂无学位审核记录，可调整查询条件或新增审核单" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" label-width="120px">
        <el-form-item label="学生ID" prop="studentId"><el-input v-model="form.studentId" placeholder="请输入学生ID" /></el-form-item>
        <el-form-item label="毕业审核ID" prop="graduationReviewId"><el-input v-model="form.graduationReviewId" placeholder="请输入毕业审核ID" /></el-form-item>
        <el-form-item label="平均绩点" prop="gpa"><el-input v-model="form.gpa" placeholder="请输入平均绩点" /></el-form-item>
        <el-form-item label="绩点是否合格"><el-radio-group v-model="form.isGpaQualified"><el-radio value="0">否</el-radio><el-radio value="1">是</el-radio></el-radio-group></el-form-item>
        <el-form-item label="学位课程是否合格"><el-radio-group v-model="form.isDegreeCourseQualified"><el-radio value="0">否</el-radio><el-radio value="1">是</el-radio></el-radio-group></el-form-item>
        <el-form-item label="论文是否合格"><el-radio-group v-model="form.isThesisQualified"><el-radio value="0">否</el-radio><el-radio value="1">是</el-radio></el-radio-group></el-form-item>
        <el-form-item label="学位类型" prop="degreeType"><el-input v-model="form.degreeType" placeholder="请输入学位类型" /></el-form-item>
        <el-form-item label="学位学科门类" prop="degreeField"><el-input v-model="form.degreeField" placeholder="请输入学位学科门类" /></el-form-item>
        <el-form-item label="审核状态"><el-select v-model="form.reviewStatus"><el-option label="待审" value="0"/><el-option label="通过" value="1"/><el-option label="不通过" value="2"/></el-select></el-form-item>
        <el-form-item label="审核日期" prop="reviewDate"><el-date-picker clearable v-model="form.reviewDate" type="date" value-format="YYYY-MM-DD" placeholder="请选择" /></el-form-item>
        <el-form-item label="审核人" prop="reviewer"><el-input v-model="form.reviewer" placeholder="请输入审核人" /></el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
      </template>
    </el-dialog>
    <!-- S1：批量自动审核对话框与结果 -->
    <el-dialog title="批量自动审核" v-model="batchOpen" width="680px" append-to-body>
      <el-form label-width="100px">
        <el-form-item label="学生ID列表">
          <el-input v-model="batchStudentIds" type="textarea" :rows="3" placeholder="多个学生ID以逗号/空格/换行分隔；勾选表格行可自动填入"/>
        </el-form-item>
      </el-form>
      <el-alert v-if="batchResult" :closable="false" type="info" :title="'共 ' + batchResult.total + ' 人，通过 ' + batchResult.passed + ' 人，不通过 ' + batchResult.rejected + ' 人'" class="mb8"/>
      <el-table v-if="batchResult && batchResult.details" :data="batchResult.details" size="small" max-height="260">
        <el-table-column label="学生ID" prop="studentId" width="90" align="center"/>
        <el-table-column label="结果" width="90" align="center">
          <template #default="scope"><dict-tag :options="[{dictValue:'1',dictLabel:'通过'},{dictValue:'2',dictLabel:'不通过'},{dictValue:'error',dictLabel:'异常'}]" :value="scope.row.reviewStatus"/></template>
        </el-table-column>
        <el-table-column label="审核意见" prop="reviewOpinion" show-overflow-tooltip/>
      </el-table>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="batchLoading" @click="submitBatchReview">开始审核</el-button>
          <el-button @click="batchOpen = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>
<script>
// Vue2→Vue3 迁移：el-icon-* → 图标组件名；slot-scope → #default；:visible.sync → v-model；
// .sync → v-model:xxx；slot="footer" → <template #footer>；type="text" → link；size mini → small；
// el-radio label → value；this.$alert → ElMessageBox.alert。业务逻辑与 Vue2 保持一致。
import { ElMessageBox } from 'element-plus'
import { listDegreeReview, getDegreeReview, delDegreeReview, addDegreeReview, updateDegreeReview, autoReviewDegree, batchReviewDegree } from "@/api/sam/degreeReview"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
export default {
  name: "DegreeReview",
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listDegreeReview, get: getDegreeReview, add: addDegreeReview, update: updateDegreeReview, del: delDegreeReview },
    idKey: 'reviewId',
    listKey: 'list',
    entity: '学位审核',
    query: { studentId: null, degreeType: null, reviewStatus: null },
    form: () => ({ reviewId: null, studentId: null, graduationReviewId: null, gpa: null, isGpaQualified: "0", isDegreeCourseQualified: "0", isThesisQualified: "0", degreeType: null, degreeField: null, reviewStatus: "0", reviewDate: null, reviewer: null, reviewOpinion: null, status: "0" }),
    deleteConfirm() { return '是否确认删除？' },
    afterSelectionChange(selection) { this.studentIds = selection.map(item => item.studentId) },
    exportUrl: 'sam/degreeReview/export'
  },
  data() { return {
    studentIds: [],
    batchOpen: false, batchLoading: false, batchStudentIds: "", batchResult: null,
    rules: {}
  } },
  created() { this.getList() },
  methods: {
    /** S1：单人自动审核 */
    handleAutoReview(row) {
      this.$modal.confirm('是否对学生ID「' + row.studentId + '」执行学位自动审核？').then(() => {
        return autoReviewDegree(row.studentId);
      }).then(response => {
        const r = response.data;
        this.$modal.msgSuccess("审核完成：" + (r.reviewStatus === "1" ? "通过" : "不通过"));
        ElMessageBox.alert(r.reviewOpinion || "无审核意见", "自动审核结果（学生ID " + r.studentId + "）", { customClass: "msg-box", confirmButtonText: "知道了" });
        this.getList();
      }).catch(() => {});
    },
    /** S1：打开批量审核对话框 */
    handleBatchReview() {
      this.batchResult = null;
      this.batchStudentIds = this.studentIds.join(",");
      this.batchOpen = true;
    },
    /** S1：提交批量审核 */
    submitBatchReview() {
      const ids = (this.batchStudentIds || "").split(/[,\s\n]+/).filter(s => s !== "").map(s => Number(s));
      if (ids.length === 0 || ids.some(n => isNaN(n))) { this.$modal.msgError("请输入正确的学生ID列表"); return; }
      this.batchLoading = true;
      batchReviewDegree(ids).then(response => {
        this.batchResult = response.data;
        this.$modal.msgSuccess("批量审核完成");
        this.getList();
      }).finally(() => { this.batchLoading = false; });
    }
  }
}
</script>
