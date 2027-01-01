<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="68px">
      <el-form-item label="学期" prop="semesterId">
        <el-select v-model="queryParams.semesterId" placeholder="请选择学期" clearable filterable>
          <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="班级" prop="classId">
        <el-select v-model="queryParams.classId" placeholder="请选择班级" clearable filterable>
          <el-option v-for="c in classOptions" :key="c.classId" :label="c.className" :value="c.classId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="教材" prop="textbookId">
        <el-select v-model="queryParams.textbookId" placeholder="请选择教材" clearable filterable>
          <el-option v-for="b in textbookOptions" :key="b.textbookId" :label="b.title" :value="b.textbookId"/>
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="待确认" value="0"/><el-option label="已确认" value="1"/>
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['tpm:textbookOrder:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['tpm:textbookOrder:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['tpm:textbookOrder:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['tpm:textbookOrder:export']">导出</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !textbookOrderList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !textbookOrderList.length" :rows="6">
    <el-table v-loading="loading" :data="textbookOrderList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学期" align="center" prop="semesterName" width="120" />
      <el-table-column label="班级" align="center" prop="className" width="140" />
      <el-table-column label="教材编码" align="center" prop="textbookCode" width="120" />
      <el-table-column label="教材名称" align="center" prop="textbookTitle" min-width="160" :show-overflow-tooltip="true" />
      <el-table-column label="出版社" align="center" prop="publisher" min-width="140" :show-overflow-tooltip="true" />
      <el-table-column label="班级学生数" align="center" prop="studentCount" width="100" />
      <el-table-column label="征订册数" align="center" prop="orderCount" width="90" />
      <el-table-column label="状态" align="center" prop="status" width="80"><template slot-scope="scope"><span>{{ scope.row.status === '1' ? '已确认' : '待确认' }}</span></template></el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160"><template slot-scope="scope"><span>{{ parseTime(scope.row.createTime) }}</span></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="160">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['tpm:textbookOrder:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['tpm:textbookOrder:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !textbookOrderList.length" description="暂无教材征订数据，可调整查询条件或新增登记" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="640px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12"><el-form-item label="学期" prop="semesterId">
            <el-select v-model="form.semesterId" placeholder="请选择学期" filterable style="width:100%">
              <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId"/>
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="班级" prop="classId">
            <el-select v-model="form.classId" placeholder="请选择班级" filterable style="width:100%">
              <el-option v-for="c in classOptions" :key="c.classId" :label="c.className" :value="c.classId"/>
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-form-item label="教材" prop="textbookId">
          <el-select v-model="form.textbookId" placeholder="请选择教材" filterable style="width:100%">
            <el-option v-for="b in textbookOptions" :key="b.textbookId" :label="b.textbookCode + ' · ' + b.title" :value="b.textbookId"/>
          </el-select>
        </el-form-item>
        <el-row>
          <el-col :span="12"><el-form-item label="班级学生数" prop="studentCount"><el-input-number v-model="form.studentCount" :min="0" :step="1" controls-position="right" style="width:100%"/></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="征订册数" prop="orderCount"><el-input-number v-model="form.orderCount" :min="0" :step="1" controls-position="right" style="width:100%"/></el-form-item></el-col>
        </el-row>
        <el-form-item label="状态"><el-radio-group v-model="form.status"><el-radio label="0">待确认</el-radio><el-radio label="1">已确认</el-radio></el-radio-group></el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listTextbookOrder, getTextbookOrder, delTextbookOrder, addTextbookOrder, updateTextbookOrder } from "@/api/tpm/textbookOrder"
import { listSemester } from "@/api/brm/semester"
import { listClazz } from "@/api/brm/clazz"
import { listTextbook } from "@/api/tpm/textbook"
import dialogGuard from "@/utils/dialogGuard"
import scrollToError from "@/utils/scrollToError"
import crudPage from "@/mixins/crudPage"
import { reqChange } from "@/utils/validate"
export default {
  mixins: [dialogGuard, scrollToError, crudPage],
  name: "TextbookOrder",
  crud: {
    api: { list: listTextbookOrder, get: getTextbookOrder, add: addTextbookOrder, update: updateTextbookOrder, del: delTextbookOrder },
    idKey: 'orderId',
    listKey: 'textbookOrderList',
    entity: '教材征订',
    query: { semesterId: null, classId: null, textbookId: null, status: null },
    form: () => ({ orderId: null, semesterId: null, classId: null, textbookId: null, studentCount: 0, orderCount: 0, status: "0", remark: null }),
    exportUrl: 'tpm/textbookOrder/export'
  },
  data() {
    return {
      semesterOptions: [], classOptions: [], textbookOptions: [],
      rules: {
        semesterId: [reqChange("学期")],
        classId: [reqChange("班级")],
        textbookId: [reqChange("教材")]
      }
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    loadOptions() {
      listSemester({ pageNum: 1, pageSize: 1000 }).then(res => { this.semesterOptions = res.rows || [] })
      listClazz({ pageNum: 1, pageSize: 1000 }).then(res => { this.classOptions = res.rows || [] })
      listTextbook({ pageNum: 1, pageSize: 1000 }).then(res => { this.textbookOptions = res.rows || [] })
    }
  }
}
</script>
