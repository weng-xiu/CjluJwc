/**
 * 门户（portal）域前端内置字典（Vue2 主栈）。
 *
 * 背景：Vue2 存量门户页在表格中以 dict-tag 渲染 portal_exam_type / portal_adjust_type /
 * portal_approve_status / portal_duty_type 等字典，但这些 dict_key 从未写入
 * sys_dict_type / sys_dict_data（sql/ 目录已核对，仅 portal_column_type、portal_article_status 入库），
 * 且页面漏写 dicts 声明，于是模板求值 dict.type.xxx 时 dict 为 undefined 直接抛 TypeError，
 * 被 main.js 的全局 errorHandler 捕获后弹「页面出现异常，请刷新重试」，表格行渲染中断。
 *
 * 处置口径与 yu-ui-vue3/src/views/portal/dicts.js 保持一致：不因纯展示问题改数据库，
 * 改为在内置常量中给出同义项，结构与 DictTag 期望的 { value, label, raw: { listClass, cssClass } }
 * 对齐，可直接喂给 <dict-tag>；后续若正式入库，页面改回 dicts: ['portal_xxx'] 即可。
 */

/** 生成 DictTag 可消费的字典项（raw.listClass 决定 el-tag 配色，空串则渲染纯文本） */
function item(value, label, listClass) {
  return { value, label, raw: { listClass: listClass || '', cssClass: '' } }
}

/** 考试类型：aem_exam_plan.exam_type（0 期末考试 / 1 补考 / 2 重修考试） */
export const PORTAL_EXAM_TYPE = [
  item('0', '期末考试', 'primary'),
  item('1', '补考', 'warning'),
  item('2', '重修考试', 'danger')
]

/** 调停课类型：tpm_schedule_adjustment.adjust_type（1 调课 / 2 停课 / 3 补课） */
export const PORTAL_ADJUST_TYPE = [
  item('1', '调课', 'primary'),
  item('2', '停课', 'danger'),
  item('3', '补课', 'success')
]

/**
 * 审批状态（调停课共用）：0 待审批 / 1 已通过 / 2 已驳回 / 3 已撤销
 * 与教室借用的四态（0 待院系审核 / 1 待教务处审核 …）值域不同，不可混用。
 */
export const PORTAL_APPROVE_STATUS = [
  item('0', '待审批', 'warning'),
  item('1', '已通过', 'success'),
  item('2', '已驳回', 'danger'),
  item('3', '已撤销', 'info')
]

/** 监考职责：aem_exam_invigilation.duty_type（0 主监考 / 1 副监考 / 2 巡考） */
export const PORTAL_DUTY_TYPE = [
  item('0', '主监考', 'danger'),
  item('1', '副监考', 'warning'),
  item('2', '巡考', 'info')
]

/**
 * 评教问卷完成状态（学生视角）：门户 questionnaireList 回填的 status
 * 页面语义为「未完成 / 已完成」，故不复用 sys_normal_disable（其标签为正常/停用，会读错业务状态）。
 */
export const PORTAL_EVAL_STATUS = [
  item('0', '未完成', 'info'),
  item('1', '已完成', 'success')
]

/* ========== 毕业论文（设计）全过程（phase32，口径源自 SamThesis/SamThesisTopic/SamThesisProcess 的 readConverterExp） ========== */

/** 当前环节（学生提交阶段、stage_status 状态机共用） */
export const THESIS_STAGE = [
  item('1', '选题', 'info'),
  item('2', '开题', 'primary'),
  item('3', '中期检查', 'primary'),
  item('4', '查重', 'warning'),
  item('5', '答辩', 'warning'),
  item('6', '成绩归档', 'success')
]

/** 环节状态（0待提交 1待审核 2已通过 3已退回） */
export const THESIS_STAGE_STATUS = [
  item('0', '待提交', 'info'),
  item('1', '待审核', 'warning'),
  item('2', '已通过', 'success'),
  item('3', '已退回', 'danger')
]

/** 成绩等级（0优秀 1良好 2中等 3及格 4不及格） */
export const THESIS_GRADE_LEVEL = [
  item('0', '优秀', 'success'),
  item('1', '良好', 'primary'),
  item('2', '中等', 'warning'),
  item('3', '及格', 'info'),
  item('4', '不及格', 'danger')
]

/** 题目来源（0教师科研课题 1生产社会实践 2学生自拟 3学科竞赛） */
export const THESIS_TOPIC_SOURCE = [
  item('0', '教师科研课题', 'primary'),
  item('1', '生产社会实践', 'success'),
  item('2', '学生自拟', 'info'),
  item('3', '学科竞赛', 'warning')
]

/** 难度（1基础 2中等 3较高） */
export const THESIS_DIFFICULTY = [
  item('1', '基础', 'success'),
  item('2', '中等', 'warning'),
  item('3', '较高', 'danger')
]

/** 环节留痕结果（0退回 1通过 2仅记录） */
export const THESIS_PROCESS_RESULT = [
  item('0', '退回', 'danger'),
  item('1', '通过', 'success'),
  item('2', '仅记录', 'info')
]
