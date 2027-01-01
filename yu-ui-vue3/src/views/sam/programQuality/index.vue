<template>
  <div class="app-container">
    <!-- F3 专业质量档案一页纸：后端 SamProgramQualityController /sam/programQuality（只读跨模块聚合，不写库）。
         师资/评教/督导按专业所属院系口径，课程/学分/OBE 按最新已发布培养方案口径；图表用全局 base-chart。 -->
    <el-form :inline="true" size="small">
      <el-form-item label="专业">
        <el-select v-model="majorId" placeholder="请选择专业" filterable style="width:320px" @change="loadProfile">
          <el-option v-for="item in majorOptions" :key="item.majorId" :label="fmtMajor(item)" :value="item.majorId"/>
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="Search" size="small" :disabled="!majorId" @click="loadProfile">生成质量档案</el-button>
        <el-button type="warning" icon="Download" size="small" :disabled="!majorId || !profile || profile.available === false" v-hasPermi="['sam:programQuality:export']" @click="handleExport">导出档案</el-button>
      </el-form-item>
    </el-form>

    <app-error-state v-if="error" :message="error" @retry="loadProfile" />

    <app-skeleton v-else-if="loading" :loading="true" :rows="8" />

    <template v-else-if="profile">
      <el-alert v-if="profile.available === false" :title="profile.note || '未找到该专业基础信息'" type="warning" :closable="false" show-icon style="margin-bottom:12px;" />

      <template v-else>
        <el-alert type="info" :closable="false" show-icon style="margin-bottom:12px;">
          <template #title>
            质量档案已聚合 {{ profile.completeness && profile.completeness.coveredSections }}/{{ profile.completeness && profile.completeness.totalSections }} 个板块，数据来源为各业务系统当前状态，仅供参考。
          </template>
        </el-alert>

        <!-- 专业基础 + 培养规模 -->
        <el-row :gutter="16">
          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="blk"><template #header>专业基础信息</template>
              <el-descriptions :column="2" border size="small">
                <el-descriptions-item label="专业代码">{{ profile.major.majorCode }}</el-descriptions-item>
                <el-descriptions-item label="专业名称">{{ profile.major.majorName }}</el-descriptions-item>
                <el-descriptions-item label="所属院系">{{ profile.major.deptName || '—' }}</el-descriptions-item>
                <el-descriptions-item label="培养层次">{{ profile.major.educationLevel || '—' }}</el-descriptions-item>
                <el-descriptions-item label="学制">{{ profile.major.duration != null ? profile.major.duration + ' 年' : '—' }}</el-descriptions-item>
                <el-descriptions-item label="在校生">{{ studentStats.totalCount || 0 }}</el-descriptions-item>
              </el-descriptions>
            </el-card>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="blk"><template #header>培养规模</template>
              <el-row :gutter="12" class="mini-stat">
                <el-col :span="8"><div class="ms"><b>{{ studentStats.totalCount || 0 }}</b><span>在册学生</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ studentStats.enrolledCount || 0 }}</b><span>在读学生</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ studentStats.graduatedCount || 0 }}</b><span>已毕业</span></div></el-col>
              </el-row>
              <div v-if="profile.plan" class="plan-line">当前口径方案：{{ profile.plan.planName }}（{{ profile.plan.planYear }} 级，总学分 {{ profile.plan.totalCredits }}）</div>
              <div v-else class="plan-line">暂无已发布培养方案，课程/学分/OBE 板块不参与聚合。</div>
            </el-card>
          </el-col>
        </el-row>

        <!-- 师资队伍 + 评教督导 -->
        <el-row :gutter="16" style="margin-top:16px;">
          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="blk"><template #header>师资队伍（院系口径）</template>
              <el-row :gutter="12" class="mini-stat">
                <el-col :span="8"><div class="ms"><b>{{ facultySummary.teacherCount || 0 }}</b><span>在岗教师</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ facultySummary.seniorCount || 0 }}</b><span>高级职称</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ facultySummary.doctorCount || 0 }}</b><span>博士学位</span></div></el-col>
              </el-row>
              <base-chart :option="titleOption" height="220px" empty-text="暂无职称数据" />
            </el-card>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="blk"><template #header>评教与督导（院系口径）</template>
              <el-row :gutter="12" class="mini-stat">
                <el-col :span="8"><div class="ms"><b>{{ evaluation.evalCount || 0 }}</b><span>评教记录</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ evaluation.avgScore != null ? evaluation.avgScore : '—' }}</b><span>评教均分</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ evaluation.excellentCount || 0 }}</b><span>优秀条数</span></div></el-col>
              </el-row>
              <div class="sub-line">督导听评：{{ supervision.stats.recordCount || 0 }} 次，均分 {{ supervision.stats.avgScore != null ? supervision.stats.avgScore : '—' }}，不合格 {{ supervision.stats.unqualifiedCount || 0 }} 次</div>
              <base-chart :option="supervisionOption" height="200px" empty-text="暂无督导等级数据" />
            </el-card>
          </el-col>
        </el-row>

        <!-- 培养方案课程与学分 -->
        <el-row :gutter="16" style="margin-top:16px;">
          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="blk"><template #header>学分结构要求</template>
              <el-table :data="profile.creditStructure" size="small" border max-height="260">
                <el-table-column label="学分类别" min-width="140"><template #default="s">{{ s.row.creditTypeName || s.row.creditType }}</template></el-table-column>
                <el-table-column label="要求学分" prop="requiredCredit" width="100" align="center" />
              </el-table>
              <app-empty v-if="!profile.creditStructure || !profile.creditStructure.length" description="暂无学分结构数据" />
            </el-card>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-card shadow="never" class="blk"><template #header>课程与学时</template>
              <el-row :gutter="12" class="mini-stat">
                <el-col :span="8"><div class="ms"><b>{{ courseStats.courseCount || 0 }}</b><span>方案课程</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ courseStats.totalCredit || 0 }}</b><span>课程总学分</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ courseStats.practiceCount || 0 }}</b><span>实践环节</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ courseStats.practiceCredit || 0 }}</b><span>实践学分</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ courseStats.practiceHours || 0 }}</b><span>实践学时</span></div></el-col>
                <el-col :span="8"><div class="ms"><b>{{ courseStats.totalHours || 0 }}</b><span>总学时</span></div></el-col>
              </el-row>
              <div class="sub-line">累计开课：{{ offeringStats.offeringCount || 0 }} 门次，教学班 {{ offeringStats.classCount || 0 }} 个</div>
            </el-card>
          </el-col>
        </el-row>

        <!-- OBE 达成度 -->
        <el-card shadow="never" class="blk" style="margin-top:16px;">
          <template #header>
            <div class="blk-header">
              <span>OBE 毕业要求达成度（群体口径）</span>
              <span v-if="obeAttainment" class="hd-meta">
                达成 {{ obeAttainment.achievedRequirements || 0 }}/{{ obeAttainment.totalRequirements || 0 }} 项，达成率 {{ pct(obeAttainment.achievedRate) }}，平均达成度 {{ num(obeAttainment.averageAttainment) }}
              </span>
            </div>
          </template>
          <base-chart v-if="obeAttainment && obeAttainment.requirements && obeAttainment.requirements.length" :option="obeRadar" height="300px" />
          <app-empty v-else description="暂无 OBE 达成度数据（需先配置毕业要求、指标点与课程支撑）" />
        </el-card>

        <!-- 已发布方案清单 -->
        <el-card shadow="never" class="blk" style="margin-top:16px;"><template #header>已发布培养方案</template>
          <el-table :data="profile.plans" size="small" border>
            <el-table-column label="方案名称" prop="planName" min-width="200" show-overflow-tooltip />
            <el-table-column label="年级" prop="planYear" width="90" align="center" />
            <el-table-column label="版本" prop="version" width="90" align="center" />
            <el-table-column label="总学分" prop="totalCredits" width="90" align="center" />
            <el-table-column label="发布日期" prop="publishDate" width="160" align="center"><template #default="s">{{ parseTime(s.row.publishDate) || '—' }}</template></el-table-column>
          </el-table>
          <app-empty v-if="!profile.plans || !profile.plans.length" description="暂无已发布培养方案" />
        </el-card>
      </template>
    </template>

    <app-empty v-else description="请选择专业以生成质量档案一页纸" />
  </div>
