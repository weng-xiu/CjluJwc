<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="公文标题" prop="title">
        <el-input v-model="queryParams.title" placeholder="请输入公文标题" clearable @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="公文类型" prop="documentType">
        <el-select v-model="queryParams.documentType" placeholder="公文类型" clearable>
          <el-option v-for="dict in dict.type.oa_document_type" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <app-error-state v-if="loadError && !todoList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !todoList.length" :rows="6">
    <el-table v-loading="loading" :data="todoList">
      <el-table-column label="公文ID" align="center" prop="documentId" width="80" />
      <el-table-column label="标题" align="center" prop="title" :show-overflow-tooltip="true" />
      <el-table-column label="公文类型" align="center" prop="documentType" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.oa_document_type" :value="scope.row.documentType" />
        </template>
      </el-table-column>
      <el-table-column label="密级" align="center" prop="secretLevel" width="80">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.oa_secret_level" :value="scope.row.secretLevel" />
        </template>
      </el-table-column>
      <el-table-column label="紧急程度" align="center" prop="urgentLevel" width="90">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.oa_urgent_level" :value="scope.row.urgentLevel" />
        </template>
      </el-table-column>
      <el-table-column label="发起人" align="center" prop="originatorName" width="100" />
      <el-table-column label="发起部门" align="center" prop="originDeptName" width="120" />
      <el-table-column label="任务ID" align="center" prop="remark" width="160" :show-overflow-tooltip="true" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-view" @click="handleView(scope.row)" v-hasPermi="['oa:document:todo']">查看</el-button>
          <el-button size="mini" type="text" icon="el-icon-check" @click="handleApprove(scope.row)" v-hasPermi="['oa:document:approve']">通过</el-button>
          <el-button size="mini" type="text" icon="el-icon-close" @click="handleReject(scope.row)" v-hasPermi="['oa:document:approve']">驳回</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !todoList.length" description="暂无办公数据，可调整筛选条件或发起流程" />
    </app-skeleton>

    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :close-on-click-modal="false" :title="approveTitle" :visible.sync="approveOpen" width="600px" append-to-body :before-close="done => guardedSlotBeforeClose('approve', done)">
      <el-form ref="approveForm" :model="approveForm" label-width="80px">
        <el-form-item label="公文标题">
          <el-input v-model="approveForm.title" disabled />
        </el-form-item>
        <el-form-item label="审批意见">
          <el-input v-model="approveForm.comment" type="textarea" :rows="4" placeholder="请输入审批意见" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitApprove">确 定</el-button>
        <el-button @click="guardedSlotCancel('approve', () => approveOpen = false)">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 公文详情（审批前阅读正文） -->
    <el-dialog title="公文详情" :visible.sync="viewOpen" width="800px" append-to-body v-dialogDrag>
      <el-descriptions :column="2" border size="medium">
        <el-descriptions-item label="公文标题" :span="2">{{ viewForm.title }}</el-descriptions-item>
        <el-descriptions-item label="文号">{{ viewForm.documentNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="公文类型">
          <dict-tag :options="dict.type.oa_document_type" :value="viewForm.documentType" />
        </el-descriptions-item>
        <el-descriptions-item label="密级">
          <dict-tag :options="dict.type.oa_secret_level" :value="viewForm.secretLevel" />
        </el-descriptions-item>
        <el-descriptions-item label="紧急程度">
          <dict-tag :options="dict.type.oa_urgent_level" :value="viewForm.urgentLevel" />
        </el-descriptions-item>
        <el-descriptions-item label="发起人">{{ viewForm.originatorName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="发起部门">{{ viewForm.originDeptName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="附件" :span="2">
          <template v-if="viewForm.attachList && viewForm.attachList.length">
            <div v-for="(a, i) in viewForm.attachList" :key="i">
              <el-link type="primary" :href="attachHref(a.fileUrl)" target="_blank" icon="el-icon-paperclip">{{ a.fileName || a.fileUrl }}</el-link>
            </div>
          </template>
          <span v-else>无</span>
        </el-descriptions-item>
      </el-descriptions>
      <div class="content-title">正文内容</div>
      <rich-text-view v-if="viewForm.content" class="content-body" :content="viewForm.content" />
      <div v-else class="content-body" style="color: var(--dt-text-secondary);">无正文内容</div>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" icon="el-icon-check" @click="viewOpen = false; handleApprove(viewRow)" v-hasPermi="['oa:document:approve']">通 过</el-button>
        <el-button type="danger" plain icon="el-icon-close" @click="viewOpen = false; handleReject(viewRow)" v-hasPermi="['oa:document:approve']">驳 回</el-button>
        <el-button @click="viewOpen = false">关 闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listTodoDocument, getDocument, approveDocument, rejectDocument } from "@/api/oa/document"
import crudPage from "@/mixins/crudPage"
import dialogGuard from "@/utils/dialogGuard"

export default {
  name: "OaDocumentTodo",
  mixins: [dialogGuard, crudPage],
  // 审批对话框模型为 approveForm（非默认 form），独立快照槽位
  guardSlots: { approve: ["approveForm"] },
  dicts: ['oa_document_type', 'oa_secret_level', 'oa_urgent_level', 'oa_document_status'],
  // 只读列表页：待办公文由流程引擎产生，本页只查询、查看与审批，不提供新增改删
  crud: {
    readOnly: true,
    api: { list: listTodoDocument },
    idKey: "documentId",
    listKey: "todoList",
    entity: "待办公文",
    query: { title: null, documentType: null }
  },
  data() {
    return {
      approveOpen: false,
      approveTitle: "",
      approveAction: "approve",
      approveForm: {},
      viewOpen: false,
      viewForm: {},
      viewRow: {}
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 审批前查看公文详情 */
    handleView(row) {
      this.viewRow = row
      getDocument(row.documentId).then(response => {
        this.viewForm = response.data || {}
        this.viewOpen = true
      })
    },
    /** 附件链接拼接后端前缀 */
    attachHref(url) {
      if (!url) return '#'
      return /^https?:\/\//.test(url) ? url : process.env.VUE_APP_BASE_API + url
    },
    handleApprove(row) {
      this.approveAction = "approve"
      this.approveTitle = "审批通过"
      this.approveForm = {
        documentId: row.documentId,
        taskId: row.remark,
        title: row.title,
        comment: undefined
      }
      this.approveOpen = true
      this.captureSlotSnapshot('approve')
    },
    handleReject(row) {
      this.approveAction = "reject"
      this.approveTitle = "审批驳回"
      this.approveForm = {
        documentId: row.documentId,
        taskId: row.remark,
        title: row.title,
        comment: undefined
      }
      this.approveOpen = true
      this.captureSlotSnapshot('approve')
    },
    submitApprove() {
      const data = {
        documentId: this.approveForm.documentId,
        taskId: this.approveForm.taskId,
        comment: this.approveForm.comment
      }
      const request = this.approveAction === "approve" ? approveDocument(data) : rejectDocument(data)
      request.then(() => {
        this.$modal.msgSuccess(this.approveAction === "approve" ? "审批通过" : "审批驳回")
        this.approveOpen = false
        this.getList()
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.content-title {
  margin: 18px 0 10px;
  padding-left: 8px;
  border-left: 3px solid var(--dt-color-primary);
  font-size: 14px;
  font-weight: 600;
  color: var(--dt-text-primary);
}
.content-body {
  padding: 12px 16px;
  min-height: 120px;
  max-height: 360px;
  overflow-y: auto;
  border: 1px solid var(--dt-border-color-light);
  border-radius: 4px;
  background: var(--dt-fill-light);
  line-height: 1.8;
  ::v-deep img {
    max-width: 100%;
  }
}
</style>
