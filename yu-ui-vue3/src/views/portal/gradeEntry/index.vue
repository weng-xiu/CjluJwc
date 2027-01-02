<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="课程名称" prop="courseName">
        <el-input v-model="queryParams.courseName" placeholder="请输入课程名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="学生姓名" prop="studentName">
        <el-input v-model="queryParams.studentName" placeholder="请输入学生姓名" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['portal:gradeEntry:add']">录入成绩</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['portal:gradeEntry:edit']">修改成绩</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Grid" size="small" @click="handleMatrix" v-hasPermi="['portal:gradeEntry:list']">批量录入</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <app-error-state v-if="loadError && !gradeList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !gradeList.length" :rows="6">
    <el-table v-loading="loading" :data="gradeList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学生姓名" align="center" prop="studentName" />
      <el-table-column label="学号" align="center" prop="studentNo" width="140" />
      <el-table-column label="课程名称" align="center" prop="courseName" show-overflow-tooltip />
      <el-table-column label="平时成绩" align="center" prop="regularScore" width="90" />
      <el-table-column label="考试成绩" align="center" prop="examScore" width="90" />
      <el-table-column label="总成绩" align="center" prop="totalScore" width="90" />
      <el-table-column label="绩点" align="center" prop="gradePoint" width="80" />
      <el-table-column label="提交状态" align="center" prop="submitStatus" width="110">
        <template #default="scope">
          <dict-tag :options="submitStatusOptions" :value="scope.row.submitStatus" />
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="90">
        <template #default="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="100">
        <template #default="scope">
          <el-button size="small" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['portal:gradeEntry:edit']">修改</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !gradeList.length" description="暂无成绩录入记录，可录入成绩或使用批量录入" />
    </app-skeleton>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 单条成绩录入/修改 -->
    <el-dialog :title="title" v-model="open" width="500px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item v-if="form.gradeId == null" label="教学班" prop="courseOfferingId">
          <el-select v-model="form.courseOfferingId" placeholder="请选择教学班" filterable @change="handleOfferingChange">
            <el-option v-for="o in offeringOptions" :key="o.offeringId" :label="offeringLabel(o)" :value="o.offeringId" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.gradeId == null" label="学生" prop="studentId">
          <el-select v-model="form.studentId" placeholder="请选择学生" filterable>
            <el-option v-for="s in studentOptions" :key="s.studentId" :label="studentLabel(s)" :value="s.studentId" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="form.gradeId != null" label="课程">
          <el-input :model-value="form.courseName" disabled />
        </el-form-item>
        <el-form-item v-if="form.gradeId != null" label="学生">
          <el-input :model-value="form.studentName" disabled />
        </el-form-item>
        <el-form-item label="平时成绩" prop="regularScore">
          <el-input-number v-model="form.regularScore" controls-position="right" :min="0" :max="100" :precision="1" />
        </el-form-item>
        <el-form-item label="考试成绩" prop="examScore">
          <el-input-number v-model="form.examScore" controls-position="right" :min="0" :max="100" :precision="1" />
        </el-form-item>
        <el-form-item label="学期" prop="semesterId">
          <el-select v-model="form.semesterId" placeholder="请选择学期" filterable @change="handleSemesterChange">
            <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId" />
          </el-select>
        </el-form-item>
        <el-form-item label="考试类型" prop="examType">
          <el-select v-model="form.examType" placeholder="请选择">
            <el-option v-for="dict in examTypeOptions" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="guardedCancel(cancel)">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 成绩录入矩阵（按教学班批量录入） -->
    <grade-entry-matrix v-model="matrixOpen" :rows="gradeList" :loading="loading" @success="getList" />
  </div>
</template>

<script>
// Vue3 迁移：slot-scope → #default；<div slot="footer"> → <template #footer>；:visible.sync → v-model；
// .sync → v-model:xxx；type="text" → link；icon 字体类 → 图标组件名；size mini → small。
// 字段口径修正：AemGradeRecord 无 score / examTypeName 字段，Vue2 表格这两列恒空白；改绑真实的
// regularScore / examScore / totalScore / submitStatus（后两者依赖 yu-aem mapper 补齐的 JOIN 字段）。
// 考试类型下拉改用 GRADE_EXAM_TYPE：aem_grade_record.exam_type 是「0正考 1补考 2重修」，
// 与考试计划 aem_exam_plan.exam_type 的「0期末考试 1补考 2重修考试」标签不同一套。
// 单条录入与 Vue2 同流程（成绩拆为平时/考试两项，与服务端校验字段一致）；
// 「批量录入」接入新封装的 GradeEntryMatrix（§6.1 N7 核心交互组件）。
import { listGradeEntry, addGradeEntry, updateGradeEntry, listSemesterOptions, gradeEntryOptions } from '@/api/portal/grade'
import { GRADE_EXAM_TYPE, PORTAL_SUBMIT_STATUS } from '@/views/portal/dicts'
import GradeEntryMatrix from '@/components/GradeEntryMatrix'
import dialogGuard from '@/utils/dialogGuard'
import crudPage from '@/mixins/crudPage'
import { req } from "@/utils/validate"

