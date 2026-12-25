<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="栏目名称" prop="columnName">
        <el-input v-model="queryParams.columnName" placeholder="请输入栏目名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="栏目类型" prop="columnType">
        <el-select v-model="queryParams.columnType" placeholder="请选择" clearable>
          <el-option v-for="dict in dict.type.portal_column_type" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['portal:column:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['portal:column:remove']">删除</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <app-error-state v-if="loadError && !columnList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !columnList.length" :rows="6">
    <el-table v-loading="loading" :data="columnList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="栏目名称" align="center" prop="columnName" />
      <el-table-column label="栏目编码" align="center" prop="columnCode" />
      <el-table-column label="栏目类型" align="center" prop="columnType">
        <template #default="scope">
          <dict-tag :options="dict.type.portal_column_type" :value="scope.row.columnType" />
        </template>
      </el-table-column>
      <el-table-column label="排序" align="center" prop="sort" width="80" />
      <el-table-column label="是否显示" align="center" prop="isVisible" width="100">
        <template #default="scope">
          <dict-tag :options="dict.type.sys_yes_no" :value="scope.row.isVisible" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160">
        <template #default="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template #default="scope">
          <el-button size="small" link type="primary" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['portal:column:edit']">修改</el-button>
          <el-button size="small" link type="primary" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['portal:column:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !columnList.length" description="暂无栏目数据，可调整查询条件或新增栏目" />
    </app-skeleton>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <!-- 添加或修改栏目对话框 -->
    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="栏目名称" prop="columnName">
              <el-input v-model="form.columnName" placeholder="请输入栏目名称" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="栏目编码" prop="columnCode">
              <el-input v-model="form.columnCode" placeholder="请输入栏目编码" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="父栏目" prop="parentId">
              <el-select v-model="form.parentId" placeholder="请选择父栏目" clearable>
                <el-option label="顶级栏目" :value="0" />
                <el-option v-for="item in columnOptions" :key="item.columnId" :label="item.columnName" :value="item.columnId" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="栏目类型" prop="columnType">
              <el-radio-group v-model="form.columnType">
                <el-radio v-for="dict in dict.type.portal_column_type" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="图标" prop="icon">
              <el-input v-model="form.icon" placeholder="请输入图标名称（如：Document）" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="是否显示" prop="isVisible">
              <el-switch aria-label="是否显示" v-model="form.isVisible" active-value="1" inactive-value="0" active-text="显示" inactive-text="隐藏"></el-switch>
            </el-form-item>
          </el-col>
          <el-col :span="24" v-if="form.columnType === '3'">
            <el-form-item label="外部链接" prop="externalUrl">
              <el-input v-model="form.externalUrl" placeholder="请输入外部链接地址" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="guardedCancel(cancel)">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
// Vue3 迁移：slot-scope → #default；<div slot="footer"> → <template #footer>；:visible.sync → v-model；
// .sync → v-model:xxx；type="text" → link；el-radio :label → :value；icon 字体类 → 图标组件名；
// size mini → small；@keyup.enter.native → @keyup.enter；ref="form" → ref="formRef"。
// portal_column_type / sys_yes_no 字典已在 sys_dict_data 入库，故沿用 dicts 声明；
// 图标占位提示由 el-icon-menu 改为 Element Plus 组件名，避免误导录入旧字体类。
import { listColumn, getColumn, delColumn, addColumn, updateColumn } from '@/api/portal/column'
import dialogGuard from '@/utils/dialogGuard'
import crudPage from '@/mixins/crudPage'
import { req, reqChange } from "@/utils/validate"

export default {
  name: 'PortalColumnManage',
  dicts: ['portal_column_type', 'sys_yes_no'],
  mixins: [dialogGuard, crudPage],
  crud: {
    api: { list: listColumn, get: getColumn, add: addColumn, update: updateColumn, del: delColumn },
    idKey: 'columnId',
    listKey: 'columnList',
    entity: '栏目',
    formRef: 'formRef',
    query: { columnName: undefined, columnType: undefined },
    form: () => ({
      columnId: undefined, columnName: undefined, columnCode: undefined, parentId: 0,
      columnType: '1', icon: undefined, sort: 0, isVisible: '1',
      externalUrl: undefined, remark: undefined
    }),
    onOpen() { this.getColumnOptions() }
  },
  data() {
    return {
      columnOptions: [],
      rules: {
        columnName: [req("栏目名称")],
        columnCode: [req("栏目编码")],
        columnType: [reqChange("栏目类型")]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 获取栏目下拉列表（用于父栏目选择） */
    getColumnOptions() {
      listColumn({ pageNum: 1, pageSize: 1000 }).then((response) => {
        this.columnOptions = response.rows
      })
    }
  }
}
</script>
