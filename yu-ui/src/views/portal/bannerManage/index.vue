<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="标题" prop="title">
        <el-input v-model="queryParams.title" placeholder="请输入标题" clearable @keyup.enter.native="handleQuery"/>
      </el-form-item>
      <el-form-item label="是否激活" prop="isActive">
        <el-select v-model="queryParams.isActive" placeholder="请选择" clearable>
          <el-option label="激活" value="1"/>
          <el-option label="未激活" value="0"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['portal:banner:add']">新增</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['portal:banner:remove']">删除</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>
    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !bannerList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !bannerList.length" :rows="6">
    <el-table v-loading="loading" :data="bannerList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="缩略图" align="center" prop="imageUrl" width="140">
        <template slot-scope="scope">
          <image-preview v-if="scope.row.imageUrl" :src="scope.row.imageUrl" :width="120" :height="60"/>
          <span v-else>无</span>
        </template>
      </el-table-column>
      <el-table-column label="标题" align="center" prop="title" show-overflow-tooltip />
      <el-table-column label="排序" align="center" prop="sort" width="80" />
      <el-table-column label="是否激活" align="center" prop="isActive" width="100">
        <template slot-scope="scope">
          <el-switch aria-label="是否激活" v-model="scope.row.isActive" active-value="1" inactive-value="0" @change="handleActiveChange(scope.row)" disabled></el-switch>
        </template>
      </el-table-column>
      <el-table-column label="有效期" align="center" width="320">
        <template slot-scope="scope">
          <span v-if="scope.row.startTime || scope.row.endTime">
            {{ scope.row.startTime ? parseTime(scope.row.startTime, '{y}-{m}-{d} {h}:{i}') : '-' }}
            ~
            {{ scope.row.endTime ? parseTime(scope.row.endTime, '{y}-{m}-{d} {h}:{i}') : '-' }}
          </span>
          <span v-else>永久</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['portal:banner:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['portal:banner:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !bannerList.length" description="暂无门户内容，可调整筛选条件或先发布" />
    </app-skeleton>
    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>
    <!-- 添加或修改轮播对话框 -->
    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" :before-close="guardedBeforeClose" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入标题" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="轮播图片" prop="imageUrl">
              <image-upload v-model="form.imageUrl" :limit="1" :fileSize="5" :fileType="['png','jpg','jpeg']"/>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="跳转链接" prop="linkUrl">
              <el-input v-model="form.linkUrl" placeholder="请输入跳转链接" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" controls-position="right" :min="0" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否激活" prop="isActive">
              <el-switch aria-label="是否激活" v-model="form.isActive" active-value="1" inactive-value="0" active-text="激活" inactive-text="未激活"></el-switch>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="有效时间" prop="timeRange">
              <el-date-picker
                v-model="form.timeRange"
                type="datetimerange"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                value-format="yyyy-MM-dd HH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="guardedCancel(cancel)">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>
<script>
import { listBanner, getBanner, delBanner, addBanner, updateBanner } from "@/api/portal/banner"

import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req, reqChange } from "@/utils/validate"
export default {
  mixins: [dialogGuard, crudPage],
  name: "PortalBannerManage",
  crud: {
    api: { list: listBanner, get: getBanner, add: addBanner, update: updateBanner, del: delBanner },
    idKey: 'bannerId',
    listKey: 'bannerList',
    entity: '轮播',
    query: { title: null, isActive: null },
    form: () => ({
      bannerId: null, title: null, imageUrl: null, linkUrl: null, sort: 0,
      isActive: "1", startTime: null, endTime: null, timeRange: [], remark: null
    }),
    onOpen() {
      // 回填时间范围
      if (this.form.startTime && this.form.endTime) {
        this.form.timeRange = [this.form.startTime, this.form.endTime]
      } else {
        this.form.timeRange = []
      }
    },
    beforeSubmit(form) {
      // 处理时间范围
      if (form.timeRange && form.timeRange.length === 2) {
        form.startTime = form.timeRange[0]
        form.endTime = form.timeRange[1]
      } else {
        form.startTime = null
        form.endTime = null
      }
    }
  },
  data() {
    return {
      rules: {
        title: [req("标题")],
        imageUrl: [reqChange("轮播图片")]
      }
    }
  },
  created() {
    this.getList()
  },
  methods: {
    /** 激活状态变更 */
    handleActiveChange(row) {
      const text = row.isActive === "1" ? "激活" : "取消激活"
      this.$modal.confirm('确认' + text + '轮播"' + row.title + '"？').then(function() {
        return updateBanner(row)
      }).then(() => {
        this.$modal.msgSuccess(text + "成功")
      }).catch(() => {
        row.isActive = row.isActive === "1" ? "0" : "1"
      })
    }
  }
}
</script>