export default {
  name: 'PortalGradeEntry',
  components: { GradeEntryMatrix },
  dicts: ['sys_normal_disable'],
  mixins: [dialogGuard, crudPage],
  // 列表层只读收编：成绩由教师录入/修改，页面保留录入弹窗与矩阵组件等业务动作
  crud: {
    readOnly: true,
    api: { list: listGradeEntry },
    idKey: 'gradeId',
    listKey: 'gradeList',
    entity: '成绩记录',
    query: { courseName: undefined, studentName: undefined }
  },
  data() {
    return {
      matrixOpen: false,
      semesterOptions: [],
      offeringOptions: [],
      studentOptions: [],
      examTypeOptions: GRADE_EXAM_TYPE,
      submitStatusOptions: PORTAL_SUBMIT_STATUS,
      rules: {
        semesterId: [req("学期")],
        courseOfferingId: [req("教学班")],
        studentId: [req("学生")],
        regularScore: [req("平时成绩")],
        examScore: [req("考试成绩")]
      }
    }
  },
  created() {
    this.getList()
    this.loadSemesters()
  },
  methods: {
    /** 学期下拉：aem_grade_record.semester_id 为 NOT NULL，单条录入必须带学期 */
    loadSemesters() {
      listSemesterOptions().then((res) => {
        this.semesterOptions = res.data || []
      }).catch(() => {
        this.semesterOptions = []
      })
    },
    /** 教学班下拉：本人（管理员全部）在该学期的开课 */
    loadOfferings() {
      gradeEntryOptions({ semesterId: this.form.semesterId }).then((res) => {
        this.offeringOptions = (res.data && res.data.offerings) || []
      }).catch(() => {
        this.offeringOptions = []
      })
    },
    /** 学生下拉：该教学班选课成功的学生名单 */
    loadStudents(offeringId) {
      gradeEntryOptions({ offeringId }).then((res) => {
        this.studentOptions = (res.data && res.data.students) || []
      }).catch(() => {
        this.studentOptions = []
      })
    },
    /** 换学期后教学班与学生都要重选 */
    handleSemesterChange() {
      this.form.courseOfferingId = undefined
      this.form.courseId = undefined
      this.form.courseName = undefined
      this.form.studentId = undefined
      this.studentOptions = []
      this.loadOfferings()
    },
    /** 换教学班后回填 courseId/courseName，并重载学生名单 */
    handleOfferingChange(offeringId) {
      const target = this.offeringOptions.find((o) => o.offeringId === offeringId)
      this.form.courseId = target ? target.courseId : undefined
      this.form.courseName = target ? target.courseName : undefined
      this.form.studentId = undefined
      this.studentOptions = []
      if (offeringId) {
        this.loadStudents(offeringId)
      }
    },
    offeringLabel(o) {
      return o.courseCode ? `${o.courseName}（${o.courseCode}）` : o.courseName
    },
    studentLabel(s) {
      return s.studentNo ? `${s.studentName}（${s.studentNo}）` : s.studentName
    },
    /** 新增时默认选中最新学期（下拉已按学期ID倒序），修改时沿用记录自带学期 */
    defaultSemesterId() {
      return this.semesterOptions.length ? this.semesterOptions[0].semesterId : undefined
    },
    /** 表单重置 */
    reset() {
      this.form = {
        gradeId: undefined,
        courseOfferingId: undefined,
        studentId: undefined,
        courseId: undefined,
        courseName: undefined,
        studentName: undefined,
        semesterId: this.defaultSemesterId(),
        regularScore: undefined,
        examScore: undefined,
        examType: '0',
        remark: undefined
      }
      this.studentOptions = []
      this.resetForm('formRef')
    },
    /** 单条录入按钮操作 */
    handleAdd() {
      this.reset()
      this.loadOfferings()
      this.open = true
      this.title = '录入成绩'
      this.captureDialogSnapshot()
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const gradeId = row.gradeId || this.ids
      listGradeEntry({ gradeId }).then((response) => {
        if (response.rows && response.rows.length > 0) {
          this.form = response.rows[0]
        }
        this.open = true
        this.title = '修改成绩'
        this.captureDialogSnapshot()
      })
    },
    /** 打开成绩录入矩阵 */
    handleMatrix() {
      this.matrixOpen = true
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs.formRef.validate((valid) => {
        if (valid) {
          if (this.form.gradeId != null) {
            updateGradeEntry(this.form).then(() => {
              this.$modal.msgSuccess('修改成功')
              this.open = false
              this.getList()
            })
          } else {
            addGradeEntry(this.form).then(() => {
              this.$modal.msgSuccess('录入成功')
              this.open = false
              this.getList()
            })
          }
        }
      })
    }
  }
}
</script>
