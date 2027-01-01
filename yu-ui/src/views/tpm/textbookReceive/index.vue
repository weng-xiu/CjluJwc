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
      <el-form-item label="领用人" prop="receiverName"><el-input v-model="queryParams.receiverName" placeholder="请输入领用人" clearable @keyup.enter.native="handleQuery"/></el-form-item>
      <el-form-item label="领用类型" prop="receiverType">
        <el-select v-model="queryParams.receiverType" placeholder="请选择" clearable>
          <el-option label="教师" value="1"/><el-option label="学生/班级代表" value="2"/>
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="正常" value="0"/><el-option label="已撤销" value="1"/>
        </el-select>
      </el-form-item>
      <el-form-item><el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button><el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button></el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['tpm:textbookReceive:add']">登记</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['tpm:textbookReceive:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['tpm:textbookReceive:remove']">删除</el-button></el-col>
      <el-col :span="1.5"><el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['tpm:textbookReceive:export']">导出</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <app-error-state v-if="loadError && !textbookReceiveList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !textbookReceiveList.length" :rows="6">
    <el-table v-loading="loading" :data="textbookReceiveList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="学期" align="center" prop="semesterName" width="120" />
      <el-table-column label="领用人" align="center" prop="receiverName" width="110" />
      <el-table-column label="领用类型" align="center" prop="receiverType" width="110"><template slot-scope="scope"><span>{{ scope.row.receiverType === '2' ? '学生/班级代表' : '教师' }}</span></template></el-table-column>
      <el-table-column label="班级" align="center" prop="className" width="140" />
      <el-table-column label="教材编码" align="center" prop="textbookCode" width="120" />
      <el-table-column label="教材名称" align="center" prop="textbookTitle" min-width="160" :show-overflow-tooltip="true" />
      <el-table-column label="领用数量" align="center" prop="quantity" width="90" />
      <el-table-column label="领用时间" align="center" prop="receiveTime" width="160"><template slot-scope="scope"><span>{{ parseTime(scope.row.receiveTime) }}</span></template></el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="80"><template slot-scope="scope"><span>{{ scope.row.status === '1' ? '已撤销' : '正常' }}</span></template></el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="230">
        <template slot-scope="scope">
          <el-button v-if="scope.row.status !== '1'" size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['tpm:textbookReceive:edit']">修改</el-button>
          <el-button v-if="scope.row.status !== '1'" size="mini" type="text" icon="el-icon-refresh-left" @click="handleRevoke(scope.row)" v-hasPermi="['tpm:textbookReceive:revoke']">撤销</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['tpm:textbookReceive:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !textbookReceiveList.length" description="暂无教材领用记录，可调整查询条件或新增登记" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" width="680px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12"><el-form-item label="学期" prop="semesterId">
            <el-select v-model="form.semesterId" placeholder="请选择学期" filterable style="width:100%">
              <el-option v-for="s in semesterOptions" :key="s.semesterId" :label="s.semesterName" :value="s.semesterId"/>
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="教材" prop="textbookId">
            <el-select v-model="form.textbookId" placeholder="请选择教材" filterable style="width:100%">
              <el-option v-for="b in textbookOptions" :key="b.textbookId" :label="b.textbookCode + ' · ' + b.title" :value="b.textbookId"/>
            </el-select>
          </el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="领用人" prop="receiverName"><el-input v-model="form.receiverName" placeholder="请输入领用人/班级代表姓名" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="领用类型" prop="receiverType">
            <el-radio-group v-model="form.receiverType"><el-radio label="1">教师</el-radio><el-radio label="2">学生/班级代表</el-radio></el-radio-group>
          </el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="班级" prop="classId">
            <el-select v-model="form.classId" placeholder="可选" clearable filterable style="width:100%">
              <el-option v-for="c in classOptions" :key="c.classId" :label="c.className" :value="c.classId"/>
            </el-select>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="领用数量" prop="quantity"><el-input-number v-model="form.quantity" :min="1" :step="1" controls-position="right" style="width:100%"/></el-form-item></el-col>
        </el-row>
        <el-row>
          <el-col :span="12"><el-form-item label="领用时间" prop="receiveTime">
            <el-date-picker v-model="form.receiveTime" type="datetime" value-format="yyyy-MM-dd HH:mm:ss" placeholder="默认当前时间" style="width:100%"/>
          </el-form-item></el-col>
          <el-col :span="12"><el-form-item label="领用人用户ID" prop="receiverId"><el-input-number v-model="form.receiverId" :min="1" :controls="false" placeholder="可选" style="width:100%"/></el-form-item></el-col>
        </el-row>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer"><el-button type="primary" @click="submitForm">确 定</el-button><el-button @click="guardedCancel(cancel)">取 消</el-button></div>
    </el-dialog>
  </div>
</template>
<script>
import { listTextbookReceive, getTextbookReceive, delTextbookReceive, addTextbookReceive, updateTextbookReceive, revokeTextbookReceive } from "@/api/tpm/textbookReceive"
import { listSemester } from "@/api/brm/semester"
import { listClazz } from "@/api/brm/clazz"
import { listTextbook } from "@/api/tpm/textbook"
import dialogGuard from "@/utils/dialogGuard"
import scrollToError from "@/utils/scrollToError"
import crudPage from "@/mixins/crudPage"
import { req, reqChange } from "@/utils/validate"
export default {
  mixins: [dialogGuard, scrollToError, crudPage],
  name: "TextbookReceive",
  crud: {
    api: { list: listTextbookReceive, get: getTextbookReceive, add: addTextbookReceive, update: updateTextbookReceive, del: delTextbookReceive },
    idKey: 'receiveId',
    listKey: 'textbookReceiveList',
    entity: '教材领用记录',
    query: { semesterId: null, classId: null, textbookId: null, receiverName: null, receiverType: null, status: null },
    form: () => ({ receiveId: null, semesterId: null, textbookId: null, receiverName: null, receiverType: "1", classId: null, quantity: 1, receiveTime: null, receiverId: null, remark: null }),
    exportUrl: 'tpm/textbookReceive/export'
  },
  data() {
    return {
      semesterOptions: [], classOptions: [], textbookOptions: [],
      rules: {
        semesterId: [reqChange("学期")],
        textbookId: [reqChange("教材")],
        receiverName: [req("领用人")]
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
    },
    handleRevoke(row) {
      this.$modal.confirm('确认撤销该教材领用登记？撤销后记录保留并标记为已撤销。').then(() => revokeTextbookReceive(row.receiveId)).then(() => {
        this.$modal.msgSuccess('已撤销')
        this.getList()
      }).catch(() => {})
    }
  }
}
</script>
