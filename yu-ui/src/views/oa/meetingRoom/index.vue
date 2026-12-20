<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="会议室名称" prop="roomName">
        <el-input v-model="queryParams.roomName" placeholder="请输入会议室名称" clearable @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable>
          <el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['oa:meetingRoom:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['oa:meetingRoom:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['oa:meetingRoom:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['oa:meetingRoom:export']">导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- U3 加载失败态：接口异常时提供重试入口 -->
    <app-error-state v-if="loadError && !meetingRoomList.length" @retry="getList" />
    <app-skeleton v-else :loading="loading && !meetingRoomList.length" :rows="6">
    <el-table v-loading="loading" :data="meetingRoomList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="会议室ID" align="center" prop="roomId" width="90" />
      <el-table-column label="会议室名称" align="center" prop="roomName" />
      <el-table-column label="位置" align="center" prop="roomLocation" />
      <el-table-column label="容纳人数" align="center" prop="capacity" width="100" />
      <el-table-column label="设备配置" align="center" prop="equipment" :show-overflow-tooltip="true" />
      <el-table-column label="管理员" align="center" prop="adminName" width="120" />
      <el-table-column label="状态" align="center" prop="status" width="80">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['oa:meetingRoom:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-date" @click="handleOccupancy(scope.row)" v-hasPermi="['oa:meetingRoom:list']">占用日历</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['oa:meetingRoom:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !meetingRoomList.length" description="暂无办公数据，可调整筛选条件或发起流程" />
    </app-skeleton>

    <pagination v-show="total > 0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog :close-on-click-modal="false" :title="title" :visible.sync="open" :before-close="guardedBeforeClose" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="会议室名称" prop="roomName">
          <el-input v-model="form.roomName" placeholder="请输入会议室名称" />
        </el-form-item>
        <el-form-item label="位置" prop="roomLocation">
          <el-input v-model="form.roomLocation" placeholder="请输入会议室位置" />
        </el-form-item>
        <el-form-item label="容纳人数" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" :max="500" controls-position="right" style="width: 100%;" />
        </el-form-item>
        <el-form-item label="设备配置" prop="equipment">
          <el-input v-model="form.equipment" placeholder="请输入设备配置，如投影仪、白板" />
        </el-form-item>
        <el-form-item label="管理员">
          <remote-select v-model="form.adminId" :api="apiUser" search-key="nickName" value-key="userId" :formatter="fmtUser" :initial-option="adminInitial" :style="{width: '100%'}" @change="handleAdminChange" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="guardedCancel(cancel)">取 消</el-button>
      </div>
    </el-dialog>

    <!-- O2：会议室占用日历 -->
    <el-dialog :title="occupancyTitle" :visible.sync="occupancyOpen" width="720px" append-to-body>
      <div style="margin-bottom: 12px;">
        <el-date-picker
          v-model="occupancyDate"
          type="date"
          placeholder="选择日期"
          value-format="yyyy-MM-dd"
          :clearable="false"
          @change="loadOccupancy"
        />
        <span style="margin-left: 12px; color: var(--dt-text-secondary);">共 {{ occupancyList.length }} 个有效安排</span>
      </div>
      <el-table v-loading="occupancyLoading" :data="occupancyList" border>
        <el-table-column label="会议主题" align="center" prop="meetingTheme" :show-overflow-tooltip="true" />
        <el-table-column label="时间" align="center" width="300">
          <template slot-scope="scope">
            <span>{{ parseTime(scope.row.startTime, '{y}-{m}-{d} {h}:{i}') }} ~ {{ parseTime(scope.row.endTime, '{h}:{i}') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="组织者" align="center" prop="organizerName" width="120" />
        <el-table-column label="状态" align="center" width="90">
          <template slot-scope="scope">
            <el-tag size="mini" :type="scope.row.meetingStatus === '0' ? 'info' : scope.row.meetingStatus === '1' ? 'success' : 'warning'">
              {{ scope.row.meetingStatus === '0' ? '未开始' : scope.row.meetingStatus === '1' ? '进行中' : '已结束' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div slot="footer" class="dialog-footer">
        <el-button @click="occupancyOpen = false">关 闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listMeetingRoom, getMeetingRoom, delMeetingRoom, addMeetingRoom, updateMeetingRoom, roomOccupancy } from "@/api/oa/meetingRoom"
import { listUser } from "@/api/system/user"
import RemoteSelect from "@/components/RemoteSelect"

import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"
export default {
  mixins: [dialogGuard, crudPage],
  name: "OaMeetingRoom",
  components: { RemoteSelect },
  dicts: ['sys_normal_disable'],
  crud: {
    api: { list: listMeetingRoom, get: getMeetingRoom, add: addMeetingRoom, update: updateMeetingRoom, del: delMeetingRoom },
    idKey: 'roomId',
    listKey: 'meetingRoomList',
    entity: '会议室',
    query: { roomName: undefined, status: undefined },
    form: () => ({ roomId: undefined, roomName: undefined, roomLocation: undefined, capacity: 20, equipment: undefined, adminId: undefined, adminName: undefined, status: "0" }),
    exportUrl: 'oa/meetingRoom/export'
  },
  data() {
    return {
      // A7/N7：管理员为用户大实体，改 RemoteSelect 远程搜索（原 listUser pageSize:1000 全量拉取已移除）
      apiUser: listUser,
      // O2：占用日历
      occupancyOpen: false,
      occupancyLoading: false,
      occupancyList: [],
      occupancyDate: undefined,
      occupancyRoomId: undefined,
      occupancyTitle: "",
      rules: {
        roomName: [req("会议室名称")],
        roomLocation: [req("会议室位置")],
        capacity: [req("容纳人数")]
      }
    }
  },
  created() {
    this.getList()
  },
  computed: {
    // 编辑回显：选中管理员不在远程结果集时，用已存的冗余列 adminName 合成展示项，避免显裸 ID
    adminInitial() {
      if (this.form.adminId != null && this.form.adminName) {
        return { value: this.form.adminId, label: this.form.adminName }
      }
      return null
    }
  },
  methods: {
    fmtUser(user) {
      return user.nickName || user.userName
    },
    handleAdminChange(val, opt, label) {
      // RemoteSelect change 附带选中行展示名（含合成回显项）；清空时 label 为空串，冗余列一并置空
      this.form.adminName = label || undefined
    },
    // O2：打开占用日历
    handleOccupancy(row) {
      this.occupancyRoomId = row.roomId
      this.occupancyTitle = "会议室占用日历 - " + (row.roomName || "")
      this.occupancyDate = this.parseTime(new Date(), '{y}-{m}-{d}')
      this.occupancyOpen = true
      this.loadOccupancy()
    },
    loadOccupancy() {
      if (!this.occupancyRoomId) return
      this.occupancyLoading = true
      roomOccupancy(this.occupancyRoomId, this.occupancyDate).then(response => {
        this.occupancyList = response.data || []
      }).finally(() => {
        this.occupancyLoading = false
      })
    }
  }
}
</script>
