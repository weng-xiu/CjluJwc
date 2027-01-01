<template>
  <div ref="stage" class="screen-stage">
    <div class="screen" :style="scaleStyle">
      <header class="screen-hd">
        <div class="hd-side">
          <span class="hd-semester">{{ semesterName }}</span>
        </div>
        <h1 class="hd-title">长江大学教务指挥大屏</h1>
        <div class="hd-side right">
          <span class="hd-clock">{{ clock }}</span>
        </div>
      </header>

      <app-error-state v-if="loadError" :message="'大屏数据加载失败'" @retry="load" />

      <template v-else>
        <!-- 核心指标卡 -->
        <section class="kpi-row">
          <div v-for="k in kpis" :key="k.label" class="kpi-card">
            <div class="kpi-value">{{ k.value }}</div>
            <div class="kpi-label">{{ k.label }}</div>
          </div>
        </section>

        <!-- 三图区 -->
        <section class="chart-row">
          <div class="panel">
            <div class="panel-hd">学业预警级别分布</div>
            <base-chart :option="warningOption" height="330px" empty-text="暂无预警数据" />
          </div>
          <div class="panel main">
            <div class="panel-hd">通过率偏低课程 TOP10</div>
            <base-chart :option="passTopOption" height="330px" empty-text="暂无成绩统计" />
          </div>
          <div class="panel">
            <div class="panel-hd">选课结果分布</div>
            <base-chart :option="enrollOption" height="330px" empty-text="暂无选课数据" />
          </div>
        </section>

        <!-- 底部：毕业审核 + 运行态势 -->
        <section class="foot-row">
          <div class="panel foot">
            <div class="panel-hd">毕业审核概况</div>
            <div class="foot-stats">
              <div class="fs"><b>{{ graduation.totalReviewedAll || 0 }}</b><span>审核记录</span></div>
              <div class="fs"><b>{{ graduation.reviewed || 0 }}</b><span>已审</span></div>
              <div class="fs"><b>{{ graduation.passed || 0 }}</b><span>通过</span></div>
              <div class="fs"><b>{{ graduationRate }}</b><span>毕业率</span></div>
            </div>
          </div>
          <div class="panel foot wide">
            <div class="panel-hd">教学质量态势</div>
            <div class="foot-stats">
              <div class="fs"><b>{{ counts.avgPassRate != null ? counts.avgPassRate + '%' : '—' }}</b><span>平均通过率</span></div>
              <div class="fs"><b>{{ counts.avgExcellentRate != null ? counts.avgExcellentRate + '%' : '—' }}</b><span>平均优秀率</span></div>
              <div class="fs"><b>{{ counts.activeWarningCount || 0 }}</b><span>未解除预警</span></div>
              <div class="fs"><b>{{ counts.pendingTodoCount || 0 }}</b><span>待办事项</span></div>
            </div>
          </div>
        </section>
      </template>
    </div>
  </div>
</template>
<script>
// 教务指挥大屏（V6）：消费 /system/dashboard/overview（登录即可查看）。
// 1920×1080 设计稿按窗口等比缩放；?snapshot=1 为打印级静态快照（关动画、停自动刷新）。
import { getDashboardOverview } from '@/api/dashboard'

