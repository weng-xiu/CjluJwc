<template>
  <div class="app-container">
    <!-- Vue3 迁移：.sync → v-model:xxx；slot-scope → #default；div slot=footer → template #footer；
         size mini → small；type=text → link；el-radio :label → :value；icon 字体类 → PascalCase 图标名。
         Vue2 的 RemoteSelect 组件在 Vue3 工程无对应实现，改 el-select 原生 remote 远程搜索（等效 N7 禁全量拉取），
         编辑回显用详情返回的 teacherName 合成选项，不显裸 ID。 -->
    <el-alert title="用途说明" type="info" :closable="false" style="margin-bottom:10px;">
      <div>登记教师不可排课的「星期 + 节次窗口」，自动排课引擎会将这些时段作为硬约束屏蔽，不再为该教师安排课程。</div>
      <div>学期留空表示该禁排在所有学期通用；指定学期则仅对该学期生效。</div>
    </el-alert>
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学期" prop="semesterId">
        <el-select v-model="queryParams.semesterId" placeholder="请选择学期" clearable filterable>
          <el-option v-for="item in semesterOptions" :key="item.semesterId" :label="item.semesterName" :value="item.semesterId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="教师" prop="teacherId">
        <el-select v-model="queryParams.teacherId" placeholder="输入教师名搜索" clearable filterable remote reserve-keyword :remote-method="searchTeacher" :loading="teacherSearchLoading">
          <el-option v-for="item in teacherOptions" :key="item.teacherId" :label="fmtTeacher(item)" :value="item.teacherId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="星期" prop="weekDay">
        <el-select v-model="queryParams.weekDay" placeholder="请选择星期" clearable>
          <el-option v-for="d in weekDayOptions" :key="d.value" :label="d.label" :value="d.value"/>
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['tpm:teacherForbidden:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['tpm:teacherForbidden:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['tpm:teacherForbidden:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['tpm:teacherForbidden:export']">导出</el-button></el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !forbiddenList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !forbiddenList.length" :rows="6">
      <el-table v-loading="loading" :data="forbiddenList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="教师" align="center" prop="teacherName" min-width="100" show-overflow-tooltip>
          <template #default="scope">{{ scope.row.teacherName || scope.row.teacherId }}</template>
        </el-table-column>
        <el-table-column label="学期" align="center" prop="semesterName" min-width="140" show-overflow-tooltip>
          <template #default="scope">{{ scope.row.semesterName || (scope.row.semesterId ? scope.row.semesterId : '全学期通用') }}</template>
        </el-table-column>
        <el-table-column label="星期" align="center" prop="weekDay" width="90">
          <template #default="scope">{{ weekDayLabel(scope.row.weekDay) }}</template>
        </el-table-column>
        <el-table-column label="节次窗口" align="center" width="120">
          <template #default="scope">第{{ scope.row.startPeriod }}-{{ scope.row.endPeriod }}节</template>
        </el-table-column>
        <el-table-column label="禁排原因" align="center" prop="reason" min-width="160" show-overflow-tooltip />
        <el-table-column label="状态" align="center" prop="status" width="80">
          <template #default="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template>
        </el-table-column>
        <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="150">
          <template #default="scope">
            <el-button size="small" link icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['tpm:teacherForbidden:edit']">修改</el-button>
            <el-button size="small" link icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['tpm:teacherForbidden:remove']">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <app-empty v-if="!loading && !forbiddenList.length" description="暂无禁排记录，可调整查询条件或新增禁排" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList"/>

    <el-dialog :title="title" v-model="open" width="620px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="教师" prop="teacherId">
          <el-select v-model="form.teacherId" placeholder="输入教师名搜索" filterable remote reserve-keyword :remote-method="searchTeacher" :loading="teacherSearchLoading" style="width:100%">
            <el-option v-for="item in teacherFormOptions" :key="item.teacherId" :label="fmtTeacher(item)" :value="item.teacherId"/>
          </el-select>
        </el-form-item>
        <el-form-item label="学期" prop="semesterId">
          <el-select v-model="form.semesterId" placeholder="留空表示全学期通用" clearable filterable style="width:100%">
            <el-option v-for="item in semesterOptions" :key="item.semesterId" :label="item.semesterName" :value="item.semesterId"/>
          </el-select>
        </el-form-item>
        <el-form-item label="星期" prop="weekDay">
          <el-select v-model="form.weekDay" placeholder="请选择星期" style="width:100%">
            <el-option v-for="d in weekDayOptions" :key="d.value" :label="d.label" :value="d.value"/>
          </el-select>
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="开始节次" prop="startPeriod">
              <el-input-number v-model="form.startPeriod" :min="1" :max="12" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束节次" prop="endPeriod">
              <el-input-number v-model="form.endPeriod" :min="1" :max="12" controls-position="right" style="width:100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="禁排原因" prop="reason"><el-input v-model="form.reason" placeholder="如 带研究生/行政会议/外出访学" /></el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :value="dict.value">{{dict.label}}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer><div class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div></template>
    </el-dialog>
  </div>
</template>

<script>
import { listForbidden, getForbidden, delForbidden, addForbidden, updateForbidden } from "@/api/tpm/teacherForbidden"
import { listSemester } from "@/api/brm/semester"
import { listTeacher } from "@/api/brm/teacher"
import { req, reqChange } from "@/utils/validate"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"

export default {
  name: "TeacherForbidden",
  dicts: ['sys_normal_disable'],
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listForbidden, get: getForbidden, add: addForbidden, update: updateForbidden, del: delForbidden },
    idKey: 'forbiddenId',
    listKey: 'forbiddenList',
    entity: '教师禁排',
    query: { semesterId: null, teacherId: null, weekDay: null, status: null },
    form: () => ({ forbiddenId: null, semesterId: null, teacherId: null, weekDay: null, startPeriod: 1, endPeriod: 2, reason: null, status: "0" }),
    exportUrl: 'tpm/teacherForbidden/export',
    beforeSubmit(form) {
      if (form.endPeriod < form.startPeriod) { this.$modal.msgError("结束节次不能早于开始节次"); return false }
    },
    deleteConfirm() { return '是否确认删除选中的教师禁排数据项？' }
  },
  data() {
    return {
      semesterOptions: [], teacherOptions: [], teacherSearchLoading: false,
      weekDayOptions: [
        { value: 1, label: "周一" }, { value: 2, label: "周二" }, { value: 3, label: "周三" },
        { value: 4, label: "周四" }, { value: 5, label: "周五" }, { value: 6, label: "周六" }, { value: 7, label: "周日" }
      ],
      rules: {
        teacherId: [reqChange("教师")],
        weekDay: [reqChange("星期")],
        startPeriod: [req("开始节次")],
        endPeriod: [req("结束节次")]
      }
    }
  },
  computed: {
    // 编辑回显：详情已关联回 teacherName，选中项不在远程搜索结果集时合成展示项，不显裸 ID
    teacherFormOptions() {
      const opts = this.teacherOptions
      if (this.form && this.form.teacherId != null && this.form.teacherName
        && !opts.some(t => t.teacherId === this.form.teacherId)) {
        return [{ teacherId: this.form.teacherId, teacherName: this.form.teacherName }, ...opts]
      }
      return opts
    }
  },
  created() { this.getList(); this.getOptions() },
  methods: {
    getOptions() {
      // 学期为小体量字典（逐年递增）保留全量；教师大实体远程搜索（N7 禁全量拉取）
      listSemester({ pageNum: 1, pageSize: 1000 }).then(res => { this.semesterOptions = res.rows || [] })
    },
    searchTeacher(query) {
      if (!query) { this.teacherOptions = []; return }
      this.teacherSearchLoading = true
      listTeacher({ teacherName: query, pageNum: 1, pageSize: 20 }).then(res => {
        this.teacherOptions = res.rows || []
        this.teacherSearchLoading = false
      }).catch(() => { this.teacherSearchLoading = false })
    },
    fmtTeacher(row) { return (row.teacherName || '') + (row.teacherCode ? '（' + row.teacherCode + '）' : '') },
    weekDayLabel(v) { const d = this.weekDayOptions.find(x => x.value === v); return d ? d.label : v }
  }
}
</script>
