<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="教材编码" prop="textbookCode"><el-input v-model="queryParams.textbookCode" placeholder="请输入教材编码" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="教材名称" prop="title"><el-input v-model="queryParams.title" placeholder="请输入教材名称" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="教材类别" prop="category">
        <el-select v-model="queryParams.category" placeholder="请选择教材类别" clearable>
          <el-option v-for="c in categoryOptions" :key="c" :label="c" :value="c"/>
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status"><el-select v-model="queryParams.status" placeholder="请选择状态" clearable><el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value"/></el-select></el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['tpm:textbook:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['tpm:textbook:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['tpm:textbook:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['tpm:textbook:export']">导出</el-button></el-col>
      <el-col :span="1.5"><el-button type="info" plain icon="el-icon-upload2" size="mini" @click="handleImport" v-hasPermi="['tpm:textbook:import']">导入</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !textbookList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !textbookList.length" :rows="6">
    <el-table v-loading="loading" :data="textbookList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="教材编码" align="center" prop="textbookCode" width="120" />
      <el-table-column label="教材名称" align="center" prop="title" min-width="160" :show-overflow-tooltip="true" />
      <el-table-column label="ISBN" align="center" prop="isbn" width="130" />
      <el-table-column label="作者" align="center" prop="author" width="110" :show-overflow-tooltip="true" />
      <el-table-column label="出版社" align="center" prop="publisher" min-width="140" :show-overflow-tooltip="true" />
      <el-table-column label="版次" align="center" prop="edition" width="80" />
      <el-table-column label="单价" align="center" prop="price" width="80" />
      <el-table-column label="教材类别" align="center" prop="category" width="110" />
      <el-table-column label="状态" align="center" prop="status" width="70"><template slot-scope="scope"><dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status"/></template></el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160">
        <template slot-scope="scope"><span>{{ parseTime(scope.row.createTime) }}</span></template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="160">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['tpm:textbook:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['tpm:textbook:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !textbookList.length" description="暂无教材目录数据，可调整查询条件或新增/导入教材" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="760px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-row>
          <el-col :span="12"><el-form-item label="教材编码" prop="textbookCode"><el-input v-model="form.textbookCode" placeholder="请输入教材编码" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="教材名称" prop="title"><el-input v-model="form.title" placeholder="请输入教材名称" /></el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="ISBN" prop="isbn"><el-input v-model="form.isbn" placeholder="请输入ISBN" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="作者" prop="author"><el-input v-model="form.author" placeholder="请输入作者" /></el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="出版社" prop="publisher"><el-input v-model="form.publisher" placeholder="请输入出版社" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="版次" prop="edition"><el-input v-model="form.edition" placeholder="请输入版次" /></el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="单价" prop="price"><el-input-number v-model="form.price" :min="0" :precision="2" :step="1" controls-position="right" style="width:100%"/></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="教材类别" prop="category">
            <el-select v-model="form.category" placeholder="请选择教材类别" clearable style="width:100%">
              <el-option v-for="c in categoryOptions" :key="c" :label="c" :value="c"/>
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{dict.label}}</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>

    <excel-import-dialog
      ref="importBookRef"
      title="教材目录导入"
      action="/tpm/textbook/importData"
      template-action="/tpm/textbook/importTemplate"
      template-file-name="textbook_template"
      update-support-label="是否更新已存在的教材（按教材编码匹配）"
      @success="getList" />
  </div>
</template>
<script>
import { listTextbook, getTextbook, delTextbook, addTextbook, updateTextbook } from "@/api/tpm/textbook"

import dialogGuard from "@/utils/dialogGuard"
import scrollToError from "@/utils/scrollToError"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"
import ExcelImportDialog from "@/components/ExcelImportDialog"
export default {
  mixins: [dialogGuard, scrollToError, crudPage],
  name: "Textbook",
  components: { ExcelImportDialog },
  dicts: ['sys_normal_disable'],
  crud: {
    api: { list: listTextbook, get: getTextbook, add: addTextbook, update: updateTextbook, del: delTextbook },
    idKey: 'textbookId',
    listKey: 'textbookList',
    entity: '教材',
    query: { textbookCode: null, title: null, category: null, status: null },
    form: () => ({ textbookId: null, textbookCode: null, isbn: null, title: null, author: null, publisher: null, edition: null, price: null, category: null, status: "0", remark: null }),
    exportUrl: 'tpm/textbook/export'
  },
  data() {
    return {
      categoryOptions: ['马工程教材', '规划教材', '普通教材'],
      rules: {
        textbookCode: [req("教材编码")],
        title: [req("教材名称")]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    handleImport() { this.$refs.importBookRef.open() }
  }
}
</script>