export default {
  name: 'BigScreen',
  data() {
    return {
      scale: 1,
      clock: '',
      overview: { semester: null, counts: {}, warningDistribution: [], coursePassTop: [], enrollDistribution: [], graduationStat: {} },
      loading: true,
      loadError: false,
      timer: null,
      clockTimer: null
    }
  },
  computed: {
    snapshot() {
      return this.$route && this.$route.query && this.$route.query.snapshot === '1'
    },
    scaleStyle() {
      return { transform: `scale(${this.scale})`, animationPlayState: this.snapshot ? 'paused' : 'running' }
    },
    semesterName() {
      const s = this.overview.semester
      return (s && s.semesterName) || '未设置当前学期'
    },
    counts() {
      return this.overview.counts || {}
    },
    graduation() {
      return this.overview.graduationStat || {}
    },
    graduationRate() {
      const g = this.graduation
      const reviewed = Number(g.reviewed) || 0
      if (!reviewed) return '—'
      return ((Number(g.passed) || 0) * 100 / reviewed).toFixed(1) + '%'
    },
    kpis() {
      const c = this.counts
      return [
        { label: '在校学生', value: c.studentCount || 0 },
        { label: '在职教师', value: c.teacherCount || 0 },
        { label: '课程库', value: c.courseCount || 0 },
        { label: '开课门次', value: c.offeringCount || 0 },
        { label: '排课记录', value: c.scheduleCount || 0 },
        { label: '可用教室', value: c.classroomCount || 0 }
      ]
    },
    warningOption() {
      return this.pieOption(this.overview.warningDistribution || [])
    },
    enrollOption() {
      return this.pieOption(this.overview.enrollDistribution || [])
    },
    passTopOption() {
      const list = (this.overview.coursePassTop || []).slice().reverse()
      return {
        animation: !this.snapshot,
        textStyle: { color: '#cfe3ff' },
        tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, valueFormatter: v => v + '%' },
        grid: { left: 8, right: 40, top: 10, bottom: 10, containLabel: true },
        xAxis: {
          type: 'value', max: 100, axisLabel: { formatter: '{value}%', color: '#8fb3d9' },
          splitLine: { lineStyle: { color: 'rgba(143,179,217,0.15)' } }
        },
        yAxis: {
          type: 'category', data: list.map(i => i.courseName),
          axisLabel: { color: '#cfe3ff', width: 110, overflow: 'truncate' },
          axisLine: { lineStyle: { color: 'rgba(143,179,217,0.35)' } }
        },
        series: [{
          type: 'bar',
          data: list.map(i => Number(i.passRate) || 0),
          barMaxWidth: 16,
          itemStyle: { color: '#e6b422', borderRadius: [0, 4, 4, 0] },
          label: { show: true, position: 'right', formatter: '{c}%', color: '#e6b422' }
        }]
      }
    }
  },
  created() {
    this.tick()
  },
  mounted() {
    this.updateScale()
    window.addEventListener('resize', this.updateScale)
    this.load()
    this.clockTimer = setInterval(this.tick, 1000)
    if (!this.snapshot) {
      this.timer = setInterval(this.load, 60000)
    }
  },
  beforeUnmount() {
    window.removeEventListener('resize', this.updateScale)
    if (this.timer) clearInterval(this.timer)
    if (this.clockTimer) clearInterval(this.clockTimer)
  },
  methods: {
    /** 按窗口等比缩放 1920×1080 设计稿，保持内容不变形 */
    updateScale() {
      const el = this.$refs.stage
      if (!el) return
      const w = el.clientWidth || 1920
      const h = el.clientHeight || 1080
      this.scale = Math.min(w / 1920, h / 1080) || 1
    },
    tick() {
      const d = new Date()
      const p = n => (n < 10 ? '0' + n : '' + n)
      this.clock = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
    },
    load() {
      this.loadError = false
      getDashboardOverview().then(res => {
        this.overview = res.data || this.overview
        this.loading = false
      }).catch(() => {
        this.loadError = true
        this.loading = false
      })
    },
    pieOption(data) {
      return {
        animation: !this.snapshot,
        textStyle: { color: '#cfe3ff' },
        tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
        legend: { bottom: 0, icon: 'circle', textStyle: { color: '#8fb3d9' } },
        series: [{
          type: 'pie',
          radius: ['45%', '68%'],
          center: ['50%', '44%'],
          avoidLabelOverlap: true,
          itemStyle: { borderRadius: 6, borderColor: 'rgba(6,24,48,0.9)', borderWidth: 2 },
          label: { show: true, formatter: '{b}\n{d}%', color: '#cfe3ff' },
          data
        }]
      }
    }
  }
}
</script>
<style lang="scss" scoped>
.screen-stage {
  position: relative;
  width: 100%;
  height: calc(100vh - 120px);
  overflow: hidden;
  border-radius: 8px;
  background: radial-gradient(circle at 50% 0%, #0f3a63 0%, #061830 55%, #04101f 100%);
}
.screen {
  position: absolute;
  top: 0;
  left: 0;
  width: 1920px;
  height: 1080px;
  padding: 20px 28px;
  box-sizing: border-box;
  transform-origin: top left;
  color: #cfe3ff;
}
.screen-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 72px;
  border-bottom: 1px solid rgba(64, 158, 255, 0.28);
  .hd-side {
    width: 320px;
    font-size: 16px;
    color: #8fb3d9;
    &.right {
      text-align: right;
    }
  }
  .hd-title {
    margin: 0;
    font-size: 34px;
    font-weight: 700;
    letter-spacing: 6px;
    color: #eaf4ff;
    text-shadow: 0 0 18px rgba(64, 158, 255, 0.75);
  }
}
.kpi-row {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 18px;
  margin-top: 18px;
  .kpi-card {
    padding: 18px 16px;
    text-align: center;
    border: 1px solid rgba(64, 158, 255, 0.3);
    border-radius: 8px;
    background: linear-gradient(180deg, rgba(23, 78, 133, 0.55), rgba(9, 33, 62, 0.55));
  }
  .kpi-value {
    font-size: 38px;
    font-weight: 700;
    line-height: 1.1;
    color: #4fd2ff;
    text-shadow: 0 0 14px rgba(79, 210, 255, 0.5);
  }
  .kpi-label {
    margin-top: 6px;
    font-size: 15px;
    color: #8fb3d9;
  }
}
.chart-row {
  display: grid;
  grid-template-columns: 1fr 1.3fr 1fr;
  gap: 18px;
  margin-top: 18px;
}
.foot-row {
  display: grid;
  grid-template-columns: 1fr 1.6fr;
  gap: 18px;
  margin-top: 18px;
}
.panel {
  padding: 14px 16px;
  border: 1px solid rgba(64, 158, 255, 0.25);
  border-radius: 8px;
  background: rgba(9, 33, 62, 0.46);
  .panel-hd {
    margin-bottom: 8px;
    padding-left: 10px;
    font-size: 17px;
    font-weight: 600;
    color: #eaf4ff;
    border-left: 3px solid #4fd2ff;
  }
}
.foot-stats {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding: 8px 0 4px;
  .fs {
    text-align: center;
    b {
      display: block;
      font-size: 30px;
      color: #4fd2ff;
    }
    span {
      font-size: 14px;
      color: #8fb3d9;
    }
  }
}
</style>
