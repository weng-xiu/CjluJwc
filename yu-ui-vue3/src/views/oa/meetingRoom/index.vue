<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="会议室名称" prop="roomName">
        <el-input v-model="queryParams.roomName" placeholder="请输入会议室名称" clearable @keyup.enter="handleQuery" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="状态" clearable>
          <el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="Refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="Plus" size="small" @click="handleAdd" v-hasPermi="['oa:meetingRoom:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="Edit" size="small" :disabled="single" @click="handleUpdate" v-hasPermi="['oa:meetingRoom:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="Delete" size="small" :disabled="multiple" @click="handleDelete" v-hasPermi="['oa:meetingRoom:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="Download" size="small" @click="handleExport" v-hasPermi="['oa:meetingRoom:export']">导出</el-button>
      </el-col>
      <right-toolbar v-model:showSearch="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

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
        <template #default="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="220">
        <template #default="scope">
          <el-button link size="small" icon="Edit" @click="handleUpdate(scope.row)" v-hasPermi="['oa:meetingRoom:edit']">修改</el-button>
          <el-button link size="small" icon="Calendar" @click="handleOccupancy(scope.row)" v-hasPermi="['oa:meetingRoom:list']">占用日历</el-button>
          <el-button link size="small" icon="Delete" @click="handleDelete(scope.row)" v-hasPermi="['oa:meetingRoom:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <app-empty v-if="!loading && !meetingRoomList.length" description="暂无会议室数据，可调整查询条件或新增会议室" />
    </app-skeleton>

    <pagination v-show="total > 0" :total="total" v-model:page="queryParams.pageNum" v-model:limit="queryParams.pageSize" @pagination="getList" />

    <el-dialog :title="title" v-model="open" width="600px" append-to-body :before-close="guardedBeforeClose">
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
          <el-select v-model="form.adminId" placeholder="请选择管理员" style="width: 100%;" @change="handleAdminChange">
            <el-option v-for="item in userOptions" :key="item.userId" :label="item.nickName || item.userName" :value="item.userId" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="guardedCancel(cancel)">取 消</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- O2：会议室占用日历 -->
    <el-dialog :title="occupancyTitle" v-model="occupancyOpen" width="720px" append-to-body>
      <div style="margin-bottom: 12px;">
        <el-date-picker
          v-model="occupancyDate"
          type="date"
          placeholder="选择日期"
          value-format="YYYY-MM-DD"
          :clearable="false"
          @change="loadOccupancy"
        />
        <span style="margin-left: 12px; color: var(--dt-text-secondary);">共 {{ occupancyList.length }} 个有效安排</span>
      </div>
      <el-table v-loading="occupancyLoading" :data="occupancyList" border>
        <el-table-column label="会议主题" align="center" prop="meetingTheme" :show-overflow-tooltip="true" />
        <el-table-column label="时间" align="center" width="300">
          <template #default="scope">
            <span>{{ parseTime(scope.row.startTime, '{y}-{m}-{d} {h}:{i}') }} ~ {{ parseTime(scope.row.endTime, '{h}:{i}') }}</span>
          </template>
        </el-table-column>
        <el-table-column label="组织者" align="center" prop="organizerName" width="120" />
        <el-table-column label="状态" align="center" width="90">
          <template #default="scope">
            <el-tag size="small" :type="scope.row.meetingStatus === '0' ? 'info' : scope.row.meetingStatus === '1' ? 'success' : 'warning'">
              {{ scope.row.meetingStatus === '0' ? '未开始' : scope.row.meetingStatus === '1' ? '进行中' : '已结束' }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="occupancyOpen = false">关 闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script>
import { listMeetingRoom, getMeetingRoom, delMeetingRoom, addMeetingRoom, updateMeetingRoom, exportMeetingRoom, roomOccupancy } from "@/api/oa/meetingRoom"
import { listUser } from "@/api/system/user"
import dialogGuard from "@/utils/dialogGuard"
import crudPage from "@/mixins/crudPage"
import { req } from "@/utils/validate"

export default {
  name: "OaMeetingRoom",
  dicts: ['sys_normal_disable'],
  mixins: [dialogGuard, crudPage],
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
      userOptions: [],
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
    this.getUserOptions()
  },
  methods: {
    getUserOptions() {
      listUser({ pageSize: 1000 }).then(response => {
        this.userOptions = response.rows || []
      })
    },
    handleAdminChange(val) {
      const user = this.userOptions.find(item => item.userId === val)
      this.form.adminName = user ? (user.nickName || user.userName) : undefined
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
