import Vue from 'vue'
import Router from 'vue-router'
import { getToken } from '@/utils/auth'

Vue.use(Router)

/** 判断是否为移动设备 */
function isMobile() {
  const ua = navigator.userAgent || navigator.vendor || window.opera
  return /android|webos|iphone|ipad|ipod|blackberry|iemobile|opera mini/i.test(ua) ||
    window.innerWidth <= 768
}

export const constantRoutes = [
  // 根路径重定向：未登录用户→公开门户首页；已登录用户→门户工作台
  {
    path: '/',
    redirect: () => (getToken() ? '/home' : '/public/home')
  },
  // 公开门户路由（游客可访问，无需登录）
  {
    path: '/public',
    component: () => import('@/layout/PublicLayout'),
    children: [
      { path: '', redirect: 'home' },
      { path: 'home', component: () => import('@/views/public/home'), name: 'PublicHome', meta: { title: '首页', isPublic: true } },
      { path: 'column/:code', component: () => import('@/views/public/column'), name: 'PublicColumn', meta: { title: '栏目', isPublic: true } },
      { path: 'article/:id', component: () => import('@/views/public/article'), name: 'PublicArticle', meta: { title: '文章详情', isPublic: true } },
      { path: 'search', component: () => import('@/views/public/search'), name: 'PublicSearch', meta: { title: '搜索', isPublic: true } },
      { path: 'verify', component: () => import('@/views/public/verify'), name: 'PublicVerify', meta: { title: '凭证验真', isPublic: true } }
    ]
  },
  {
    path: '/login',
    component: () => import('@/views/login/index'),
    hidden: true
  },
  {
    path: '/sso/callback',
    component: () => import('@/views/sso/callback'),
    name: 'SsoCallback',
    hidden: true,
    meta: { isPublic: true }
  },
  {
    path: '/',
    component: () => import('@/layout/PortalLayout'),
    redirect: '/home',
    children: [
      {
        path: 'home',
        component: () => import('@/views/home/index'),
        name: 'Home',
        meta: { title: '首页' }
      }
    ]
  },
  // 门户功能路由（权限由 meta.permission 控制，对应 sys_menu.perms）
  {
    path: '/',
    component: () => import('@/layout/PortalLayout'),
    children: [
      { path: 'schedule',        component: () => import('@/views/schedule/index'),        name: 'Schedule',        meta: { title: '课表查询',     permission: 'portal:schedule:list' } },
      { path: 'grade',           component: () => import('@/views/grade/index'),           name: 'Grade',           meta: { title: '成绩查询',     permission: 'portal:grade:list' } },
      { path: 'selection',       component: () => import('@/views/selection/index'),       name: 'Selection',       meta: { title: '选课中心',     permission: 'portal:selection:list' } },
      { path: 'exam',            component: () => import('@/views/exam/index'),            name: 'Exam',            meta: { title: '考试安排',     permission: 'portal:exam:list' } },
      { path: 'evaluation',      component: () => import('@/views/evaluation/index'),      name: 'Evaluation',      meta: { title: '评教入口',     permission: 'portal:evaluation:list' } },
      { path: 'studentStatus',   component: () => import('@/views/studentStatus/index'),   name: 'StudentStatus',   meta: { title: '学籍服务',     permission: 'portal:status:list' } },
      { path: 'graduation',      component: () => import('@/views/graduation/index'),      name: 'Graduation',      meta: { title: '毕业预审',     permission: 'portal:graduation:list' } },
      { path: 'notice',          component: () => import('@/views/notice/index'),          name: 'Notice',          meta: { title: '教务通知',     permission: 'portal:notice:list' } },
      { path: 'teacherSchedule', component: () => import('@/views/teacherSchedule/index'), name: 'TeacherSchedule', meta: { title: '个人课表',     permission: 'portal:teacherSchedule:list' } },
      { path: 'gradeEntry',      component: () => import('@/views/gradeEntry/index'),      name: 'GradeEntry',      meta: { title: '成绩录入',     permission: 'portal:gradeEntry:list' } },
      { path: 'teachingTask',    component: () => import('@/views/teachingTask/index'),    name: 'TeachingTask',    meta: { title: '教学任务查询', permission: 'portal:teachingTask:list' } },
      { path: 'invigilation',    component: () => import('@/views/invigilation/index'),    name: 'Invigilation',    meta: { title: '监考安排',     permission: 'portal:invigilation:list' } },
      { path: 'evalResult',      component: () => import('@/views/evalResult/index'),      name: 'EvalResult',      meta: { title: '评教结果查询', permission: 'portal:evalResult:list' } },
      { path: 'adjustment',      component: () => import('@/views/adjustment/index'),      name: 'Adjustment',      meta: { title: '调停课申请',   permission: 'portal:adjustment:list' } },
      { path: 'borrow',          component: () => import('@/views/borrow/index'),          name: 'ClassroomBorrow', meta: { title: '教室借用申请', permission: 'portal:borrow:list' } },
      { path: 'myCredential',    component: () => import('@/views/credential/index'),      name: 'MyCredential',     meta: { title: '我的凭证',     permission: 'portal:credential:list' } },
      // Phase32 毕业论文（设计）全过程：学生选题/提交与教师指导审核共用页面，按角色展示不同页签
      { path: 'thesis',          component: () => import('@/views/thesis/index'),           name: 'PortalThesis',     meta: { title: '毕业论文',     permission: 'portal:thesis:list' } },
      // Phase34 AI 应用试点：政策问答对师生开放，选课推荐与学业画像依赖学籍成绩数据，仅学生可见
      { path: 'aiChat',          component: () => import('@/views/aiChat/index'),          name: 'PortalAiChat',      meta: { title: '智能问答',     permission: 'portal:ai:chat' } },
      { path: 'aiRecommend',     component: () => import('@/views/aiRecommend/index'),     name: 'PortalAiRecommend', meta: { title: '选课推荐',     permission: 'portal:ai:recommend' } },
      { path: 'aiProfile',       component: () => import('@/views/aiProfile/index'),       name: 'PortalAiPortrait',  meta: { title: '学业画像',     permission: 'portal:ai:portrait' } }
    ]
  },
  // 移动端路由
  {
    path: '/mobile',
    component: () => import('@/layout/MobileLayout'),
    redirect: '/mobile',
    meta: { isMobile: true },
    children: [
      { path: '', component: () => import('@/views/mobile/index.vue'), name: 'MobileHome', meta: { title: '首页', isMobile: true } },
      { path: 'schedule', component: () => import('@/views/mobile/schedule.vue'), name: 'MobileSchedule', meta: { title: '课表', isMobile: true, permission: 'portal:schedule:list' } },
      { path: 'grades', component: () => import('@/views/mobile/grades.vue'), name: 'MobileGrades', meta: { title: '成绩', isMobile: true, permission: 'portal:grade:list' } },
      { path: 'selection', component: () => import('@/views/mobile/selection.vue'), name: 'MobileSelection', meta: { title: '选课', isMobile: true, permission: 'portal:selection:list' } },
      { path: 'warning', component: () => import('@/views/mobile/warning.vue'), name: 'MobileWarning', meta: { title: '预警', isMobile: true, permission: 'portal:warning:list' } }
    ]
  },
  // 移动端考核评价相关页面（/m/ 前缀，使用 MobileLayout）
  {
    path: '/m',
    component: () => import('@/layout/MobileLayout'),
    redirect: '/mobile',
    meta: { isMobile: true },
    children: [
      { path: 'exam', component: () => import('@/views/mobile/exam.vue'), name: 'MobileExam', meta: { title: '考试安排', isMobile: true, permission: 'portal:exam:list' } },
      { path: 'invigilation', component: () => import('@/views/mobile/invigilation.vue'), name: 'MobileInvigilation', meta: { title: '我的监考', isMobile: true, permission: 'portal:invigilation:list' } },
      { path: 'evaluation', component: () => import('@/views/mobile/evaluation.vue'), name: 'MobileEvaluation', meta: { title: '教学评价', isMobile: true, permission: 'portal:evaluation:list' } },
      // P5 移动端办事：异动申请/教室借用/调停课（含审批）/消息待办
      { path: 'studentStatus', component: () => import('@/views/mobile/studentStatus.vue'), name: 'MobileStudentStatus', meta: { title: '学籍服务', isMobile: true, permission: 'portal:status:list' } },
      { path: 'borrow', component: () => import('@/views/mobile/borrow.vue'), name: 'MobileBorrow', meta: { title: '教室借用', isMobile: true, permission: 'portal:borrow:list' } },
      { path: 'adjustment', component: () => import('@/views/mobile/adjustment.vue'), name: 'MobileAdjustment', meta: { title: '调停课', isMobile: true, permission: 'portal:adjustment:list' } },
      { path: 'messages', component: () => import('@/views/mobile/messages.vue'), name: 'MobileMessages', meta: { title: '消息待办', isMobile: true } }
    ]
  },
  // 兜底：未匹配的地址回到公开门户首页，避免直接输入错误链接时整页白屏
  { path: '*', redirect: '/public/home', hidden: true }
]