</template>
<script>
import { listProgramMajors, getProgramQuality } from '@/api/sam/programQuality'

export default {
  name: 'SamProgramQuality',
  data() {
    return {
      majorId: null, majorOptions: [],
      loading: false, error: '', profile: null,
      // 督导评价等级（与 aem_evaluation_level 字典同口径）
      levelNames: { '0': '优秀', '1': '良好', '2': '合格', '3': '不合格' }
    }
  },
  computed: {
    studentStats() { return (this.profile && this.profile.studentStats) || {} },
    faculty() { return (this.profile && this.profile.faculty) || {} },
    facultySummary() { return this.faculty.summary || {} },
    evaluation() { return (this.profile && this.profile.evaluation) || {} },
    supervision() {
      const s = (this.profile && this.profile.supervision) || {}
      return { stats: s.stats || {}, levelDist: s.levelDist || [] }
    },
    courseStats() { return (this.profile && this.profile.courseStats) || {} },
    offeringStats() { return (this.profile && this.profile.offeringStats) || {} },
    obeAttainment() { return (this.profile && this.profile.obeAttainment) || null },
    // 职称分布：环形图（brm_teacher.title 分组）
    titleOption() {
      const dist = this.faculty.titleDist || []
      return {
        tooltip: { trigger: 'item', formatter: '{b}: {c} 人 ({d}%)' },
        legend: { bottom: 0, icon: 'circle', type: 'scroll' },
        series: [{
          type: 'pie', radius: ['42%', '66%'], center: ['50%', '44%'],
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { show: true, formatter: '{b}\n{c} 人' },
          data: dist.map(i => ({ name: i.title || '未填写', value: Number(i.cnt) || 0 }))
        }]
      }
    },
    // 督导等级分布：横向条形图（aem_supervision_record.evaluation_level 分组）
    supervisionOption() {
      const dist = this.supervision.levelDist || []
      return {
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
        grid: { left: 8, right: 24, top: 10, bottom: 10, containLabel: true },
        xAxis: { type: 'value', minInterval: 1 },
        yAxis: { type: 'category', data: dist.map(i => this.levelNames[i.level] || ('等级' + i.level)) },
        series: [{
          type: 'bar', data: dist.map(i => Number(i.cnt) || 0), barMaxWidth: 18,
          itemStyle: { color: '#12a3e6', borderRadius: [0, 4, 4, 0] },
          label: { show: true, position: 'right', formatter: '{c} 次' }
        }]
      }
    },
    // OBE 达成度雷达：达成度 vs 目标值（同 N6 学生档案口径）
    obeRadar() {
      const list = (this.obeAttainment && this.obeAttainment.requirements) || []
      if (!list.length) return {}
      return {
        tooltip: {},
        legend: { data: ['达成度', '目标值'], bottom: 0 },
        radar: { indicator: list.map(r => ({ name: r.grCode || r.grName, max: 1 })), radius: '62%' },
        series: [{ type: 'radar', data: [
          { name: '达成度', value: list.map(r => r.attainment || 0), areaStyle: { opacity: 0.25 } },
          { name: '目标值', value: list.map(r => r.targetValue || 0), lineStyle: { type: 'dashed' } }
        ] }]
      }
    }
  },
  created() { this.loadMajors() },
  methods: {
    loadMajors() {
      listProgramMajors().then(res => {
        this.majorOptions = res.data || []
        if (!this.majorId && this.majorOptions.length) {
          this.majorId = this.majorOptions[0].majorId
          this.loadProfile()
        }
      }).catch(() => { this.error = '专业清单加载失败，请重试' })
    },
    loadProfile() {
      if (!this.majorId) return
      this.error = ''
      this.loading = true
      getProgramQuality(this.majorId).then(res => {
        this.profile = res.data
        this.loading = false
      }).catch(() => { this.error = '质量档案生成失败，请重试'; this.loading = false })
    },
    handleExport() {
      this.download('sam/programQuality/export/' + this.majorId, {}, `programQuality_${this.majorId}.xlsx`)
    },
    fmtMajor(r) { return (r.majorName || '') + (r.majorCode ? '（' + r.majorCode + '）' : '') + (r.deptName ? ' · ' + r.deptName : '') },
    num(v) { return v == null ? '—' : Number(v).toFixed(2) },
    pct(v) { return v == null ? '—' : (Number(v) * 100).toFixed(2) + '%' }
  }
}
</script>
<style scoped>
.blk { margin-bottom: 0; }
:deep(.el-card__header) { padding: 12px 16px; font-weight: 600; }
.blk-header { display: flex; align-items: center; justify-content: space-between; }
.hd-meta { font-size: 13px; font-weight: 400; color: var(--dt-text-secondary); }
.mini-stat .ms { text-align: center; padding: 10px 0; border-radius: 6px; background: var(--dt-fill-light); margin-bottom: 8px; }
.mini-stat .ms b { display: block; font-size: 20px; color: var(--dt-text-primary); }
.mini-stat .ms span { font-size: 12px; color: var(--dt-text-secondary); }
.plan-line { margin-top: 4px; font-size: 13px; color: var(--dt-text-regular); }
.sub-line { margin: 4px 0 8px; font-size: 13px; color: var(--dt-text-secondary); }
.el-row { margin-bottom: 0; }
.el-col { margin-bottom: 12px; }
</style>