const routerPush = Router.prototype.push
Router.prototype.push = function push(location) {
  return routerPush.call(this, location).catch(err => err)
}

const router = new Router({
  mode: 'history',
  scrollBehavior: () => ({ y: 0 }),
  routes: constantRoutes
})

/**
 * A7：路由懒加载 chunk 失效自愈——发版后旧 chunk 哈希丢失会造成白屏，
 * 捕获加载失败自动刷新一次；用 sessionStorage 时间戳防止 10s 内反复重载形如死循环。
 */
router.onError((error) => {
  const pattern = /Loading chunk (\S+ )?failed|Failed to fetch dynamically imported module|Loading CSS chunk/i
  if (pattern.test(error && error.message)) {
    const RELOAD_KEY = 'chunk_reload_ts'
    const last = Number(sessionStorage.getItem(RELOAD_KEY) || 0)
    const now = Date.now()
    if (!last || now - last > 10000) {
      sessionStorage.setItem(RELOAD_KEY, String(now))
      window.location.reload()
    }
  }
})

/**
 * 移动端设备检测路由守卫
 * - 移动设备访问PC页面时，提示可跳转移动版（不强制）
 * - 用户选择后可通过 sessionStorage 标记偏好
 */
router.beforeEach((to, from, next) => {
  // 已选择留在PC版的不做处理
  if (sessionStorage.getItem('preferPC') === 'true') {
    next()
    return
  }

  // 移动端访问PC首页时，提示跳转
  if (isMobile() && !to.meta.isMobile && !to.meta.isPublic && to.path !== '/login' && to.path !== '/mobile') {
    // 使用 Element UI 的 MessageBox 提示（仅在首次访问时）
    if (!sessionStorage.getItem('mobileTipShown')) {
      sessionStorage.setItem('mobileTipShown', 'true')
      // 延迟到 next tick，确保页面已渲染
      setTimeout(() => {
        if (typeof window !== 'undefined' && window.confirm) {
          const jump = window.confirm('检测到您正在使用移动设备，是否切换到移动版？')
          if (jump) {
            sessionStorage.removeItem('preferPC')
            router.push('/mobile')
          }
        }
      }, 500)
    }
  }

  next()
})

/** 根据路由 meta.title 设置页面标题（文章详情页由页面内自行设置） */
router.afterEach((to) => {
  const title = to.meta && to.meta.title
  if (title && to.name !== 'PublicArticle') {
    document.title = title + ' - 长江大学教务系统'
  }
})

export default router
