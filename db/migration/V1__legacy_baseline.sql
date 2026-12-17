-- =====================================================================================
-- 版本：V1
-- 标题：legacy baseline（真实结构与参考数据）
-- 目的：把 sql/ 下 0.01–0.71 历史脚本的最终结构固化为可重放基线，使空库执行
--       Flyway migrate 即可得到可启动、可跑集成测试的数据库。
-- 来源：bin/db-baseline.ps1 在干净 MySQL 上按 db/legacy/manifest.txt 重放后的库
--       （禁止直接使用生产库生成）。
-- 包含：业务/框架表结构、Flowable 引擎表（大写表名）、框架参考数据。
-- 不包含：业务流水、登录/操作日志、学生/教师个人数据；admin 联系方式已替换为合成值。
-- 生成：bin/db-flyway-baseline.ps1（修改历史脚本后重新生成，不要手改本文件）
-- 回滚：db/rollback/V1__legacy_baseline.sql（IRREVERSIBLE，需从升级前备份恢复）
-- =====================================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------------------------------
-- 一、业务与框架表结构
-- -------------------------------------------------------------------------------------
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_evaluation_answer` (
  `answer_id` bigint NOT NULL AUTO_INCREMENT COMMENT '答题ID',
  `result_id` bigint NOT NULL COMMENT '评教结果ID',
  `questionnaire_id` bigint NOT NULL COMMENT '问卷ID',
  `question_id` bigint NOT NULL COMMENT '题目ID',
  `student_id` bigint DEFAULT NULL COMMENT '学生ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID',
  `teacher_id` bigint DEFAULT NULL COMMENT '教师ID',
  `question_type` char(1) DEFAULT '0' COMMENT '题型（0单选1多选2评分3文本）',
  `score_value` decimal(4,1) DEFAULT '0.0' COMMENT '本题得分',
  `option_value` varchar(500) DEFAULT NULL COMMENT '选项值',
  `text_value` varchar(1000) DEFAULT NULL COMMENT '文本回答',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`answer_id`),
  KEY `idx_answer_result` (`result_id`),
  KEY `idx_answer_question` (`question_id`),
  KEY `idx_answer_tq` (`teacher_id`,`question_id`),
  KEY `idx_answer_qnaire_question` (`questionnaire_id`,`question_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评教答题明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_evaluation_question` (
  `question_id` bigint NOT NULL AUTO_INCREMENT COMMENT '问题ID',
  `questionnaire_id` bigint NOT NULL COMMENT '问卷ID',
  `question_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '问题类型（0单选 1多选 2评分 3文本）',
  `question_content` varchar(500) COLLATE utf8mb4_general_ci NOT NULL COMMENT '问题内容',
  `sort_order` int DEFAULT '0' COMMENT '排序号',
  `max_score` decimal(4,1) DEFAULT '10.0' COMMENT '最高评分（评分类型时有效）',
  `options_json` text COLLATE utf8mb4_general_ci COMMENT '选项JSON（[{"label":"非常满意","value":5},...]）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`question_id`),
  KEY `idx_question_qnaire` (`questionnaire_id`),
  KEY `idx_question_qnaire_sort` (`questionnaire_id`,`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='评教问题表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_evaluation_questionnaire` (
  `questionnaire_id` bigint NOT NULL AUTO_INCREMENT COMMENT '问卷ID',
  `semester_id` bigint NOT NULL COMMENT '学期ID（关联brm_semester）',
  `title` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '问卷标题',
  `description` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '问卷说明',
  `question_count` int DEFAULT '0' COMMENT '题目数量',
  `full_score` decimal(5,2) DEFAULT '100.00' COMMENT '满分',
  `start_time` datetime DEFAULT NULL COMMENT '评教开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '评教结束时间',
  `eval_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '评教状态（0未开始 1进行中 2已结束）',
  `is_anonymous` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '是否匿名（0实名 1匿名）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`questionnaire_id`),
  KEY `idx_qnaire_semester` (`semester_id`),
  KEY `idx_qnaire_status` (`eval_status`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='评教问卷配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_evaluation_result` (
  `result_id` bigint NOT NULL AUTO_INCREMENT COMMENT '结果ID',
  `questionnaire_id` bigint NOT NULL COMMENT '问卷ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID',
  `teacher_id` bigint DEFAULT NULL COMMENT '教师ID（关联brm_teacher）',
  `student_id` bigint DEFAULT NULL COMMENT '学生ID',
  `total_score` decimal(5,2) DEFAULT '0.00' COMMENT '总评分',
  `eval_date` datetime DEFAULT NULL COMMENT '评教时间',
  `comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '评语建议',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`result_id`),
  UNIQUE KEY `uk_result_qnsct` (`questionnaire_id`,`student_id`,`course_id`,`teacher_id`),
  KEY `idx_eval_result_teacher_course` (`teacher_id`,`course_id`),
  KEY `idx_result_qnaire` (`questionnaire_id`),
  KEY `idx_result_student` (`student_id`),
  KEY `idx_result_course` (`course_id`),
  KEY `idx_result_qnaire_student` (`questionnaire_id`,`student_id`),
  KEY `idx_result_tcs` (`teacher_id`,`course_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='评教结果表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_exam_invigilation` (
  `invigilation_id` bigint NOT NULL AUTO_INCREMENT COMMENT '监考ID',
  `exam_id` bigint NOT NULL COMMENT '考试ID',
  `classroom_id` bigint DEFAULT NULL COMMENT '教室ID（关联brm_classroom）',
  `teacher_id` bigint DEFAULT NULL COMMENT '监考教师ID（关联brm_teacher）',
  `exam_date` date DEFAULT NULL COMMENT '考试日期',
  `start_time` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '开始时间',
  `end_time` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '结束时间',
  `duty_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '职责（0主监考 1副监考 2巡考）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`invigilation_id`),
  UNIQUE KEY `uk_invig_exam_teacher_duty` (`exam_id`,`teacher_id`,`duty_type`),
  KEY `idx_exam_invigilation_exam` (`exam_id`),
  KEY `idx_invig_teacher` (`teacher_id`),
  KEY `idx_invig_classroom` (`classroom_id`),
  KEY `idx_invig_date` (`exam_date`),
  KEY `idx_invig_teacher_date_status` (`teacher_id`,`exam_date`,`status`),
  KEY `idx_invig_exam_duty` (`exam_id`,`duty_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='监考分配表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_exam_plan` (
  `exam_id` bigint NOT NULL AUTO_INCREMENT COMMENT '考试ID',
  `exam_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '考试名称',
  `semester_id` bigint NOT NULL COMMENT '学期ID',
  `exam_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '考试类型（0期末考试 1补考 2重修考试）',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID（关联tpm_course_library）',
  `exam_date` date DEFAULT NULL COMMENT '考试日期',
  `start_time` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '开始时间（如14:30）',
  `end_time` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '结束时间（如16:30）',
  `duration` int DEFAULT '120' COMMENT '考试时长（分钟）',
  `total_students` int DEFAULT '0' COMMENT '考生人数',
  `plan_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '安排状态（0未安排 1已安排 2已发布）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`exam_id`),
  KEY `idx_exam_plan_semester` (`semester_id`),
  KEY `idx_exam_plan_course` (`course_id`),
  KEY `idx_exam_plan_date` (`exam_date`),
  KEY `idx_exam_plan_sem_course` (`semester_id`,`course_id`),
  KEY `idx_exam_plan_status` (`plan_status`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考试安排表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_exam_seat` (
  `seat_id` bigint NOT NULL AUTO_INCREMENT COMMENT '座位ID',
  `exam_id` bigint NOT NULL COMMENT '考试ID',
  `classroom_id` bigint DEFAULT NULL COMMENT '教室ID（关联brm_classroom）',
  `student_id` bigint DEFAULT NULL COMMENT '学生ID',
  `seat_number` int DEFAULT NULL COMMENT '座位号',
  `row_number` int DEFAULT NULL COMMENT '行号',
  `col_number` int DEFAULT NULL COMMENT '列号',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1缺考）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`seat_id`),
  UNIQUE KEY `uk_seat_exam_student` (`exam_id`,`student_id`),
  UNIQUE KEY `uk_seat_exam_room_no` (`exam_id`,`classroom_id`,`seat_number`),
  KEY `idx_exam_seat_exam` (`exam_id`),
  KEY `idx_seat_student` (`student_id`),
  KEY `idx_seat_classroom` (`classroom_id`),
  KEY `idx_seat_exam_classroom` (`exam_id`,`classroom_id`),
  KEY `idx_seat_exam_student` (`exam_id`,`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='考场座位编排表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_gpa_algorithm_config` (
  `config_id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `algorithm_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '算法代码(CN_STANDARD/GPA_4_0/CUSTOM)',
  `algorithm_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '算法名称',
  `description` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '算法描述',
  `is_default` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否默认（0否 1是）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`config_id`),
  UNIQUE KEY `uk_algorithm_code` (`algorithm_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='GPA算法配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_gpa_score_mapping` (
  `mapping_id` bigint NOT NULL AUTO_INCREMENT COMMENT '映射ID',
  `config_id` bigint NOT NULL COMMENT '算法配置ID（关联aem_gpa_algorithm_config）',
  `min_score` decimal(5,2) NOT NULL COMMENT '最低分（含）',
  `max_score` decimal(5,2) NOT NULL COMMENT '最高分（含）',
  `grade_point` decimal(3,2) NOT NULL COMMENT '绩点值',
  `grade_level` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '等级（优秀/良好/中等/及格/不及格）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  PRIMARY KEY (`mapping_id`),
  KEY `idx_config_id` (`config_id`),
  KEY `idx_gpa_mapping_config_sort` (`config_id`,`sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='GPA分数段映射表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_grade_record` (
  `grade_id` bigint NOT NULL AUTO_INCREMENT COMMENT '成绩ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID（关联tpm_course_library）',
  `semester_id` bigint NOT NULL COMMENT '学期ID（关联brm_semester）',
  `exam_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '考试类型（0正考 1补考 2重修）',
  `regular_score` decimal(5,2) DEFAULT '0.00' COMMENT '平时成绩',
  `exam_score` decimal(5,2) DEFAULT '0.00' COMMENT '考试成绩',
  `total_score` decimal(5,2) DEFAULT '0.00' COMMENT '总成绩',
  `grade_point` decimal(3,1) DEFAULT '0.0' COMMENT '绩点',
  `grade_level` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '等级（优秀/良好/中等/及格/不及格）',
  `is_pass` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否通过（0否 1是）',
  `is_reviewed` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否已复核（0未复核 1已复核）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `submit_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '提交状态（0未提交 1已提交待审 2已锁定 3已驳回）',
  `submit_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '提交人',
  `submit_time` datetime DEFAULT NULL COMMENT '提交时间',
  `lock_time` datetime DEFAULT NULL COMMENT '锁定时间',
  PRIMARY KEY (`grade_id`),
  UNIQUE KEY `uk_grade_scset` (`student_id`,`course_id`,`semester_id`,`exam_type`),
  KEY `idx_grade_student_semester` (`student_id`,`semester_id`),
  KEY `idx_grade_course_semester` (`course_id`,`semester_id`),
  KEY `idx_grade_semester` (`semester_id`),
  KEY `idx_grade_course` (`course_id`),
  KEY `idx_grade_student` (`student_id`),
  KEY `idx_grade_sem_course_type` (`semester_id`,`course_id`,`exam_type`),
  KEY `idx_grade_reviewed` (`is_reviewed`,`status`),
  KEY `idx_grade_submit_status` (`submit_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='成绩记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_grade_review` (
  `review_id` bigint NOT NULL AUTO_INCREMENT COMMENT '复核ID',
  `grade_id` bigint NOT NULL COMMENT '成绩ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID',
  `original_score` decimal(5,2) DEFAULT '0.00' COMMENT '原成绩',
  `new_score` decimal(5,2) DEFAULT '0.00' COMMENT '新成绩',
  `review_reason` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '复核原因',
  `review_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '复核类型（0成绩修改 1成绩复核）',
  `approve_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '审批状态（0待审/初审中 4待教务处终审 1通过 2驳回 3已撤销）',
  `approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_opinion` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批意见',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `proc_inst_id` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Flowable流程实例ID',
  `dept_approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '课程负责人初审人',
  `dept_approve_time` datetime DEFAULT NULL COMMENT '课程负责人初审时间',
  `dept_opinion` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '课程负责人初审意见',
  `aa_approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '教务处终审人',
  `aa_approve_time` datetime DEFAULT NULL COMMENT '教务处终审时间',
  `aa_opinion` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '教务处终审意见',
  PRIMARY KEY (`review_id`),
  KEY `idx_grade_review_grade` (`grade_id`),
  KEY `idx_review_student` (`student_id`),
  KEY `idx_review_status` (`approve_status`),
  KEY `idx_review_grade_type` (`grade_id`,`review_type`),
  KEY `idx_review_course` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='成绩复核审批表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_grade_statistics` (
  `stat_id` bigint NOT NULL AUTO_INCREMENT COMMENT '统计ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID',
  `semester_id` bigint NOT NULL COMMENT '学期ID',
  `class_id` bigint DEFAULT NULL COMMENT '班级ID（关联brm_class）',
  `total_students` int DEFAULT '0' COMMENT '总人数',
  `max_score` decimal(5,2) DEFAULT '0.00' COMMENT '最高分',
  `min_score` decimal(5,2) DEFAULT '0.00' COMMENT '最低分',
  `avg_score` decimal(5,2) DEFAULT '0.00' COMMENT '平均分',
  `pass_count` int DEFAULT '0' COMMENT '通过人数',
  `fail_count` int DEFAULT '0' COMMENT '不及格人数',
  `pass_rate` decimal(5,2) DEFAULT '0.00' COMMENT '通过率（%）',
  `excellent_count` int DEFAULT '0' COMMENT '优秀人数（90分以上）',
  `excellent_rate` decimal(5,2) DEFAULT '0.00' COMMENT '优秀率（%）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `stat_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '统计生成时间',
  `batch_no` varchar(32) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '统计批次号',
  PRIMARY KEY (`stat_id`),
  UNIQUE KEY `uk_stat_csc` (`course_id`,`semester_id`,`class_id`),
  KEY `idx_stat_course_sem` (`course_id`,`semester_id`),
  KEY `idx_stat_sem_class` (`semester_id`,`class_id`),
  KEY `idx_stat_course_sem_class` (`course_id`,`semester_id`,`class_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='成绩统计分析表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_grade_weight` (
  `weight_id` bigint NOT NULL AUTO_INCREMENT COMMENT '权重ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID（关联tpm_course_library，NULL表示非课程级）',
  `course_category` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '课程类别（关联字典tpm_course_category，NULL表示全局默认）',
  `regular_ratio` decimal(5,2) NOT NULL DEFAULT '30.00' COMMENT '平时成绩占比（%）',
  `exam_ratio` decimal(5,2) NOT NULL DEFAULT '70.00' COMMENT '考试成绩占比（%）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0启用 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`weight_id`),
  KEY `idx_grade_weight_course` (`course_id`),
  KEY `idx_grade_weight_category` (`course_category`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='成绩权重配置表（A4）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `aem_supervision_record` (
  `record_id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `course_id` bigint DEFAULT NULL COMMENT '课程ID',
  `teacher_id` bigint DEFAULT NULL COMMENT '授课教师ID（关联brm_teacher）',
  `supervisor` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '督导姓名',
  `visit_date` date DEFAULT NULL COMMENT '听课日期',
  `class_hours` int DEFAULT '1' COMMENT '听课节数',
  `teaching_content` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '教学内容',
  `evaluation_score` decimal(4,1) DEFAULT '0.0' COMMENT '评价评分',
  `evaluation_level` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '评价等级（0优秀 1良好 2合格 3不合格）',
  `suggestion` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '改进建议',
  `record_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '记录类型（0常规听课 1专项督导 2反馈复查）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`record_id`),
  KEY `idx_super_teacher` (`teacher_id`),
  KEY `idx_super_course` (`course_id`),
  KEY `idx_super_date` (`visit_date`),
  KEY `idx_super_supervisor` (`supervisor`),
  KEY `idx_super_level_type` (`evaluation_level`,`record_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='督导听课记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_academic_year` (
  `year_id` bigint NOT NULL AUTO_INCREMENT COMMENT '学年ID',
  `year_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '学年名称',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `end_date` date DEFAULT NULL COMMENT '结束日期',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`year_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学年表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_building` (
  `building_id` bigint NOT NULL AUTO_INCREMENT COMMENT '教学楼ID',
  `building_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '教学楼名称',
  `building_code` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '教学楼编码',
  `campus_id` bigint DEFAULT NULL COMMENT '所属校区ID',
  `floor_count` int DEFAULT '1' COMMENT '楼层数',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`building_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教学楼表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_campus` (
  `campus_id` bigint NOT NULL AUTO_INCREMENT COMMENT '校区ID',
  `campus_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '校区名称',
  `campus_address` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '校区地址',
  `order_num` int DEFAULT '0' COMMENT '显示顺序',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`campus_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='校区表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_class` (
  `class_id` bigint NOT NULL AUTO_INCREMENT COMMENT '班级ID',
  `class_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '班级编码',
  `class_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '班级名称',
  `major_id` bigint DEFAULT NULL COMMENT '所属专业ID',
  `grade` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '年级',
  `student_count` int DEFAULT '0' COMMENT '学生人数',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`class_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='班级表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_classroom` (
  `classroom_id` bigint NOT NULL AUTO_INCREMENT COMMENT '教室ID',
  `classroom_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '教室名称',
  `building_id` bigint DEFAULT NULL COMMENT '所属教学楼ID',
  `type_id` bigint DEFAULT NULL COMMENT '教室类型ID',
  `capacity` int DEFAULT '0' COMMENT '容纳人数',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`classroom_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教室表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_classroom_borrow` (
  `borrow_id` bigint NOT NULL AUTO_INCREMENT COMMENT '借用ID',
  `classroom_id` bigint NOT NULL COMMENT '教室ID',
  `applicant` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '申请人',
  `applicant_dept` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '申请人部门',
  `borrow_date` date NOT NULL COMMENT '借用日期',
  `start_time` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '开始时间',
  `end_time` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '结束时间',
  `purpose` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '借用用途',
  `approve_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '审批状态（0待院系审核 1待教务处审核 2已通过 3已驳回 4已撤销）',
  `approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `applicant_user_id` bigint DEFAULT NULL COMMENT '申请用户ID（门户申请人绑定）',
  `contact_phone` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '联系电话',
  `attendee_count` int DEFAULT NULL COMMENT '借用人次',
  `dept_approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '院系初审人',
  `dept_approve_time` datetime DEFAULT NULL COMMENT '院系初审时间',
  `dept_opinion` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '院系初审意见',
  `aa_approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '教务处终审人',
  `aa_approve_time` datetime DEFAULT NULL COMMENT '教务处终审时间',
  `aa_opinion` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '教务处终审意见',
  `proc_inst_id` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Flowable流程实例ID',
  PRIMARY KEY (`borrow_id`),
  KEY `idx_borrow_classroom_date` (`classroom_id`,`borrow_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教室借用表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_classroom_type` (
  `type_id` bigint NOT NULL AUTO_INCREMENT COMMENT '类型ID',
  `type_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '类型名称',
  `type_desc` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '类型描述',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`type_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教室类型表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_department` (
  `dept_id` bigint NOT NULL AUTO_INCREMENT COMMENT '院系ID',
  `parent_id` bigint DEFAULT '0' COMMENT '父院系ID',
  `ancestors` varchar(500) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '祖级列表',
  `dept_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '院系编码',
  `dept_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '院系名称',
  `leader` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '负责人',
  `phone` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `order_num` int DEFAULT '0' COMMENT '显示顺序',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='院系表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_equipment` (
  `equip_id` bigint NOT NULL AUTO_INCREMENT COMMENT '设备ID',
  `equip_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '设备名称',
  `classroom_id` bigint DEFAULT NULL COMMENT '所属教室ID',
  `equip_type` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备类型',
  `model` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备型号',
  `purchase_date` date DEFAULT NULL COMMENT '购置日期',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`equip_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='多媒体设备表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_equipment_maintenance` (
  `maintenance_id` bigint NOT NULL AUTO_INCREMENT COMMENT '维护ID',
  `equip_id` bigint NOT NULL COMMENT '设备ID',
  `fault_desc` varchar(500) COLLATE utf8mb4_general_ci NOT NULL COMMENT '故障描述',
  `repair_date` date DEFAULT NULL COMMENT '维修日期',
  `repair_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '维修人',
  `repair_cost` decimal(10,2) DEFAULT '0.00' COMMENT '维修费用',
  `result` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '维修结果',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`maintenance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='设备维护记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_major` (
  `major_id` bigint NOT NULL AUTO_INCREMENT COMMENT '专业ID',
  `major_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '专业编码',
  `major_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '专业名称',
  `dept_id` bigint DEFAULT NULL COMMENT '所属院系ID',
  `education_level` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学历层次（本科/硕士/博士）',
  `duration` int DEFAULT '4' COMMENT '学制（年）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`major_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='专业表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_semester` (
  `semester_id` bigint NOT NULL AUTO_INCREMENT COMMENT '学期ID',
  `semester_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '学期名称',
  `academic_year_id` bigint NOT NULL COMMENT '学年ID',
  `start_date` date DEFAULT NULL COMMENT '开始日期',
  `end_date` date DEFAULT NULL COMMENT '结束日期',
  `semester_order` int DEFAULT '1' COMMENT '学期排序',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`semester_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学期表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_teacher` (
  `teacher_id` bigint NOT NULL AUTO_INCREMENT COMMENT '教师ID',
  `teacher_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '教师工号',
  `teacher_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '教师姓名',
  `user_id` bigint DEFAULT NULL COMMENT '关联系统用户ID（关联sys_user）',
  `dept_id` bigint DEFAULT NULL COMMENT '所属院系ID',
  `gender` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '性别（0男 1女 2未知）',
  `phone` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `title` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '职称',
  `education` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学历',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`teacher_id`),
  UNIQUE KEY `uk_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_teacher_position` (
  `pos_id` bigint NOT NULL AUTO_INCREMENT COMMENT '任职ID',
  `teacher_id` bigint NOT NULL COMMENT '教师ID',
  `dept_id` bigint DEFAULT NULL COMMENT '任职院系ID',
  `position_title` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '任职岗位',
  `start_date` date DEFAULT NULL COMMENT '任职开始日期',
  `end_date` date DEFAULT NULL COMMENT '任职结束日期',
  `is_current` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否现任（0是 1否）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`pos_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师任职信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `brm_teacher_qualification` (
  `qual_id` bigint NOT NULL AUTO_INCREMENT COMMENT '资格ID',
  `teacher_id` bigint NOT NULL COMMENT '教师ID',
  `course_category` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '可授课程类别',
  `certify_authority` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '认证机构',
  `qualify_date` date DEFAULT NULL COMMENT '获证日期',
  `expire_date` date DEFAULT NULL COMMENT '到期日期',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`qual_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师授课资格表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `dis_data_exchange_log` (
  `log_id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `system_id` bigint DEFAULT NULL COMMENT '外部系统ID',
  `interface_id` bigint DEFAULT NULL COMMENT '接口ID',
  `request_url` varchar(500) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '请求完整URL',
  `request_method` varchar(10) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '请求方式',
  `request_data` longtext COLLATE utf8mb4_general_ci COMMENT '请求数据',
  `response_data` longtext COLLATE utf8mb4_general_ci COMMENT '响应数据',
  `response_code` int DEFAULT NULL COMMENT 'HTTP响应码',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '执行状态（0成功 1失败）',
  `error_msg` varchar(2000) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '错误消息',
  `execute_time` datetime DEFAULT NULL COMMENT '执行时间',
  `cost_time` bigint DEFAULT '0' COMMENT '消耗时间（毫秒）',
  `operator` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '操作人员',
  `sync_batch_no` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '同步批次号（一次执行全链路留痕）',
  `retry_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否人工重推（0否 1是）',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`log_id`),
  KEY `idx_system_id` (`system_id`),
  KEY `idx_status` (`status`),
  KEY `idx_execute_time` (`execute_time`),
  KEY `idx_sync_batch_no` (`sync_batch_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='数据交换日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `dis_external_system` (
  `system_id` bigint NOT NULL AUTO_INCREMENT COMMENT '系统ID',
  `system_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '系统名称',
  `system_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '系统编码',
  `system_type` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '系统类型（GRADUATE-研究生系统 FINANCE-财务系统 CARD-一卡通系统 AUTH-统一身份认证平台）',
  `base_url` varchar(255) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '基础URL',
  `auth_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'TOKEN' COMMENT '认证方式（TOKEN BASIC OAUTH2 NONE）',
  `auth_config` text COLLATE utf8mb4_general_ci COMMENT '认证配置（JSON格式，如token、appKey等）',
  `description` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '系统描述',
  `contact_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '对接负责人',
  `contact_phone` varchar(20) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '联系电话',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`system_id`),
  UNIQUE KEY `uk_system_code` (`system_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='外部系统配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `dis_field_mapping` (
  `mapping_id` bigint NOT NULL AUTO_INCREMENT COMMENT '映射ID',
  `interface_id` bigint NOT NULL COMMENT '接口ID（关联 dis_interface_config）',
  `target_table` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '目标业务表名',
  `source_field` varchar(128) COLLATE utf8mb4_general_ci NOT NULL COMMENT '源字段名（响应JSON键，支持 a.b.c 嵌套路径）',
  `target_column` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '目标列名',
  `key_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否主键/唯一键（0否 1是）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`mapping_id`),
  KEY `idx_interface_id` (`interface_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='数据同步字段映射配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `dis_interface_config` (
  `interface_id` bigint NOT NULL AUTO_INCREMENT COMMENT '接口ID',
  `system_id` bigint NOT NULL COMMENT '所属系统ID',
  `interface_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '接口名称',
  `interface_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '接口编码',
  `request_method` varchar(10) COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'GET' COMMENT '请求方式（GET POST PUT DELETE）',
  `request_path` varchar(255) COLLATE utf8mb4_general_ci NOT NULL COMMENT '请求路径',
  `request_template` text COLLATE utf8mb4_general_ci COMMENT '请求模板（JSON格式参数定义）',
  `response_template` text COLLATE utf8mb4_general_ci COMMENT '响应模板',
  `timeout_seconds` int DEFAULT '30' COMMENT '超时时间（秒）',
  `retry_count` int DEFAULT '0' COMMENT '重试次数',
  `description` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '接口描述',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`interface_id`),
  KEY `idx_system_id` (`system_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='接口配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `dis_sync_task` (
  `task_id` bigint NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `task_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务名称',
  `task_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务编码',
  `system_id` bigint NOT NULL COMMENT '外部系统ID',
  `interface_id` bigint DEFAULT NULL COMMENT '接口ID',
  `cron_expression` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT 'Cron表达式',
  `last_execute_time` datetime DEFAULT NULL COMMENT '上次执行时间',
  `next_execute_time` datetime DEFAULT NULL COMMENT '下次执行时间',
  `execute_count` int DEFAULT '0' COMMENT '执行次数',
  `fail_count` int DEFAULT '0' COMMENT '失败次数',
  `sync_mode` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '同步模式（0全量 1增量）',
  `last_watermark` datetime DEFAULT NULL COMMENT '增量水位（上次成功同步的数据时间点）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0启用 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`task_id`),
  UNIQUE KEY `uk_task_code` (`task_code`),
  KEY `idx_system_id` (`system_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='数据同步任务表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `gen_table` (
  `table_id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `table_name` varchar(200) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '表名称',
  `table_comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '表描述',
  `sub_table_name` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '关联子表的表名',
  `sub_table_fk_name` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '子表关联的外键名',
  `class_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '实体类名称',
  `tpl_category` varchar(200) COLLATE utf8mb4_general_ci DEFAULT 'crud' COMMENT '使用的模板（crud单表操作 tree树表操作）',
  `tpl_web_type` varchar(30) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '前端模板类型（element-ui模版 element-plus模版）',
  `package_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '生成包路径',
  `module_name` varchar(30) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '生成模块名',
  `business_name` varchar(30) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '生成业务名',
  `function_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '生成功能名',
  `function_author` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '生成功能作者',
  `form_col_num` int DEFAULT '1' COMMENT '表单布局（单列 双列 三列）',
  `gen_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '生成代码方式（0zip压缩包 1自定义路径）',
  `gen_path` varchar(200) COLLATE utf8mb4_general_ci DEFAULT '/' COMMENT '生成路径（不填默认项目路径）',
  `options` varchar(1000) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '其它生成选项',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`table_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='代码生成业务表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `gen_table_column` (
  `column_id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `table_id` bigint DEFAULT NULL COMMENT '归属表编号',
  `column_name` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '列名称',
  `column_comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '列描述',
  `column_type` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '列类型',
  `java_type` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'JAVA类型',
  `java_field` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'JAVA字段名',
  `is_pk` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否主键（1是）',
  `is_increment` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否自增（1是）',
  `is_required` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否必填（1是）',
  `is_insert` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否为插入字段（1是）',
  `is_edit` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否编辑字段（1是）',
  `is_list` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否列表字段（1是）',
  `is_query` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否查询字段（1是）',
  `query_type` varchar(200) COLLATE utf8mb4_general_ci DEFAULT 'EQ' COMMENT '查询方式（等于、不等于、大于、小于、范围）',
  `html_type` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '显示类型（文本框、文本域、下拉框、复选框、单选框、日期控件）',
  `dict_type` varchar(200) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '字典类型',
  `sort` int DEFAULT NULL COMMENT '排序',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`column_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='代码生成业务表字段';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_countersign_batch` (
  `batch_id` bigint NOT NULL AUTO_INCREMENT COMMENT '批次ID',
  `task_id` varchar(64) NOT NULL COMMENT 'Flowable任务ID',
  `proc_inst_id` varchar(64) DEFAULT NULL COMMENT 'Flowable流程实例ID',
  `process_name` varchar(100) DEFAULT NULL COMMENT '流程名称',
  `node_id` varchar(64) DEFAULT NULL COMMENT '节点ID',
  `node_name` varchar(100) DEFAULT NULL COMMENT '节点名称',
  `sign_mode` char(1) NOT NULL DEFAULT '0' COMMENT '动作类型（0前加签 1后加签 2会签 3委托）',
  `sign_rule` varchar(10) DEFAULT 'ALL' COMMENT '表决规则（ALL全部同意 ANY一人同意即定论）',
  `initiator` varchar(50) NOT NULL COMMENT '发起人登录名',
  `total_count` int DEFAULT '0' COMMENT '应处理人数',
  `done_count` int DEFAULT '0' COMMENT '已处理人数',
  `agree_count` int DEFAULT '0' COMMENT '同意人数',
  `disagree_count` int DEFAULT '0' COMMENT '不同意人数',
  `status` char(1) DEFAULT '0' COMMENT '批次状态（0进行中 1意见已齐 2已取消）',
  `release_time` datetime DEFAULT NULL COMMENT '意见齐备（门禁释放）时间',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`batch_id`),
  KEY `idx_cs_batch_task` (`task_id`),
  KEY `idx_cs_batch_proc` (`proc_inst_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工作流加签/会签/委托批次表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_countersign_item` (
  `item_id` bigint NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `batch_id` bigint NOT NULL COMMENT '批次ID',
  `task_id` varchar(64) DEFAULT NULL COMMENT 'Flowable任务ID',
  `proc_inst_id` varchar(64) DEFAULT NULL COMMENT 'Flowable流程实例ID',
  `handler` varchar(50) NOT NULL COMMENT '协同办理人登录名',
  `handler_name` varchar(50) DEFAULT NULL COMMENT '协同办理人昵称',
  `vote` char(1) DEFAULT '0' COMMENT '表决结果（0未表态 1同意 2不同意）',
  `opinion` varchar(500) DEFAULT NULL COMMENT '意见内容',
  `status` char(1) DEFAULT '0' COMMENT '明细状态（0待处理 1已处理 2已取消）',
  `handle_time` datetime DEFAULT NULL COMMENT '处理时间',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`item_id`),
  KEY `idx_cs_item_batch` (`batch_id`),
  KEY `idx_cs_item_task` (`task_id`),
  KEY `idx_cs_item_handler` (`handler`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='工作流加签/会签/委托明细表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_document` (
  `document_id` bigint NOT NULL AUTO_INCREMENT COMMENT '公文ID',
  `document_no` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文号',
  `title` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '公文标题',
  `document_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '公文类型（0发文 1收文 2签报）',
  `secret_level` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '密级（0公开 1内部 2秘密 3机密）',
  `urgent_level` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '紧急程度（0普通 1加急 2特急）',
  `content` longtext COLLATE utf8mb4_general_ci COMMENT '正文内容',
  `attachments` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '附件URL（逗号分隔）',
  `originator_id` bigint DEFAULT NULL COMMENT '发起人用户ID',
  `originator_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发起人姓名',
  `origin_dept_id` bigint DEFAULT NULL COMMENT '发起部门ID',
  `origin_dept_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发起部门名称',
  `process_instance_id` bigint DEFAULT NULL COMMENT '流程实例ID',
  `document_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '公文状态（0草稿 1审批中 2已发布 3已归档 4已驳回）',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`document_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公文主表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_document_attach` (
  `attach_id` bigint NOT NULL AUTO_INCREMENT COMMENT '附件ID',
  `document_id` bigint NOT NULL COMMENT '公文ID',
  `file_name` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件名称',
  `file_url` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '文件路径',
  `file_size` bigint DEFAULT '0' COMMENT '文件大小（字节）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`attach_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公文附件表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_document_copy` (
  `copy_id` bigint NOT NULL AUTO_INCREMENT COMMENT '抄送ID',
  `document_id` bigint NOT NULL COMMENT '公文ID',
  `user_id` bigint NOT NULL COMMENT '抄送人用户ID',
  `user_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '抄送人姓名',
  `read_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '阅读状态（0未读 1已读）',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`copy_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公文抄送记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_meeting` (
  `meeting_id` bigint NOT NULL AUTO_INCREMENT COMMENT '会议ID',
  `meeting_theme` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '会议主题',
  `room_id` bigint DEFAULT NULL COMMENT '会议室ID',
  `room_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '会议室名称',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `organizer_id` bigint DEFAULT NULL COMMENT '组织者用户ID',
  `organizer_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '组织者姓名',
  `meeting_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '会议类型（0普通会议 1视频会议 2紧急会议）',
  `meeting_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '会议状态（0未开始 1进行中 2已结束 3已取消）',
  `content` text COLLATE utf8mb4_general_ci COMMENT '会议内容',
  `attachment_url` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '附件URL',
  `process_instance_id` bigint DEFAULT NULL COMMENT '流程实例ID',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`meeting_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会议主表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_meeting_minutes` (
  `minutes_id` bigint NOT NULL AUTO_INCREMENT COMMENT '纪要ID',
  `meeting_id` bigint NOT NULL COMMENT '会议ID',
  `content` longtext COLLATE utf8mb4_general_ci COMMENT '纪要内容',
  `recorder_id` bigint DEFAULT NULL COMMENT '记录人用户ID',
  `recorder_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '记录人姓名',
  `issue_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '下发状态（0未下发 1已下发）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`minutes_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会议纪要表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_meeting_participant` (
  `participant_id` bigint NOT NULL AUTO_INCREMENT COMMENT '参会ID',
  `meeting_id` bigint NOT NULL COMMENT '会议ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `user_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户姓名',
  `dept_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '部门名称',
  `attend_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '出席状态（0待确认 1参加 2不参加 3待定）',
  `sign_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '签到状态（0未签到 1已签到）',
  `sign_time` datetime DEFAULT NULL COMMENT '签到时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`participant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='参会人员表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_meeting_room` (
  `room_id` bigint NOT NULL AUTO_INCREMENT COMMENT '会议室ID',
  `room_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '会议室名称',
  `room_location` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '会议室位置',
  `capacity` int DEFAULT '0' COMMENT '容纳人数',
  `equipment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '设备配置',
  `admin_id` bigint DEFAULT NULL COMMENT '管理员用户ID',
  `admin_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '管理员姓名',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`room_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='会议室基础信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_notice` (
  `notice_id` bigint NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `notice_title` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告标题',
  `notice_content` longtext COLLATE utf8mb4_general_ci COMMENT '公告内容',
  `notice_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '公告类型（0通知 1公告 2通报）',
  `publish_scope` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '发布范围（0全体 1指定部门 2指定人员）',
  `is_top` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否置顶（0否 1是）',
  `publish_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '发布状态（0草稿 1已发布 2已撤回）',
  `publisher_id` bigint DEFAULT NULL COMMENT '发布人用户ID',
  `publisher_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发布人姓名',
  `publish_time` datetime DEFAULT NULL COMMENT '发布时间',
  `end_time` datetime DEFAULT NULL COMMENT '截止时间',
  `read_count` int DEFAULT '0' COMMENT '阅读次数',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`notice_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='通知公告主表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_notice_dept` (
  `notice_dept_id` bigint NOT NULL AUTO_INCREMENT COMMENT '范围ID',
  `notice_id` bigint NOT NULL COMMENT '公告ID',
  `dept_id` bigint NOT NULL COMMENT '部门ID',
  `dept_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '部门名称',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`notice_dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='通知公告部门范围表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_notice_read` (
  `read_id` bigint NOT NULL AUTO_INCREMENT COMMENT '已读ID',
  `notice_id` bigint NOT NULL COMMENT '公告ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `user_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '用户姓名',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`read_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='通知公告已读记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_process_category` (
  `category_id` bigint NOT NULL AUTO_INCREMENT COMMENT '分类ID',
  `category_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '分类名称',
  `category_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '分类编码',
  `sort_order` int DEFAULT '0' COMMENT '排序号',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`category_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='流程分类表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_process_definition` (
  `definition_id` bigint NOT NULL AUTO_INCREMENT COMMENT '定义ID',
  `category_id` bigint DEFAULT NULL COMMENT '分类ID',
  `process_key` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '流程标识（BPMN process id）',
  `process_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '流程名称',
  `version` int DEFAULT '1' COMMENT '版本号',
  `deployment_id` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Flowable 部署ID',
  `proc_def_id` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Flowable 流程定义ID',
  `bpmn_xml` text COLLATE utf8mb4_general_ci COMMENT 'BPMN XML 内容',
  `description` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '流程说明',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`definition_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='流程定义快照表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_process_instance` (
  `instance_id` bigint NOT NULL AUTO_INCREMENT COMMENT '实例ID',
  `business_type` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '业务类型（document/meeting/leave等）',
  `business_id` bigint NOT NULL COMMENT '业务主键',
  `definition_id` bigint DEFAULT NULL COMMENT '流程定义ID',
  `proc_inst_id` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Flowable 流程实例ID',
  `starter_id` bigint DEFAULT NULL COMMENT '发起人用户ID',
  `starter_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发起人姓名',
  `current_task_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '当前任务名称',
  `current_assignee` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '当前处理人',
  `process_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '流程状态（0运行中 1已完成 2已驳回 3已撤销）',
  `start_time` datetime DEFAULT NULL COMMENT '发起时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`instance_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='业务流程实例关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_schedule` (
  `schedule_id` bigint NOT NULL AUTO_INCREMENT COMMENT '日程ID',
  `schedule_title` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '日程标题',
  `schedule_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '日程类型（0个人 1会议 2任务 3提醒）',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `all_day` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否全天（0否 1是）',
  `remind_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '提醒方式（0不提醒 1系统消息 2邮件 3短信）',
  `remind_time` datetime DEFAULT NULL COMMENT '提醒时间',
  `color` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '颜色标记',
  `location` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '地点',
  `schedule_content` text COLLATE utf8mb4_general_ci COMMENT '日程内容',
  `owner_id` bigint NOT NULL COMMENT '所属人用户ID',
  `owner_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '所属人姓名',
  `schedule_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '日程状态（0正常 1已完成 2已取消）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`schedule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='日程安排主表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_schedule_share` (
  `share_id` bigint NOT NULL AUTO_INCREMENT COMMENT '共享ID',
  `schedule_id` bigint NOT NULL COMMENT '日程ID',
  `user_id` bigint NOT NULL COMMENT '共享用户ID',
  `user_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '共享用户姓名',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`share_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='日程共享人员表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `oa_task_record` (
  `record_id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `instance_id` bigint NOT NULL COMMENT '流程实例ID',
  `task_id` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Flowable 任务ID',
  `task_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '任务名称',
  `assignee_id` bigint DEFAULT NULL COMMENT '处理人用户ID',
  `assignee_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '处理人姓名',
  `action_type` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '操作类型（0通过 1驳回 2转办 3会签 4撤销）',
  `comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批意见',
  `start_time` datetime DEFAULT NULL COMMENT '任务开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '任务结束时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`record_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='审批任务记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `portal_article` (
  `article_id` bigint NOT NULL AUTO_INCREMENT COMMENT '文章ID',
  `column_id` bigint NOT NULL COMMENT '所属栏目ID',
  `title` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '文章标题',
  `summary` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '摘要',
  `content` longtext COLLATE utf8mb4_general_ci COMMENT '文章内容(富文本)',
  `cover_url` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '封面图URL',
  `source` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '来源',
  `author` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '作者',
  `publish_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '发布状态(0草稿 1待审核 2已发布 3已撤回)',
  `publish_date` datetime DEFAULT NULL COMMENT '发布时间',
  `is_top` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否置顶(0否 1是)',
  `is_featured` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否推荐到首页(0否 1是)',
  `view_count` int DEFAULT '0' COMMENT '浏览次数',
  `reviewer_id` bigint DEFAULT NULL COMMENT '审核人ID',
  `review_comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审核意见',
  `review_time` datetime DEFAULT NULL COMMENT '审核时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`article_id`),
  KEY `idx_column_status` (`column_id`,`publish_status`),
  KEY `idx_publish_date` (`publish_date` DESC),
  KEY `idx_featured` (`is_featured`,`publish_date` DESC)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='门户文章表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `portal_banner` (
  `banner_id` bigint NOT NULL AUTO_INCREMENT COMMENT '轮播ID',
  `title` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '标题',
  `image_url` varchar(500) COLLATE utf8mb4_general_ci NOT NULL COMMENT '图片URL',
  `link_url` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '点击跳转链接',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `is_active` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '是否激活(0否 1是)',
  `start_time` datetime DEFAULT NULL COMMENT '开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '结束时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`banner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='门户轮播表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `portal_column` (
  `column_id` bigint NOT NULL AUTO_INCREMENT COMMENT '栏目ID',
  `column_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '栏目名称',
  `column_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '栏目编码',
  `parent_id` bigint DEFAULT '0' COMMENT '父栏目ID',
  `column_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '栏目类型(1列表 2单页 3链接)',
  `icon` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '图标',
  `sort_order` int DEFAULT '0' COMMENT '显示排序',
  `is_visible` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '是否显示(0否 1是)',
  `external_url` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '外部链接(type=3时使用)',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`column_id`),
  UNIQUE KEY `uk_column_code` (`column_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='门户栏目表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `portal_notice` (
  `notice_id` bigint NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `notice_title` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '通知标题',
  `notice_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '通知类型（1选课通知 2考试通知 3学籍通知 4综合通知）',
  `notice_content` text COLLATE utf8mb4_general_ci COMMENT '通知内容',
  `publish_dept_id` bigint DEFAULT NULL COMMENT '发布部门ID（关联brm_department）',
  `publish_dept_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '发布部门名称',
  `publish_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '发布状态（0草稿 1已发布 2已撤回）',
  `publish_date` date DEFAULT NULL COMMENT '发布日期',
  `target_role` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '目标角色（0所有人 1学生 2教师）',
  `is_top` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否置顶（0否 1是）',
  `view_count` int DEFAULT '0' COMMENT '浏览次数',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`notice_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教务通知表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_blob_triggers` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `trigger_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_name的外键',
  `trigger_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_group的外键',
  `blob_data` blob COMMENT '存放持久化Trigger对象',
  PRIMARY KEY (`sched_name`,`trigger_name`,`trigger_group`),
  CONSTRAINT `qrtz_blob_triggers_ibfk_1` FOREIGN KEY (`sched_name`, `trigger_name`, `trigger_group`) REFERENCES `qrtz_triggers` (`sched_name`, `trigger_name`, `trigger_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='Blob类型的触发器表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_calendars` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `calendar_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '日历名称',
  `calendar` blob NOT NULL COMMENT '存放持久化calendar对象',
  PRIMARY KEY (`sched_name`,`calendar_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='日历信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_cron_triggers` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `trigger_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_name的外键',
  `trigger_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_group的外键',
  `cron_expression` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'cron表达式',
  `time_zone_id` varchar(80) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '时区',
  PRIMARY KEY (`sched_name`,`trigger_name`,`trigger_group`),
  CONSTRAINT `qrtz_cron_triggers_ibfk_1` FOREIGN KEY (`sched_name`, `trigger_name`, `trigger_group`) REFERENCES `qrtz_triggers` (`sched_name`, `trigger_name`, `trigger_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='Cron类型的触发器表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_fired_triggers` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `entry_id` varchar(95) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度器实例id',
  `trigger_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_name的外键',
  `trigger_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_group的外键',
  `instance_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度器实例名',
  `fired_time` bigint NOT NULL COMMENT '触发的时间',
  `sched_time` bigint NOT NULL COMMENT '定时器制定的时间',
  `priority` int NOT NULL COMMENT '优先级',
  `state` varchar(16) COLLATE utf8mb4_general_ci NOT NULL COMMENT '状态',
  `job_name` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '任务名称',
  `job_group` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '任务组名',
  `is_nonconcurrent` varchar(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否并发',
  `requests_recovery` varchar(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '是否接受恢复执行',
  PRIMARY KEY (`sched_name`,`entry_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='已触发的触发器表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_job_details` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `job_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务名称',
  `job_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务组名',
  `description` varchar(250) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '相关介绍',
  `job_class_name` varchar(250) COLLATE utf8mb4_general_ci NOT NULL COMMENT '执行任务类名称',
  `is_durable` varchar(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '是否持久化',
  `is_nonconcurrent` varchar(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '是否并发',
  `is_update_data` varchar(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '是否更新数据',
  `requests_recovery` varchar(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '是否接受恢复执行',
  `job_data` blob COMMENT '存放持久化job对象',
  PRIMARY KEY (`sched_name`,`job_name`,`job_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='任务详细信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_locks` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `lock_name` varchar(40) COLLATE utf8mb4_general_ci NOT NULL COMMENT '悲观锁名称',
  PRIMARY KEY (`sched_name`,`lock_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='存储的悲观锁信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_paused_trigger_grps` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `trigger_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_group的外键',
  PRIMARY KEY (`sched_name`,`trigger_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='暂停的触发器表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_scheduler_state` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `instance_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '实例名称',
  `last_checkin_time` bigint NOT NULL COMMENT '上次检查时间',
  `checkin_interval` bigint NOT NULL COMMENT '检查间隔时间',
  PRIMARY KEY (`sched_name`,`instance_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='调度器状态表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_simple_triggers` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `trigger_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_name的外键',
  `trigger_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_group的外键',
  `repeat_count` bigint NOT NULL COMMENT '重复的次数统计',
  `repeat_interval` bigint NOT NULL COMMENT '重复的间隔时间',
  `times_triggered` bigint NOT NULL COMMENT '已经触发的次数',
  PRIMARY KEY (`sched_name`,`trigger_name`,`trigger_group`),
  CONSTRAINT `qrtz_simple_triggers_ibfk_1` FOREIGN KEY (`sched_name`, `trigger_name`, `trigger_group`) REFERENCES `qrtz_triggers` (`sched_name`, `trigger_name`, `trigger_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='简单触发器的信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_simprop_triggers` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `trigger_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_name的外键',
  `trigger_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_triggers表trigger_group的外键',
  `str_prop_1` varchar(512) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'String类型的trigger的第一个参数',
  `str_prop_2` varchar(512) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'String类型的trigger的第二个参数',
  `str_prop_3` varchar(512) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'String类型的trigger的第三个参数',
  `int_prop_1` int DEFAULT NULL COMMENT 'int类型的trigger的第一个参数',
  `int_prop_2` int DEFAULT NULL COMMENT 'int类型的trigger的第二个参数',
  `long_prop_1` bigint DEFAULT NULL COMMENT 'long类型的trigger的第一个参数',
  `long_prop_2` bigint DEFAULT NULL COMMENT 'long类型的trigger的第二个参数',
  `dec_prop_1` decimal(13,4) DEFAULT NULL COMMENT 'decimal类型的trigger的第一个参数',
  `dec_prop_2` decimal(13,4) DEFAULT NULL COMMENT 'decimal类型的trigger的第二个参数',
  `bool_prop_1` varchar(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Boolean类型的trigger的第一个参数',
  `bool_prop_2` varchar(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT 'Boolean类型的trigger的第二个参数',
  PRIMARY KEY (`sched_name`,`trigger_name`,`trigger_group`),
  CONSTRAINT `qrtz_simprop_triggers_ibfk_1` FOREIGN KEY (`sched_name`, `trigger_name`, `trigger_group`) REFERENCES `qrtz_triggers` (`sched_name`, `trigger_name`, `trigger_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='同步机制的行锁表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `qrtz_triggers` (
  `sched_name` varchar(120) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调度名称',
  `trigger_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '触发器的名字',
  `trigger_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '触发器所属组的名字',
  `job_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_job_details表job_name的外键',
  `job_group` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT 'qrtz_job_details表job_group的外键',
  `description` varchar(250) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '相关介绍',
  `next_fire_time` bigint DEFAULT NULL COMMENT '上一次触发时间（毫秒）',
  `prev_fire_time` bigint DEFAULT NULL COMMENT '下一次触发时间（默认为-1表示不触发）',
  `priority` int DEFAULT NULL COMMENT '优先级',
  `trigger_state` varchar(16) COLLATE utf8mb4_general_ci NOT NULL COMMENT '触发器状态',
  `trigger_type` varchar(8) COLLATE utf8mb4_general_ci NOT NULL COMMENT '触发器的类型',
  `start_time` bigint NOT NULL COMMENT '开始时间',
  `end_time` bigint DEFAULT NULL COMMENT '结束时间',
  `calendar_name` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '日程表名称',
  `misfire_instr` smallint DEFAULT NULL COMMENT '补偿执行的策略',
  `job_data` blob COMMENT '存放持久化job对象',
  PRIMARY KEY (`sched_name`,`trigger_name`,`trigger_group`),
  KEY `sched_name` (`sched_name`,`job_name`,`job_group`),
  CONSTRAINT `qrtz_triggers_ibfk_1` FOREIGN KEY (`sched_name`, `job_name`, `job_group`) REFERENCES `qrtz_job_details` (`sched_name`, `job_name`, `job_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='触发器详细信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_cert_reissue_apply` (
  `apply_id` bigint NOT NULL AUTO_INCREMENT COMMENT '申请ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联 sam_student）',
  `orig_cert_id` bigint NOT NULL COMMENT '原证书ID（关联 sam_certificate）',
  `new_cert_id` bigint DEFAULT NULL COMMENT '补办生成的新证书ID（受理后回填）',
  `reason` varchar(500) DEFAULT NULL COMMENT '补办原因',
  `apply_status` char(1) NOT NULL DEFAULT '0' COMMENT '申请状态（0待受理 1已补办 2已驳回）',
  `audit_by` varchar(64) DEFAULT NULL COMMENT '受理人',
  `audit_time` datetime DEFAULT NULL COMMENT '受理时间',
  `audit_opinion` varchar(500) DEFAULT NULL COMMENT '受理意见',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`apply_id`),
  KEY `idx_orig_cert` (`orig_cert_id`),
  KEY `idx_student` (`student_id`),
  KEY `idx_status` (`apply_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='证书补办申请（S7）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_certificate` (
  `cert_id` bigint NOT NULL AUTO_INCREMENT COMMENT '证书ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联sam_student）',
  `cert_type` char(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '证书类型（0毕业证书 1学位证书 2结业证书）',
  `cert_number` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '证书编号',
  `cert_date` date DEFAULT NULL COMMENT '发证日期',
  `major_id` bigint DEFAULT NULL COMMENT '专业ID（关联brm_major）',
  `education_level` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学历层次',
  `is_issued` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否发放（0否 1是）',
  `issue_date` date DEFAULT NULL COMMENT '发放日期',
  `receiver` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '领取人',
  `reissue_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '证书来源（0原始 1补办）',
  `cert_source_id` bigint DEFAULT NULL COMMENT '来源证书ID（补办指向原证书）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`cert_id`),
  UNIQUE KEY `uk_cert_number` (`cert_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='证书编号管理表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_degree_config` (
  `config_id` bigint NOT NULL AUTO_INCREMENT COMMENT '配置ID',
  `config_name` varchar(100) NOT NULL COMMENT '配置名称',
  `gpa_threshold` double DEFAULT '2' COMMENT 'GPA门槛',
  `require_degree_course` char(1) DEFAULT '1' COMMENT '是否要求学位课无不及格（0否 1是）',
  `require_foreign_language` char(1) DEFAULT '0' COMMENT '是否要求外语无不及格（0否 1是）',
  `require_thesis` char(1) DEFAULT '0' COMMENT '是否要求论文合格（0否 1是，需对接论文系统）',
  `require_achievement` char(1) DEFAULT '0' COMMENT '是否要求学术成果（0否 1是，需对接成果数据）',
  `is_default` char(1) DEFAULT '0' COMMENT '是否默认生效配置（0否 1是）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学位审核条件配置';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_degree_review` (
  `review_id` bigint NOT NULL AUTO_INCREMENT COMMENT '审核ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联sam_student）',
  `graduation_review_id` bigint DEFAULT NULL COMMENT '毕业审核ID（关联sam_graduation_review）',
  `gpa` decimal(4,2) DEFAULT '0.00' COMMENT '平均绩点',
  `is_gpa_qualified` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '绩点是否合格（0否 1是）',
  `is_degree_course_qualified` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '学位课程是否合格（0否 1是）',
  `is_thesis_qualified` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '论文是否合格（0否 1是）',
  `degree_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学位类型（学士/硕士/博士）',
  `degree_field` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学位学科门类（工学/理学/管理学等）',
  `review_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '审核状态（0待审 1通过 2不通过）',
  `review_date` date DEFAULT NULL COMMENT '审核日期',
  `reviewer` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审核人',
  `review_opinion` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审核意见',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`review_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学位资格审核表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_graduation_procedure` (
  `procedure_id` bigint NOT NULL AUTO_INCREMENT COMMENT '手续ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联sam_student）',
  `library_cleared` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '图书馆清还（0未清 1已清）',
  `finance_cleared` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '财务结算（0未结 1已结）',
  `dormitory_cleared` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '宿舍退宿（0未退 1已退）',
  `card_returned` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '一卡通退还（0未退 1已退）',
  `procedure_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '手续状态（0未办理 1办理中 2已完成）',
  `complete_date` date DEFAULT NULL COMMENT '完成日期',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`procedure_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='毕业离校手续表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_graduation_review` (
  `review_id` bigint NOT NULL AUTO_INCREMENT COMMENT '审核ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联sam_student）',
  `total_credits_earned` decimal(5,1) DEFAULT '0.0' COMMENT '已获总学分',
  `required_credits` decimal(5,1) DEFAULT '0.0' COMMENT '要求学分',
  `is_credit_qualified` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '学分是否合格（0否 1是）',
  `is_course_qualified` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '课程是否合格（0否 1是）',
  `is_english_qualified` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '英语是否合格（0否 1是）',
  `is_pe_qualified` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '体育是否合格（0否 1是）',
  `review_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '审核状态（0待审 1通过 2不通过）',
  `review_date` date DEFAULT NULL COMMENT '审核日期',
  `reviewer` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审核人',
  `review_opinion` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审核意见',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`review_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='毕业资格审核表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_obe_course_support` (
  `support_id` bigint NOT NULL AUTO_INCREMENT COMMENT '支撑关系ID',
  `plan_id` bigint NOT NULL COMMENT '培养方案ID',
  `ip_id` bigint NOT NULL COMMENT '指标点ID',
  `course_id` bigint NOT NULL COMMENT '课程ID（tpm_course_library）',
  `support_weight` decimal(6,3) NOT NULL DEFAULT '1.000' COMMENT '课程对该指标点的支撑强度权重（>0，如高3中2低1）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`support_id`),
  UNIQUE KEY `uk_support_ip_course` (`ip_id`,`course_id`),
  KEY `idx_support_plan` (`plan_id`),
  KEY `idx_support_course` (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='OBE课程支撑矩阵';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_obe_graduation_requirement` (
  `gr_id` bigint NOT NULL AUTO_INCREMENT COMMENT '毕业要求ID',
  `plan_id` bigint NOT NULL COMMENT '培养方案ID（tpm_training_plan）',
  `gr_code` varchar(30) NOT NULL COMMENT '毕业要求编号（如GR-01）',
  `gr_name` varchar(200) NOT NULL COMMENT '毕业要求名称',
  `gr_desc` varchar(1000) DEFAULT NULL COMMENT '毕业要求描述',
  `target_value` decimal(5,4) NOT NULL DEFAULT '0.7000' COMMENT '达成度目标值（0~1）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`gr_id`),
  UNIQUE KEY `uk_gr_plan_code` (`plan_id`,`gr_code`),
  KEY `idx_gr_plan` (`plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='OBE毕业要求';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_obe_indicator_point` (
  `ip_id` bigint NOT NULL AUTO_INCREMENT COMMENT '指标点ID',
  `gr_id` bigint NOT NULL COMMENT '所属毕业要求ID',
  `plan_id` bigint NOT NULL COMMENT '培养方案ID（冗余便于查询）',
  `ip_code` varchar(30) NOT NULL COMMENT '指标点编号（如1.1）',
  `ip_name` varchar(200) NOT NULL COMMENT '指标点名称',
  `ip_desc` varchar(1000) DEFAULT NULL COMMENT '指标点描述',
  `weight` decimal(6,3) NOT NULL DEFAULT '1.000' COMMENT '在毕业要求中的权重（>0）',
  `target_value` decimal(5,4) NOT NULL DEFAULT '0.7000' COMMENT '达成度目标值（0~1）',
  `sort_order` int DEFAULT '0' COMMENT '排序',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`ip_id`),
  UNIQUE KEY `uk_ip_gr_code` (`gr_id`,`ip_code`),
  KEY `idx_ip_gr` (`gr_id`),
  KEY `idx_ip_plan` (`plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='OBE指标点';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_procedure_item` (
  `item_id` bigint NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `procedure_id` bigint NOT NULL COMMENT '离校手续ID（关联 sam_graduation_procedure）',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `step_id` bigint NOT NULL COMMENT '环节ID（关联 sam_procedure_step）',
  `item_status` char(1) DEFAULT '0' COMMENT '办理状态（0未办 1已办）',
  `check_type` char(1) DEFAULT '0' COMMENT '判定方式（0人工登记 1自动判定）',
  `check_time` datetime DEFAULT NULL COMMENT '办理时间',
  `check_by` varchar(64) DEFAULT NULL COMMENT '办理人/数据源',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`item_id`),
  UNIQUE KEY `uk_proc_step` (`procedure_id`,`step_id`),
  KEY `idx_step` (`step_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生离校环节办理明细（S7）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_procedure_step` (
  `step_id` bigint NOT NULL AUTO_INCREMENT COMMENT '环节ID',
  `step_key` varchar(50) NOT NULL COMMENT '环节编码（LIBRARY/FINANCE/DORMITORY/CARD 或自定义）',
  `step_name` varchar(50) NOT NULL COMMENT '环节名称',
  `order_num` int DEFAULT '0' COMMENT '排序',
  `required_flag` char(1) DEFAULT '1' COMMENT '是否必办（0否 1是）',
  `auto_check_type` varchar(20) DEFAULT 'NONE' COMMENT '自动判定数据源（NONE手动/CARD一卡通/CERT_PICKUP证书发放/GRAD_REVIEW毕业审核/DEGREE_REVIEW学位审核/LEGACY旧字段列）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0启用 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`step_id`),
  UNIQUE KEY `uk_step_key` (`step_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='离校环节配置（S7）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_registration` (
  `registration_id` bigint NOT NULL AUTO_INCREMENT COMMENT '注册记录ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联 sam_student）',
  `semester_id` bigint NOT NULL COMMENT '学期ID（关联 brm_semester）',
  `register_status` char(1) NOT NULL DEFAULT '0' COMMENT '注册状态（0未注册 1已注册 2延迟注册）',
  `register_time` datetime DEFAULT NULL COMMENT '报到注册时间',
  `register_by` varchar(64) DEFAULT NULL COMMENT '注册经办人（管理员账号或学生本人）',
  `channel` char(1) DEFAULT '0' COMMENT '注册渠道（0管理端代办 1学生自助）',
  `defer_reason` varchar(500) DEFAULT NULL COMMENT '延迟/未注册原因',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`registration_id`),
  UNIQUE KEY `uk_student_semester` (`student_id`,`semester_id`),
  KEY `idx_semester_status` (`semester_id`,`register_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学期注册记录（S8）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_status_change` (
  `change_id` bigint NOT NULL AUTO_INCREMENT COMMENT '异动ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联sam_student）',
  `change_type` char(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '异动类型（0休学 1复学 2转学 3退学 4保留学籍）',
  `change_date` date DEFAULT NULL COMMENT '异动日期',
  `original_status` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '原学籍状态',
  `new_status` char(1) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '新学籍状态',
  `reason` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '申请原因',
  `applicant` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '申请人',
  `approve_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '审批状态（0待审 1通过 2驳回）',
  `approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_opinion` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批意见',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `proc_inst_id` varchar(64) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '流程实例ID',
  PRIMARY KEY (`change_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学籍异动表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_student` (
  `student_id` bigint NOT NULL AUTO_INCREMENT COMMENT '学生ID',
  `student_no` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '学号',
  `student_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '姓名',
  `gender` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '性别（0男 1女）',
  `birth_date` date DEFAULT NULL COMMENT '出生日期',
  `id_card` varchar(18) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '身份证号',
  `major_id` bigint DEFAULT NULL COMMENT '专业ID（关联brm_major）',
  `user_id` bigint DEFAULT NULL COMMENT '关联系统用户ID（关联sys_user）',
  `dept_id` bigint DEFAULT NULL COMMENT '院系ID（关联brm_department）',
  `class_id` bigint DEFAULT NULL COMMENT '班级ID（关联brm_class）',
  `enrollment_year` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '入学年份（如2024级）',
  `education_level` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学历层次（本科/硕士/博士）',
  `student_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '学籍状态（0在读 1休学 2退学 3毕业 4转出 5保留学籍）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生学籍信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_thesis` (
  `thesis_id` bigint NOT NULL AUTO_INCREMENT COMMENT '论文ID',
  `plan_year` varchar(10) NOT NULL COMMENT '届别（如2026）',
  `student_id` bigint NOT NULL COMMENT '学生ID（sam_student）',
  `topic_id` bigint DEFAULT NULL COMMENT '选题库题目ID（自拟题目为空）',
  `topic_name` varchar(200) DEFAULT NULL COMMENT '论文题目快照',
  `advisor` varchar(50) DEFAULT NULL COMMENT '指导教师登录名',
  `advisor_name` varchar(50) DEFAULT NULL COMMENT '指导教师姓名',
  `current_stage` char(1) NOT NULL DEFAULT '1' COMMENT '当前环节（1选题 2开题 3中期检查 4查重 5答辩 6成绩归档）',
  `stage_status` char(1) NOT NULL DEFAULT '0' COMMENT '当前环节状态（0待提交 1待审核 2已通过 3已退回）',
  `check_rate` decimal(5,2) DEFAULT NULL COMMENT '查重重复率（%）',
  `check_pass` char(1) DEFAULT NULL COMMENT '查重是否达标（0否 1是）',
  `defense_score` decimal(5,2) DEFAULT NULL COMMENT '答辩成绩',
  `total_score` decimal(5,2) DEFAULT NULL COMMENT '总评成绩',
  `grade_level` char(1) DEFAULT NULL COMMENT '成绩等级（0优秀 1良好 2中等 3及格 4不及格）',
  `is_qualified` char(1) DEFAULT '0' COMMENT '论文是否合格（0否 1是）——学位审核读取该字段',
  `sample_status` char(1) DEFAULT '0' COMMENT '抽检状态（0未抽检 1已送抽检待结果 2抽检合格 3抽检不合格）',
  `archive_time` datetime DEFAULT NULL COMMENT '成绩归档时间',
  `status` char(1) DEFAULT '0' COMMENT '记录状态（0正常 1作废）',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`thesis_id`),
  UNIQUE KEY `uk_thesis_student_year` (`student_id`,`plan_year`),
  KEY `idx_thesis_advisor` (`advisor`),
  KEY `idx_thesis_stage` (`current_stage`,`stage_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='毕业论文（设计）全过程主表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_thesis_process` (
  `process_id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `thesis_id` bigint NOT NULL COMMENT '论文ID',
  `stage` char(1) NOT NULL COMMENT '环节（1选题 2开题 3中期检查 4查重 5答辩 6成绩归档）',
  `action` varchar(20) NOT NULL DEFAULT 'submit' COMMENT '动作（submit提交 audit审核 record登记）',
  `title` varchar(200) DEFAULT NULL COMMENT '材料/环节名称',
  `content` varchar(2000) DEFAULT NULL COMMENT '提交内容或审核结论说明',
  `attachment` varchar(500) DEFAULT NULL COMMENT '附件地址（报告/查重单/答辩记录）',
  `result` char(1) DEFAULT '2' COMMENT '结果（0退回 1通过 2仅记录）',
  `score` decimal(5,2) DEFAULT NULL COMMENT '本环节成绩（如有）',
  `opinion` varchar(500) DEFAULT NULL COMMENT '意见',
  `operator` varchar(50) DEFAULT NULL COMMENT '操作人登录名',
  `operator_name` varchar(50) DEFAULT NULL COMMENT '操作人姓名',
  `operate_time` datetime DEFAULT NULL COMMENT '操作时间',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`process_id`),
  KEY `idx_process_thesis` (`thesis_id`,`stage`),
  KEY `idx_process_operator` (`operator`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='毕业论文环节留痕表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_thesis_topic` (
  `topic_id` bigint NOT NULL AUTO_INCREMENT COMMENT '题目ID',
  `plan_year` varchar(10) NOT NULL COMMENT '届别（如2026）',
  `topic_name` varchar(200) NOT NULL COMMENT '论文（设计）题目',
  `topic_source` char(1) DEFAULT '0' COMMENT '题目来源（0教师科研课题 1生产社会实践 2学生自拟 3学科竞赛）',
  `major_id` bigint DEFAULT NULL COMMENT '适用专业ID',
  `dept_id` bigint DEFAULT NULL COMMENT '所属学院ID',
  `advisor` varchar(50) DEFAULT NULL COMMENT '指导教师登录名',
  `advisor_name` varchar(50) DEFAULT NULL COMMENT '指导教师姓名',
  `capacity` int DEFAULT '1' COMMENT '可选题人数',
  `elected_count` int DEFAULT '0' COMMENT '已选人数',
  `difficulty` char(1) DEFAULT '2' COMMENT '难度（1基础 2中等 3较高）',
  `intro` varchar(1000) DEFAULT NULL COMMENT '题目简介与完成要求',
  `status` char(1) DEFAULT '0' COMMENT '状态（0待审核 1可选题 2已选满 3已下架）',
  `audit_opinion` varchar(500) DEFAULT NULL COMMENT '审核意见',
  `create_by` varchar(50) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(50) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`topic_id`),
  KEY `idx_topic_year` (`plan_year`),
  KEY `idx_topic_advisor` (`advisor`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='毕业论文选题库';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_warning` (
  `warning_id` bigint NOT NULL AUTO_INCREMENT COMMENT '预警ID',
  `student_id` bigint NOT NULL COMMENT '学生ID（关联sam_student）',
  `semester_id` bigint DEFAULT NULL COMMENT '学期ID（关联brm_semester）',
  `warning_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '预警类型（0成绩预警 1学分预警 2出勤预警 3综合预警）',
  `warning_level` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '预警级别（0一般 1严重 2高危）',
  `warning_reason` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '预警原因',
  `warning_date` date DEFAULT NULL COMMENT '预警日期',
  `is_resolved` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否解除（0否 1是）',
  `resolve_date` date DEFAULT NULL COMMENT '解除日期',
  `resolve_remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '解除说明',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`warning_id`),
  KEY `idx_warning_student_semester` (`student_id`,`semester_id`,`warning_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学籍预警表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_warning_assist` (
  `assist_id` bigint NOT NULL AUTO_INCREMENT COMMENT '帮扶任务ID',
  `warning_id` bigint NOT NULL COMMENT '关联预警ID（sam_warning）',
  `student_id` bigint DEFAULT NULL COMMENT '学生ID',
  `semester_id` bigint DEFAULT NULL COMMENT '学期ID',
  `student_name` varchar(50) DEFAULT NULL COMMENT '学生姓名（快照）',
  `student_no` varchar(30) DEFAULT NULL COMMENT '学号（快照）',
  `warning_type` char(1) DEFAULT NULL COMMENT '预警类型（0成绩 1学分 2出勤 3综合）',
  `warning_level` char(1) DEFAULT NULL COMMENT '预警级别（0一般 1严重 2高危）',
  `helper_user_id` bigint DEFAULT NULL COMMENT '帮扶人用户ID',
  `helper_name` varchar(50) DEFAULT NULL COMMENT '帮扶人姓名',
  `assist_status` char(1) NOT NULL DEFAULT '0' COMMENT '帮扶状态（0待认领 1帮扶中 2已完成 3已关闭）',
  `measure` varchar(500) DEFAULT NULL COMMENT '帮扶措施',
  `follow_count` int DEFAULT '0' COMMENT '跟踪次数',
  `last_follow_time` datetime DEFAULT NULL COMMENT '最近跟踪时间',
  `claim_time` datetime DEFAULT NULL COMMENT '认领时间',
  `finish_time` datetime DEFAULT NULL COMMENT '完成/关闭时间',
  `finish_remark` varchar(500) DEFAULT NULL COMMENT '完结/关闭说明',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`assist_id`),
  UNIQUE KEY `uk_warning` (`warning_id`),
  KEY `idx_helper_status` (`helper_user_id`,`assist_status`),
  KEY `idx_student` (`student_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学业预警帮扶任务（S6）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_warning_assist_record` (
  `record_id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `assist_id` bigint NOT NULL COMMENT '帮扶任务ID',
  `follow_type` char(1) DEFAULT '0' COMMENT '跟踪方式（0面谈 1电话 2线上 3家访）',
  `follow_content` varchar(1000) DEFAULT NULL COMMENT '跟踪内容',
  `follow_time` datetime DEFAULT NULL COMMENT '跟踪时间',
  `operator_id` bigint DEFAULT NULL COMMENT '登记人用户ID',
  `operator_name` varchar(50) DEFAULT NULL COMMENT '登记人姓名',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`record_id`),
  KEY `idx_assist` (`assist_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学业预警帮扶跟踪记录（S6）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sam_warning_rule_config` (
  `rule_id` bigint NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  `rule_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '规则代码(GPA_LOW/CREDIT_LOW/ATTENDANCE_LOW)',
  `rule_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '规则名称',
  `warning_type` char(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '预警类型（0成绩 1学分 2出勤 3综合）',
  `threshold_value` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '阈值',
  `warning_level` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '预警级别（0一般 1严重 2高危）',
  `message_template` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '消息模板',
  `is_enabled` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '是否启用（0否 1是）',
  `semester_id` bigint DEFAULT NULL COMMENT '适用学期ID（空表示所有）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`rule_id`),
  UNIQUE KEY `uk_rule_code` (`rule_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='预警规则配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_ai_chat_record` (
  `record_id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录ID',
  `user_id` bigint DEFAULT NULL COMMENT '提问用户ID',
  `user_name` varchar(64) DEFAULT NULL COMMENT '提问用户登录名',
  `user_role` varchar(64) DEFAULT NULL COMMENT '提问用户角色标识',
  `scene` varchar(20) DEFAULT 'portal' COMMENT '提问场景（portal门户自助 admin后台自测）',
  `question` varchar(1000) NOT NULL COMMENT '问题原文',
  `answer` text COMMENT '回答内容',
  `answer_source` varchar(10) DEFAULT NULL COMMENT '回答来源（LLM大模型 EXTRACT本地抽取 NONE未命中 ERROR调用失败）',
  `knowledge_ids` varchar(255) DEFAULT NULL COMMENT '命中知识ID（逗号分隔）',
  `knowledge_titles` varchar(1000) DEFAULT NULL COMMENT '命中知识标题（逗号分隔，用于引用展示）',
  `confidence` decimal(5,2) DEFAULT '0.00' COMMENT '检索置信度（最高命中得分）',
  `cost_time` int DEFAULT '0' COMMENT '耗时（毫秒）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0成功 1失败）',
  `error_msg` varchar(500) DEFAULT NULL COMMENT '失败原因',
  `create_time` datetime DEFAULT NULL COMMENT '提问时间',
  PRIMARY KEY (`record_id`),
  KEY `idx_user_time` (`user_id`,`create_time`),
  KEY `idx_answer_source` (`answer_source`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='AI问答留痕记录';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_ai_knowledge` (
  `knowledge_id` bigint NOT NULL AUTO_INCREMENT COMMENT '知识ID',
  `category` varchar(30) NOT NULL COMMENT '分类（字典 sys_ai_category）',
  `title` varchar(200) NOT NULL COMMENT '标准问题/条目标题',
  `keywords` varchar(500) DEFAULT NULL COMMENT '检索关键词（逗号分隔，命中加权）',
  `content` text COMMENT '解答正文',
  `source` varchar(200) DEFAULT NULL COMMENT '依据来源（文件名/制度条款/系统口径）',
  `ref_url` varchar(255) DEFAULT NULL COMMENT '参考链接（可选）',
  `hit_count` int DEFAULT '0' COMMENT '累计命中次数',
  `order_num` int DEFAULT '0' COMMENT '排序',
  `status` char(1) DEFAULT '0' COMMENT '状态（0启用 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`knowledge_id`),
  KEY `idx_category_status` (`category`,`status`),
  KEY `idx_title` (`title`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='教务政策AI知识库';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_config` (
  `config_id` int NOT NULL AUTO_INCREMENT COMMENT '参数主键',
  `config_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '参数名称',
  `config_key` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '参数键名',
  `config_value` varchar(500) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '参数键值',
  `config_type` char(1) COLLATE utf8mb4_general_ci DEFAULT 'N' COMMENT '系统内置（Y是 N否）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`config_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='参数配置表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_dept` (
  `dept_id` bigint NOT NULL AUTO_INCREMENT COMMENT '部门id',
  `parent_id` bigint DEFAULT '0' COMMENT '父部门id',
  `ancestors` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '祖级列表',
  `dept_name` varchar(30) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '部门名称',
  `order_num` int DEFAULT '0' COMMENT '显示顺序',
  `leader` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '负责人',
  `phone` varchar(11) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '联系电话',
  `email` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '邮箱',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '部门状态（0正常 1停用）',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='部门表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_dict_data` (
  `dict_code` bigint NOT NULL AUTO_INCREMENT COMMENT '字典编码',
  `dict_sort` int DEFAULT '0' COMMENT '字典排序',
  `dict_label` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '字典标签',
  `dict_value` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '字典键值',
  `dict_type` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '字典类型',
  `css_class` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '样式属性（其他样式扩展）',
  `list_class` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '表格回显样式',
  `is_default` char(1) COLLATE utf8mb4_general_ci DEFAULT 'N' COMMENT '是否默认（Y是 N否）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dict_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典数据表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_dict_type` (
  `dict_id` bigint NOT NULL AUTO_INCREMENT COMMENT '字典主键',
  `dict_name` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '字典名称',
  `dict_type` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '字典类型',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`dict_id`),
  UNIQUE KEY `dict_type` (`dict_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='字典类型表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_job` (
  `job_id` bigint NOT NULL AUTO_INCREMENT COMMENT '任务ID',
  `job_name` varchar(64) COLLATE utf8mb4_general_ci NOT NULL DEFAULT '' COMMENT '任务名称',
  `job_group` varchar(64) COLLATE utf8mb4_general_ci NOT NULL DEFAULT 'DEFAULT' COMMENT '任务组名',
  `invoke_target` varchar(500) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调用目标字符串',
  `cron_expression` varchar(255) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT 'cron执行表达式',
  `misfire_policy` varchar(20) COLLATE utf8mb4_general_ci DEFAULT '3' COMMENT '计划执行错误策略（1立即执行 2执行一次 3放弃执行）',
  `concurrent` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '是否并发执行（0允许 1禁止）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1暂停）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '备注信息',
  PRIMARY KEY (`job_id`,`job_name`,`job_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='定时任务调度表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_job_log` (
  `job_log_id` bigint NOT NULL AUTO_INCREMENT COMMENT '任务日志ID',
  `job_name` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务名称',
  `job_group` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '任务组名',
  `invoke_target` varchar(500) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调用目标字符串',
  `job_message` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '日志信息',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '执行状态（0正常 1失败）',
  `exception_info` varchar(2000) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '异常信息',
  `start_time` datetime DEFAULT NULL COMMENT '执行开始时间',
  `end_time` datetime DEFAULT NULL COMMENT '执行结束时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`job_log_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='定时任务调度日志表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_logininfor` (
  `info_id` bigint NOT NULL AUTO_INCREMENT COMMENT '访问ID',
  `user_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '用户账号',
  `ipaddr` varchar(128) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '登录IP地址',
  `login_location` varchar(255) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '登录地点',
  `browser` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '浏览器类型',
  `os` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '操作系统',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '登录状态（0成功 1失败）',
  `msg` varchar(255) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '提示消息',
  `login_time` datetime DEFAULT NULL COMMENT '访问时间',
  PRIMARY KEY (`info_id`),
  KEY `idx_sys_logininfor_s` (`status`),
  KEY `idx_sys_logininfor_lt` (`login_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统访问记录';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_menu` (
  `menu_id` bigint NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  `menu_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '菜单名称',
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID',
  `order_num` int DEFAULT '0' COMMENT '显示顺序',
  `path` varchar(200) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '路由地址',
  `component` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '组件路径',
  `query` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '路由参数',
  `route_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '路由名称',
  `is_frame` int DEFAULT '1' COMMENT '是否为外链（0是 1否）',
  `is_cache` int DEFAULT '0' COMMENT '是否缓存（0缓存 1不缓存）',
  `menu_type` char(1) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '菜单类型（M目录 C菜单 F按钮）',
  `visible` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '菜单状态（0显示 1隐藏）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '菜单状态（0正常 1停用）',
  `perms` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '权限标识',
  `icon` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '#' COMMENT '菜单图标',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '备注',
  PRIMARY KEY (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='菜单权限表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_message` (
  `message_id` bigint NOT NULL AUTO_INCREMENT COMMENT '消息ID',
  `receiver_id` bigint NOT NULL COMMENT '接收人用户ID',
  `msg_type` char(1) NOT NULL DEFAULT '3' COMMENT '类型(0预警1审批2变更3通知)',
  `title` varchar(200) NOT NULL COMMENT '标题',
  `content` varchar(1000) DEFAULT NULL COMMENT '内容',
  `business_type` varchar(50) DEFAULT NULL COMMENT '关联业务类型',
  `business_id` bigint DEFAULT NULL COMMENT '关联业务ID',
  `read_status` char(1) NOT NULL DEFAULT '0' COMMENT '已读(0未读1已读)',
  `read_time` datetime DEFAULT NULL COMMENT '阅读时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`message_id`),
  KEY `idx_receiver` (`receiver_id`,`read_status`),
  KEY `idx_business` (`business_type`,`business_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一消息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_notice` (
  `notice_id` int NOT NULL AUTO_INCREMENT COMMENT '公告ID',
  `notice_title` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告标题',
  `notice_type` char(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '公告类型（1通知 2公告）',
  `notice_content` longblob COMMENT '公告内容',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '公告状态（0正常 1关闭）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`notice_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='通知公告表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_notice_read` (
  `read_id` bigint NOT NULL AUTO_INCREMENT COMMENT '已读主键',
  `notice_id` int NOT NULL COMMENT '公告id',
  `user_id` bigint NOT NULL COMMENT '用户id',
  `read_time` datetime NOT NULL COMMENT '阅读时间',
  PRIMARY KEY (`read_id`),
  UNIQUE KEY `uk_user_notice` (`user_id`,`notice_id`) COMMENT '同一用户同一公告只记录一次'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='公告已读记录表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_notify_log` (
  `log_id` bigint NOT NULL AUTO_INCREMENT COMMENT '留痕ID',
  `channel` varchar(10) NOT NULL COMMENT '渠道(site站内信 mail邮件 sms短信)',
  `receiver_id` bigint DEFAULT NULL COMMENT '接收人用户ID',
  `target` varchar(120) DEFAULT NULL COMMENT '送达目标(邮箱/手机号/站内标识)',
  `business_type` varchar(50) DEFAULT NULL COMMENT '关联业务类型',
  `business_id` bigint DEFAULT NULL COMMENT '关联业务ID',
  `title` varchar(200) DEFAULT NULL COMMENT '消息标题',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '发送状态(0成功 1失败 2跳过)',
  `error_msg` varchar(500) DEFAULT NULL COMMENT '失败/跳过原因',
  `send_time` datetime DEFAULT NULL COMMENT '发送时间',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  PRIMARY KEY (`log_id`),
  KEY `idx_biz` (`business_type`,`business_id`),
  KEY `idx_receiver` (`receiver_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息渠道发送留痕（S6）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_oper_log` (
  `oper_id` bigint NOT NULL AUTO_INCREMENT COMMENT '日志主键',
  `title` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '模块标题',
  `business_type` int DEFAULT '0' COMMENT '业务类型（0其它 1新增 2修改 3删除）',
  `method` varchar(200) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '方法名称',
  `request_method` varchar(10) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '请求方式',
  `operator_type` int DEFAULT '0' COMMENT '操作类别（0其它 1后台用户 2手机端用户）',
  `oper_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '操作人员',
  `dept_name` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '部门名称',
  `oper_url` varchar(255) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '请求URL',
  `oper_ip` varchar(128) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '主机地址',
  `oper_location` varchar(255) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '操作地点',
  `oper_param` varchar(2000) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '请求参数',
  `json_result` varchar(2000) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '返回参数',
  `status` int DEFAULT '0' COMMENT '操作状态（0正常 1异常）',
  `error_msg` varchar(2000) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '错误消息',
  `oper_time` datetime DEFAULT NULL COMMENT '操作时间',
  `cost_time` bigint DEFAULT '0' COMMENT '消耗时间',
  PRIMARY KEY (`oper_id`),
  KEY `idx_sys_oper_log_bt` (`business_type`),
  KEY `idx_sys_oper_log_s` (`status`),
  KEY `idx_sys_oper_log_ot` (`oper_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='操作日志记录';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_post` (
  `post_id` bigint NOT NULL AUTO_INCREMENT COMMENT '岗位ID',
  `post_code` varchar(64) COLLATE utf8mb4_general_ci NOT NULL COMMENT '岗位编码',
  `post_name` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '岗位名称',
  `post_sort` int NOT NULL COMMENT '显示顺序',
  `status` char(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='岗位信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_print_record` (
  `record_id` bigint NOT NULL AUTO_INCREMENT COMMENT '凭证ID',
  `biz_type` varchar(30) NOT NULL COMMENT '凭证业务类型',
  `biz_id` bigint NOT NULL COMMENT '业务主键（成绩单/课表为用户ID，证书certId，准考证seatId，监考单invigilationId）',
  `title` varchar(200) DEFAULT NULL COMMENT '凭证标题',
  `serial_no` varchar(64) NOT NULL COMMENT '凭证编号',
  `verify_code` varchar(32) NOT NULL COMMENT '验证码',
  `snapshot` longtext COMMENT '数据快照JSON（验真比对基准）',
  `data_hash` varchar(64) DEFAULT NULL COMMENT '快照SHA256',
  `template_code` varchar(50) DEFAULT NULL COMMENT '发放时模板编码（重打按此模板）',
  `receive_id` bigint DEFAULT NULL COMMENT '接收人ID（sys_user）',
  `receive_name` varchar(100) DEFAULT NULL COMMENT '接收人名称',
  `issue_channel` char(1) DEFAULT '0' COMMENT '发放渠道（0管理端 1门户）',
  `issue_by` varchar(64) DEFAULT NULL COMMENT '发放人',
  `issue_time` datetime DEFAULT NULL COMMENT '发放时间',
  `status` char(1) DEFAULT '0' COMMENT '状态（0有效 1已作废）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`record_id`),
  UNIQUE KEY `uk_serial_no` (`serial_no`),
  KEY `idx_biz` (`biz_type`,`biz_id`),
  KEY `idx_receive` (`receive_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='电子凭证发放记录（P4）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_print_template` (
  `template_id` bigint NOT NULL AUTO_INCREMENT COMMENT '模板ID',
  `template_code` varchar(50) NOT NULL COMMENT '模板编码',
  `template_name` varchar(100) NOT NULL COMMENT '模板名称',
  `biz_type` varchar(30) NOT NULL COMMENT '业务类型（GRADE成绩证明 SCHEDULE课表 CERTIFICATE证书 EXAM_TICKET准考证 INVIGILATION监考通知单）',
  `content` mediumtext COMMENT '模板内容（Velocity HTML）',
  `status` char(1) DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`template_id`),
  UNIQUE KEY `uk_template_code` (`template_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='打印凭证模板（P4）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_role` (
  `role_id` bigint NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  `role_name` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色名称',
  `role_key` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色权限字符串',
  `role_sort` int NOT NULL COMMENT '显示顺序',
  `data_scope` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '数据范围（1：全部数据权限 2：自定数据权限 3：本部门数据权限 4：本部门及以下数据权限）',
  `menu_check_strictly` tinyint(1) DEFAULT '1' COMMENT '菜单树选择项是否关联显示',
  `dept_check_strictly` tinyint(1) DEFAULT '1' COMMENT '部门树选择项是否关联显示',
  `status` char(1) COLLATE utf8mb4_general_ci NOT NULL COMMENT '角色状态（0正常 1停用）',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_role_dept` (
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `dept_id` bigint NOT NULL COMMENT '部门ID',
  PRIMARY KEY (`role_id`,`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色和部门关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_role_menu` (
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (`role_id`,`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色和菜单关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_status_report_batch` (
  `batch_id` bigint NOT NULL AUTO_INCREMENT COMMENT '批次ID',
  `report_type` char(2) NOT NULL COMMENT '上报类型（01学生基本信息 02课程基本信息 03成绩信息 04教师基本信息）',
  `report_year` varchar(8) NOT NULL COMMENT '上报年度（如2026）',
  `report_name` varchar(120) DEFAULT NULL COMMENT '批次名称',
  `scope_dept_id` bigint DEFAULT '0' COMMENT '统计范围院系ID（0表示全校）',
  `scope_dept_name` varchar(100) DEFAULT NULL COMMENT '统计范围院系名称',
  `row_count` int DEFAULT '0' COMMENT '生成数据行数',
  `batch_status` char(1) DEFAULT '0' COMMENT '批次状态（0已生成 1已导出 2已上报 3已作废）',
  `gen_time` datetime DEFAULT NULL COMMENT '生成时间',
  `export_time` datetime DEFAULT NULL COMMENT '最近导出时间',
  `submit_time` datetime DEFAULT NULL COMMENT '上报标记时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`batch_id`),
  KEY `idx_report_type_year` (`report_type`,`report_year`),
  KEY `idx_batch_status` (`batch_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='教育部状态数据上报批次';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_status_report_field` (
  `field_id` bigint NOT NULL AUTO_INCREMENT COMMENT '字段ID',
  `report_type` char(2) NOT NULL COMMENT '上报类型（01学生 02课程 03成绩 04教师）',
  `std_code` varchar(30) NOT NULL COMMENT '标准字段代码',
  `std_name` varchar(100) NOT NULL COMMENT '标准字段名称',
  `source_expr` varchar(200) DEFAULT NULL COMMENT '数据来源（表.字段）',
  `convert_rule` varchar(300) DEFAULT NULL COMMENT '值域/转换规则',
  `data_type` varchar(20) DEFAULT 'S' COMMENT '数据类型（S字符 N数值 D日期）',
  `required` char(1) DEFAULT '1' COMMENT '是否必填（0否 1是）',
  `order_num` int DEFAULT '0' COMMENT '展示顺序',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`field_id`),
  UNIQUE KEY `uk_type_std_code` (`report_type`,`std_code`),
  KEY `idx_type_order` (`report_type`,`order_num`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='状态数据上报字段映射';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_student` (
  `student_id` bigint NOT NULL AUTO_INCREMENT COMMENT '学生ID',
  `user_id` bigint NOT NULL COMMENT '关联用户ID',
  `student_code` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '学号',
  `class_id` bigint DEFAULT NULL COMMENT '班级ID',
  `major_id` bigint DEFAULT NULL COMMENT '专业ID',
  `dept_id` bigint DEFAULT NULL COMMENT '院系ID',
  `grade` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '年级',
  `enrollment_year` int DEFAULT NULL COMMENT '入学年份',
  `education_level` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学历层次(undergraduate/master/doctor)',
  `student_status` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'enrolled' COMMENT '学籍状态',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`student_id`),
  UNIQUE KEY `idx_user_id` (`user_id`),
  UNIQUE KEY `idx_student_code` (`student_code`),
  KEY `idx_class_id` (`class_id`),
  KEY `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学生信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_teacher_link` (
  `link_id` bigint NOT NULL AUTO_INCREMENT COMMENT '关联ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `teacher_id` bigint NOT NULL COMMENT '教师ID(brm_teacher)',
  `teacher_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '教师工号',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`link_id`),
  UNIQUE KEY `idx_user_teacher` (`user_id`,`teacher_id`),
  UNIQUE KEY `idx_user_id` (`user_id`),
  KEY `idx_teacher_id` (`teacher_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师账号关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_todo` (
  `todo_id` bigint NOT NULL AUTO_INCREMENT COMMENT '待办ID',
  `receiver_id` bigint NOT NULL COMMENT '接收人用户ID',
  `todo_type` char(1) NOT NULL DEFAULT '1' COMMENT '类型(0预警1审批2变更3通知)',
  `title` varchar(200) NOT NULL COMMENT '标题',
  `business_type` varchar(50) DEFAULT NULL COMMENT '关联业务类型',
  `business_id` bigint DEFAULT NULL COMMENT '关联业务ID',
  `status` char(1) NOT NULL DEFAULT '0' COMMENT '状态(0待办1已办)',
  `complete_time` datetime DEFAULT NULL COMMENT '完成时间',
  `create_by` varchar(64) DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`todo_id`),
  KEY `idx_receiver_status` (`receiver_id`,`status`),
  KEY `idx_business` (`business_type`,`business_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='统一待办表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_user` (
  `user_id` bigint NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `dept_id` bigint DEFAULT NULL COMMENT '部门ID',
  `user_name` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户账号',
  `nick_name` varchar(30) COLLATE utf8mb4_general_ci NOT NULL COMMENT '用户昵称',
  `user_type` varchar(2) COLLATE utf8mb4_general_ci DEFAULT '00' COMMENT '用户类型（00系统用户）',
  `email` varchar(50) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '用户邮箱',
  `phonenumber` varchar(11) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '手机号码',
  `sex` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '用户性别（0男 1女 2未知）',
  `avatar` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '头像地址',
  `password` varchar(100) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '密码',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '账号状态（0正常 1停用）',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0代表存在 2代表删除）',
  `login_ip` varchar(128) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '最后登录IP',
  `login_date` datetime DEFAULT NULL COMMENT '最后登录时间',
  `pwd_update_date` datetime DEFAULT NULL COMMENT '密码最后更新时间',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `user_category` varchar(10) COLLATE utf8mb4_general_ci DEFAULT 'admin' COMMENT '用户类别(student/teacher/admin/secretary)',
  `identity_id` bigint DEFAULT NULL COMMENT '关联业务身份ID',
  `account_status` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'active' COMMENT '生命周期状态',
  `enrollment_date` date DEFAULT NULL COMMENT '入学/入职日期',
  `graduation_date` date DEFAULT NULL COMMENT '毕业/离职日期',
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户信息表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_user_post` (
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `post_id` bigint NOT NULL COMMENT '岗位ID',
  PRIMARY KEY (`user_id`,`post_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户与岗位关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `sys_user_role` (
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  PRIMARY KEY (`user_id`,`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='用户和角色关联表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_course_library` (
  `course_id` bigint NOT NULL AUTO_INCREMENT COMMENT '课程ID',
  `course_code` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '课程编码',
  `course_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '课程名称',
  `course_name_en` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '英文名称',
  `credit` decimal(3,1) NOT NULL DEFAULT '0.0' COMMENT '学分',
  `theory_hours` int DEFAULT '0' COMMENT '理论学时',
  `practice_hours` int DEFAULT '0' COMMENT '实践学时',
  `total_hours` int DEFAULT '0' COMMENT '总学时',
  `course_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '课程类型（必修/选修/公选）',
  `course_category` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '课程类别（通识/学科基础/专业核心/实践环节）',
  `assessment_method` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '考核方式（考试/考查）',
  `semester_order` int DEFAULT '1' COMMENT '建议修读学期',
  `plan_id` bigint NOT NULL COMMENT '所属方案ID',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`course_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程库表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_course_offering` (
  `offering_id` bigint NOT NULL AUTO_INCREMENT COMMENT '开课ID',
  `semester_id` bigint NOT NULL COMMENT '学期ID',
  `course_id` bigint NOT NULL COMMENT '课程ID',
  `teacher_id` bigint DEFAULT NULL COMMENT '教师ID',
  `campus_id` bigint DEFAULT NULL COMMENT '校区ID',
  `class_count` int DEFAULT '1' COMMENT '教学班数',
  `max_students` int DEFAULT '0' COMMENT '容量上限',
  `offering_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '开课状态（0待确认 1已确认 2已取消）',
  `elastic_enabled` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '弹性扩容开关（0关闭 1开启）',
  `elastic_max` int DEFAULT NULL COMMENT '弹性扩容上限人数',
  `elastic_step` int DEFAULT NULL COMMENT '弹性扩容步长人数',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`offering_id`),
  KEY `idx_offering_semester_course` (`semester_id`,`course_id`),
  KEY `idx_offering_course_sem` (`course_id`,`semester_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='开课计划表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_credit_structure` (
  `struct_id` bigint NOT NULL AUTO_INCREMENT COMMENT '结构ID',
  `plan_id` bigint NOT NULL COMMENT '所属方案ID',
  `credit_type` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '学分类型编码',
  `credit_type_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '学分类型名称（通识必修/通识选修/学科基础/专业核心/实践环节等）',
  `required_credit` decimal(5,1) DEFAULT '0.0' COMMENT '要求学分',
  `min_credit` decimal(5,1) DEFAULT '0.0' COMMENT '最低学分',
  `description` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学分说明',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`struct_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='学分结构表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_schedule` (
  `schedule_id` bigint NOT NULL AUTO_INCREMENT COMMENT '排课ID',
  `offering_id` bigint NOT NULL COMMENT '开课ID',
  `classroom_id` bigint DEFAULT NULL COMMENT '教室ID',
  `week_day` int DEFAULT NULL COMMENT '星期几（1-7）',
  `start_period` int DEFAULT NULL COMMENT '开始节次',
  `end_period` int DEFAULT NULL COMMENT '结束节次',
  `start_week` int DEFAULT NULL COMMENT '起始周',
  `end_week` int DEFAULT NULL COMMENT '结束周',
  `schedule_type` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'manual' COMMENT '排课方式（manual手动/auto自动）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`schedule_id`),
  KEY `idx_schedule_classroom_time` (`classroom_id`,`week_day`,`start_period`,`end_period`),
  KEY `idx_schedule_offering` (`offering_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='排课表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_schedule_adjustment` (
  `adjust_id` bigint NOT NULL AUTO_INCREMENT COMMENT '调整ID',
  `schedule_id` bigint NOT NULL COMMENT '排课ID',
  `adjust_type` varchar(20) COLLATE utf8mb4_general_ci NOT NULL COMMENT '调整类型（调课/停课/补课）',
  `original_date` date DEFAULT NULL COMMENT '原日期',
  `new_date` date DEFAULT NULL COMMENT '新日期',
  `new_classroom_id` bigint DEFAULT NULL COMMENT '新教室ID',
  `new_week_day` int DEFAULT NULL COMMENT '新星期几',
  `new_start_period` int DEFAULT NULL COMMENT '新开始节次',
  `new_end_period` int DEFAULT NULL COMMENT '新结束节次',
  `reason` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '申请原因',
  `applicant` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '申请人',
  `approve_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '审批状态（0待审 1通过 2驳回）',
  `approve_by` varchar(50) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批人',
  `approve_time` datetime DEFAULT NULL COMMENT '审批时间',
  `approve_comment` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '审批意见',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`adjust_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='调停课申请表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_selection_enrollment` (
  `enroll_id` bigint NOT NULL AUTO_INCREMENT COMMENT '选课记录ID',
  `round_id` bigint NOT NULL COMMENT '轮次ID',
  `student_id` bigint NOT NULL COMMENT '学生ID',
  `course_offering_id` bigint NOT NULL COMMENT '开课ID',
  `select_time` datetime DEFAULT NULL COMMENT '选课时间',
  `lottery_result` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '抽签结果（0未抽签 1中签 2未中签）',
  `result_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '1' COMMENT '结果状态（1选中 2落选 3退课）',
  `drop_time` datetime DEFAULT NULL COMMENT '退课时间',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `waitlist_rank` int DEFAULT NULL COMMENT '候补排名（抽签落选后的递补顺序，null表示非候补）',
  `priority` int DEFAULT NULL COMMENT '志愿优先级（1=第一志愿，越小越优先；weighted抽签按此加权）',
  PRIMARY KEY (`enroll_id`),
  KEY `idx_sel_round_student` (`round_id`,`student_id`),
  KEY `idx_sel_offering_status` (`course_offering_id`,`result_status`),
  KEY `idx_sel_enrollment_student` (`student_id`),
  KEY `idx_enroll_offering_status` (`course_offering_id`,`result_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='选课名单表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_selection_round` (
  `round_id` bigint NOT NULL AUTO_INCREMENT COMMENT '轮次ID',
  `semester_id` bigint NOT NULL COMMENT '学期ID',
  `round_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '轮次名称（第一轮选课/第二轮选课/补退选）',
  `round_order` int DEFAULT '1' COMMENT '轮次顺序',
  `start_time` datetime NOT NULL COMMENT '开始时间',
  `end_time` datetime NOT NULL COMMENT '结束时间',
  `max_courses_per_student` int DEFAULT '0' COMMENT '每人最多选课门数',
  `round_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '轮次状态（0未开始 1进行中 2已结束）',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `lottery_seed` bigint DEFAULT NULL COMMENT '抽签随机种子（可复现审计）',
  `lottery_time` datetime DEFAULT NULL COMMENT '抽签执行时间',
  `lottery_mode` varchar(20) COLLATE utf8mb4_general_ci DEFAULT 'random' COMMENT '抽签模式（random公平随机/weighted志愿权重）',
  `allow_drop_adjust` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '是否开放退改选窗口（0否 1是）',
  `drop_adjust_start` datetime DEFAULT NULL COMMENT '退改选窗口开始时间',
  `drop_adjust_end` datetime DEFAULT NULL COMMENT '退改选窗口结束时间',
  PRIMARY KEY (`round_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='选课轮次表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_selection_rule` (
  `rule_id` bigint NOT NULL AUTO_INCREMENT COMMENT '规则ID',
  `round_id` bigint NOT NULL COMMENT '轮次ID',
  `rule_name` varchar(100) COLLATE utf8mb4_general_ci NOT NULL COMMENT '规则名称',
  `rule_type` varchar(50) COLLATE utf8mb4_general_ci NOT NULL COMMENT '规则类型（专业限制/年级限制/院系限制/人数上限/先修课程）',
  `restrict_target` varchar(100) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '限制目标（如专业编码、年级等）',
  `restrict_value` varchar(255) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '限制值',
  `priority` int DEFAULT '0' COMMENT '优先级',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`rule_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='选课规则表';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_teacher_forbidden` (
  `forbidden_id` bigint NOT NULL AUTO_INCREMENT COMMENT '禁排ID',
  `semester_id` bigint DEFAULT NULL COMMENT '学期ID（NULL表示全学期通用禁排）',
  `teacher_id` bigint NOT NULL COMMENT '教师ID（关联brm_teacher）',
  `week_day` int NOT NULL COMMENT '星期几（1-7）',
  `start_period` int NOT NULL COMMENT '开始节次',
  `end_period` int NOT NULL COMMENT '结束节次',
  `reason` varchar(200) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '禁排原因',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`forbidden_id`),
  KEY `idx_tf_teacher_sem` (`teacher_id`,`semester_id`),
  KEY `idx_tf_status` (`status`,`del_flag`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='教师禁排时间片表（F2-1）';
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE IF NOT EXISTS `tpm_training_plan` (
  `plan_id` bigint NOT NULL AUTO_INCREMENT COMMENT '方案ID',
  `plan_name` varchar(200) COLLATE utf8mb4_general_ci NOT NULL COMMENT '方案名称',
  `major_id` bigint NOT NULL COMMENT '所属专业ID',
  `dept_id` bigint DEFAULT NULL COMMENT '所属院系ID',
  `education_level` varchar(20) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '学历层次（本科/硕士/博士）',
  `plan_year` varchar(10) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '方案年份（如2024级）',
  `total_credits` decimal(5,1) DEFAULT '0.0' COMMENT '总学分',
  `publish_status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '发布状态（0草稿 1已发布 2已废止）',
  `publish_date` date DEFAULT NULL COMMENT '发布日期',
  `version` varchar(20) COLLATE utf8mb4_general_ci DEFAULT '1.0' COMMENT '版本号',
  `status` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '状态（0正常 1停用）',
  `create_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` varchar(64) COLLATE utf8mb4_general_ci DEFAULT '' COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_general_ci DEFAULT NULL COMMENT '备注',
  `del_flag` char(1) COLLATE utf8mb4_general_ci DEFAULT '0' COMMENT '删除标志（0存在 2删除）',
  PRIMARY KEY (`plan_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='人才培养方案表';
/*!40101 SET character_set_client = @saved_cs_client */;

-- -------------------------------------------------------------------------------------
-- 二、Flowable 引擎表结构（来源 sql/flowable_create_all.sql）
-- -------------------------------------------------------------------------------------

-- Flowable 7.1.0 combined MySQL create schema (extracted from JARs)


-- ============================================================
-- Source: flowable-engine-common-7.1.0.jar :: org/flowable/common/db/create/flowable.mysql.create.common.sql
-- ============================================================
create table ACT_GE_PROPERTY (
    NAME_ varchar(64),
    VALUE_ varchar(300),
    REV_ integer,
    primary key (NAME_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_GE_BYTEARRAY (
    ID_ varchar(64),
    REV_ integer,
    NAME_ varchar(255),
    DEPLOYMENT_ID_ varchar(64),
    BYTES_ LONGBLOB,
    GENERATED_ TINYINT,
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

insert into ACT_GE_PROPERTY
values ('common.schema.version', '7.1.0.2', 1);

insert into ACT_GE_PROPERTY
values ('next.dbid', '1', 1);


create table ACT_RU_ENTITYLINK (
    ID_ varchar(64),
    REV_ integer,
    CREATE_TIME_ datetime(3),
    LINK_TYPE_ varchar(255),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    PARENT_ELEMENT_ID_ varchar(255),
    REF_SCOPE_ID_ varchar(255),
    REF_SCOPE_TYPE_ varchar(255),
    REF_SCOPE_DEFINITION_ID_ varchar(255),
    ROOT_SCOPE_ID_ varchar(255),
    ROOT_SCOPE_TYPE_ varchar(255),
    HIERARCHY_TYPE_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_ENT_LNK_SCOPE on ACT_RU_ENTITYLINK(SCOPE_ID_, SCOPE_TYPE_, LINK_TYPE_);
create index ACT_IDX_ENT_LNK_REF_SCOPE on ACT_RU_ENTITYLINK(REF_SCOPE_ID_, REF_SCOPE_TYPE_, LINK_TYPE_);
create index ACT_IDX_ENT_LNK_ROOT_SCOPE on ACT_RU_ENTITYLINK(ROOT_SCOPE_ID_, ROOT_SCOPE_TYPE_, LINK_TYPE_);
create index ACT_IDX_ENT_LNK_SCOPE_DEF on ACT_RU_ENTITYLINK(SCOPE_DEFINITION_ID_, SCOPE_TYPE_, LINK_TYPE_);

create table ACT_HI_ENTITYLINK (
    ID_ varchar(64),
    LINK_TYPE_ varchar(255),
    CREATE_TIME_ datetime(3),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    PARENT_ELEMENT_ID_ varchar(255),
    REF_SCOPE_ID_ varchar(255),
    REF_SCOPE_TYPE_ varchar(255),
    REF_SCOPE_DEFINITION_ID_ varchar(255),
    ROOT_SCOPE_ID_ varchar(255),
    ROOT_SCOPE_TYPE_ varchar(255),
    HIERARCHY_TYPE_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_HI_ENT_LNK_SCOPE on ACT_HI_ENTITYLINK(SCOPE_ID_, SCOPE_TYPE_, LINK_TYPE_);
create index ACT_IDX_HI_ENT_LNK_REF_SCOPE on ACT_HI_ENTITYLINK(REF_SCOPE_ID_, REF_SCOPE_TYPE_, LINK_TYPE_);
create index ACT_IDX_HI_ENT_LNK_ROOT_SCOPE on ACT_HI_ENTITYLINK(ROOT_SCOPE_ID_, ROOT_SCOPE_TYPE_, LINK_TYPE_);
create index ACT_IDX_HI_ENT_LNK_SCOPE_DEF on ACT_HI_ENTITYLINK(SCOPE_DEFINITION_ID_, SCOPE_TYPE_, LINK_TYPE_);


create table ACT_RU_IDENTITYLINK (
    ID_ varchar(64),
    REV_ integer,
    GROUP_ID_ varchar(255),
    TYPE_ varchar(255),
    USER_ID_ varchar(255),
    TASK_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_IDENT_LNK_USER on ACT_RU_IDENTITYLINK(USER_ID_);
create index ACT_IDX_IDENT_LNK_GROUP on ACT_RU_IDENTITYLINK(GROUP_ID_);
create index ACT_IDX_IDENT_LNK_SCOPE on ACT_RU_IDENTITYLINK(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_IDENT_LNK_SUB_SCOPE on ACT_RU_IDENTITYLINK(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_IDENT_LNK_SCOPE_DEF on ACT_RU_IDENTITYLINK(SCOPE_DEFINITION_ID_, SCOPE_TYPE_);

create table ACT_HI_IDENTITYLINK (
    ID_ varchar(64),
    GROUP_ID_ varchar(255),
    TYPE_ varchar(255),
    USER_ID_ varchar(255),
    TASK_ID_ varchar(64),
    CREATE_TIME_ datetime(3),
    PROC_INST_ID_ varchar(64),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_HI_IDENT_LNK_USER on ACT_HI_IDENTITYLINK(USER_ID_);
create index ACT_IDX_HI_IDENT_LNK_SCOPE on ACT_HI_IDENTITYLINK(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_HI_IDENT_LNK_SUB_SCOPE on ACT_HI_IDENTITYLINK(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_HI_IDENT_LNK_SCOPE_DEF on ACT_HI_IDENTITYLINK(SCOPE_DEFINITION_ID_, SCOPE_TYPE_);


create table ACT_RU_JOB (
    ID_ varchar(64) NOT NULL,
    REV_ integer,
    CATEGORY_ varchar(255),
    TYPE_ varchar(255) NOT NULL,
    LOCK_EXP_TIME_ timestamp(3) NULL,
    LOCK_OWNER_ varchar(255),
    EXCLUSIVE_ boolean,
    EXECUTION_ID_ varchar(64),
    PROCESS_INSTANCE_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    ELEMENT_ID_ varchar(255),
    ELEMENT_NAME_ varchar(255),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    CORRELATION_ID_ varchar(255),
    RETRIES_ integer,
    EXCEPTION_STACK_ID_ varchar(64),
    EXCEPTION_MSG_ varchar(4000),
    DUEDATE_ timestamp(3) NULL,
    REPEAT_ varchar(255),
    HANDLER_TYPE_ varchar(255),
    HANDLER_CFG_ varchar(4000),
    CUSTOM_VALUES_ID_ varchar(64),
    CREATE_TIME_ timestamp(3) NULL,
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RU_TIMER_JOB (
    ID_ varchar(64) NOT NULL,
    REV_ integer,
    CATEGORY_ varchar(255),
    TYPE_ varchar(255) NOT NULL,
    LOCK_EXP_TIME_ timestamp(3) NULL,
    LOCK_OWNER_ varchar(255),
    EXCLUSIVE_ boolean,
    EXECUTION_ID_ varchar(64),
    PROCESS_INSTANCE_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    ELEMENT_ID_ varchar(255),
    ELEMENT_NAME_ varchar(255),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    CORRELATION_ID_ varchar(255),
    RETRIES_ integer,
    EXCEPTION_STACK_ID_ varchar(64),
    EXCEPTION_MSG_ varchar(4000),
    DUEDATE_ timestamp(3) NULL,
    REPEAT_ varchar(255),
    HANDLER_TYPE_ varchar(255),
    HANDLER_CFG_ varchar(4000),
    CUSTOM_VALUES_ID_ varchar(64),
    CREATE_TIME_ timestamp(3) NULL,
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RU_SUSPENDED_JOB (
    ID_ varchar(64) NOT NULL,
    REV_ integer,
    CATEGORY_ varchar(255),
    TYPE_ varchar(255) NOT NULL,
    EXCLUSIVE_ boolean,
    EXECUTION_ID_ varchar(64),
    PROCESS_INSTANCE_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    ELEMENT_ID_ varchar(255),
    ELEMENT_NAME_ varchar(255),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    CORRELATION_ID_ varchar(255),
    RETRIES_ integer,
    EXCEPTION_STACK_ID_ varchar(64),
    EXCEPTION_MSG_ varchar(4000),
    DUEDATE_ timestamp(3) NULL,
    REPEAT_ varchar(255),
    HANDLER_TYPE_ varchar(255),
    HANDLER_CFG_ varchar(4000),
    CUSTOM_VALUES_ID_ varchar(64),
    CREATE_TIME_ timestamp(3) NULL,
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RU_DEADLETTER_JOB (
    ID_ varchar(64) NOT NULL,
    REV_ integer,
    CATEGORY_ varchar(255),
    TYPE_ varchar(255) NOT NULL,
    EXCLUSIVE_ boolean,
    EXECUTION_ID_ varchar(64),
    PROCESS_INSTANCE_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    ELEMENT_ID_ varchar(255),
    ELEMENT_NAME_ varchar(255),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    CORRELATION_ID_ varchar(255),
    EXCEPTION_STACK_ID_ varchar(64),
    EXCEPTION_MSG_ varchar(4000),
    DUEDATE_ timestamp(3) NULL,
    REPEAT_ varchar(255),
    HANDLER_TYPE_ varchar(255),
    HANDLER_CFG_ varchar(4000),
    CUSTOM_VALUES_ID_ varchar(64),
    CREATE_TIME_ timestamp(3) NULL,
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RU_HISTORY_JOB (
    ID_ varchar(64) NOT NULL,
    REV_ integer,
    LOCK_EXP_TIME_ timestamp(3) NULL,
    LOCK_OWNER_ varchar(255),
    RETRIES_ integer,
    EXCEPTION_STACK_ID_ varchar(64),
    EXCEPTION_MSG_ varchar(4000),
    HANDLER_TYPE_ varchar(255),
    HANDLER_CFG_ varchar(4000),
    CUSTOM_VALUES_ID_ varchar(64),
    ADV_HANDLER_CFG_ID_ varchar(64),
    CREATE_TIME_ timestamp(3) NULL,
    SCOPE_TYPE_ varchar(255),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RU_EXTERNAL_JOB (
    ID_ varchar(64) NOT NULL,
    REV_ integer,
    CATEGORY_ varchar(255),
    TYPE_ varchar(255) NOT NULL,
    LOCK_EXP_TIME_ timestamp(3) NULL,
    LOCK_OWNER_ varchar(255),
    EXCLUSIVE_ boolean,
    EXECUTION_ID_ varchar(64),
    PROCESS_INSTANCE_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    ELEMENT_ID_ varchar(255),
    ELEMENT_NAME_ varchar(255),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    CORRELATION_ID_ varchar(255),
    RETRIES_ integer,
    EXCEPTION_STACK_ID_ varchar(64),
    EXCEPTION_MSG_ varchar(4000),
    DUEDATE_ timestamp(3) NULL,
    REPEAT_ varchar(255),
    HANDLER_TYPE_ varchar(255),
    HANDLER_CFG_ varchar(4000),
    CUSTOM_VALUES_ID_ varchar(64),
    CREATE_TIME_ timestamp(3) NULL,
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_JOB_EXCEPTION_STACK_ID on ACT_RU_JOB(EXCEPTION_STACK_ID_);
create index ACT_IDX_JOB_CUSTOM_VALUES_ID on ACT_RU_JOB(CUSTOM_VALUES_ID_);
create index ACT_IDX_JOB_CORRELATION_ID on ACT_RU_JOB(CORRELATION_ID_);

create index ACT_IDX_TIMER_JOB_EXCEPTION_STACK_ID on ACT_RU_TIMER_JOB(EXCEPTION_STACK_ID_);
create index ACT_IDX_TIMER_JOB_CUSTOM_VALUES_ID on ACT_RU_TIMER_JOB(CUSTOM_VALUES_ID_);
create index ACT_IDX_TIMER_JOB_CORRELATION_ID on ACT_RU_TIMER_JOB(CORRELATION_ID_);
create index ACT_IDX_TIMER_JOB_DUEDATE on ACT_RU_TIMER_JOB(DUEDATE_); 

create index ACT_IDX_SUSPENDED_JOB_EXCEPTION_STACK_ID on ACT_RU_SUSPENDED_JOB(EXCEPTION_STACK_ID_);
create index ACT_IDX_SUSPENDED_JOB_CUSTOM_VALUES_ID on ACT_RU_SUSPENDED_JOB(CUSTOM_VALUES_ID_);
create index ACT_IDX_SUSPENDED_JOB_CORRELATION_ID on ACT_RU_SUSPENDED_JOB(CORRELATION_ID_);

create index ACT_IDX_DEADLETTER_JOB_EXCEPTION_STACK_ID on ACT_RU_DEADLETTER_JOB(EXCEPTION_STACK_ID_);
create index ACT_IDX_DEADLETTER_JOB_CUSTOM_VALUES_ID on ACT_RU_DEADLETTER_JOB(CUSTOM_VALUES_ID_);
create index ACT_IDX_DEADLETTER_JOB_CORRELATION_ID on ACT_RU_DEADLETTER_JOB(CORRELATION_ID_);

create index ACT_IDX_EXTERNAL_JOB_EXCEPTION_STACK_ID on ACT_RU_EXTERNAL_JOB(EXCEPTION_STACK_ID_);
create index ACT_IDX_EXTERNAL_JOB_CUSTOM_VALUES_ID on ACT_RU_EXTERNAL_JOB(CUSTOM_VALUES_ID_);
create index ACT_IDX_EXTERNAL_JOB_CORRELATION_ID on ACT_RU_EXTERNAL_JOB(CORRELATION_ID_);

alter table ACT_RU_JOB
    add constraint ACT_FK_JOB_EXCEPTION
    foreign key (EXCEPTION_STACK_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_JOB
    add constraint ACT_FK_JOB_CUSTOM_VALUES
    foreign key (CUSTOM_VALUES_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_TIMER_JOB
    add constraint ACT_FK_TIMER_JOB_EXCEPTION
    foreign key (EXCEPTION_STACK_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_TIMER_JOB
    add constraint ACT_FK_TIMER_JOB_CUSTOM_VALUES
    foreign key (CUSTOM_VALUES_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_SUSPENDED_JOB
    add constraint ACT_FK_SUSPENDED_JOB_EXCEPTION
    foreign key (EXCEPTION_STACK_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_SUSPENDED_JOB
    add constraint ACT_FK_SUSPENDED_JOB_CUSTOM_VALUES
    foreign key (CUSTOM_VALUES_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_DEADLETTER_JOB
    add constraint ACT_FK_DEADLETTER_JOB_EXCEPTION
    foreign key (EXCEPTION_STACK_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_DEADLETTER_JOB
    add constraint ACT_FK_DEADLETTER_JOB_CUSTOM_VALUES
    foreign key (CUSTOM_VALUES_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_EXTERNAL_JOB
    add constraint ACT_FK_EXTERNAL_JOB_EXCEPTION
    foreign key (EXCEPTION_STACK_ID_)
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RU_EXTERNAL_JOB
    add constraint ACT_FK_EXTERNAL_JOB_CUSTOM_VALUES
    foreign key (CUSTOM_VALUES_ID_)
    references ACT_GE_BYTEARRAY (ID_);

create index ACT_IDX_JOB_SCOPE on ACT_RU_JOB(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_JOB_SUB_SCOPE on ACT_RU_JOB(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_JOB_SCOPE_DEF on ACT_RU_JOB(SCOPE_DEFINITION_ID_, SCOPE_TYPE_);

create index ACT_IDX_TJOB_SCOPE on ACT_RU_TIMER_JOB(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_TJOB_SUB_SCOPE on ACT_RU_TIMER_JOB(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_TJOB_SCOPE_DEF on ACT_RU_TIMER_JOB(SCOPE_DEFINITION_ID_, SCOPE_TYPE_); 

create index ACT_IDX_SJOB_SCOPE on ACT_RU_SUSPENDED_JOB(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_SJOB_SUB_SCOPE on ACT_RU_SUSPENDED_JOB(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_SJOB_SCOPE_DEF on ACT_RU_SUSPENDED_JOB(SCOPE_DEFINITION_ID_, SCOPE_TYPE_);   

create index ACT_IDX_DJOB_SCOPE on ACT_RU_DEADLETTER_JOB(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_DJOB_SUB_SCOPE on ACT_RU_DEADLETTER_JOB(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_DJOB_SCOPE_DEF on ACT_RU_DEADLETTER_JOB(SCOPE_DEFINITION_ID_, SCOPE_TYPE_); 

create index ACT_IDX_EJOB_SCOPE on ACT_RU_EXTERNAL_JOB(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_EJOB_SUB_SCOPE on ACT_RU_EXTERNAL_JOB(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_EJOB_SCOPE_DEF on ACT_RU_EXTERNAL_JOB(SCOPE_DEFINITION_ID_, SCOPE_TYPE_);

create table FLW_RU_BATCH (
    ID_ varchar(64) not null,
    REV_ integer,
    TYPE_ varchar(64) not null,
    SEARCH_KEY_ varchar(255),
    SEARCH_KEY2_ varchar(255),
    CREATE_TIME_ datetime(3) not null,
    COMPLETE_TIME_ datetime(3),
    STATUS_ varchar(255),
    BATCH_DOC_ID_ varchar(64),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table FLW_RU_BATCH_PART (
    ID_ varchar(64) not null,
    REV_ integer,
    BATCH_ID_ varchar(64),
    TYPE_ varchar(64) not null,
    SCOPE_ID_ varchar(64),
    SUB_SCOPE_ID_ varchar(64),
    SCOPE_TYPE_ varchar(64),
    SEARCH_KEY_ varchar(255),
    SEARCH_KEY2_ varchar(255),
    CREATE_TIME_ datetime(3) not null,
    COMPLETE_TIME_ datetime(3),
    STATUS_ varchar(255),
    RESULT_DOC_ID_ varchar(64),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index FLW_IDX_BATCH_PART on FLW_RU_BATCH_PART(BATCH_ID_);

alter table FLW_RU_BATCH_PART
    add constraint FLW_FK_BATCH_PART_PARENT
    foreign key (BATCH_ID_)
    references FLW_RU_BATCH (ID_);

create table ACT_RU_TASK (
    ID_ varchar(64),
    REV_ integer,
    EXECUTION_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    TASK_DEF_ID_ varchar(64),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    PROPAGATED_STAGE_INST_ID_ varchar(255),
    STATE_ varchar(255),
    NAME_ varchar(255),
    PARENT_TASK_ID_ varchar(64),
    DESCRIPTION_ varchar(4000),
    TASK_DEF_KEY_ varchar(255),
    OWNER_ varchar(255),
    ASSIGNEE_ varchar(255),
    DELEGATION_ varchar(64),
    PRIORITY_ integer,
    CREATE_TIME_ timestamp(3) NULL,
    IN_PROGRESS_TIME_ datetime(3),
    IN_PROGRESS_STARTED_BY_ varchar(255),
    CLAIM_TIME_ datetime(3),
    CLAIMED_BY_ varchar(255),
    SUSPENDED_TIME_ datetime(3),
    SUSPENDED_BY_ varchar(255),
    IN_PROGRESS_DUE_DATE_ datetime(3),
    DUE_DATE_ datetime(3),
    CATEGORY_ varchar(255),
    SUSPENSION_STATE_ integer,
    TENANT_ID_ varchar(255) default '',
    FORM_KEY_ varchar(255),
    IS_COUNT_ENABLED_ TINYINT,
    VAR_COUNT_ integer,
    ID_LINK_COUNT_ integer,
    SUB_TASK_COUNT_ integer,
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_TASK_CREATE on ACT_RU_TASK(CREATE_TIME_);
create index ACT_IDX_TASK_SCOPE on ACT_RU_TASK(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_TASK_SUB_SCOPE on ACT_RU_TASK(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_TASK_SCOPE_DEF on ACT_RU_TASK(SCOPE_DEFINITION_ID_, SCOPE_TYPE_);

create table ACT_HI_TASKINST (
    ID_ varchar(64) not null,
    REV_ integer default 1,
    PROC_DEF_ID_ varchar(64),
    TASK_DEF_ID_ varchar(64),
    TASK_DEF_KEY_ varchar(255),
    PROC_INST_ID_ varchar(64),
    EXECUTION_ID_ varchar(64),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    PROPAGATED_STAGE_INST_ID_ varchar(255),
    STATE_ varchar(255),
    NAME_ varchar(255),
    PARENT_TASK_ID_ varchar(64),
    DESCRIPTION_ varchar(4000),
    OWNER_ varchar(255),
    ASSIGNEE_ varchar(255),
    START_TIME_ datetime(3) not null,
    IN_PROGRESS_TIME_ datetime(3),
    IN_PROGRESS_STARTED_BY_ varchar(255),
    CLAIM_TIME_ datetime(3),
    CLAIMED_BY_ varchar(255),
    SUSPENDED_TIME_ datetime(3),
    SUSPENDED_BY_ varchar(255),
    END_TIME_ datetime(3),
    COMPLETED_BY_ varchar(255),
    DURATION_ bigint,
    DELETE_REASON_ varchar(4000),
    PRIORITY_ integer,
    IN_PROGRESS_DUE_DATE_ datetime(3),
    DUE_DATE_ datetime(3),
    FORM_KEY_ varchar(255),
    CATEGORY_ varchar(255),
    TENANT_ID_ varchar(255) default '',
    LAST_UPDATED_TIME_ datetime(3),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_HI_TSK_LOG (
    ID_ bigint auto_increment,
    TYPE_ varchar(64),
    TASK_ID_ varchar(64) not null,
    TIME_STAMP_ timestamp(3) not null,
    USER_ID_ varchar(255),
    DATA_ varchar(4000),
    EXECUTION_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    SCOPE_ID_ varchar(255),
    SCOPE_DEFINITION_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_HI_TASK_SCOPE on ACT_HI_TASKINST(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_HI_TASK_SUB_SCOPE on ACT_HI_TASKINST(SUB_SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_HI_TASK_SCOPE_DEF on ACT_HI_TASKINST(SCOPE_DEFINITION_ID_, SCOPE_TYPE_);
create index ACT_IDX_ACT_HI_TSK_LOG_TASK on ACT_HI_TSK_LOG(TASK_ID_);


create table ACT_RU_VARIABLE (
    ID_ varchar(64) not null,
    REV_ integer,
    TYPE_ varchar(255) not null,
    NAME_ varchar(255) not null,
    EXECUTION_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    TASK_ID_ varchar(64),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    BYTEARRAY_ID_ varchar(64),
    DOUBLE_ double,
    LONG_ bigint,
    TEXT_ varchar(4000),
    TEXT2_ varchar(4000),
    META_INFO_ varchar(4000),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_RU_VAR_SCOPE_ID_TYPE on ACT_RU_VARIABLE(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_RU_VAR_SUB_ID_TYPE on ACT_RU_VARIABLE(SUB_SCOPE_ID_, SCOPE_TYPE_);

alter table ACT_RU_VARIABLE 
    add constraint ACT_FK_VAR_BYTEARRAY 
    foreign key (BYTEARRAY_ID_) 
    references ACT_GE_BYTEARRAY (ID_);

create table ACT_HI_VARINST (
    ID_ varchar(64) not null,
    REV_ integer default 1,
    PROC_INST_ID_ varchar(64),
    EXECUTION_ID_ varchar(64),
    TASK_ID_ varchar(64),
    NAME_ varchar(255) not null,
    VAR_TYPE_ varchar(100),
    SCOPE_ID_ varchar(255),
    SUB_SCOPE_ID_ varchar(255),
    SCOPE_TYPE_ varchar(255),
    BYTEARRAY_ID_ varchar(64),
    DOUBLE_ double,
    LONG_ bigint,
    TEXT_ varchar(4000),
    TEXT2_ varchar(4000),
    META_INFO_ varchar(4000),
    CREATE_TIME_ datetime(3),
    LAST_UPDATED_TIME_ datetime(3),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_HI_PROCVAR_NAME_TYPE on ACT_HI_VARINST(NAME_, VAR_TYPE_);
create index ACT_IDX_HI_VAR_SCOPE_ID_TYPE on ACT_HI_VARINST(SCOPE_ID_, SCOPE_TYPE_);
create index ACT_IDX_HI_VAR_SUB_ID_TYPE on ACT_HI_VARINST(SUB_SCOPE_ID_, SCOPE_TYPE_);


create table ACT_RU_EVENT_SUBSCR (
    ID_ varchar(64) not null,
    REV_ integer,
    EVENT_TYPE_ varchar(255) not null,
    EVENT_NAME_ varchar(255),
    EXECUTION_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    ACTIVITY_ID_ varchar(64),
    CONFIGURATION_ varchar(255),
    CREATED_ timestamp(3) not null DEFAULT CURRENT_TIMESTAMP(3),
    PROC_DEF_ID_ varchar(64),
    SUB_SCOPE_ID_ varchar(64),
    SCOPE_ID_ varchar(64),
    SCOPE_DEFINITION_ID_ varchar(64),
    SCOPE_DEFINITION_KEY_ varchar(255),
    SCOPE_TYPE_ varchar(64),
    LOCK_TIME_ timestamp(3) NULL,
    LOCK_OWNER_ varchar(255),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_EVENT_SUBSCR_CONFIG_ on ACT_RU_EVENT_SUBSCR(CONFIGURATION_);
create index ACT_IDX_EVENT_SUBSCR_EXEC_ID on ACT_RU_EVENT_SUBSCR(EXECUTION_ID_);
create index ACT_IDX_EVENT_SUBSCR_PROC_ID on ACT_RU_EVENT_SUBSCR(PROC_INST_ID_);
create index ACT_IDX_EVENT_SUBSCR_SCOPEREF_ on ACT_RU_EVENT_SUBSCR(SCOPE_ID_, SCOPE_TYPE_);


-- ============================================================
-- Source: flowable-engine-7.1.0.jar :: org/flowable/db/create/flowable.mysql.create.engine.sql
-- ============================================================
create table ACT_RE_DEPLOYMENT (
    ID_ varchar(64),
    NAME_ varchar(255),
    CATEGORY_ varchar(255),
    KEY_ varchar(255),
    TENANT_ID_ varchar(255) default '',
    DEPLOY_TIME_ timestamp(3) NULL,
    DERIVED_FROM_ varchar(64),
    DERIVED_FROM_ROOT_ varchar(64),
    PARENT_DEPLOYMENT_ID_ varchar(255),
    ENGINE_VERSION_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RE_MODEL (
    ID_ varchar(64) not null,
    REV_ integer,
    NAME_ varchar(255),
    KEY_ varchar(255),
    CATEGORY_ varchar(255),
    CREATE_TIME_ timestamp(3) null,
    LAST_UPDATE_TIME_ timestamp(3) null,
    VERSION_ integer,
    META_INFO_ varchar(4000),
    DEPLOYMENT_ID_ varchar(64),
    EDITOR_SOURCE_VALUE_ID_ varchar(64),
    EDITOR_SOURCE_EXTRA_VALUE_ID_ varchar(64),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RU_EXECUTION (
    ID_ varchar(64),
    REV_ integer,
    PROC_INST_ID_ varchar(64),
    BUSINESS_KEY_ varchar(255),
    PARENT_ID_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    SUPER_EXEC_ varchar(64),
    ROOT_PROC_INST_ID_ varchar(64),
    ACT_ID_ varchar(255),
    IS_ACTIVE_ TINYINT,
    IS_CONCURRENT_ TINYINT,
    IS_SCOPE_ TINYINT,
    IS_EVENT_SCOPE_ TINYINT,
    IS_MI_ROOT_ TINYINT,
    SUSPENSION_STATE_ integer,
    CACHED_ENT_STATE_ integer,
    TENANT_ID_ varchar(255) default '',
    NAME_ varchar(255),
    START_ACT_ID_ varchar(255),
    START_TIME_ datetime(3),
    START_USER_ID_ varchar(255),
    LOCK_TIME_ timestamp(3) NULL,
    LOCK_OWNER_ varchar(255),
    IS_COUNT_ENABLED_ TINYINT,
    EVT_SUBSCR_COUNT_ integer, 
    TASK_COUNT_ integer, 
    JOB_COUNT_ integer, 
    TIMER_JOB_COUNT_ integer,
    SUSP_JOB_COUNT_ integer,
    DEADLETTER_JOB_COUNT_ integer,
    EXTERNAL_WORKER_JOB_COUNT_ integer,
    VAR_COUNT_ integer, 
    ID_LINK_COUNT_ integer,
    CALLBACK_ID_ varchar(255),
    CALLBACK_TYPE_ varchar(255),
    REFERENCE_ID_ varchar(255),
    REFERENCE_TYPE_ varchar(255),
    PROPAGATED_STAGE_INST_ID_ varchar(255),
    BUSINESS_STATUS_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RE_PROCDEF (
    ID_ varchar(64) not null,
    REV_ integer,
    CATEGORY_ varchar(255),
    NAME_ varchar(255),
    KEY_ varchar(255) not null,
    VERSION_ integer not null,
    DEPLOYMENT_ID_ varchar(64),
    RESOURCE_NAME_ varchar(4000),
    DGRM_RESOURCE_NAME_ varchar(4000),
    DESCRIPTION_ varchar(4000),
    HAS_START_FORM_KEY_ TINYINT,
    HAS_GRAPHICAL_NOTATION_ TINYINT,
    SUSPENSION_STATE_ integer,
    TENANT_ID_ varchar(255) default '',
    ENGINE_VERSION_ varchar(255),
    DERIVED_FROM_ varchar(64),
    DERIVED_FROM_ROOT_ varchar(64),
    DERIVED_VERSION_ integer not null default 0,
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_EVT_LOG (
    LOG_NR_ bigint auto_increment,
    TYPE_ varchar(64),
    PROC_DEF_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    EXECUTION_ID_ varchar(64),
    TASK_ID_ varchar(64),
    TIME_STAMP_ timestamp(3) not null DEFAULT CURRENT_TIMESTAMP(3),
    USER_ID_ varchar(255),
    DATA_ LONGBLOB,
    LOCK_OWNER_ varchar(255),
    LOCK_TIME_ timestamp(3) null,
    IS_PROCESSED_ tinyint default 0,
    primary key (LOG_NR_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_PROCDEF_INFO (
	ID_ varchar(64) not null,
    PROC_DEF_ID_ varchar(64) not null,
    REV_ integer,
    INFO_JSON_ID_ varchar(64),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_RU_ACTINST (
    ID_ varchar(64) not null,
    REV_ integer default 1,
    PROC_DEF_ID_ varchar(64) not null,
    PROC_INST_ID_ varchar(64) not null,
    EXECUTION_ID_ varchar(64) not null,
    ACT_ID_ varchar(255) not null,
    TASK_ID_ varchar(64),
    CALL_PROC_INST_ID_ varchar(64),
    ACT_NAME_ varchar(255),
    ACT_TYPE_ varchar(255) not null,
    ASSIGNEE_ varchar(255),
    START_TIME_ datetime(3) not null,
    END_TIME_ datetime(3),
    DURATION_ bigint,
    TRANSACTION_ORDER_ integer,
    DELETE_REASON_ varchar(4000),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create index ACT_IDX_EXEC_BUSKEY on ACT_RU_EXECUTION(BUSINESS_KEY_);
create index ACT_IDC_EXEC_ROOT on ACT_RU_EXECUTION(ROOT_PROC_INST_ID_);
create index ACT_IDX_EXEC_REF_ID_ on ACT_RU_EXECUTION(REFERENCE_ID_);
create index ACT_IDX_VARIABLE_TASK_ID on ACT_RU_VARIABLE(TASK_ID_);
create index ACT_IDX_ATHRZ_PROCEDEF on ACT_RU_IDENTITYLINK(PROC_DEF_ID_);
create index ACT_IDX_INFO_PROCDEF on ACT_PROCDEF_INFO(PROC_DEF_ID_);

create index ACT_IDX_RU_ACTI_START on ACT_RU_ACTINST(START_TIME_);
create index ACT_IDX_RU_ACTI_END on ACT_RU_ACTINST(END_TIME_);
create index ACT_IDX_RU_ACTI_PROC on ACT_RU_ACTINST(PROC_INST_ID_);
create index ACT_IDX_RU_ACTI_PROC_ACT on ACT_RU_ACTINST(PROC_INST_ID_, ACT_ID_);
create index ACT_IDX_RU_ACTI_EXEC on ACT_RU_ACTINST(EXECUTION_ID_);
create index ACT_IDX_RU_ACTI_EXEC_ACT on ACT_RU_ACTINST(EXECUTION_ID_, ACT_ID_);
create index ACT_IDX_RU_ACTI_TASK on ACT_RU_ACTINST(TASK_ID_);

alter table ACT_GE_BYTEARRAY
    add constraint ACT_FK_BYTEARR_DEPL 
    foreign key (DEPLOYMENT_ID_) 
    references ACT_RE_DEPLOYMENT (ID_);

alter table ACT_RE_PROCDEF
    add constraint ACT_UNIQ_PROCDEF
    unique (KEY_,VERSION_, DERIVED_VERSION_, TENANT_ID_);
    
alter table ACT_RU_EXECUTION
    add constraint ACT_FK_EXE_PROCINST 
    foreign key (PROC_INST_ID_) 
    references ACT_RU_EXECUTION (ID_) on delete cascade on update cascade;

alter table ACT_RU_EXECUTION
    add constraint ACT_FK_EXE_PARENT 
    foreign key (PARENT_ID_) 
    references ACT_RU_EXECUTION (ID_) on delete cascade;
    
alter table ACT_RU_EXECUTION
    add constraint ACT_FK_EXE_SUPER 
    foreign key (SUPER_EXEC_) 
    references ACT_RU_EXECUTION (ID_) on delete cascade;
    
alter table ACT_RU_EXECUTION
    add constraint ACT_FK_EXE_PROCDEF 
    foreign key (PROC_DEF_ID_) 
    references ACT_RE_PROCDEF (ID_);
    
alter table ACT_RU_IDENTITYLINK
    add constraint ACT_FK_TSKASS_TASK 
    foreign key (TASK_ID_) 
    references ACT_RU_TASK (ID_);
    
alter table ACT_RU_IDENTITYLINK
    add constraint ACT_FK_ATHRZ_PROCEDEF 
    foreign key (PROC_DEF_ID_) 
    references ACT_RE_PROCDEF(ID_);
    
alter table ACT_RU_IDENTITYLINK
    add constraint ACT_FK_IDL_PROCINST
    foreign key (PROC_INST_ID_) 
    references ACT_RU_EXECUTION (ID_);       
    
alter table ACT_RU_TASK
    add constraint ACT_FK_TASK_EXE
    foreign key (EXECUTION_ID_)
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_TASK
    add constraint ACT_FK_TASK_PROCINST
    foreign key (PROC_INST_ID_)
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_TASK
  	add constraint ACT_FK_TASK_PROCDEF
  	foreign key (PROC_DEF_ID_)
  	references ACT_RE_PROCDEF (ID_);
  
alter table ACT_RU_VARIABLE 
    add constraint ACT_FK_VAR_EXE 
    foreign key (EXECUTION_ID_) 
    references ACT_RU_EXECUTION (ID_);

alter table ACT_RU_VARIABLE
    add constraint ACT_FK_VAR_PROCINST
    foreign key (PROC_INST_ID_)
    references ACT_RU_EXECUTION(ID_);

alter table ACT_RU_JOB 
    add constraint ACT_FK_JOB_EXECUTION 
    foreign key (EXECUTION_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_JOB 
    add constraint ACT_FK_JOB_PROCESS_INSTANCE 
    foreign key (PROCESS_INSTANCE_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_JOB 
    add constraint ACT_FK_JOB_PROC_DEF
    foreign key (PROC_DEF_ID_) 
    references ACT_RE_PROCDEF (ID_);

alter table ACT_RU_TIMER_JOB 
    add constraint ACT_FK_TIMER_JOB_EXECUTION 
    foreign key (EXECUTION_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_TIMER_JOB 
    add constraint ACT_FK_TIMER_JOB_PROCESS_INSTANCE 
    foreign key (PROCESS_INSTANCE_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_TIMER_JOB 
    add constraint ACT_FK_TIMER_JOB_PROC_DEF
    foreign key (PROC_DEF_ID_) 
    references ACT_RE_PROCDEF (ID_);
    
alter table ACT_RU_SUSPENDED_JOB 
    add constraint ACT_FK_SUSPENDED_JOB_EXECUTION 
    foreign key (EXECUTION_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_SUSPENDED_JOB 
    add constraint ACT_FK_SUSPENDED_JOB_PROCESS_INSTANCE 
    foreign key (PROCESS_INSTANCE_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_SUSPENDED_JOB 
    add constraint ACT_FK_SUSPENDED_JOB_PROC_DEF
    foreign key (PROC_DEF_ID_) 
    references ACT_RE_PROCDEF (ID_);
    
alter table ACT_RU_DEADLETTER_JOB 
    add constraint ACT_FK_DEADLETTER_JOB_EXECUTION 
    foreign key (EXECUTION_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_DEADLETTER_JOB 
    add constraint ACT_FK_DEADLETTER_JOB_PROCESS_INSTANCE 
    foreign key (PROCESS_INSTANCE_ID_) 
    references ACT_RU_EXECUTION (ID_);
    
alter table ACT_RU_DEADLETTER_JOB 
    add constraint ACT_FK_DEADLETTER_JOB_PROC_DEF
    foreign key (PROC_DEF_ID_) 
    references ACT_RE_PROCDEF (ID_);
    
alter table ACT_RU_EVENT_SUBSCR
    add constraint ACT_FK_EVENT_EXEC
    foreign key (EXECUTION_ID_)
    references ACT_RU_EXECUTION(ID_);
    
alter table ACT_RE_MODEL 
    add constraint ACT_FK_MODEL_SOURCE 
    foreign key (EDITOR_SOURCE_VALUE_ID_) 
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_RE_MODEL 
    add constraint ACT_FK_MODEL_SOURCE_EXTRA 
    foreign key (EDITOR_SOURCE_EXTRA_VALUE_ID_) 
    references ACT_GE_BYTEARRAY (ID_);
    
alter table ACT_RE_MODEL 
    add constraint ACT_FK_MODEL_DEPLOYMENT 
    foreign key (DEPLOYMENT_ID_) 
    references ACT_RE_DEPLOYMENT (ID_);        

alter table ACT_PROCDEF_INFO 
    add constraint ACT_FK_INFO_JSON_BA 
    foreign key (INFO_JSON_ID_) 
    references ACT_GE_BYTEARRAY (ID_);

alter table ACT_PROCDEF_INFO 
    add constraint ACT_FK_INFO_PROCDEF 
    foreign key (PROC_DEF_ID_) 
    references ACT_RE_PROCDEF (ID_);
    
alter table ACT_PROCDEF_INFO
    add constraint ACT_UNIQ_INFO_PROCDEF
    unique (PROC_DEF_ID_);

insert into ACT_GE_PROPERTY
values ('schema.version', '7.1.0.2', 1);

insert into ACT_GE_PROPERTY
values ('schema.history', 'create(7.1.0.2)', 1);


-- ============================================================
-- Source: flowable-engine-7.1.0.jar :: org/flowable/db/create/flowable.mysql.create.history.sql
-- ============================================================
create table ACT_HI_PROCINST (
    ID_ varchar(64) not null,
    REV_ integer default 1,
    PROC_INST_ID_ varchar(64) not null,
    BUSINESS_KEY_ varchar(255),
    PROC_DEF_ID_ varchar(64) not null,
    START_TIME_ datetime(3) not null,
    END_TIME_ datetime(3),
    DURATION_ bigint,
    START_USER_ID_ varchar(255),
    START_ACT_ID_ varchar(255),
    END_ACT_ID_ varchar(255),
    SUPER_PROCESS_INSTANCE_ID_ varchar(64),
    DELETE_REASON_ varchar(4000),
    TENANT_ID_ varchar(255) default '',
    NAME_ varchar(255),
    CALLBACK_ID_ varchar(255),
    CALLBACK_TYPE_ varchar(255),
    REFERENCE_ID_ varchar(255),
    REFERENCE_TYPE_ varchar(255),
    PROPAGATED_STAGE_INST_ID_ varchar(255),
    BUSINESS_STATUS_ varchar(255),
    primary key (ID_),
    unique (PROC_INST_ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_HI_ACTINST (
    ID_ varchar(64) not null,
    REV_ integer default 1,
    PROC_DEF_ID_ varchar(64) not null,
    PROC_INST_ID_ varchar(64) not null,
    EXECUTION_ID_ varchar(64) not null,
    ACT_ID_ varchar(255) not null,
    TASK_ID_ varchar(64),
    CALL_PROC_INST_ID_ varchar(64),
    ACT_NAME_ varchar(255),
    ACT_TYPE_ varchar(255) not null,
    ASSIGNEE_ varchar(255),
    START_TIME_ datetime(3) not null,
    END_TIME_ datetime(3),
    TRANSACTION_ORDER_ integer,
    DURATION_ bigint,
    DELETE_REASON_ varchar(4000),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_HI_DETAIL (
    ID_ varchar(64) not null,
    TYPE_ varchar(255) not null,
    PROC_INST_ID_ varchar(64),
    EXECUTION_ID_ varchar(64),
    TASK_ID_ varchar(64),
    ACT_INST_ID_ varchar(64),
    NAME_ varchar(255) not null,
    VAR_TYPE_ varchar(255),
    REV_ integer,
    TIME_ datetime(3) not null,
    BYTEARRAY_ID_ varchar(64),
    DOUBLE_ double,
    LONG_ bigint,
    TEXT_ varchar(4000),
    TEXT2_ varchar(4000),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_HI_COMMENT (
    ID_ varchar(64) not null,
    TYPE_ varchar(255),
    TIME_ datetime(3) not null,
    USER_ID_ varchar(255),
    TASK_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    ACTION_ varchar(255),
    MESSAGE_ varchar(4000),
    FULL_MSG_ LONGBLOB,
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_HI_ATTACHMENT (
    ID_ varchar(64) not null,
    REV_ integer,
    USER_ID_ varchar(255),
    NAME_ varchar(255),
    DESCRIPTION_ varchar(4000),
    TYPE_ varchar(255),
    TASK_ID_ varchar(64),
    PROC_INST_ID_ varchar(64),
    URL_ varchar(4000),
    CONTENT_ID_ varchar(64),
    TIME_ datetime(3),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;


create index ACT_IDX_HI_PRO_INST_END on ACT_HI_PROCINST(END_TIME_);
create index ACT_IDX_HI_PRO_I_BUSKEY on ACT_HI_PROCINST(BUSINESS_KEY_);
create index ACT_IDX_HI_PRO_SUPER_PROCINST on ACT_HI_PROCINST(SUPER_PROCESS_INSTANCE_ID_);
create index ACT_IDX_HI_ACT_INST_START on ACT_HI_ACTINST(START_TIME_);
create index ACT_IDX_HI_ACT_INST_END on ACT_HI_ACTINST(END_TIME_);
create index ACT_IDX_HI_DETAIL_PROC_INST on ACT_HI_DETAIL(PROC_INST_ID_);
create index ACT_IDX_HI_DETAIL_ACT_INST on ACT_HI_DETAIL(ACT_INST_ID_);
create index ACT_IDX_HI_DETAIL_TIME on ACT_HI_DETAIL(TIME_);
create index ACT_IDX_HI_DETAIL_NAME on ACT_HI_DETAIL(NAME_);
create index ACT_IDX_HI_DETAIL_TASK_ID on ACT_HI_DETAIL(TASK_ID_);
create index ACT_IDX_HI_PROCVAR_PROC_INST on ACT_HI_VARINST(PROC_INST_ID_);
create index ACT_IDX_HI_PROCVAR_TASK_ID on ACT_HI_VARINST(TASK_ID_);
create index ACT_IDX_HI_PROCVAR_EXE on ACT_HI_VARINST(EXECUTION_ID_);
create index ACT_IDX_HI_ACT_INST_PROCINST on ACT_HI_ACTINST(PROC_INST_ID_, ACT_ID_);
create index ACT_IDX_HI_ACT_INST_EXEC on ACT_HI_ACTINST(EXECUTION_ID_, ACT_ID_);
create index ACT_IDX_HI_IDENT_LNK_TASK on ACT_HI_IDENTITYLINK(TASK_ID_);
create index ACT_IDX_HI_IDENT_LNK_PROCINST on ACT_HI_IDENTITYLINK(PROC_INST_ID_);
create index ACT_IDX_HI_TASK_INST_PROCINST on ACT_HI_TASKINST(PROC_INST_ID_);


-- ============================================================
-- Source: flowable-idm-engine-7.1.0.jar :: org/flowable/idm/db/create/flowable.mysql.create.identity.sql
-- ============================================================
create table ACT_ID_PROPERTY (
    NAME_ varchar(64),
    VALUE_ varchar(300),
    REV_ integer,
    primary key (NAME_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

insert into ACT_ID_PROPERTY
values ('schema.version', '7.1.0.2', 1);

create table ACT_ID_BYTEARRAY (
    ID_ varchar(64),
    REV_ integer,
    NAME_ varchar(255),
    BYTES_ LONGBLOB,
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_ID_GROUP (
    ID_ varchar(64),
    REV_ integer,
    NAME_ varchar(255),
    TYPE_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_ID_MEMBERSHIP (
    USER_ID_ varchar(64),
    GROUP_ID_ varchar(64),
    primary key (USER_ID_, GROUP_ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_ID_USER (
    ID_ varchar(64),
    REV_ integer,
    FIRST_ varchar(255),
    LAST_ varchar(255),
    DISPLAY_NAME_ varchar(255),
    EMAIL_ varchar(255),
    PWD_ varchar(255),
    PICTURE_ID_ varchar(64),
    TENANT_ID_ varchar(255) default '',
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_ID_INFO (
    ID_ varchar(64),
    REV_ integer,
    USER_ID_ varchar(64),
    TYPE_ varchar(64),
    KEY_ varchar(255),
    VALUE_ varchar(255),
    PASSWORD_ LONGBLOB,
    PARENT_ID_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_ID_TOKEN (
    ID_ varchar(64) not null,
    REV_ integer,
    TOKEN_VALUE_ varchar(255),
    TOKEN_DATE_ timestamp(3),
    IP_ADDRESS_ varchar(255),
    USER_AGENT_ varchar(255),
    USER_ID_ varchar(255),
    TOKEN_DATA_ varchar(2000),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_ID_PRIV (
    ID_ varchar(64) not null,
    NAME_ varchar(255) not null,
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

create table ACT_ID_PRIV_MAPPING (
    ID_ varchar(64) not null,
    PRIV_ID_ varchar(64) not null,
    USER_ID_ varchar(255),
    GROUP_ID_ varchar(255),
    primary key (ID_)
) ENGINE=InnoDB DEFAULT CHARSET=utf8 COLLATE utf8_bin;

alter table ACT_ID_MEMBERSHIP
    add constraint ACT_FK_MEMB_GROUP
    foreign key (GROUP_ID_)
    references ACT_ID_GROUP (ID_);

alter table ACT_ID_MEMBERSHIP
    add constraint ACT_FK_MEMB_USER
    foreign key (USER_ID_)
    references ACT_ID_USER (ID_);

alter table ACT_ID_PRIV_MAPPING
    add constraint ACT_FK_PRIV_MAPPING
    foreign key (PRIV_ID_)
    references ACT_ID_PRIV (ID_);

create index ACT_IDX_PRIV_USER on ACT_ID_PRIV_MAPPING(USER_ID_);
create index ACT_IDX_PRIV_GROUP on ACT_ID_PRIV_MAPPING(GROUP_ID_);

alter table ACT_ID_PRIV
    add constraint ACT_UNIQ_PRIV_NAME
    unique (NAME_);


-- ============================================================
-- Source: flowable-app-engine-7.1.0.jar :: org/flowable/app/db/create/flowable.mysql.create.app.sql
-- ============================================================
CREATE TABLE ACT_APP_DEPLOYMENT (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, CATEGORY_ VARCHAR(255) NULL, KEY_ VARCHAR(255) NULL, DEPLOY_TIME_ datetime NULL, TENANT_ID_ VARCHAR(255) DEFAULT '' NULL, CONSTRAINT PK_ACT_APP_DEPLOYMENT PRIMARY KEY (ID_));

CREATE TABLE ACT_APP_DEPLOYMENT_RESOURCE (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, RESOURCE_BYTES_ LONGBLOB NULL, CONSTRAINT PK_APP_DEPLOYMENT_RESOURCE PRIMARY KEY (ID_));

ALTER TABLE ACT_APP_DEPLOYMENT_RESOURCE ADD CONSTRAINT ACT_FK_APP_RSRC_DPL FOREIGN KEY (DEPLOYMENT_ID_) REFERENCES ACT_APP_DEPLOYMENT (ID_);

CREATE INDEX ACT_IDX_APP_RSRC_DPL ON ACT_APP_DEPLOYMENT_RESOURCE(DEPLOYMENT_ID_);

CREATE TABLE ACT_APP_APPDEF (ID_ VARCHAR(255) NOT NULL, REV_ INT NOT NULL, NAME_ VARCHAR(255) NULL, KEY_ VARCHAR(255) NOT NULL, VERSION_ INT NOT NULL, CATEGORY_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, RESOURCE_NAME_ VARCHAR(4000) NULL, DESCRIPTION_ VARCHAR(4000) NULL, TENANT_ID_ VARCHAR(255) DEFAULT '' NULL, CONSTRAINT PK_ACT_APP_APPDEF PRIMARY KEY (ID_));

ALTER TABLE ACT_APP_APPDEF ADD CONSTRAINT ACT_FK_APP_DEF_DPLY FOREIGN KEY (DEPLOYMENT_ID_) REFERENCES ACT_APP_DEPLOYMENT (ID_);

CREATE INDEX ACT_IDX_APP_DEF_DPLY ON ACT_APP_APPDEF(DEPLOYMENT_ID_);

ALTER TABLE ACT_APP_DEPLOYMENT MODIFY DEPLOY_TIME_ datetime(3);

CREATE UNIQUE INDEX ACT_IDX_APP_DEF_UNIQ ON ACT_APP_APPDEF(KEY_, VERSION_, TENANT_ID_);

insert into ACT_GE_PROPERTY
values ('app.schema.version', '7.1.0.2', 1);


-- ============================================================
-- Source: flowable-cmmn-engine-7.1.0.jar :: org/flowable/cmmn/db/create/flowable.mysql.create.cmmn.sql
-- ============================================================
CREATE TABLE ACT_CMMN_DEPLOYMENT
(
    ID_                   VARCHAR(255)            NOT NULL,
    NAME_                 VARCHAR(255)            NULL,
    CATEGORY_             VARCHAR(255)            NULL,
    KEY_                  VARCHAR(255)            NULL,
    DEPLOY_TIME_          datetime(3)             NULL,
    PARENT_DEPLOYMENT_ID_ VARCHAR(255)            NULL,
    TENANT_ID_            VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_ACT_CMMN_DEPLOYMENT PRIMARY KEY (ID_)
);

CREATE TABLE ACT_CMMN_DEPLOYMENT_RESOURCE
(
    ID_             VARCHAR(255) NOT NULL,
    NAME_           VARCHAR(255) NULL,
    DEPLOYMENT_ID_  VARCHAR(255) NULL,
    RESOURCE_BYTES_ LONGBLOB     NULL,
    GENERATED_ TINYINT NULL,
    CONSTRAINT PK_CMMN_DEPLOYMENT_RESOURCE PRIMARY KEY (ID_)
);

ALTER TABLE ACT_CMMN_DEPLOYMENT_RESOURCE
    ADD CONSTRAINT ACT_FK_CMMN_RSRC_DPL FOREIGN KEY (DEPLOYMENT_ID_) REFERENCES ACT_CMMN_DEPLOYMENT (ID_);

CREATE INDEX ACT_IDX_CMMN_RSRC_DPL ON ACT_CMMN_DEPLOYMENT_RESOURCE (DEPLOYMENT_ID_);

CREATE TABLE ACT_CMMN_CASEDEF
(
    ID_                     VARCHAR(255)            NOT NULL,
    REV_                    INT                     NOT NULL,
    NAME_                   VARCHAR(255)            NULL,
    KEY_                    VARCHAR(255)            NOT NULL,
    VERSION_                INT                     NOT NULL,
    CATEGORY_               VARCHAR(255)            NULL,
    DEPLOYMENT_ID_          VARCHAR(255)            NULL,
    RESOURCE_NAME_          VARCHAR(4000)           NULL,
    DESCRIPTION_            VARCHAR(4000)           NULL,
    HAS_GRAPHICAL_NOTATION_ TINYINT                 NULL,
    DGRM_RESOURCE_NAME_     VARCHAR(4000)           NULL,
    HAS_START_FORM_KEY_     TINYINT                 NULL,
    TENANT_ID_              VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_ACT_CMMN_CASEDEF PRIMARY KEY (ID_)
);

ALTER TABLE ACT_CMMN_CASEDEF
    ADD CONSTRAINT ACT_FK_CASE_DEF_DPLY FOREIGN KEY (DEPLOYMENT_ID_) REFERENCES ACT_CMMN_DEPLOYMENT (ID_);
CREATE INDEX ACT_IDX_CASE_DEF_DPLY ON ACT_CMMN_CASEDEF (DEPLOYMENT_ID_);

CREATE UNIQUE INDEX ACT_IDX_CASE_DEF_UNIQ ON ACT_CMMN_CASEDEF (KEY_, VERSION_, TENANT_ID_);

CREATE TABLE ACT_CMMN_RU_CASE_INST
(
    ID_                        VARCHAR(255)            NOT NULL,
    REV_                       INT                     NOT NULL,
    BUSINESS_KEY_              VARCHAR(255)            NULL,
    NAME_                      VARCHAR(255)            NULL,
    PARENT_ID_                 VARCHAR(255)            NULL,
    CASE_DEF_ID_               VARCHAR(255)            NULL,
    STATE_                     VARCHAR(255)            NULL,
    START_TIME_                datetime(3)             NULL,
    START_USER_ID_             VARCHAR(255)            NULL,
    CALLBACK_ID_               VARCHAR(255)            NULL,
    CALLBACK_TYPE_             VARCHAR(255)            NULL,
    LOCK_TIME_                 datetime(3)             NULL,
    LOCK_OWNER_                VARCHAR(255)            NULL,
    IS_COMPLETEABLE_           TINYINT                 NULL,
    REFERENCE_ID_              VARCHAR(255)            NULL,
    REFERENCE_TYPE_            VARCHAR(255)            NULL,
    LAST_REACTIVATION_TIME_    datetime(3)             NULL,
    LAST_REACTIVATION_USER_ID_ VARCHAR(255)            NULL,
    BUSINESS_STATUS_           VARCHAR(255)            NULL,
    TENANT_ID_                 VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_ACT_CMMN_RU_CASE_INST PRIMARY KEY (ID_)
);

ALTER TABLE ACT_CMMN_RU_CASE_INST
    ADD CONSTRAINT ACT_FK_CASE_INST_CASE_DEF FOREIGN KEY (CASE_DEF_ID_) REFERENCES ACT_CMMN_CASEDEF (ID_);

CREATE INDEX ACT_IDX_CASE_INST_CASE_DEF ON ACT_CMMN_RU_CASE_INST (CASE_DEF_ID_);
CREATE INDEX ACT_IDX_CASE_INST_PARENT ON ACT_CMMN_RU_CASE_INST (PARENT_ID_);
CREATE INDEX ACT_IDX_CASE_INST_REF_ID_ ON ACT_CMMN_RU_CASE_INST (REFERENCE_ID_);

CREATE TABLE ACT_CMMN_RU_PLAN_ITEM_INST
(
    ID_                     VARCHAR(255)            NOT NULL,
    REV_                    INT                     NOT NULL,
    CASE_DEF_ID_            VARCHAR(255)            NULL,
    CASE_INST_ID_           VARCHAR(255)            NULL,
    STAGE_INST_ID_          VARCHAR(255)            NULL,
    IS_STAGE_               TINYINT                 NULL,
    ELEMENT_ID_             VARCHAR(255)            NULL,
    NAME_                   VARCHAR(255)            NULL,
    STATE_                  VARCHAR(255)            NULL,
    CREATE_TIME_            datetime(3)             NULL,
    START_USER_ID_          VARCHAR(255)            NULL,
    REFERENCE_ID_           VARCHAR(255)            NULL,
    REFERENCE_TYPE_         VARCHAR(255)            NULL,
    ITEM_DEFINITION_ID_     VARCHAR(255)            NULL,
    ITEM_DEFINITION_TYPE_   VARCHAR(255)            NULL,
    IS_COMPLETEABLE_        TINYINT                 NULL,
    IS_COUNT_ENABLED_       TINYINT                 NULL,
    VAR_COUNT_              INT                     NULL,
    SENTRY_PART_INST_COUNT_ INT                     NULL,
    LAST_AVAILABLE_TIME_    datetime(3)             NULL,
    LAST_ENABLED_TIME_      datetime(3)             NULL,
    LAST_DISABLED_TIME_     datetime(3)             NULL,
    LAST_STARTED_TIME_      datetime(3)             NULL,
    LAST_SUSPENDED_TIME_    datetime(3)             NULL,
    COMPLETED_TIME_         datetime(3)             NULL,
    OCCURRED_TIME_          datetime(3)             NULL,
    TERMINATED_TIME_        datetime(3)             NULL,
    EXIT_TIME_              datetime(3)             NULL,
    ENDED_TIME_             datetime(3)             NULL,
    ENTRY_CRITERION_ID_     VARCHAR(255)            NULL,
    EXIT_CRITERION_ID_      VARCHAR(255)            NULL,
    EXTRA_VALUE_            VARCHAR(255)            NULL,
    DERIVED_CASE_DEF_ID_    VARCHAR(255)            NULL,
    LAST_UNAVAILABLE_TIME_  datetime(3)             NULL,
    TENANT_ID_              VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_CMMN_PLAN_ITEM_INST PRIMARY KEY (ID_)
);

ALTER TABLE ACT_CMMN_RU_PLAN_ITEM_INST
    ADD CONSTRAINT ACT_FK_PLAN_ITEM_CASE_DEF FOREIGN KEY (CASE_DEF_ID_) REFERENCES ACT_CMMN_CASEDEF (ID_);
CREATE INDEX ACT_IDX_PLAN_ITEM_CASE_DEF ON ACT_CMMN_RU_PLAN_ITEM_INST (CASE_DEF_ID_);

ALTER TABLE ACT_CMMN_RU_PLAN_ITEM_INST
    ADD CONSTRAINT ACT_FK_PLAN_ITEM_CASE_INST FOREIGN KEY (CASE_INST_ID_) REFERENCES ACT_CMMN_RU_CASE_INST (ID_);
CREATE INDEX ACT_IDX_PLAN_ITEM_CASE_INST ON ACT_CMMN_RU_PLAN_ITEM_INST (CASE_INST_ID_);

CREATE INDEX ACT_IDX_PLAN_ITEM_STAGE_INST ON ACT_CMMN_RU_PLAN_ITEM_INST (STAGE_INST_ID_);

CREATE TABLE ACT_CMMN_RU_SENTRY_PART_INST
(
    ID_                VARCHAR(255) NOT NULL,
    REV_               INT          NOT NULL,
    CASE_DEF_ID_       VARCHAR(255) NULL,
    CASE_INST_ID_      VARCHAR(255) NULL,
    PLAN_ITEM_INST_ID_ VARCHAR(255) NULL,
    ON_PART_ID_        VARCHAR(255) NULL,
    IF_PART_ID_        VARCHAR(255) NULL,
    TIME_STAMP_        datetime(3)  NULL,
    CONSTRAINT PK_CMMN_SENTRY_PART_INST PRIMARY KEY (ID_)
);

ALTER TABLE ACT_CMMN_RU_SENTRY_PART_INST
    ADD CONSTRAINT ACT_FK_SENTRY_CASE_DEF FOREIGN KEY (CASE_DEF_ID_) REFERENCES ACT_CMMN_CASEDEF (ID_);
CREATE INDEX ACT_IDX_SENTRY_CASE_DEF ON ACT_CMMN_RU_SENTRY_PART_INST (CASE_DEF_ID_);

ALTER TABLE ACT_CMMN_RU_SENTRY_PART_INST
    ADD CONSTRAINT ACT_FK_SENTRY_CASE_INST FOREIGN KEY (CASE_INST_ID_) REFERENCES ACT_CMMN_RU_CASE_INST (ID_);
CREATE INDEX ACT_IDX_SENTRY_CASE_INST ON ACT_CMMN_RU_SENTRY_PART_INST (CASE_INST_ID_);

ALTER TABLE ACT_CMMN_RU_SENTRY_PART_INST
    ADD CONSTRAINT ACT_FK_SENTRY_PLAN_ITEM FOREIGN KEY (PLAN_ITEM_INST_ID_) REFERENCES ACT_CMMN_RU_PLAN_ITEM_INST (ID_);
CREATE INDEX ACT_IDX_SENTRY_PLAN_ITEM ON ACT_CMMN_RU_SENTRY_PART_INST (PLAN_ITEM_INST_ID_);

CREATE TABLE ACT_CMMN_RU_MIL_INST
(
    ID_           VARCHAR(255)            NOT NULL,
    NAME_         VARCHAR(255)            NOT NULL,
    TIME_STAMP_   datetime(3)             NOT NULL,
    CASE_INST_ID_ VARCHAR(255)            NOT NULL,
    CASE_DEF_ID_  VARCHAR(255)            NOT NULL,
    ELEMENT_ID_   VARCHAR(255)            NOT NULL,
    TENANT_ID_    VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_ACT_CMMN_RU_MIL_INST PRIMARY KEY (ID_)
);

ALTER TABLE ACT_CMMN_RU_MIL_INST
    ADD CONSTRAINT ACT_FK_MIL_CASE_DEF FOREIGN KEY (CASE_DEF_ID_) REFERENCES ACT_CMMN_CASEDEF (ID_);
CREATE INDEX ACT_IDX_MIL_CASE_DEF ON ACT_CMMN_RU_MIL_INST (CASE_DEF_ID_);

ALTER TABLE ACT_CMMN_RU_MIL_INST
    ADD CONSTRAINT ACT_FK_MIL_CASE_INST FOREIGN KEY (CASE_INST_ID_) REFERENCES ACT_CMMN_RU_CASE_INST (ID_);
CREATE INDEX ACT_IDX_MIL_CASE_INST ON ACT_CMMN_RU_MIL_INST (CASE_INST_ID_);

CREATE TABLE ACT_CMMN_HI_CASE_INST
(
    ID_                        VARCHAR(255)            NOT NULL,
    REV_                       INT                     NOT NULL,
    BUSINESS_KEY_              VARCHAR(255)            NULL,
    NAME_                      VARCHAR(255)            NULL,
    PARENT_ID_                 VARCHAR(255)            NULL,
    CASE_DEF_ID_               VARCHAR(255)            NULL,
    STATE_                     VARCHAR(255)            NULL,
    START_TIME_                datetime(3)             NULL,
    END_TIME_                  datetime(3)             NULL,
    START_USER_ID_             VARCHAR(255)            NULL,
    CALLBACK_ID_               VARCHAR(255)            NULL,
    CALLBACK_TYPE_             VARCHAR(255)            NULL,
    REFERENCE_ID_              VARCHAR(255)            NULL,
    REFERENCE_TYPE_            VARCHAR(255)            NULL,
    LAST_REACTIVATION_TIME_    datetime(3)             NULL,
    LAST_REACTIVATION_USER_ID_ VARCHAR(255)            NULL,
    BUSINESS_STATUS_           VARCHAR(255)            NULL,
    TENANT_ID_                 VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_ACT_CMMN_HI_CASE_INST PRIMARY KEY (ID_)
);

CREATE INDEX ACT_IDX_HI_CASE_INST_END ON ACT_CMMN_HI_CASE_INST (END_TIME_);

CREATE TABLE ACT_CMMN_HI_MIL_INST
(
    ID_           VARCHAR(255)            NOT NULL,
    REV_          INT                     NOT NULL,
    NAME_         VARCHAR(255)            NOT NULL,
    TIME_STAMP_   datetime(3)             NOT NULL,
    CASE_INST_ID_ VARCHAR(255)            NOT NULL,
    CASE_DEF_ID_  VARCHAR(255)            NOT NULL,
    ELEMENT_ID_   VARCHAR(255)            NOT NULL,
    TENANT_ID_    VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_ACT_CMMN_HI_MIL_INST PRIMARY KEY (ID_)
);

CREATE TABLE ACT_CMMN_HI_PLAN_ITEM_INST
(
    ID_                    VARCHAR(255)            NOT NULL,
    REV_                   INT                     NOT NULL,
    NAME_                  VARCHAR(255)            NULL,
    STATE_                 VARCHAR(255)            NULL,
    CASE_DEF_ID_           VARCHAR(255)            NULL,
    CASE_INST_ID_          VARCHAR(255)            NULL,
    STAGE_INST_ID_         VARCHAR(255)            NULL,
    IS_STAGE_              TINYINT                 NULL,
    ELEMENT_ID_            VARCHAR(255)            NULL,
    ITEM_DEFINITION_ID_    VARCHAR(255)            NULL,
    ITEM_DEFINITION_TYPE_  VARCHAR(255)            NULL,
    CREATE_TIME_           datetime(3)             NULL,
    LAST_AVAILABLE_TIME_   datetime(3)             NULL,
    LAST_ENABLED_TIME_     datetime(3)             NULL,
    LAST_DISABLED_TIME_    datetime(3)             NULL,
    LAST_STARTED_TIME_     datetime(3)             NULL,
    LAST_SUSPENDED_TIME_   datetime(3)             NULL,
    COMPLETED_TIME_        datetime(3)             NULL,
    OCCURRED_TIME_         datetime(3)             NULL,
    TERMINATED_TIME_       datetime(3)             NULL,
    EXIT_TIME_             datetime(3)             NULL,
    ENDED_TIME_            datetime(3)             NULL,
    LAST_UPDATED_TIME_     datetime(3)             NULL,
    START_USER_ID_         VARCHAR(255)            NULL,
    REFERENCE_ID_          VARCHAR(255)            NULL,
    REFERENCE_TYPE_        VARCHAR(255)            NULL,
    ENTRY_CRITERION_ID_    VARCHAR(255)            NULL,
    EXIT_CRITERION_ID_     VARCHAR(255)            NULL,
    SHOW_IN_OVERVIEW_      TINYINT                 NULL,
    EXTRA_VALUE_           VARCHAR(255)            NULL,
    DERIVED_CASE_DEF_ID_   VARCHAR(255)            NULL,
    LAST_UNAVAILABLE_TIME_ datetime(3)             NULL,
    TENANT_ID_             VARCHAR(255) DEFAULT '' NULL,
    CONSTRAINT PK_ACT_CMMN_HI_PLAN_ITEM_INST PRIMARY KEY (ID_)
);

CREATE INDEX ACT_IDX_HI_PLAN_ITEM_INST_CASE ON ACT_CMMN_HI_PLAN_ITEM_INST (CASE_INST_ID_);

insert into ACT_GE_PROPERTY
values ('cmmn.schema.version', '7.1.0.2', 1);


-- ============================================================
-- Source: flowable-dmn-engine-7.1.0.jar :: org/flowable/dmn/db/create/flowable.mysql.create.dmn.sql
-- ============================================================
CREATE TABLE ACT_DMN_DEPLOYMENT (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, CATEGORY_ VARCHAR(255) NULL, DEPLOY_TIME_ datetime(3) NULL, TENANT_ID_ VARCHAR(255) NULL, PARENT_DEPLOYMENT_ID_ VARCHAR(255) NULL, CONSTRAINT PK_ACT_DMN_DEPLOYMENT PRIMARY KEY (ID_));

CREATE TABLE ACT_DMN_DEPLOYMENT_RESOURCE (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, RESOURCE_BYTES_ LONGBLOB NULL, CONSTRAINT PK_ACT_DMN_DEPLOYMENT_RESOURCE PRIMARY KEY (ID_));

CREATE TABLE ACT_DMN_DECISION (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, VERSION_ INT NULL, KEY_ VARCHAR(255) NULL, CATEGORY_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, TENANT_ID_ VARCHAR(255) NULL, RESOURCE_NAME_ VARCHAR(255) NULL, DESCRIPTION_ VARCHAR(255) NULL, CONSTRAINT PK_ACT_DMN_DECISION_TABLE PRIMARY KEY (ID_));

CREATE TABLE ACT_DMN_HI_DECISION_EXECUTION (ID_ VARCHAR(255) NOT NULL, DECISION_DEFINITION_ID_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, START_TIME_ datetime(3) NULL, END_TIME_ datetime(3) NULL, INSTANCE_ID_ VARCHAR(255) NULL, EXECUTION_ID_ VARCHAR(255) NULL, ACTIVITY_ID_ VARCHAR(255) NULL, FAILED_ TINYINT DEFAULT 0 NULL, TENANT_ID_ VARCHAR(255) NULL, EXECUTION_JSON_ LONGTEXT NULL, CONSTRAINT PK_ACT_DMN_HI_DECISION_EXECUTION PRIMARY KEY (ID_));

ALTER TABLE ACT_DMN_HI_DECISION_EXECUTION ADD SCOPE_TYPE_ VARCHAR(255) NULL;

CREATE UNIQUE INDEX ACT_IDX_DMN_DEC_UNIQ ON ACT_DMN_DECISION(KEY_, VERSION_, TENANT_ID_);

ALTER TABLE ACT_DMN_DECISION ADD DECISION_TYPE_ VARCHAR(255) NULL;

CREATE INDEX ACT_IDX_DMN_INSTANCE_ID ON ACT_DMN_HI_DECISION_EXECUTION(INSTANCE_ID_);

insert into ACT_GE_PROPERTY
values ('dmn.schema.version', '7.1.0.2', 1);


-- ============================================================
-- Source: flowable-event-registry-7.1.0.jar :: org/flowable/eventregistry/db/create/flowable.mysql.create.eventregistry.sql
-- ============================================================
CREATE TABLE FLW_EVENT_DEPLOYMENT (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, CATEGORY_ VARCHAR(255) NULL, DEPLOY_TIME_ datetime(3) NULL, TENANT_ID_ VARCHAR(255) NULL, PARENT_DEPLOYMENT_ID_ VARCHAR(255) NULL, CONSTRAINT PK_FLW_EVENT_DEPLOYMENT PRIMARY KEY (ID_));

CREATE TABLE FLW_EVENT_RESOURCE (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, RESOURCE_BYTES_ LONGBLOB NULL, CONSTRAINT PK_FLW_EVENT_RESOURCE PRIMARY KEY (ID_));

CREATE TABLE FLW_EVENT_DEFINITION (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, VERSION_ INT NULL, KEY_ VARCHAR(255) NULL, CATEGORY_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, TENANT_ID_ VARCHAR(255) NULL, RESOURCE_NAME_ VARCHAR(255) NULL, DESCRIPTION_ VARCHAR(255) NULL, CONSTRAINT PK_FLW_EVENT_DEFINITION PRIMARY KEY (ID_));

CREATE UNIQUE INDEX ACT_IDX_EVENT_DEF_UNIQ ON FLW_EVENT_DEFINITION(KEY_, VERSION_, TENANT_ID_);

CREATE TABLE FLW_CHANNEL_DEFINITION (ID_ VARCHAR(255) NOT NULL, NAME_ VARCHAR(255) NULL, VERSION_ INT NULL, KEY_ VARCHAR(255) NULL, CATEGORY_ VARCHAR(255) NULL, DEPLOYMENT_ID_ VARCHAR(255) NULL, CREATE_TIME_ datetime(3) NULL, TENANT_ID_ VARCHAR(255) NULL, RESOURCE_NAME_ VARCHAR(255) NULL, DESCRIPTION_ VARCHAR(255) NULL, CONSTRAINT PK_FLW_CHANNEL_DEFINITION PRIMARY KEY (ID_));

CREATE UNIQUE INDEX ACT_IDX_CHANNEL_DEF_UNIQ ON FLW_CHANNEL_DEFINITION(KEY_, VERSION_, TENANT_ID_);

ALTER TABLE FLW_CHANNEL_DEFINITION ADD TYPE_ VARCHAR(255) NULL;

ALTER TABLE FLW_CHANNEL_DEFINITION ADD IMPLEMENTATION_ VARCHAR(255) NULL;

insert into ACT_GE_PROPERTY
values ('eventregistry.schema.version', '7.1.0.2', 1);

-- -------------------------------------------------------------------------------------
-- 三、框架参考数据（白名单）
-- -------------------------------------------------------------------------------------

INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'SELECTION','选课轮次是怎么安排的，错过本轮还能补选吗？','选课,轮次,补选,开始,结束,退改选','选课按「选课轮次」组织，每轮次设有开始时间与结束时间，状态分为未开始、进行中、已结束三类，只有进行中的轮次可以选课与退课。轮次上可配置每人最多可选门数与选课规则（专业、年级、院系、先修课程限制）。本轮结束后不再开放选课，补选由教务处另行发起新的轮次并在教务通知中公布，学生端无法自行补录。可在门户「选课中心」查看当前进行中的轮次与本人已选结果。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'SELECTION','选课时提示时间冲突或课程已满怎么办？','时间冲突,课程已满,容量,替代,教学班,冲突检测','选课提交前系统会做四类校验：一是时间冲突，与已选课程在同一星期几的节次或周次区间重叠即判冲突；二是学分超限，所选学分合计超过本轮学分上限；三是课程已满，教学班已选人数达到容量上限；四是规则限制，不满足专业、年级、院系或先修课程条件。出现冲突时，门户会同时给出「替代课程建议」，即同一课程的其他教学班，已自动过滤已满与时间冲突的班次，可直接改选该班次。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'SELECTION','选课抽签的规则是什么，落选后还有机会吗？','抽签,落选,候补,递补,种子,随机','超出容量的课程采用抽签决定中签结果。抽签支持指定随机种子，未指定时系统自动生成并把种子与抽签时间记录在轮次上，同一种子可完整复现，便于审计。抽签后中签者置为中签状态，落选者按顺序进入候补队列并记录候补排名；一旦有中签学生退课释放容量，系统按候补排名自动递补，并同步刷新容量缓存。可在管理端对指定开课手动触发候补递补。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'SELECTION','退课后容量什么时候释放，会影响下学期选课吗？','退课,退选,容量,回补,结果状态','轮次进行中可在门户退课，退课后记录状态置为已退选，同时回补该教学班的可选容量，其他同学可立即选入。轮次结束后的退课不再回补容量，但会触发候补递补流程。退课记录会保留在选课历史中，不影响后续轮次的选课资格；频繁退选只会计入修读活跃度统计。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,'GRADE','成绩是怎么合成的，权重能改吗？','成绩,权重,平时成绩,期末成绩,总评,30%,70%','总评成绩由平时成绩与期末成绩按比例合成。权重支持配置：可按具体课程或课程类别在「成绩权重配置」中维护平时、期末比例，未配置的课程按平时 30%、期末 70% 的默认比例回退。教师录入或导入成绩时系统自动按权重计算总评，并同步生成是否及格、绩点与等级。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,'GRADE','绩点和 GPA 有哪几种算法，怎么切换？','GPA,绩点,算法,百分制,四分制,自定义映射,重算','系统内置三种算法：国内标准算法（绩点＝总分除以10再减5，低于60记0）、四分制分段映射（90分以上记4.0，向下逐段递减至60分记1.0）、自定义区间映射（按维护的分数区间到绩点的映射表计算）。在「GPA 配置」中可新增算法、维护分数映射并设为默认。默认算法变更后需手动触发批量重算，重算按学分加权得到平均绩点。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,'GRADE','成绩提交锁定后还能改吗？发现成绩录入错误怎么办？','成绩复核,提交,锁定,驳回,修改,申请','成绩从录入到锁定分三段：教师提交、教研室审核、审核通过即锁定并记录锁定时间，已提交或已锁定的记录不允许直接改动。若成绩有误，须由教师或学生发起成绩复核申请，复核走两级审批流程（课程负责人初审、教务处终审），终审通过才回写新成绩并自动重算绩点，全过程留痕可追溯。录入开放期之外也无法录入。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (8,'GRADE','成绩单能打印并验真吗？','成绩单,打印,电子凭证,验真,验证码,模板','门户「我的凭证」可自助申请成绩证明单、课表、准考证等电子凭证，系统按后台配置的打印模板渲染，并生成凭证编号、验证码与数据快照哈希。任何方可通过公开验真页输入编号与验证码核验真伪，验真时比对快照哈希，内容被改动即判无效，同时返回脱敏姓名。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9,'STATUS','休学、复学、退学怎么申请，走什么流程？','休学,复学,退学,转学,异动,申请,审批','学籍异动在门户「学籍服务」在线提交，开放休学、复学、退学三类申请，转学等其他类型由管理员在管理端登记。提交后自动进入两级审批流程：先由所在院系审批，再由教务处终审，审批通过自动回写学籍状态并向申请人推送站内消息，驳回同样通知并说明意见。申请后可在同一页面查看流程节点与办理意见，未被审批前可自行撤销。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (10,'STATUS','异动审批期间选课和成绩会怎样？','异动,学籍状态,在读,选课限制,成绩','学籍状态决定业务资格：在读学生可选课、可参加考试；休学与保留学籍期间不开放新的选课资格；退学与转出学生不再纳入开课与选课范围。异动审批通过后学籍状态即时变更，已产生的历史选课与成绩记录保留不删除，供毕业审核与成绩统计使用。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (11,'EXAM','考试安排和考场座位是怎么确定的？','考试,考场,座位,编排,监考,蛇形,准考证','考试按考试计划组织，计划发布前必须已产生考场座位或监考安排。座位支持一键自动编排：考生取自选课名单，按学号排序后蛇形排座（奇数列正序、偶数列反序并隔列入座），超出单个考场容量时自动按容量降序拆分到多个考场；总容量不足则拒绝编排并提示。监考按每考场一主一副派发，自动回避同场重复与同时段已有监考的教师。考试安排可在门户「考试安排」查询，并在「我的凭证」打印准考证。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (12,'EXAM','缓考、补考怎么办理？','缓考,补考,重修,考试类型,申请','考试类型区分正常考核、补考、重修等，补考与重修成绩在成绩记录中按考试类型分别登记，互不覆盖。因故不能参加考试须在规定时间内向教务处提交申请并在管理端登记，未登记而缺考的成绩按缺考处理。补考的具体时间与考场由教务处统一安排后在考试计划中公布。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (13,'GRADUATION','毕业审核看哪些条件，多久审核一次？','毕业审核,学分,英语,体育,批量审核,预审,自动审核','毕业审核比对四项：修读学分是否达到培养方案规定学分、是否存在不及格课程、外语类课程是否全部通过、体育类课程是否全部通过。课程判定按课程属性标记而非课程名称关键字，课程改名不影响判定；应修学分取自培养方案规定学分（可通过开关回退到历史口径）。审核支持单人与批量自动审核，逐人独立落库、单点失败不影响整体，并返回通过、不通过与明细，结果可导出。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (14,'GRADUATION','学生在毕业前能自己先查还差多少学分吗？','毕业预审,自助,差距,分项,达成,模拟','可以。门户「毕业预审」提供实时模拟审核，只读不落库：展示总学分达成情况、四项毕业条件的逐项判定、按培养方案学分结构的分项达成率（如公共基础、专业、外语、体育各要求的学分与已获学分），并列出差距课程清单与预计结论。临近毕业建议多次查看，据此与学业导师确认修读计划。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (15,'GRADUATION','学位授予的审核条件是什么？','学位,GPA,2.0,学位课,论文,学术成果,配置','学位审核条件可在「学位条件配置」中维护并设为默认生效项，包括绩点门槛（如不低于2.0）、是否要求学位课程无不及格、是否要求外语达标、是否要求毕业论文合格、是否要求学术成果。审核按生效配置动态判定各分项，论文项取毕业论文档案的当前届归档结论（已归档且合格才判通过），无档案、未归档或不合格均判不通过并在审核意见中说明。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (16,'WARNING','学业预警分几个等级，什么条件会触发？','学业预警,预警等级,GPA,学分,出勤,高危,综合预警','预警按三类规则生成：绩度偏低（平均绩点低于设定阈值）、学分达成不足（已获学分占应获学分的比例低于阈值）、修读达标不足（以不及格课程门数作为代理指标，待接入考勤数据后替换为真实出勤）。预警类型分为成绩、学分、出勤、综合四类，等级分一般、严重、高危三级；同时命中两个及以上维度即判综合高危预警。预警记录生成前会清理未解除的旧记录，避免重复。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (17,'WARNING','收到预警后有什么帮扶措施，怎么解除？','预警帮扶,认领,跟踪,解除,通知,邮件,短信','预警生成后系统按级别多渠道通知：站内信必发，邮件与短信按参数开关启用并逐渠道留痕。达到严重及以上等级的预警会自动派发帮扶任务（也可由辅导员或导师手动派发），任务状态从未认领、帮扶中到已完成或已关闭，帮扶人可在「预警帮扶」页认领、填报跟踪记录；每次跟踪都会记录时间与内容。帮扶完成时可勾选联动解除预警，解除后预警标记为已解除并记录解除日期与说明。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (18,'THESIS','毕业论文要经过哪些环节，哪些环节会被退回重做？','毕业论文,选题,开题,中期,查重,答辩,归档,抽检,环节','毕业论文按六环节状态机推进：选题、开题、中期检查、查重、答辩、成绩归档，随后进入档案归档。学生先在门户从选题库选题（题目设有来源、难度、可选容量，超容量不可选），师生双选后建立论文档案；每个环节在线提交材料并由指导教师审核，审核不通过时退回同一环节重新提交。查重率超过阈值（可在参数中配置）会自动拦截不进入下一环节；已归档后档案锁定不可回退。抽检结果为系统内登记，与省级抽检平台的接口对接待立项。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (19,'CERTIFICATE','毕业证书、学位证书编号是怎么生成的，遗失了怎么补办？','证书编号,自动生成,唯一,补办,发放,结业','证书编号按「院校码＋年份＋类型码＋流水号」分桶自动生成，服务层校验唯一性并配合数据库唯一索引双重保障，支持批量生成与发放登记，登记时记录发放日期与领取人。证书类型分毕业证书、学位证书、结业证书。遗失可在管理端发起补办申请，走提交、受理通过或驳回流程，受理通过后系统自动生成补办证书并向申请人推送站内消息。套打与打印模板统一由打印凭证模块维护。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (20,'OTHER','离校手续要办哪几项，会自动判定完成吗？','离校手续,图书馆,财务,宿管,一卡通,环节配置,自动判定','离校手续的环节清单可在后台配置，不再固定为四项。每个环节绑定一个数据源（如图书借阅归还、财务结算、宿舍退宿、一卡通退还、毕业审核结论、学位审核结论），系统按对应数据源的结论自动判定该环节是否办结并重算整体手续状态，无需人工逐项改状态。整体转为已办结时向申请人推送站内消息。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_ai_knowledge` (`knowledge_id`, `category`, `title`, `keywords`, `content`, `source`, `ref_url`, `hit_count`, `order_num`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (21,'OTHER','教务数据为什么和实际不一致，谁来维护基础数据？','基础数据,导入,教室,教师,课程库,学籍,校验报告','课程库、教师、教室、学籍、培养方案五类基础数据均支持 Excel 模板导入，提供逐行校验报告：先校验必填格式，再校验外键是否存在（如教室所属教学楼、专业所属院系），最后校验业务唯一键（教师工号唯一、教室为教学楼加名称组合唯一、学号唯一且身份证号不与他人冲突，已毕业学生不被覆盖）。导入支持是否更新已有数据的选择，部分失败不回滚成功行并返回明细报告。发现不一致时按报告定位问题行修正后重新导入。','系统业务规则口径（教务处可在知识库后台修订并逐条注明来源）',NULL,0,0,'0','system','2026-12-17 22:23:07','',NULL,NULL);
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'主框架页-默认皮肤样式名称','sys.index.skinName','skin-blue','Y','admin','2026-12-17 22:22:17','',NULL,'蓝色 skin-blue、绿色 skin-green、紫色 skin-purple、红色 skin-red、黄色 skin-yellow');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'用户管理-账号初始密码','sys.user.initPassword','123456','Y','admin','2026-12-17 22:22:17','',NULL,'初始化密码 123456');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'主框架页-侧边栏主题','sys.index.sideTheme','theme-dark','Y','admin','2026-12-17 22:22:17','',NULL,'深色主题theme-dark，浅色主题theme-light');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'账号自助-验证码开关','sys.account.captchaEnabled','true','Y','admin','2026-12-17 22:22:17','',NULL,'是否开启验证码功能（true开启，false关闭）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,'账号自助-是否开启用户注册功能','sys.account.registerUser','false','Y','admin','2026-12-17 22:22:17','',NULL,'是否开启注册用户功能（true开启，false关闭）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,'用户登录-黑名单列表','sys.login.blackIPList','','Y','admin','2026-12-17 22:22:17','',NULL,'设置登录IP黑名单限制，多个匹配项以;分隔，支持匹配（*通配、网段）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,'用户管理-初始密码修改策略','sys.account.initPasswordModify','1','Y','admin','2026-12-17 22:22:17','',NULL,'0：初始密码修改策略关闭，没有任何提示，1：提醒用户，如果未修改初始密码，则在登录时就会提醒修改密码对话框');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (8,'用户管理-账号密码更新周期','sys.account.passwordValidateDays','0','Y','admin','2026-12-17 22:22:17','',NULL,'密码更新周期（填写数字，数据初始化值为0不限制，若修改必须为大于0小于365的正整数），如果超过这个周期登录系统时，则在登录时就会提醒修改密码对话框');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9,'用户管理-密码字符范围','sys.account.chrtype','0','Y','admin','2026-12-17 22:22:17','',NULL,'默认任意字符范围，0任意（密码可以输入任意字符），1数字（密码只能为0-9数字），2英文字母（密码只能为a-z和A-Z字母），3字母和数字（密码必须包含字母，数字）,4字母数字和特殊字符（目前支持的特殊字符包括：~!@#$%^&*()-=_+）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (100,'通知-邮件渠道开关','sys.notify.mail.enabled','false','Y','admin','2026-12-17 22:23:05','',NULL,'true开启邮件通知（需配置下方SMTP参数）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (101,'通知-邮件SMTP主机','sys.notify.mail.host','','Y','admin','2026-12-17 22:23:05','',NULL,'如 smtp.qq.com，为空则邮件渠道跳过');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (102,'通知-邮件SMTP端口','sys.notify.mail.port','465','Y','admin','2026-12-17 22:23:05','',NULL,'SSL一般465，非SSL一般25/587');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (103,'通知-邮件账号','sys.notify.mail.username','','Y','admin','2026-12-17 22:23:05','',NULL,'SMTP登录名（通常即发件邮箱）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (104,'通知-邮件密码/授权码','sys.notify.mail.password','','Y','admin','2026-12-17 22:23:05','',NULL,'SMTP密码或邮箱授权码');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (105,'通知-邮件发件人','sys.notify.mail.from','','Y','admin','2026-12-17 22:23:05','',NULL,'为空时取邮件账号');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (106,'通知-邮件SSL开关','sys.notify.mail.ssl','true','Y','admin','2026-12-17 22:23:05','',NULL,'true启用SSL（465端口）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (107,'通知-短信渠道开关','sys.notify.sms.enabled','false','Y','admin','2026-12-17 22:23:05','',NULL,'true开启短信渠道（默认实现仅留痕，学校短信网关待对接）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (108,'预警-帮扶自动派发开关','sam.warning.assist.auto','true','Y','admin','2026-12-17 22:23:05','',NULL,'true时预警生成后按级别自动派发帮扶任务');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (109,'预警-帮扶自动派发最低级别','sam.warning.assist.minLevel','1','Y','admin','2026-12-17 22:23:05','',NULL,'达到该级别(1严重 2高危 0一般)才自动派发');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (110,'预警-帮扶默认帮扶人ID','sam.warning.assist.helperUserId','1','Y','admin','2026-12-17 22:23:05','',NULL,'自动派发时的默认帮扶人用户ID');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (111,'预警-帮扶默认帮扶人姓名','sam.warning.assist.helperName','管理员','Y','admin','2026-12-17 22:23:05','',NULL,'自动派发时的默认帮扶人姓名');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (112,'AI大模型开关','ai.llm.enabled','false','Y','system','2026-12-17 22:23:07','',NULL,'true 时问答走 OpenAI 兼容大模型接口，false 时走本地知识库抽取式回答');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (113,'AI大模型服务地址','ai.llm.baseUrl','','Y','system','2026-12-17 22:23:07','',NULL,'OpenAI 兼容服务基址，如 https://host/v1');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (114,'AI大模型密钥','ai.llm.apiKey','','Y','system','2026-12-17 22:23:07','',NULL,'Bearer 方式传入 Authorization 头');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (115,'AI大模型名称','ai.llm.model','','Y','system','2026-12-17 22:23:07','',NULL,'对话模型标识');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (116,'AI大模型采样温度','ai.llm.temperature','0.3','Y','system','2026-12-17 22:23:07','',NULL,'越低越贴合知识库原文');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (117,'AI大模型最大输出','ai.llm.maxTokens','1024','Y','system','2026-12-17 22:23:07','',NULL,'completion 上限 token 数');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (118,'AI大模型超时秒','ai.llm.timeoutSeconds','20','Y','system','2026-12-17 22:23:07','',NULL,'连接与读取超时，范围 1~120 秒');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (119,'AI大模型熔断失败阈值','ai.llm.breaker.failureThreshold','3','Y','system','2026-12-17 22:23:07','',NULL,'连续失败达到该次数后打开熔断，范围 1~20');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (120,'AI大模型熔断打开秒数','ai.llm.breaker.openSeconds','30','Y','system','2026-12-17 22:23:07','',NULL,'熔断打开后的冷却时间，范围 1~300 秒');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (121,'AI大模型半开探测并发','ai.llm.breaker.halfOpenMaxCalls','1','Y','system','2026-12-17 22:23:07','',NULL,'冷却后允许的探测调用数，范围 1~8');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (122,'AI问答命中阈值','ai.qa.minScore','0.12','Y','system','2026-12-17 22:23:07','',NULL,'检索得分为 0~1 的余弦相似度，低于该值判为未命中，回答明确告知未找到');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (123,'AI问答召回条数','ai.qa.topK','4','Y','system','2026-12-17 22:23:07','',NULL,'作为上下文/引用注入的知识条目数');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (124,'AI推荐返回条数','ai.recommend.topN','8','Y','system','2026-12-17 22:23:07','',NULL,'选课推荐最多返回的候选门数');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (125,'AI推荐学分上限','ai.recommend.maxCredits','30','Y','system','2026-12-17 22:23:07','',NULL,'推荐时校验的学期学分上限（与 tpm.selection.maxCredits 同口径）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (127,'界面-机构主题色','sys.ui.themeColor','#007ab8','Y','admin','2026-12-17 22:23:07','',NULL,'管理端全站主题色（十六进制，如 #007ab8），前端自动派生 light/dark 色阶；留空或非法值时回退品牌默认色');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (128,'学业预测及格线','aem.prediction.lowScoreLine','60','Y','system','2026-12-17 22:23:07','',NULL,'风险分级判定中\"最近学期表现\"的低分阈值（平均分低于此计风险）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (129,'学业预测下滑斜率阈值','aem.prediction.declineSlope','-3.0','Y','system','2026-12-17 22:23:07','',NULL,'最小二乘趋势斜率低于此值判为成绩下滑（负值表示下行）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (131,'JVM堆水位告警阈值','sys.observability.alert.heapPercent','85','Y','system','2026-12-17 22:23:07','',NULL,'Q3 告警：JVM 堆内存使用率百分比达到该值即告警（默认 85）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (132,'HTTP错误率告警阈值','sys.observability.alert.httpErrorRatePercent','5','Y','system','2026-12-17 22:23:07','',NULL,'Q3 告警：HTTP 5xx 错误率百分比达到该值即告警（默认 5）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (133,'错误率最小样本数','sys.observability.alert.httpMinRequests','50','Y','system','2026-12-17 22:23:07','',NULL,'Q3 告警：累计请求样本数低于该值不做错误率判定，避免抖动误报（默认 50）');
INSERT INTO `sys_config` (`config_id`, `config_name`, `config_key`, `config_value`, `config_type`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (134,'指标告警冷却分钟','sys.observability.alert.cooldownMinutes','15','Y','system','2026-12-17 22:23:07','',NULL,'Q3 告警：同一指标两次告警的最小间隔分钟数，防止刷屏（默认 15）');
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (100,0,'0','若依科技',0,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (101,100,'0,100','深圳总公司',1,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (102,100,'0,100','长沙分公司',2,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (103,101,'0,100,101','研发部门',1,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (104,101,'0,100,101','市场部门',2,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (105,101,'0,100,101','测试部门',3,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (106,101,'0,100,101','财务部门',4,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (107,101,'0,100,101','运维部门',5,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (108,102,'0,100,102','市场部门',1,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dept` (`dept_id`, `parent_id`, `ancestors`, `dept_name`, `order_num`, `leader`, `phone`, `email`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (109,102,'0,100,102','财务部门',2,'若依','13800000000','dept@example.invalid','0','0','admin','2026-12-17 22:22:17','',NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,1,'男','0','sys_user_sex','','','Y','0','admin','2026-12-17 22:22:17','',NULL,'性别男');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,2,'女','1','sys_user_sex','','','N','0','admin','2026-12-17 22:22:17','',NULL,'性别女');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,3,'未知','2','sys_user_sex','','','N','0','admin','2026-12-17 22:22:17','',NULL,'性别未知');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,1,'显示','0','sys_show_hide','','primary','Y','0','admin','2026-12-17 22:22:17','',NULL,'显示菜单');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,2,'隐藏','1','sys_show_hide','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'隐藏菜单');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,1,'正常','0','sys_normal_disable','','primary','Y','0','admin','2026-12-17 22:22:17','',NULL,'正常状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,2,'停用','1','sys_normal_disable','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'停用状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (8,1,'正常','0','sys_job_status','','primary','Y','0','admin','2026-12-17 22:22:17','',NULL,'正常状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9,2,'暂停','1','sys_job_status','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'停用状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (10,1,'默认','DEFAULT','sys_job_group','','','Y','0','admin','2026-12-17 22:22:17','',NULL,'默认分组');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (11,2,'系统','SYSTEM','sys_job_group','','','N','0','admin','2026-12-17 22:22:17','',NULL,'系统分组');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (12,1,'是','Y','sys_yes_no','','primary','Y','0','admin','2026-12-17 22:22:17','',NULL,'系统默认是');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (13,2,'否','N','sys_yes_no','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'系统默认否');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (14,1,'通知','1','sys_notice_type','','warning','Y','0','admin','2026-12-17 22:22:17','',NULL,'通知');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (15,2,'公告','2','sys_notice_type','','success','N','0','admin','2026-12-17 22:22:17','',NULL,'公告');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (16,1,'正常','0','sys_notice_status','','primary','Y','0','admin','2026-12-17 22:22:17','',NULL,'正常状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (17,2,'关闭','1','sys_notice_status','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'关闭状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (18,99,'其他','0','sys_oper_type','','info','N','0','admin','2026-12-17 22:22:17','',NULL,'其他操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (19,1,'新增','1','sys_oper_type','','info','N','0','admin','2026-12-17 22:22:17','',NULL,'新增操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (20,2,'修改','2','sys_oper_type','','info','N','0','admin','2026-12-17 22:22:17','',NULL,'修改操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (21,3,'删除','3','sys_oper_type','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'删除操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (22,4,'授权','4','sys_oper_type','','primary','N','0','admin','2026-12-17 22:22:17','',NULL,'授权操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (23,5,'导出','5','sys_oper_type','','warning','N','0','admin','2026-12-17 22:22:17','',NULL,'导出操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (24,6,'导入','6','sys_oper_type','','warning','N','0','admin','2026-12-17 22:22:17','',NULL,'导入操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (25,7,'强退','7','sys_oper_type','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'强退操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (26,8,'生成代码','8','sys_oper_type','','warning','N','0','admin','2026-12-17 22:22:17','',NULL,'生成操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (27,9,'清空数据','9','sys_oper_type','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'清空操作');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (28,1,'成功','0','sys_common_status','','primary','N','0','admin','2026-12-17 22:22:17','',NULL,'正常状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (29,2,'失败','1','sys_common_status','','danger','N','0','admin','2026-12-17 22:22:17','',NULL,'停用状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (200,1,'学生','student','sys_user_category','','primary','N','0','admin','2026-12-17 22:22:56','',NULL,'学生用户');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (201,2,'教师','teacher','sys_user_category','','info','N','0','admin','2026-12-17 22:22:56','',NULL,'教师用户');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (202,3,'管理员','admin','sys_user_category','','danger','Y','0','admin','2026-12-17 22:22:56','',NULL,'管理员用户');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (203,4,'教学秘书','secretary','sys_user_category','','warning','N','0','admin','2026-12-17 22:22:56','',NULL,'教学秘书用户');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (210,1,'待入学','pending_enrollment','sys_student_status','','info','N','0','admin','2026-12-17 22:22:56','',NULL,'待入学');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (211,2,'在读','enrolled','sys_student_status','','primary','Y','0','admin','2026-12-17 22:22:56','',NULL,'在读');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (212,3,'休学','suspended','sys_student_status','','warning','N','0','admin','2026-12-17 22:22:56','',NULL,'休学');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (213,4,'转专业','transferred','sys_student_status','','warning','N','0','admin','2026-12-17 22:22:56','',NULL,'转专业');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (214,5,'退学','withdrawn','sys_student_status','','danger','N','0','admin','2026-12-17 22:22:56','',NULL,'退学');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (215,6,'已毕业','graduated','sys_student_status','','success','N','0','admin','2026-12-17 22:22:56','',NULL,'已毕业');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (220,1,'待入职','pending_entry','sys_teacher_acct_status','','info','N','0','admin','2026-12-17 22:22:56','',NULL,'待入职');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (221,2,'在职','active','sys_teacher_acct_status','','primary','Y','0','admin','2026-12-17 22:22:56','',NULL,'在职');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (222,3,'请假','on_leave','sys_teacher_acct_status','','warning','N','0','admin','2026-12-17 22:22:56','',NULL,'请假');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (223,4,'调岗','transferred','sys_teacher_acct_status','','warning','N','0','admin','2026-12-17 22:22:56','',NULL,'调岗');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (224,5,'离职','resigned','sys_teacher_acct_status','','danger','N','0','admin','2026-12-17 22:22:56','',NULL,'离职');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (225,6,'退休','retired','sys_teacher_acct_status','','success','N','0','admin','2026-12-17 22:22:56','',NULL,'退休');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (230,1,'列表','1','portal_column_type','','primary','Y','0','admin','2026-12-17 22:22:56','',NULL,'列表型栏目');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (231,2,'单页','2','portal_column_type','','info','N','0','admin','2026-12-17 22:22:56','',NULL,'单页型栏目');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (232,3,'链接','3','portal_column_type','','warning','N','0','admin','2026-12-17 22:22:56','',NULL,'外链型栏目');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (233,1,'草稿','0','portal_article_status','','info','Y','0','admin','2026-12-17 22:22:56','',NULL,'草稿状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (234,2,'待审核','1','portal_article_status','','warning','N','0','admin','2026-12-17 22:22:56','',NULL,'待审核状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (235,3,'已发布','2','portal_article_status','','success','N','0','admin','2026-12-17 22:22:56','',NULL,'已发布状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (236,4,'已撤回','3','portal_article_status','','danger','N','0','admin','2026-12-17 22:22:56','',NULL,'已撤回状态');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (250,1,'发文','0','oa_document_type','','primary','Y','0','admin','2026-12-17 22:22:55','',NULL,'发文');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (251,2,'收文','1','oa_document_type','','info','N','0','admin','2026-12-17 22:22:55','',NULL,'收文');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (252,3,'签报','2','oa_document_type','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'签报');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (253,1,'公开','0','oa_secret_level','','success','Y','0','admin','2026-12-17 22:22:55','',NULL,'公开');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (254,2,'内部','1','oa_secret_level','','primary','N','0','admin','2026-12-17 22:22:55','',NULL,'内部');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (255,3,'秘密','2','oa_secret_level','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'秘密');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (256,4,'机密','3','oa_secret_level','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'机密');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (257,1,'普通','0','oa_urgent_level','','info','Y','0','admin','2026-12-17 22:22:55','',NULL,'普通');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (258,2,'加急','1','oa_urgent_level','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'加急');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (259,3,'特急','2','oa_urgent_level','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'特急');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (260,1,'草稿','0','oa_document_status','','info','Y','0','admin','2026-12-17 22:22:55','',NULL,'草稿');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (261,2,'审批中','1','oa_document_status','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'审批中');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (262,3,'已发布','2','oa_document_status','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'已发布');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (263,4,'已归档','3','oa_document_status','','primary','N','0','admin','2026-12-17 22:22:55','',NULL,'已归档');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (264,5,'已驳回','4','oa_document_status','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'已驳回');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (265,1,'运行中','0','oa_process_status','','warning','Y','0','admin','2026-12-17 22:22:55','',NULL,'运行中');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (266,2,'已完成','1','oa_process_status','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'已完成');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (267,3,'已驳回','2','oa_process_status','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'已驳回');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (268,4,'已撤销','3','oa_process_status','','info','N','0','admin','2026-12-17 22:22:55','',NULL,'已撤销');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (269,1,'通过','0','oa_action_type','','success','Y','0','admin','2026-12-17 22:22:55','',NULL,'通过');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (270,2,'驳回','1','oa_action_type','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'驳回');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (271,3,'转办','2','oa_action_type','','primary','N','0','admin','2026-12-17 22:22:55','',NULL,'转办');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (272,4,'会签','3','oa_action_type','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'会签');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (273,5,'撤销','4','oa_action_type','','info','N','0','admin','2026-12-17 22:22:55','',NULL,'撤销');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (274,1,'普通会议','0','oa_meeting_type','','primary','Y','0','admin','2026-12-17 22:22:55','',NULL,'普通会议');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (275,2,'视频会议','1','oa_meeting_type','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'视频会议');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (276,3,'紧急会议','2','oa_meeting_type','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'紧急会议');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (277,1,'未开始','0','oa_meeting_status','','info','Y','0','admin','2026-12-17 22:22:55','',NULL,'未开始');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (278,2,'进行中','1','oa_meeting_status','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'进行中');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (279,3,'已结束','2','oa_meeting_status','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'已结束');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (280,4,'已取消','3','oa_meeting_status','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'已取消');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (281,1,'待确认','0','oa_attend_status','','info','Y','0','admin','2026-12-17 22:22:55','',NULL,'待确认');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (282,2,'参加','1','oa_attend_status','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'参加');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (283,3,'不参加','2','oa_attend_status','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'不参加');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (284,4,'待定','3','oa_attend_status','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'待定');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (285,1,'通知','0','oa_notice_type','','primary','Y','0','admin','2026-12-17 22:22:55','',NULL,'通知');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (286,2,'公告','1','oa_notice_type','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'公告');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (287,3,'通报','2','oa_notice_type','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'通报');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (288,1,'全体','0','oa_publish_scope','','success','Y','0','admin','2026-12-17 22:22:55','',NULL,'全体');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (289,2,'指定部门','1','oa_publish_scope','','primary','N','0','admin','2026-12-17 22:22:55','',NULL,'指定部门');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (290,3,'指定人员','2','oa_publish_scope','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'指定人员');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (291,1,'草稿','0','oa_publish_status','','info','Y','0','admin','2026-12-17 22:22:55','',NULL,'草稿');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (292,2,'已发布','1','oa_publish_status','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'已发布');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (293,3,'已撤回','2','oa_publish_status','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'已撤回');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (294,1,'个人','0','oa_schedule_type','','primary','Y','0','admin','2026-12-17 22:22:55','',NULL,'个人');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (295,2,'会议','1','oa_schedule_type','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'会议');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (296,3,'任务','2','oa_schedule_type','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'任务');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (297,4,'提醒','3','oa_schedule_type','','info','N','0','admin','2026-12-17 22:22:55','',NULL,'提醒');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (298,1,'不提醒','0','oa_remind_type','','info','Y','0','admin','2026-12-17 22:22:55','',NULL,'不提醒');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (299,2,'系统消息','1','oa_remind_type','','primary','N','0','admin','2026-12-17 22:22:55','',NULL,'系统消息');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (300,3,'邮件','2','oa_remind_type','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'邮件');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (301,4,'短信','3','oa_remind_type','','warning','N','0','admin','2026-12-17 22:22:55','',NULL,'短信');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (302,1,'正常','0','oa_schedule_status','','primary','Y','0','admin','2026-12-17 22:22:55','',NULL,'正常');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (303,2,'已完成','1','oa_schedule_status','','success','N','0','admin','2026-12-17 22:22:55','',NULL,'已完成');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (304,3,'已取消','2','oa_schedule_status','','danger','N','0','admin','2026-12-17 22:22:55','',NULL,'已取消');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (310,1,'专科','专科','brm_education_level','','info','N','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (311,2,'本科','本科','brm_education_level','','primary','Y','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (312,3,'硕士','硕士','brm_education_level','','success','N','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (313,4,'博士','博士','brm_education_level','','warning','N','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (314,1,'2023级','2023','brm_grade','','default','N','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (315,2,'2024级','2024','brm_grade','','default','N','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (316,3,'2025级','2025','brm_grade','','default','N','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (317,4,'2026级','2026','brm_grade','','default','Y','0','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (330,1,'待院系审核','0','brm_borrow_approve_status','','warning','Y','0','admin','2026-12-17 22:23:03','',NULL,'院系初审环节');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (331,2,'待教务处审核','1','brm_borrow_approve_status','','warning','N','0','admin','2026-12-17 22:23:03','',NULL,'教务处终审环节');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (332,3,'已通过','2','brm_borrow_approve_status','','success','N','0','admin','2026-12-17 22:23:03','',NULL,'流程通过，占用生效');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (333,4,'已驳回','3','brm_borrow_approve_status','','danger','N','0','admin','2026-12-17 22:23:03','',NULL,'任一环节驳回');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (334,5,'已撤销','4','brm_borrow_approve_status','','info','N','0','admin','2026-12-17 22:23:03','',NULL,'申请人主动撤销');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9000,1,'本科','本科','tpm_education_level','','primary','Y','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9001,2,'硕士','硕士','tpm_education_level','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9002,3,'博士','博士','tpm_education_level','','warning','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9003,4,'专科','专科','tpm_education_level','','info','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9010,1,'草稿','0','tpm_plan_publish_status','','info','Y','0','admin','2026-12-17 22:22:59','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9011,2,'已发布','1','tpm_plan_publish_status','','success','N','0','admin','2026-12-17 22:22:59','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9012,3,'已废止','2','tpm_plan_publish_status','','danger','N','0','admin','2026-12-17 22:22:59','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9020,1,'必修','1','tpm_course_type','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9021,2,'选修','2','tpm_course_type','','warning','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9022,3,'公选','3','tpm_course_type','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9030,1,'通识必修','1','tpm_course_category','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9031,2,'学科基础','2','tpm_course_category','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9032,3,'专业核心','3','tpm_course_category','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9033,4,'实践环节','4','tpm_course_category','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9034,5,'公共选修','5','tpm_course_category','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9040,1,'考试','1','tpm_assessment','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9041,2,'考查','2','tpm_assessment','','info','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9050,1,'通识必修','1','tpm_credit_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9051,2,'专业必修','2','tpm_credit_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9052,3,'实践环节','3','tpm_credit_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9053,4,'公共选修','4','tpm_credit_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9054,5,'个性发展','5','tpm_credit_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9060,1,'待确认','0','tpm_offering_status','','warning','Y','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9061,2,'已确认','1','tpm_offering_status','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9062,3,'已取消','2','tpm_offering_status','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9070,1,'手工排课','manual','tpm_schedule_type','','primary','Y','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9071,2,'自动排课','auto','tpm_schedule_type','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9080,1,'调课','1','tpm_adjust_type','','primary','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9081,2,'停课','2','tpm_adjust_type','','warning','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9082,3,'补课','3','tpm_adjust_type','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9090,1,'待审','0','tpm_approve_status','','warning','Y','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9091,2,'通过','1','tpm_approve_status','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9092,3,'驳回','2','tpm_approve_status','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9093,4,'已撤销','3','tpm_approve_status','','info','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9100,1,'未开始','0','tpm_round_status','','info','Y','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9101,2,'进行中','1','tpm_round_status','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9102,3,'已结束','2','tpm_round_status','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9110,1,'未抽签','0','tpm_lottery_result','','info','Y','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9111,2,'中签','1','tpm_lottery_result','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9112,3,'未中签','2','tpm_lottery_result','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9120,1,'选中','1','tpm_enroll_result','','success','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9121,2,'落选','2','tpm_enroll_result','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9122,3,'退课','3','tpm_enroll_result','','info','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9130,1,'专业限制','1','tpm_rule_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9131,2,'年级限制','2','tpm_rule_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9132,3,'院系限制','3','tpm_rule_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9133,4,'人数上限','4','tpm_rule_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9134,5,'先修课程','5','tpm_rule_type','','','N','0','admin','2026-12-17 22:23:04','',NULL,NULL);
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9135,1,'未注册','0','sam_register_status','','danger','Y','0','admin','2026-12-17 22:23:03','',NULL,'本学期尚未注册');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9136,2,'已注册','1','sam_register_status','','success','N','0','admin','2026-12-17 22:23:03','',NULL,'已完成学期报到注册');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9137,3,'延迟注册','2','sam_register_status','','warning','N','0','admin','2026-12-17 22:23:03','',NULL,'因故延迟注册（保留学籍）');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9138,1,'原始','0','sam_cert_reissue_type','','primary','Y','0','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9139,2,'补办','1','sam_cert_reissue_type','','warning','N','0','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9140,1,'待受理','0','sam_cert_reissue_status','','info','Y','0','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9141,2,'已补办','1','sam_cert_reissue_status','','success','N','0','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9142,3,'已驳回','2','sam_cert_reissue_status','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9143,1,'手动登记','NONE','sam_step_auto_check','','info','Y','0','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9144,2,'一卡通退还','CARD','sam_step_auto_check','','success','N','0','admin','2026-12-17 22:23:04','',NULL,'按 sam_graduation_procedure.card_returned 判定');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9145,3,'证书发放','CERT_PICKUP','sam_step_auto_check','','success','N','0','admin','2026-12-17 22:23:04','',NULL,'按 sam_certificate.is_issued 判定');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9146,4,'毕业审核通过','GRAD_REVIEW','sam_step_auto_check','','success','N','0','admin','2026-12-17 22:23:04','',NULL,'按 sam_graduation_review.review_status=1 判定');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9147,5,'学位审核通过','DEGREE_REVIEW','sam_step_auto_check','','success','N','0','admin','2026-12-17 22:23:04','',NULL,'按 sam_degree_review.review_status=1 判定');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9148,6,'旧字段列','LEGACY','sam_step_auto_check','','success','N','0','admin','2026-12-17 22:23:04','',NULL,'按环节编码对应的旧列判定');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9149,1,'成绩证明单','GRADE','sys_print_biz_type','','primary','N','0','admin','2026-12-17 22:23:04','',NULL,'学生成绩单打印与电子凭证');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9150,2,'课表','SCHEDULE','sys_print_biz_type','','success','N','0','admin','2026-12-17 22:23:04','',NULL,'学生/教师课表打印');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9151,3,'证书','CERTIFICATE','sys_print_biz_type','','warning','N','0','admin','2026-12-17 22:23:04','',NULL,'毕业/学位/结业证书打印');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9152,4,'准考证','EXAM_TICKET','sys_print_biz_type','','info','N','0','admin','2026-12-17 22:23:04','',NULL,'考场座位准考证打印');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9153,5,'监考通知单','INVIGILATION','sys_print_biz_type','','danger','N','0','admin','2026-12-17 22:23:04','',NULL,'教师监考工作通知单打印');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9154,1,'待认领','0','sam_assist_status','','info','Y','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9155,2,'帮扶中','1','sam_assist_status','','warning','N','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9156,3,'已完成','2','sam_assist_status','','success','N','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9157,4,'已关闭','3','sam_assist_status','','danger','N','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9158,1,'面谈','0','sam_follow_type','','','Y','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9159,2,'电话','1','sam_follow_type','','','N','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9160,3,'线上','2','sam_follow_type','','','N','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9161,4,'家访','3','sam_follow_type','','','N','0','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9162,1,'成绩修改','0','aem_review_type','','primary','Y','0','admin','2026-12-17 22:23:05','',NULL,'审批通过后回写成绩');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9163,2,'成绩复核','1','aem_review_type','','success','N','0','admin','2026-12-17 22:23:05','',NULL,'仅复核不改分');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9164,1,'待审/初审中','0','aem_approve_status','','warning','Y','0','admin','2026-12-17 22:23:05','',NULL,'提交前待初审或初审后未流转');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9165,2,'已通过','1','aem_approve_status','','success','N','0','admin','2026-12-17 22:23:05','',NULL,'终审通过并回写成绩');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9166,3,'已驳回','2','aem_approve_status','','danger','N','0','admin','2026-12-17 22:23:05','',NULL,'任一审批环节驳回');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9167,4,'已撤销','3','aem_approve_status','','info','N','0','admin','2026-12-17 22:23:06','',NULL,'申请人撤销');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9168,5,'待教务处终审','4','aem_approve_status','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'初审通过待终审');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9169,1,'前加签','0','oa_cosign_mode','','warning','Y','0','admin','2026-12-17 22:23:06','',NULL,'意见未齐时阻塞节点提交');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9170,2,'后加签','1','oa_cosign_mode','','info','N','0','admin','2026-12-17 22:23:06','',NULL,'不阻塞本人提交，意见事后归档');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9171,3,'会签','2','oa_cosign_mode','','primary','N','0','admin','2026-12-17 22:23:06','',NULL,'多人并行表决，意见齐备前不可提交');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9172,4,'委托','3','oa_cosign_mode','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'他人代办，办结后知会原办理人');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9173,1,'未表态','0','oa_cosign_vote','','info','Y','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9174,2,'同意','1','oa_cosign_vote','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9175,3,'不同意','2','oa_cosign_vote','','danger','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9176,1,'进行中','0','oa_cosign_status','','warning','Y','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9177,2,'已齐备','1','oa_cosign_status','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'意见已齐或随节点办结归档');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9178,3,'已取消','2','oa_cosign_status','','info','N','0','admin','2026-12-17 22:23:06','',NULL,'流程终止或委托收回');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9179,1,'选题','1','sam_thesis_stage','','primary','Y','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9180,2,'开题','2','sam_thesis_stage','','primary','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9181,3,'中期检查','3','sam_thesis_stage','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9182,4,'查重','4','sam_thesis_stage','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9183,5,'答辩','5','sam_thesis_stage','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9184,6,'成绩归档','6','sam_thesis_stage','','info','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9185,1,'待提交','0','sam_thesis_stage_status','','info','Y','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9186,2,'待审核','1','sam_thesis_stage_status','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9187,3,'已通过','2','sam_thesis_stage_status','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9188,4,'已退回','3','sam_thesis_stage_status','','danger','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9189,1,'教师科研课题','0','sam_thesis_topic_source','','primary','Y','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9190,2,'生产社会实践','1','sam_thesis_topic_source','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9191,3,'学生自拟','2','sam_thesis_topic_source','','info','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9192,4,'学科竞赛','3','sam_thesis_topic_source','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9193,1,'待审核','0','sam_thesis_topic_status','','info','Y','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9194,2,'可选题','1','sam_thesis_topic_status','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9195,3,'已选满','2','sam_thesis_topic_status','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9196,4,'已下架','3','sam_thesis_topic_status','','danger','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9197,1,'优秀','0','sam_thesis_grade','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'总评≥90');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9198,2,'良好','1','sam_thesis_grade','','primary','N','0','admin','2026-12-17 22:23:06','',NULL,'80—89');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9199,3,'中等','2','sam_thesis_grade','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'70—79');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9200,4,'及格','3','sam_thesis_grade','','info','N','0','admin','2026-12-17 22:23:06','',NULL,'60—69');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9201,5,'不及格','4','sam_thesis_grade','','danger','N','0','admin','2026-12-17 22:23:06','',NULL,'<60');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9202,1,'未抽检','0','sam_thesis_sample_status','','info','Y','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9203,2,'已送抽检','1','sam_thesis_sample_status','','warning','N','0','admin','2026-12-17 22:23:06','',NULL,'数据已报送，等待结果');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9204,3,'抽检合格','2','sam_thesis_sample_status','','success','N','0','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9205,4,'抽检不合格','3','sam_thesis_sample_status','','danger','N','0','admin','2026-12-17 22:23:06','',NULL,'存在学术不端或质量不达标');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9206,1,'学生基本信息','01','sys_status_report_type','','primary','N','0','system','2026-12-17 22:23:06','',NULL,'JYB 学生基本信息表');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9207,2,'课程基本信息','02','sys_status_report_type','','success','N','0','system','2026-12-17 22:23:06','',NULL,'JYB 课程基本信息表');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9208,3,'成绩信息','03','sys_status_report_type','','warning','N','0','system','2026-12-17 22:23:06','',NULL,'JYB 学生成绩表');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9209,4,'教师基本信息','04','sys_status_report_type','','info','N','0','system','2026-12-17 22:23:06','',NULL,'JYB 教师基本信息表');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9213,1,'已生成','0','sys_status_report_status','','info','Y','0','system','2026-12-17 22:23:06','',NULL,'批次数据已生成待核对');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9214,2,'已导出','1','sys_status_report_status','','primary','N','0','system','2026-12-17 22:23:06','',NULL,'已导出报盘文件');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9215,3,'已上报','2','sys_status_report_status','','success','N','0','system','2026-12-17 22:23:06','',NULL,'已提交上级平台');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9216,4,'已作废','3','sys_status_report_status','','danger','N','0','system','2026-12-17 22:23:06','',NULL,'批次作废不再使用');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9220,1,'选课管理','SELECTION','sys_ai_category','','primary','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9221,2,'成绩与GPA','GRADE','sys_ai_category','','success','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9222,3,'学籍异动','STATUS','sys_ai_category','','info','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9223,4,'考核考试','EXAM','sys_ai_category','','warning','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9224,5,'毕业与学位','GRADUATION','sys_ai_category','','danger','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9225,6,'学业预警','WARNING','sys_ai_category','','primary','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9226,7,'毕业论文','THESIS','sys_ai_category','','success','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9227,8,'证书凭证','CERTIFICATE','sys_ai_category','','info','N','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9228,9,'校历与其他','OTHER','sys_ai_category','','','Y','0','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9235,1,'大模型生成','LLM','sys_ai_answer_source','','success','N','0','system','2026-12-17 22:23:07','',NULL,'检索结果作为上下文交由大模型生成');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9236,2,'本地抽取','EXTRACT','sys_ai_answer_source','','primary','Y','0','system','2026-12-17 22:23:07','',NULL,'由知识库命中条目直接抽取作答');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9237,3,'未命中','NONE','sys_ai_answer_source','','info','N','0','system','2026-12-17 22:23:07','',NULL,'知识库无匹配，不编造答案');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9238,4,'调用失败','ERROR','sys_ai_answer_source','','danger','N','0','system','2026-12-17 22:23:07','',NULL,'大模型调用异常，已降级为抽取式回答');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9242,1,'公平随机','random','tpm_lottery_mode','','primary','Y','0','system','2026-12-17 22:23:07','',NULL,'同种子可复现，不考虑志愿');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9243,2,'志愿权重','weighted','tpm_lottery_mode','','success','N','0','system','2026-12-17 22:23:07','',NULL,'按志愿优先级加权，第一志愿优先中签');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9245,1,'容量降序','capacity','tpm_schedule_strategy','','primary','Y','0','system','2026-12-17 22:23:07','',NULL,'默认，优先保障大班/热门课');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9246,2,'受限优先','constrainedFirst','tpm_schedule_strategy','','success','N','0','system','2026-12-17 22:23:07','',NULL,'实践/实验室课先行占位');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9248,1,'未达成','0','obe_attain_status','','danger','N','0','admin','2026-12-17 22:23:08','',NULL,'达成度 < 目标值');
INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `css_class`, `list_class`, `is_default`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9249,2,'达成','1','obe_attain_status','','success','N','0','admin','2026-12-17 22:23:08','',NULL,'达成度 ≥ 目标值');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'用户性别','sys_user_sex','0','admin','2026-12-17 22:22:17','',NULL,'用户性别列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'菜单状态','sys_show_hide','0','admin','2026-12-17 22:22:17','',NULL,'菜单状态列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'系统开关','sys_normal_disable','0','admin','2026-12-17 22:22:17','',NULL,'系统开关列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'任务状态','sys_job_status','0','admin','2026-12-17 22:22:17','',NULL,'任务状态列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,'任务分组','sys_job_group','0','admin','2026-12-17 22:22:17','',NULL,'任务分组列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,'系统是否','sys_yes_no','0','admin','2026-12-17 22:22:17','',NULL,'系统是否列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,'通知类型','sys_notice_type','0','admin','2026-12-17 22:22:17','',NULL,'通知类型列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (8,'通知状态','sys_notice_status','0','admin','2026-12-17 22:22:17','',NULL,'通知状态列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (9,'操作类型','sys_oper_type','0','admin','2026-12-17 22:22:17','',NULL,'操作类型列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (10,'系统状态','sys_common_status','0','admin','2026-12-17 22:22:17','',NULL,'登录状态列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (100,'用户类别','sys_user_category','0','admin','2026-12-17 22:22:56','',NULL,'教务系统用户类别');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (101,'学籍状态','sys_student_status','0','admin','2026-12-17 22:22:56','',NULL,'学生学籍状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (102,'教师账户状态','sys_teacher_acct_status','0','admin','2026-12-17 22:22:56','',NULL,'教师账号生命周期状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (103,'栏目类型','portal_column_type','0','admin','2026-12-17 22:22:56','',NULL,'门户栏目类型(1列表 2单页 3链接)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (104,'文章状态','portal_article_status','0','admin','2026-12-17 22:22:56','',NULL,'门户文章发布状态(0草稿 1待审核 2已发布 3已撤回)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (105,'公文类型','oa_document_type','0','admin','2026-12-17 22:22:55','',NULL,'OA公文类型(0发文 1收文 2签报)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (106,'公文密级','oa_secret_level','0','admin','2026-12-17 22:22:55','',NULL,'OA公文密级(0公开 1内部 2秘密 3机密)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (107,'紧急程度','oa_urgent_level','0','admin','2026-12-17 22:22:55','',NULL,'OA紧急程度(0普通 1加急 2特急)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (108,'公文状态','oa_document_status','0','admin','2026-12-17 22:22:55','',NULL,'OA公文状态(0草稿 1审批中 2已发布 3已归档 4已驳回)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (109,'流程状态','oa_process_status','0','admin','2026-12-17 22:22:55','',NULL,'OA流程状态(0运行中 1已完成 2已驳回 3已撤销)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (110,'审批操作','oa_action_type','0','admin','2026-12-17 22:22:55','',NULL,'OA审批操作(0通过 1驳回 2转办 3会签 4撤销)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (111,'会议类型','oa_meeting_type','0','admin','2026-12-17 22:22:55','',NULL,'OA会议类型(0普通会议 1视频会议 2紧急会议)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (112,'会议状态','oa_meeting_status','0','admin','2026-12-17 22:22:55','',NULL,'OA会议状态(0未开始 1进行中 2已结束 3已取消)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (113,'出席状态','oa_attend_status','0','admin','2026-12-17 22:22:55','',NULL,'OA出席状态(0待确认 1参加 2不参加 3待定)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (114,'公告类型','oa_notice_type','0','admin','2026-12-17 22:22:55','',NULL,'OA公告类型(0通知 1公告 2通报)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (115,'发布范围','oa_publish_scope','0','admin','2026-12-17 22:22:55','',NULL,'OA发布范围(0全体 1指定部门 2指定人员)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (116,'发布状态','oa_publish_status','0','admin','2026-12-17 22:22:55','',NULL,'OA发布状态(0草稿 1已发布 2已撤回)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (117,'日程类型','oa_schedule_type','0','admin','2026-12-17 22:22:55','',NULL,'OA日程类型(0个人 1会议 2任务 3提醒)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (118,'提醒方式','oa_remind_type','0','admin','2026-12-17 22:22:55','',NULL,'OA提醒方式(0不提醒 1系统消息 2邮件 3短信)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (119,'日程状态','oa_schedule_status','0','admin','2026-12-17 22:22:55','',NULL,'OA日程状态(0正常 1已完成 2已取消)');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (120,'学历层次','brm_education_level','0','admin','2026-12-17 22:22:54','',NULL,'专业学历层次（专科/本科/硕士/博士）');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (121,'年级','brm_grade','0','admin','2026-12-17 22:22:54','',NULL,'班级年级（入学年份）');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (300,'学历层次(TPM)','tpm_education_level','0','admin','2026-12-17 22:22:59','',NULL,'培养方案学历层次');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (301,'培养方案发布状态','tpm_plan_publish_status','0','admin','2026-12-17 22:22:59','',NULL,'0草稿 1已发布 2已废止');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (302,'课程类型','tpm_course_type','0','admin','2026-12-17 22:22:59','',NULL,'必修/选修/公选');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (303,'课程类别','tpm_course_category','0','admin','2026-12-17 22:22:59','',NULL,'通识/学科基础/专业核心等');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (304,'考核方式','tpm_assessment','0','admin','2026-12-17 22:22:59','',NULL,'考试/考查');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (305,'学分类型','tpm_credit_type','0','admin','2026-12-17 22:22:59','',NULL,'学分结构类型');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (306,'开课状态','tpm_offering_status','0','admin','2026-12-17 22:22:59','',NULL,'0待确认 1已确认 2已取消');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (307,'排课方式','tpm_schedule_type','0','admin','2026-12-17 22:22:59','',NULL,'manual手工/auto自动');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (308,'调课类型','tpm_adjust_type','0','admin','2026-12-17 22:22:59','',NULL,'1调课 2停课 3补课');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (309,'审批状态','tpm_approve_status','0','admin','2026-12-17 22:22:59','',NULL,'0待审 1通过 2驳回 3已撤销');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (310,'选课轮次状态','tpm_round_status','0','admin','2026-12-17 22:22:59','',NULL,'0未开始 1进行中 2已结束');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (311,'抽签结果','tpm_lottery_result','0','admin','2026-12-17 22:22:59','',NULL,'0未抽签 1中签 2未中签');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (312,'选课结果','tpm_enroll_result','0','admin','2026-12-17 22:22:59','',NULL,'1选中 2落选 3退课');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (313,'选课规则类型','tpm_rule_type','0','admin','2026-12-17 22:22:59','',NULL,'专业/年级/院系/人数/先修');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (314,'借用审批状态','brm_borrow_approve_status','0','admin','2026-12-17 22:23:03','',NULL,'B1 教室借用两级审批状态机');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (315,'学期注册状态','sam_register_status','0','admin','2026-12-17 22:23:03','',NULL,'S8 学期注册/报到状态列表');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (316,'证书来源','sam_cert_reissue_type','0','admin','2026-12-17 22:23:04','',NULL,'S7 证书原始/补办');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (317,'证书补办申请状态','sam_cert_reissue_status','0','admin','2026-12-17 22:23:04','',NULL,'S7 补办受理状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (318,'离校环节自动判定','sam_step_auto_check','0','admin','2026-12-17 22:23:04','',NULL,'S7 离校环节数据源');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (319,'打印凭证类型','sys_print_biz_type','0','admin','2026-12-17 22:23:04','',NULL,'P4 打印与电子凭证业务类型');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (320,'预警帮扶状态','sam_assist_status','0','admin','2026-12-17 22:23:05','',NULL,'S6 帮扶任务状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (321,'帮扶跟踪方式','sam_follow_type','0','admin','2026-12-17 22:23:05','',NULL,'S6 帮扶跟踪方式');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (322,'成绩复核类型','aem_review_type','0','admin','2026-12-17 22:23:05','',NULL,'成绩复核/修改类型');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (323,'成绩复核审批状态','aem_approve_status','0','admin','2026-12-17 22:23:05','',NULL,'成绩变更流程审批状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (324,'工作流协同类型','oa_cosign_mode','0','admin','2026-12-17 22:23:06','',NULL,'加签会签委托动作类型');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (325,'工作流协同表决','oa_cosign_vote','0','admin','2026-12-17 22:23:06','',NULL,'加签会签表决结果');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (326,'工作流协同状态','oa_cosign_status','0','admin','2026-12-17 22:23:06','',NULL,'加签会签委托批次与明细状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (327,'毕业论文环节','sam_thesis_stage','0','admin','2026-12-17 22:23:06','',NULL,'毕业论文全过程六个环节');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (328,'毕业论文环节状态','sam_thesis_stage_status','0','admin','2026-12-17 22:23:06','',NULL,'当前环节处理状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (329,'毕业论文题目来源','sam_thesis_topic_source','0','admin','2026-12-17 22:23:06','',NULL,'选题库题目来源分类');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (330,'毕业论文选题状态','sam_thesis_topic_status','0','admin','2026-12-17 22:23:06','',NULL,'选题库题目审核与可用状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (331,'毕业论文成绩等级','sam_thesis_grade','0','admin','2026-12-17 22:23:06','',NULL,'毕业论文（设计）总评等级');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (332,'毕业论文抽检状态','sam_thesis_sample_status','0','admin','2026-12-17 22:23:06','',NULL,'上级论文抽检报送与结果状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (333,'状态数据上报类型','sys_status_report_type','0','system','2026-12-17 22:23:06','',NULL,'教育部状态数据上报类型');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (334,'状态数据上报批次状态','sys_status_report_status','0','system','2026-12-17 22:23:06','',NULL,'上报批次流转状态');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (335,'AI知识分类','sys_ai_category','0','system','2026-12-17 22:23:07','',NULL,'教务政策AI知识库分类');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (336,'AI回答来源','sys_ai_answer_source','0','system','2026-12-17 22:23:07','',NULL,'智能问答回答生成口径');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (337,'选课抽签模式','tpm_lottery_mode','0','system','2026-12-17 22:23:07','',NULL,'F2-2 选课抽签模式');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (338,'排课候选策略','tpm_schedule_strategy','0','system','2026-12-17 22:23:07','',NULL,'F2-1 自动排课多方案对比策略');
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (339,'OBE达成判定','obe_attain_status','0','admin','2026-12-17 22:23:08','',NULL,'毕业要求/指标点达成度是否达标判定');
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'系统默认（无参）','DEFAULT','ryTask.ryNoParams','0/10 * * * * ?','3','1','1','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'系统默认（有参）','DEFAULT','ryTask.ryParams(\'ry\')','0/15 * * * * ?','3','1','1','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'系统默认（多参）','DEFAULT','ryTask.ryMultipleParams(\'ry\', true, 2000L, 316.50D, 100)','0/20 * * * * ?','3','1','1','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (200,'学业预警生成','DEFAULT','academicWarningTask.generateWarnings(1L)','0 0 2 * * ?','3','1','0','',NULL,'',NULL,'');
INSERT INTO `sys_job` (`job_id`, `job_name`, `job_group`, `invoke_target`, `cron_expression`, `misfire_policy`, `concurrent`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (201,'运行态指标告警检查','SYSTEM','resourceAlertTask.check()','0 0/5 * * * ?','3','1','0','system','2026-12-17 22:23:07','',NULL,'Q3 可观测性：JVM 堆水位/HTTP 5xx 错误率超阈值时写入系统通知公告');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'系统管理',0,1,'system',NULL,'','',1,0,'M','0','0','','system','admin','2026-12-17 22:22:17','',NULL,'系统管理目录');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'系统监控',0,2,'monitor',NULL,'','',1,0,'M','0','0','','monitor','admin','2026-12-17 22:22:17','',NULL,'系统监控目录');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'系统工具',0,3,'tool',NULL,'','',1,0,'M','0','0','','tool','admin','2026-12-17 22:22:17','',NULL,'系统工具目录');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'若依官网',0,4,'http://ruoyi.vip',NULL,'','',0,0,'M','0','0','','guide','admin','2026-12-17 22:22:17','',NULL,'若依官网地址');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (100,'用户管理',1,1,'user','system/user/index','','',1,0,'C','0','0','system:user:list','user','admin','2026-12-17 22:22:17','',NULL,'用户管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (101,'角色管理',1,2,'role','system/role/index','','',1,0,'C','0','0','system:role:list','peoples','admin','2026-12-17 22:22:17','',NULL,'角色管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (102,'菜单管理',1,3,'menu','system/menu/index','','',1,0,'C','0','0','system:menu:list','tree-table','admin','2026-12-17 22:22:17','',NULL,'菜单管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (103,'部门管理',1,4,'dept','system/dept/index','','',1,0,'C','0','0','system:dept:list','tree','admin','2026-12-17 22:22:17','',NULL,'部门管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (104,'岗位管理',1,5,'post','system/post/index','','',1,0,'C','0','0','system:post:list','post','admin','2026-12-17 22:22:17','',NULL,'岗位管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (105,'字典管理',1,6,'dict','system/dict/index','','',1,0,'C','0','0','system:dict:list','dict','admin','2026-12-17 22:22:17','',NULL,'字典管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (106,'参数设置',1,7,'config','system/config/index','','',1,0,'C','0','0','system:config:list','edit','admin','2026-12-17 22:22:17','',NULL,'参数设置菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (107,'通知公告',1,8,'notice','system/notice/index','','',1,0,'C','0','0','system:notice:list','message','admin','2026-12-17 22:22:17','',NULL,'通知公告菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (108,'日志管理',1,9,'log','','','',1,0,'M','0','0','','log','admin','2026-12-17 22:22:17','',NULL,'日志管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (109,'在线用户',2,1,'online','monitor/online/index','','',1,0,'C','0','0','monitor:online:list','online','admin','2026-12-17 22:22:17','',NULL,'在线用户菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (110,'定时任务',2,2,'job','monitor/job/index','','',1,0,'C','0','0','monitor:job:list','job','admin','2026-12-17 22:22:17','',NULL,'定时任务菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (111,'数据监控',2,3,'druid','monitor/druid/index','','',1,0,'C','0','0','monitor:druid:list','druid','admin','2026-12-17 22:22:17','',NULL,'数据监控菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (112,'服务监控',2,4,'server','monitor/server/index','','',1,0,'C','0','0','monitor:server:list','server','admin','2026-12-17 22:22:17','',NULL,'服务监控菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (113,'缓存监控',2,5,'cache','monitor/cache/index','','',1,0,'C','0','0','monitor:cache:list','redis','admin','2026-12-17 22:22:17','',NULL,'缓存监控菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (114,'缓存列表',2,6,'cacheList','monitor/cache/list','','',1,0,'C','0','0','monitor:cache:list','redis-list','admin','2026-12-17 22:22:17','',NULL,'缓存列表菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (115,'表单构建',3,1,'build','tool/build/index','','',1,0,'C','0','0','tool:build:list','build','admin','2026-12-17 22:22:17','',NULL,'表单构建菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (116,'代码生成',3,2,'gen','tool/gen/index','','',1,0,'C','0','0','tool:gen:list','code','admin','2026-12-17 22:22:17','',NULL,'代码生成菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (117,'系统接口',3,3,'swagger','tool/swagger/index','','',1,0,'C','0','0','tool:swagger:list','swagger','admin','2026-12-17 22:22:17','',NULL,'系统接口菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (500,'操作日志',108,1,'operlog','monitor/operlog/index','','',1,0,'C','0','0','monitor:operlog:list','form','admin','2026-12-17 22:22:17','',NULL,'操作日志菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (501,'登录日志',108,2,'logininfor','monitor/logininfor/index','','',1,0,'C','0','0','monitor:logininfor:list','logininfor','admin','2026-12-17 22:22:17','',NULL,'登录日志菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1000,'用户查询',100,1,'','','','',1,0,'F','0','0','system:user:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1001,'用户新增',100,2,'','','','',1,0,'F','0','0','system:user:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1002,'用户修改',100,3,'','','','',1,0,'F','0','0','system:user:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1003,'用户删除',100,4,'','','','',1,0,'F','0','0','system:user:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1004,'用户导出',100,5,'','','','',1,0,'F','0','0','system:user:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1005,'用户导入',100,6,'','','','',1,0,'F','0','0','system:user:import','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1006,'重置密码',100,7,'','','','',1,0,'F','0','0','system:user:resetPwd','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1007,'角色查询',101,1,'','','','',1,0,'F','0','0','system:role:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1008,'角色新增',101,2,'','','','',1,0,'F','0','0','system:role:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1009,'角色修改',101,3,'','','','',1,0,'F','0','0','system:role:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1010,'角色删除',101,4,'','','','',1,0,'F','0','0','system:role:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1011,'角色导出',101,5,'','','','',1,0,'F','0','0','system:role:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1012,'菜单查询',102,1,'','','','',1,0,'F','0','0','system:menu:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1013,'菜单新增',102,2,'','','','',1,0,'F','0','0','system:menu:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1014,'菜单修改',102,3,'','','','',1,0,'F','0','0','system:menu:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1015,'菜单删除',102,4,'','','','',1,0,'F','0','0','system:menu:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1016,'部门查询',103,1,'','','','',1,0,'F','0','0','system:dept:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1017,'部门新增',103,2,'','','','',1,0,'F','0','0','system:dept:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1018,'部门修改',103,3,'','','','',1,0,'F','0','0','system:dept:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1019,'部门删除',103,4,'','','','',1,0,'F','0','0','system:dept:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1020,'岗位查询',104,1,'','','','',1,0,'F','0','0','system:post:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1021,'岗位新增',104,2,'','','','',1,0,'F','0','0','system:post:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1022,'岗位修改',104,3,'','','','',1,0,'F','0','0','system:post:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1023,'岗位删除',104,4,'','','','',1,0,'F','0','0','system:post:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1024,'岗位导出',104,5,'','','','',1,0,'F','0','0','system:post:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1025,'字典查询',105,1,'#','','','',1,0,'F','0','0','system:dict:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1026,'字典新增',105,2,'#','','','',1,0,'F','0','0','system:dict:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1027,'字典修改',105,3,'#','','','',1,0,'F','0','0','system:dict:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1028,'字典删除',105,4,'#','','','',1,0,'F','0','0','system:dict:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1029,'字典导出',105,5,'#','','','',1,0,'F','0','0','system:dict:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1030,'参数查询',106,1,'#','','','',1,0,'F','0','0','system:config:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1031,'参数新增',106,2,'#','','','',1,0,'F','0','0','system:config:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1032,'参数修改',106,3,'#','','','',1,0,'F','0','0','system:config:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1033,'参数删除',106,4,'#','','','',1,0,'F','0','0','system:config:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1034,'参数导出',106,5,'#','','','',1,0,'F','0','0','system:config:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1035,'公告查询',107,1,'#','','','',1,0,'F','0','0','system:notice:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1036,'公告新增',107,2,'#','','','',1,0,'F','0','0','system:notice:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1037,'公告修改',107,3,'#','','','',1,0,'F','0','0','system:notice:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1038,'公告删除',107,4,'#','','','',1,0,'F','0','0','system:notice:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1039,'操作查询',500,1,'#','','','',1,0,'F','0','0','monitor:operlog:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1040,'操作删除',500,2,'#','','','',1,0,'F','0','0','monitor:operlog:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1041,'日志导出',500,3,'#','','','',1,0,'F','0','0','monitor:operlog:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1042,'登录查询',501,1,'#','','','',1,0,'F','0','0','monitor:logininfor:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1043,'登录删除',501,2,'#','','','',1,0,'F','0','0','monitor:logininfor:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1044,'日志导出',501,3,'#','','','',1,0,'F','0','0','monitor:logininfor:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1045,'账户解锁',501,4,'#','','','',1,0,'F','0','0','monitor:logininfor:unlock','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1046,'在线查询',109,1,'#','','','',1,0,'F','0','0','monitor:online:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1047,'批量强退',109,2,'#','','','',1,0,'F','0','0','monitor:online:batchLogout','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1048,'单条强退',109,3,'#','','','',1,0,'F','0','0','monitor:online:forceLogout','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1049,'任务查询',110,1,'#','','','',1,0,'F','0','0','monitor:job:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1050,'任务新增',110,2,'#','','','',1,0,'F','0','0','monitor:job:add','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1051,'任务修改',110,3,'#','','','',1,0,'F','0','0','monitor:job:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1052,'任务删除',110,4,'#','','','',1,0,'F','0','0','monitor:job:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1053,'状态修改',110,5,'#','','','',1,0,'F','0','0','monitor:job:changeStatus','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1054,'任务导出',110,6,'#','','','',1,0,'F','0','0','monitor:job:export','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1055,'生成查询',116,1,'#','','','',1,0,'F','0','0','tool:gen:query','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1056,'生成修改',116,2,'#','','','',1,0,'F','0','0','tool:gen:edit','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1057,'生成删除',116,3,'#','','','',1,0,'F','0','0','tool:gen:remove','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1058,'导入代码',116,4,'#','','','',1,0,'F','0','0','tool:gen:import','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1059,'预览代码',116,5,'#','','','',1,0,'F','0','0','tool:gen:preview','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1060,'生成代码',116,6,'#','','','',1,0,'F','0','0','tool:gen:code','#','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2000,'基础资源管理',0,5,'brm',NULL,'','',1,0,'M','0','0','','education','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2001,'基础信息管理',2000,1,'basic',NULL,'','',1,0,'M','0','0','','tree','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2002,'学年管理',2001,1,'year','brm/year/index','','',1,0,'C','0','0','brm:year:list','date','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2003,'学期管理',2001,2,'semester','brm/semester/index','','',1,0,'C','0','0','brm:semester:list','time-range','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2004,'院系管理',2001,3,'dept','brm/dept/index','','',1,0,'C','0','0','brm:dept:list','tree','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2005,'专业管理',2001,4,'major','brm/major/index','','',1,0,'C','0','0','brm:major:list','education','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2006,'班级管理',2001,5,'clazz','brm/clazz/index','','',1,0,'C','0','0','brm:class:list','people','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2007,'校区管理',2001,6,'campus','brm/campus/index','','',1,0,'C','0','0','brm:campus:list','location','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2008,'教学楼管理',2001,7,'building','brm/building/index','','',1,0,'C','0','0','brm:building:list','component','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2009,'教室管理',2001,8,'classroom','brm/classroom/index','','',1,0,'C','0','0','brm:classroom:list','house','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2010,'教师信息管理',2000,2,'teacher-group',NULL,'','',1,0,'M','0','0','','user','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2011,'教师管理',2010,1,'teacher','brm/teacher/index','','',1,0,'C','0','0','brm:teacher:list','user','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2012,'教师任职',2010,2,'position','brm/position/index','','',1,0,'C','0','0','brm:position:list','star','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2013,'授课资格',2010,3,'qualification','brm/qualification/index','','',1,0,'C','0','0','brm:qualification:list','validCode','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2014,'教室资源管理',2000,3,'classroom-resource',NULL,'','',1,0,'M','0','0','','monitor','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2015,'教室类型',2014,1,'roomtype','brm/roomtype/index','','',1,0,'C','0','0','brm:roomtype:list','nested','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2016,'教室借用',2014,2,'borrow','brm/borrow/index','','',1,0,'C','0','0','brm:borrow:list','form','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2017,'多媒体设备',2014,3,'equip','brm/equip/index','','',1,0,'C','0','0','brm:equip:list','monitor','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2018,'设备维护',2014,4,'maintenance','brm/maintenance/index','','',1,0,'C','0','0','brm:maintenance:list','tool','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2019,'学年查询',2002,1,'','','','',1,0,'F','0','0','brm:year:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2020,'学年新增',2002,2,'','','','',1,0,'F','0','0','brm:year:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2021,'学年修改',2002,3,'','','','',1,0,'F','0','0','brm:year:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2022,'学年删除',2002,4,'','','','',1,0,'F','0','0','brm:year:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2023,'学年导出',2002,5,'','','','',1,0,'F','0','0','brm:year:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2024,'学期查询',2003,1,'','','','',1,0,'F','0','0','brm:semester:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2025,'学期新增',2003,2,'','','','',1,0,'F','0','0','brm:semester:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2026,'学期修改',2003,3,'','','','',1,0,'F','0','0','brm:semester:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2027,'学期删除',2003,4,'','','','',1,0,'F','0','0','brm:semester:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2028,'学期导出',2003,5,'','','','',1,0,'F','0','0','brm:semester:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2029,'院系查询',2004,1,'','','','',1,0,'F','0','0','brm:dept:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2030,'院系新增',2004,2,'','','','',1,0,'F','0','0','brm:dept:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2031,'院系修改',2004,3,'','','','',1,0,'F','0','0','brm:dept:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2032,'院系删除',2004,4,'','','','',1,0,'F','0','0','brm:dept:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2033,'院系导出',2004,5,'','','','',1,0,'F','0','0','brm:dept:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2034,'专业查询',2005,1,'','','','',1,0,'F','0','0','brm:major:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2035,'专业新增',2005,2,'','','','',1,0,'F','0','0','brm:major:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2036,'专业修改',2005,3,'','','','',1,0,'F','0','0','brm:major:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2037,'专业删除',2005,4,'','','','',1,0,'F','0','0','brm:major:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2038,'专业导出',2005,5,'','','','',1,0,'F','0','0','brm:major:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2039,'班级查询',2006,1,'','','','',1,0,'F','0','0','brm:class:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2040,'班级新增',2006,2,'','','','',1,0,'F','0','0','brm:class:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2041,'班级修改',2006,3,'','','','',1,0,'F','0','0','brm:class:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2042,'班级删除',2006,4,'','','','',1,0,'F','0','0','brm:class:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2043,'班级导出',2006,5,'','','','',1,0,'F','0','0','brm:class:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2044,'校区查询',2007,1,'','','','',1,0,'F','0','0','brm:campus:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2045,'校区新增',2007,2,'','','','',1,0,'F','0','0','brm:campus:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2046,'校区修改',2007,3,'','','','',1,0,'F','0','0','brm:campus:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2047,'校区删除',2007,4,'','','','',1,0,'F','0','0','brm:campus:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2048,'校区导出',2007,5,'','','','',1,0,'F','0','0','brm:campus:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2049,'教学楼查询',2008,1,'','','','',1,0,'F','0','0','brm:building:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2050,'教学楼新增',2008,2,'','','','',1,0,'F','0','0','brm:building:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2051,'教学楼修改',2008,3,'','','','',1,0,'F','0','0','brm:building:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2052,'教学楼删除',2008,4,'','','','',1,0,'F','0','0','brm:building:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2053,'教学楼导出',2008,5,'','','','',1,0,'F','0','0','brm:building:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2054,'教室查询',2009,1,'','','','',1,0,'F','0','0','brm:classroom:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2055,'教室新增',2009,2,'','','','',1,0,'F','0','0','brm:classroom:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2056,'教室修改',2009,3,'','','','',1,0,'F','0','0','brm:classroom:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2057,'教室删除',2009,4,'','','','',1,0,'F','0','0','brm:classroom:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2058,'教室导出',2009,5,'','','','',1,0,'F','0','0','brm:classroom:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2059,'教师查询',2011,1,'','','','',1,0,'F','0','0','brm:teacher:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2060,'教师新增',2011,2,'','','','',1,0,'F','0','0','brm:teacher:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2061,'教师修改',2011,3,'','','','',1,0,'F','0','0','brm:teacher:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2062,'教师删除',2011,4,'','','','',1,0,'F','0','0','brm:teacher:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2063,'教师导出',2011,5,'','','','',1,0,'F','0','0','brm:teacher:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2064,'任职查询',2012,1,'','','','',1,0,'F','0','0','brm:position:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2065,'任职新增',2012,2,'','','','',1,0,'F','0','0','brm:position:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2066,'任职修改',2012,3,'','','','',1,0,'F','0','0','brm:position:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2067,'任职删除',2012,4,'','','','',1,0,'F','0','0','brm:position:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2068,'任职导出',2012,5,'','','','',1,0,'F','0','0','brm:position:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2069,'资格查询',2013,1,'','','','',1,0,'F','0','0','brm:qualification:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2070,'资格新增',2013,2,'','','','',1,0,'F','0','0','brm:qualification:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2071,'资格修改',2013,3,'','','','',1,0,'F','0','0','brm:qualification:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2072,'资格删除',2013,4,'','','','',1,0,'F','0','0','brm:qualification:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2073,'资格导出',2013,5,'','','','',1,0,'F','0','0','brm:qualification:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2074,'类型查询',2015,1,'','','','',1,0,'F','0','0','brm:roomtype:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2075,'类型新增',2015,2,'','','','',1,0,'F','0','0','brm:roomtype:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2076,'类型修改',2015,3,'','','','',1,0,'F','0','0','brm:roomtype:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2077,'类型删除',2015,4,'','','','',1,0,'F','0','0','brm:roomtype:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2078,'类型导出',2015,5,'','','','',1,0,'F','0','0','brm:roomtype:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2079,'借用查询',2016,1,'','','','',1,0,'F','0','0','brm:borrow:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2080,'借用新增',2016,2,'','','','',1,0,'F','0','0','brm:borrow:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2081,'借用修改',2016,3,'','','','',1,0,'F','0','0','brm:borrow:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2082,'借用删除',2016,4,'','','','',1,0,'F','0','0','brm:borrow:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2083,'借用导出',2016,5,'','','','',1,0,'F','0','0','brm:borrow:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2084,'设备查询',2017,1,'','','','',1,0,'F','0','0','brm:equip:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2085,'设备新增',2017,2,'','','','',1,0,'F','0','0','brm:equip:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2086,'设备修改',2017,3,'','','','',1,0,'F','0','0','brm:equip:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2087,'设备删除',2017,4,'','','','',1,0,'F','0','0','brm:equip:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2088,'设备导出',2017,5,'','','','',1,0,'F','0','0','brm:equip:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2089,'维护查询',2018,1,'','','','',1,0,'F','0','0','brm:maintenance:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2090,'维护新增',2018,2,'','','','',1,0,'F','0','0','brm:maintenance:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2091,'维护修改',2018,3,'','','','',1,0,'F','0','0','brm:maintenance:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2092,'维护删除',2018,4,'','','','',1,0,'F','0','0','brm:maintenance:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2093,'维护导出',2018,5,'','','','',1,0,'F','0','0','brm:maintenance:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2100,'培养过程管理',0,6,'tpm',NULL,'','',1,0,'M','0','0','','guide','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2101,'培养方案管理',2100,1,'plan-group',NULL,'','',1,0,'M','0','0','','education','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2102,'培养方案',2101,1,'plan','tpm/plan/index','','',1,0,'C','0','0','tpm:plan:list','documentation','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2103,'课程库',2101,2,'courseLib','tpm/courseLib/index','','',1,0,'C','0','0','tpm:course:list','list','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2104,'学分结构',2101,3,'creditStruct','tpm/creditStruct/index','','',1,0,'C','0','0','tpm:credit:list','chart','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2105,'开课与排课管理',2100,2,'schedule-group',NULL,'','',1,0,'M','0','0','','date-range','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2106,'开课计划',2105,1,'offering','tpm/offering/index','','',1,0,'C','0','0','tpm:offering:list','tab','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2107,'排课管理',2105,2,'schedule','tpm/schedule/index','','',1,0,'C','0','0','tpm:schedule:list','time','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2108,'调停课管理',2105,3,'adjust','tpm/adjust/index','','',1,0,'C','0','0','tpm:adjust:list','switch','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2109,'选课管理',2100,3,'selection-group',NULL,'','',1,0,'M','0','0','','edit','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2110,'选课轮次',2109,1,'round','tpm/round/index','','',1,0,'C','0','0','tpm:round:list','cascader','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2111,'选课规则',2109,2,'rule','tpm/rule/index','','',1,0,'C','0','0','tpm:rule:list','validCode','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2112,'选课名单',2109,3,'enroll','tpm/enroll/index','','',1,0,'C','0','0','tpm:enroll:list','peoples','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2113,'方案查询',2102,1,'','','','',1,0,'F','0','0','tpm:plan:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2114,'方案新增',2102,2,'','','','',1,0,'F','0','0','tpm:plan:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2115,'方案修改',2102,3,'','','','',1,0,'F','0','0','tpm:plan:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2116,'方案删除',2102,4,'','','','',1,0,'F','0','0','tpm:plan:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2117,'方案导出',2102,5,'','','','',1,0,'F','0','0','tpm:plan:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2118,'课程查询',2103,1,'','','','',1,0,'F','0','0','tpm:course:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2119,'课程新增',2103,2,'','','','',1,0,'F','0','0','tpm:course:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2120,'课程修改',2103,3,'','','','',1,0,'F','0','0','tpm:course:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2121,'课程删除',2103,4,'','','','',1,0,'F','0','0','tpm:course:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2122,'课程导出',2103,5,'','','','',1,0,'F','0','0','tpm:course:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2123,'学分查询',2104,1,'','','','',1,0,'F','0','0','tpm:credit:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2124,'学分新增',2104,2,'','','','',1,0,'F','0','0','tpm:credit:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2125,'学分修改',2104,3,'','','','',1,0,'F','0','0','tpm:credit:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2126,'学分删除',2104,4,'','','','',1,0,'F','0','0','tpm:credit:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2127,'学分导出',2104,5,'','','','',1,0,'F','0','0','tpm:credit:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2128,'开课查询',2106,1,'','','','',1,0,'F','0','0','tpm:offering:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2129,'开课新增',2106,2,'','','','',1,0,'F','0','0','tpm:offering:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2130,'开课修改',2106,3,'','','','',1,0,'F','0','0','tpm:offering:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2131,'开课删除',2106,4,'','','','',1,0,'F','0','0','tpm:offering:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2132,'开课导出',2106,5,'','','','',1,0,'F','0','0','tpm:offering:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2133,'排课查询',2107,1,'','','','',1,0,'F','0','0','tpm:schedule:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2134,'排课新增',2107,2,'','','','',1,0,'F','0','0','tpm:schedule:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2135,'排课修改',2107,3,'','','','',1,0,'F','0','0','tpm:schedule:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2136,'排课删除',2107,4,'','','','',1,0,'F','0','0','tpm:schedule:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2137,'排课导出',2107,5,'','','','',1,0,'F','0','0','tpm:schedule:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2138,'调整查询',2108,1,'','','','',1,0,'F','0','0','tpm:adjust:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2139,'调整新增',2108,2,'','','','',1,0,'F','0','0','tpm:adjust:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2140,'调整修改',2108,3,'','','','',1,0,'F','0','0','tpm:adjust:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2141,'调整删除',2108,4,'','','','',1,0,'F','0','0','tpm:adjust:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2142,'调整导出',2108,5,'','','','',1,0,'F','0','0','tpm:adjust:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2143,'轮次查询',2110,1,'','','','',1,0,'F','0','0','tpm:round:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2144,'轮次新增',2110,2,'','','','',1,0,'F','0','0','tpm:round:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2145,'轮次修改',2110,3,'','','','',1,0,'F','0','0','tpm:round:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2146,'轮次删除',2110,4,'','','','',1,0,'F','0','0','tpm:round:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2147,'轮次导出',2110,5,'','','','',1,0,'F','0','0','tpm:round:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2148,'规则查询',2111,1,'','','','',1,0,'F','0','0','tpm:rule:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2149,'规则新增',2111,2,'','','','',1,0,'F','0','0','tpm:rule:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2150,'规则修改',2111,3,'','','','',1,0,'F','0','0','tpm:rule:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2151,'规则删除',2111,4,'','','','',1,0,'F','0','0','tpm:rule:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2152,'规则导出',2111,5,'','','','',1,0,'F','0','0','tpm:rule:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2153,'名单查询',2112,1,'','','','',1,0,'F','0','0','tpm:enroll:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2154,'名单新增',2112,2,'','','','',1,0,'F','0','0','tpm:enroll:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2155,'名单修改',2112,3,'','','','',1,0,'F','0','0','tpm:enroll:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2156,'名单删除',2112,4,'','','','',1,0,'F','0','0','tpm:enroll:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2157,'名单导出',2112,5,'','','','',1,0,'F','0','0','tpm:enroll:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2200,'考核与评价管理',0,7,'aem',NULL,'','',1,0,'M','0','0','','education','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2201,'考试管理',2200,1,'exam-group',NULL,'','',1,0,'M','0','0','','date','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2202,'考试安排',2201,1,'examPlan','aem/examPlan/index','','',1,0,'C','0','0','aem:examPlan:list','tab','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2203,'监考分配',2201,2,'invigilation','aem/invigilation/index','','',1,0,'C','0','0','aem:invigilation:list','user','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2204,'座位编排',2201,3,'examSeat','aem/examSeat/index','','',1,0,'C','0','0','aem:examSeat:list','table','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2205,'成绩管理',2200,2,'grade-group',NULL,'','',1,0,'M','0','0','','edit','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2206,'成绩记录',2205,1,'gradeRecord','aem/gradeRecord/index','','',1,0,'C','0','0','aem:gradeRecord:list','list','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2207,'成绩复核',2205,2,'gradeReview','aem/gradeReview/index','','',1,0,'C','0','0','aem:gradeReview:list','check','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2208,'成绩统计',2205,3,'gradeStatistics','aem/gradeStatistics/index','','',1,0,'C','0','0','aem:gradeStatistics:list','chart','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2209,'教学质量评价',2200,3,'evaluation-group',NULL,'','',1,0,'M','0','0','','star','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2210,'评教问卷',2209,1,'questionnaire','aem/questionnaire/index','','',1,0,'C','0','0','aem:questionnaire:list','form','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2211,'评教问题',2209,2,'question','aem/question/index','','',1,0,'C','0','0','aem:question:list','nested','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2212,'评教结果',2209,3,'evaluationResult','aem/evaluationResult/index','','',1,0,'C','0','0','aem:evaluationResult:list','redis','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2213,'督导听课',2209,4,'supervision','aem/supervision/index','','',1,0,'C','0','0','aem:supervision:list','eye-open','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2214,'安排查询',2202,1,'','','','',1,0,'F','0','0','aem:examPlan:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2215,'安排新增',2202,2,'','','','',1,0,'F','0','0','aem:examPlan:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2216,'安排修改',2202,3,'','','','',1,0,'F','0','0','aem:examPlan:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2217,'安排删除',2202,4,'','','','',1,0,'F','0','0','aem:examPlan:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2218,'安排导出',2202,5,'','','','',1,0,'F','0','0','aem:examPlan:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2219,'监考查询',2203,1,'','','','',1,0,'F','0','0','aem:invigilation:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2220,'监考新增',2203,2,'','','','',1,0,'F','0','0','aem:invigilation:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2221,'监考修改',2203,3,'','','','',1,0,'F','0','0','aem:invigilation:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2222,'监考删除',2203,4,'','','','',1,0,'F','0','0','aem:invigilation:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2223,'监考导出',2203,5,'','','','',1,0,'F','0','0','aem:invigilation:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2224,'座位查询',2204,1,'','','','',1,0,'F','0','0','aem:examSeat:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2225,'座位新增',2204,2,'','','','',1,0,'F','0','0','aem:examSeat:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2226,'座位修改',2204,3,'','','','',1,0,'F','0','0','aem:examSeat:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2227,'座位删除',2204,4,'','','','',1,0,'F','0','0','aem:examSeat:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2228,'座位导出',2204,5,'','','','',1,0,'F','0','0','aem:examSeat:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2229,'成绩查询',2206,1,'','','','',1,0,'F','0','0','aem:gradeRecord:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2230,'成绩新增',2206,2,'','','','',1,0,'F','0','0','aem:gradeRecord:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2231,'成绩修改',2206,3,'','','','',1,0,'F','0','0','aem:gradeRecord:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2232,'成绩删除',2206,4,'','','','',1,0,'F','0','0','aem:gradeRecord:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2233,'成绩导出',2206,5,'','','','',1,0,'F','0','0','aem:gradeRecord:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2234,'复核查询',2207,1,'','','','',1,0,'F','0','0','aem:gradeReview:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2235,'复核新增',2207,2,'','','','',1,0,'F','0','0','aem:gradeReview:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2236,'复核修改',2207,3,'','','','',1,0,'F','0','0','aem:gradeReview:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2237,'复核删除',2207,4,'','','','',1,0,'F','0','0','aem:gradeReview:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2238,'复核导出',2207,5,'','','','',1,0,'F','0','0','aem:gradeReview:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2239,'统计查询',2208,1,'','','','',1,0,'F','0','0','aem:gradeStatistics:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2240,'问卷查询',2210,1,'','','','',1,0,'F','0','0','aem:questionnaire:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2241,'问卷新增',2210,2,'','','','',1,0,'F','0','0','aem:questionnaire:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2242,'问卷修改',2210,3,'','','','',1,0,'F','0','0','aem:questionnaire:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2243,'问卷删除',2210,4,'','','','',1,0,'F','0','0','aem:questionnaire:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2244,'问卷导出',2210,5,'','','','',1,0,'F','0','0','aem:questionnaire:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2245,'问题查询',2211,1,'','','','',1,0,'F','0','0','aem:question:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2246,'问题新增',2211,2,'','','','',1,0,'F','0','0','aem:question:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2247,'问题修改',2211,3,'','','','',1,0,'F','0','0','aem:question:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2248,'问题删除',2211,4,'','','','',1,0,'F','0','0','aem:question:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2249,'问题导出',2211,5,'','','','',1,0,'F','0','0','aem:question:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2250,'结果查询',2212,1,'','','','',1,0,'F','0','0','aem:evaluationResult:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2251,'结果导出',2212,2,'','','','',1,0,'F','0','0','aem:evaluationResult:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2252,'听课查询',2213,1,'','','','',1,0,'F','0','0','aem:supervision:query','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2253,'听课新增',2213,2,'','','','',1,0,'F','0','0','aem:supervision:add','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2254,'听课修改',2213,3,'','','','',1,0,'F','0','0','aem:supervision:edit','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2255,'听课删除',2213,4,'','','','',1,0,'F','0','0','aem:supervision:remove','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2256,'听课导出',2213,5,'','','','',1,0,'F','0','0','aem:supervision:export','#','admin','2026-12-17 22:22:54','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2300,'学籍与学位管理',0,8,'sam',NULL,'','',1,0,'M','0','0','','guide','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2301,'学籍管理',2300,1,'student-group',NULL,'','',1,0,'M','0','0','','people','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2302,'学生学籍',2301,1,'student','sam/student/index','','',1,0,'C','0','0','sam:student:list','list','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2303,'学籍异动',2301,2,'statusChange','sam/statusChange/index','','',1,0,'C','0','0','sam:statusChange:list','switch','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2304,'学籍预警',2301,3,'warning','sam/warning/index','','',1,0,'C','0','0','sam:warning:list','warning','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2305,'毕业与学位管理',2300,2,'graduation-group',NULL,'','',1,0,'M','0','0','','education','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2306,'毕业审核',2305,1,'graduationReview','sam/graduationReview/index','','',1,0,'C','0','0','sam:graduationReview:list','check','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2307,'学位审核',2305,2,'degreeReview','sam/degreeReview/index','','',1,0,'C','0','0','sam:degreeReview:list','star','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2308,'证书管理',2305,3,'certificate','sam/certificate/index','','',1,0,'C','0','0','sam:certificate:list','documentation','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2309,'离校手续',2305,4,'graduationProcedure','sam/graduationProcedure/index','','',1,0,'C','0','0','sam:graduationProcedure:list','exit-full','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2310,'学籍查询',2302,1,'','','','',1,0,'F','0','0','sam:student:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2311,'学籍新增',2302,2,'','','','',1,0,'F','0','0','sam:student:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2312,'学籍修改',2302,3,'','','','',1,0,'F','0','0','sam:student:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2313,'学籍删除',2302,4,'','','','',1,0,'F','0','0','sam:student:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2314,'学籍导出',2302,5,'','','','',1,0,'F','0','0','sam:student:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2315,'异动查询',2303,1,'','','','',1,0,'F','0','0','sam:statusChange:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2316,'异动新增',2303,2,'','','','',1,0,'F','0','0','sam:statusChange:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2317,'异动修改',2303,3,'','','','',1,0,'F','0','0','sam:statusChange:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2318,'异动删除',2303,4,'','','','',1,0,'F','0','0','sam:statusChange:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2319,'异动导出',2303,5,'','','','',1,0,'F','0','0','sam:statusChange:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2320,'预警查询',2304,1,'','','','',1,0,'F','0','0','sam:warning:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2321,'预警新增',2304,2,'','','','',1,0,'F','0','0','sam:warning:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2322,'预警修改',2304,3,'','','','',1,0,'F','0','0','sam:warning:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2323,'预警删除',2304,4,'','','','',1,0,'F','0','0','sam:warning:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2324,'预警导出',2304,5,'','','','',1,0,'F','0','0','sam:warning:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2325,'毕业查询',2306,1,'','','','',1,0,'F','0','0','sam:graduationReview:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2326,'毕业新增',2306,2,'','','','',1,0,'F','0','0','sam:graduationReview:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2327,'毕业修改',2306,3,'','','','',1,0,'F','0','0','sam:graduationReview:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2328,'毕业删除',2306,4,'','','','',1,0,'F','0','0','sam:graduationReview:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2329,'毕业导出',2306,5,'','','','',1,0,'F','0','0','sam:graduationReview:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2330,'学位查询',2307,1,'','','','',1,0,'F','0','0','sam:degreeReview:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2331,'学位新增',2307,2,'','','','',1,0,'F','0','0','sam:degreeReview:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2332,'学位修改',2307,3,'','','','',1,0,'F','0','0','sam:degreeReview:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2333,'学位删除',2307,4,'','','','',1,0,'F','0','0','sam:degreeReview:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2334,'学位导出',2307,5,'','','','',1,0,'F','0','0','sam:degreeReview:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2335,'证书查询',2308,1,'','','','',1,0,'F','0','0','sam:certificate:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2336,'证书新增',2308,2,'','','','',1,0,'F','0','0','sam:certificate:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2337,'证书修改',2308,3,'','','','',1,0,'F','0','0','sam:certificate:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2338,'证书删除',2308,4,'','','','',1,0,'F','0','0','sam:certificate:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2339,'证书导出',2308,5,'','','','',1,0,'F','0','0','sam:certificate:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2340,'手续查询',2309,1,'','','','',1,0,'F','0','0','sam:graduationProcedure:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2341,'手续新增',2309,2,'','','','',1,0,'F','0','0','sam:graduationProcedure:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2342,'手续修改',2309,3,'','','','',1,0,'F','0','0','sam:graduationProcedure:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2343,'手续删除',2309,4,'','','','',1,0,'F','0','0','sam:graduationProcedure:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2344,'手续导出',2309,5,'','','','',1,0,'F','0','0','sam:graduationProcedure:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2352,'预警规则配置',2301,4,'warningRule','sam/warningRule/index','','',1,0,'C','0','0','sam:warningRule:list','rule','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2353,'规则查询',2352,1,'','','','',1,0,'F','0','0','sam:warningRule:query','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2354,'规则新增',2352,2,'','','','',1,0,'F','0','0','sam:warningRule:add','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2355,'规则修改',2352,3,'','','','',1,0,'F','0','0','sam:warningRule:edit','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2356,'规则删除',2352,4,'','','','',1,0,'F','0','0','sam:warningRule:remove','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2357,'规则导出',2352,5,'','','','',1,0,'F','0','0','sam:warningRule:export','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2400,'数据对接与共享',0,9,'dis',NULL,'','',1,0,'M','0','0','','link','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2401,'外部系统管理',2400,1,'system','dis/system/index','','',1,0,'C','0','0','dis:system:list','server','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2402,'接口配置管理',2400,2,'interface','dis/interface/index','','',1,0,'C','0','0','dis:interface:list','api','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2403,'数据交换日志',2400,3,'exchangeLog','dis/exchangeLog/index','','',1,0,'C','0','0','dis:exchangeLog:list','log','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2404,'数据同步任务',2400,4,'syncTask','dis/syncTask/index','','',1,0,'C','0','0','dis:syncTask:list','job','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2405,'系统查询',2401,1,'','','','',1,0,'F','0','0','dis:system:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2406,'系统新增',2401,2,'','','','',1,0,'F','0','0','dis:system:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2407,'系统修改',2401,3,'','','','',1,0,'F','0','0','dis:system:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2408,'系统删除',2401,4,'','','','',1,0,'F','0','0','dis:system:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2409,'系统导出',2401,5,'','','','',1,0,'F','0','0','dis:system:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2410,'接口查询',2402,1,'','','','',1,0,'F','0','0','dis:interface:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2411,'接口新增',2402,2,'','','','',1,0,'F','0','0','dis:interface:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2412,'接口修改',2402,3,'','','','',1,0,'F','0','0','dis:interface:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2413,'接口删除',2402,4,'','','','',1,0,'F','0','0','dis:interface:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2414,'接口导出',2402,5,'','','','',1,0,'F','0','0','dis:interface:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2415,'日志查询',2403,1,'','','','',1,0,'F','0','0','dis:exchangeLog:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2416,'日志删除',2403,2,'','','','',1,0,'F','0','0','dis:exchangeLog:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2417,'日志导出',2403,3,'','','','',1,0,'F','0','0','dis:exchangeLog:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2418,'日志清空',2403,4,'','','','',1,0,'F','0','0','dis:exchangeLog:clean','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2419,'任务查询',2404,1,'','','','',1,0,'F','0','0','dis:syncTask:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2420,'任务新增',2404,2,'','','','',1,0,'F','0','0','dis:syncTask:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2421,'任务修改',2404,3,'','','','',1,0,'F','0','0','dis:syncTask:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2422,'任务删除',2404,4,'','','','',1,0,'F','0','0','dis:syncTask:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2423,'任务执行',2404,5,'','','','',1,0,'F','0','0','dis:syncTask:execute','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2430,'字段映射',2400,6,'fieldMapping','dis/fieldMapping/index','','',1,0,'C','0','0','dis:fieldMapping:list','tree','admin','2026-12-17 22:23:01','',NULL,'D1 字段映射配置');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2431,'映射查询',2430,1,'','','','',1,0,'F','0','0','dis:fieldMapping:query','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2432,'映射新增',2430,2,'','','','',1,0,'F','0','0','dis:fieldMapping:add','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2433,'映射修改',2430,3,'','','','',1,0,'F','0','0','dis:fieldMapping:edit','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2434,'映射删除',2430,4,'','','','',1,0,'F','0','0','dis:fieldMapping:remove','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2440,'任务重推',2404,6,'','','','',1,0,'F','0','0','dis:syncTask:repush','#','admin','2026-12-17 22:23:02','',NULL,'D2 人工重推补偿同步');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2500,'师生互动门户',0,7,'portal',NULL,'','',1,0,'M','0','0','','dashboard','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2501,'学生服务',2500,1,'student-group',NULL,'','',1,0,'M','0','0','','user','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2502,'课表查询',2501,1,'schedule','portal/schedule/index','','',1,0,'C','0','0','portal:schedule:list','time','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2503,'成绩查询',2501,2,'grade','portal/grade/index','','',1,0,'C','0','0','portal:grade:list','documentation','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2504,'选课中心',2501,3,'selection','portal/selection/index','','',1,0,'C','0','0','portal:selection:list','edit','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2505,'考试安排',2501,4,'exam','portal/exam/index','','',1,0,'C','0','0','portal:exam:list','date-range','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2506,'评教入口',2501,5,'evaluation','portal/evaluation/index','','',1,0,'C','0','0','portal:evaluation:list','star','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2507,'学籍服务',2501,6,'status','portal/studentStatus/index','','',1,0,'C','0','0','portal:status:list','form','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2508,'教务通知',2501,7,'notice','portal/notice/index','','',1,0,'C','0','0','portal:notice:list','message','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2509,'教师服务',2500,2,'teacher-group',NULL,'','',1,0,'M','0','0','','peoples','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2510,'个人课表',2509,1,'teacherSchedule','portal/teacherSchedule/index','','',1,0,'C','0','0','portal:teacherSchedule:list','time','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2511,'成绩录入',2509,2,'gradeEntry','portal/gradeEntry/index','','',1,0,'C','0','0','portal:gradeEntry:list','edit','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2512,'教学任务查询',2509,3,'teachingTask','portal/teachingTask/index','','',1,0,'C','0','0','portal:teachingTask:list','list','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2513,'监考安排',2509,4,'invigilation','portal/invigilation/index','','',1,0,'C','0','0','portal:invigilation:list','cascader','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2514,'评教结果查询',2509,5,'evalResult','portal/evalResult/index','','',1,0,'C','0','0','portal:evalResult:list','chart','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2515,'调停课申请',2509,6,'adjustment','portal/adjustment/index','','',1,0,'C','0','0','portal:adjustment:list','switch','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2516,'通知管理',2500,3,'notice-mgmt','portal/noticeManage/index','','',1,0,'C','0','0','portal:noticeManage:list','tree-table','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2517,'课表查询',2502,1,'','','','',1,0,'F','0','0','portal:schedule:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2518,'成绩查询',2503,1,'','','','',1,0,'F','0','0','portal:grade:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2519,'选课查询',2504,1,'','','','',1,0,'F','0','0','portal:selection:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2520,'选课操作',2504,2,'','','','',1,0,'F','0','0','portal:selection:enroll','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2521,'考试查询',2505,1,'','','','',1,0,'F','0','0','portal:exam:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2522,'评教查询',2506,1,'','','','',1,0,'F','0','0','portal:evaluation:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2523,'提交评教',2506,2,'','','','',1,0,'F','0','0','portal:evaluation:submit','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2524,'学籍查询',2507,1,'','','','',1,0,'F','0','0','portal:status:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2525,'异动申请',2507,2,'','','','',1,0,'F','0','0','portal:status:change','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2526,'通知查看',2508,1,'','','','',1,0,'F','0','0','portal:notice:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2527,'课表查询',2510,1,'','','','',1,0,'F','0','0','portal:teacherSchedule:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2528,'成绩查询',2511,1,'','','','',1,0,'F','0','0','portal:gradeEntry:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2529,'成绩录入',2511,2,'','','','',1,0,'F','0','0','portal:gradeEntry:add','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2530,'成绩修改',2511,3,'','','','',1,0,'F','0','0','portal:gradeEntry:edit','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2531,'任务查询',2512,1,'','','','',1,0,'F','0','0','portal:teachingTask:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2532,'监考查询',2513,1,'','','','',1,0,'F','0','0','portal:invigilation:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2533,'结果查询',2514,1,'','','','',1,0,'F','0','0','portal:evalResult:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2534,'申请查询',2515,1,'','','','',1,0,'F','0','0','portal:adjustment:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2535,'提交申请',2515,2,'','','','',1,0,'F','0','0','portal:adjustment:add','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2536,'通知查询',2516,1,'','','','',1,0,'F','0','0','portal:noticeManage:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2537,'通知新增',2516,2,'','','','',1,0,'F','0','0','portal:noticeManage:add','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2538,'通知修改',2516,3,'','','','',1,0,'F','0','0','portal:noticeManage:edit','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2539,'通知删除',2516,4,'','','','',1,0,'F','0','0','portal:noticeManage:remove','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2540,'通知导出',2516,5,'','','','',1,0,'F','0','0','portal:noticeManage:export','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2541,'学业预警',2501,5,'warning','portal/warning/index','','',1,0,'C','0','0','portal:warning:list','warning','admin','2026-12-17 22:23:00','',NULL,'移动端学业预警菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2542,'预警查询',2541,1,'','','','',1,0,'F','0','0','portal:warning:query','#','admin','2026-12-17 22:23:00','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2543,'毕业预审',2501,8,'graduation','portal/graduation/index','','',1,0,'C','0','0','portal:graduation:list','checkbox','admin','2026-12-17 22:23:02','',NULL,'S4 学生自助毕业预审');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2544,'预审查询',2543,1,'','','','',1,0,'F','0','0','portal:graduation:query','#','admin','2026-12-17 22:23:02','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2545,'我的凭证',2501,9,'myCredential','','','',1,0,'C','0','0','portal:credential:list','print','admin','2026-12-17 22:23:04','',NULL,'P4 门户打印与电子凭证');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2546,'凭证发放',2545,1,'','','','',1,0,'F','0','0','portal:credential:issue','#','admin','2026-12-17 22:23:04','',NULL,'自助发放电子凭证');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2550,'学生账号管理',1,10,'student','system/student/index','','',1,0,'C','0','0','system:student:list','student','admin','2026-12-17 22:22:56','',NULL,'学生账号管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2551,'学生查询',2550,1,'','','','',1,0,'F','0','0','system:student:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2552,'学生新增',2550,2,'','','','',1,0,'F','0','0','system:student:add','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2553,'学生修改',2550,3,'','','','',1,0,'F','0','0','system:student:edit','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2554,'学生删除',2550,4,'','','','',1,0,'F','0','0','system:student:remove','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2555,'学生导出',2550,5,'','','','',1,0,'F','0','0','system:student:export','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2556,'学生导入',2550,6,'','','','',1,0,'F','0','0','system:student:import','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2557,'状态变更',2550,7,'','','','',1,0,'F','0','0','system:student:changeStatus','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2560,'账号同步管理',1,11,'accountSync','system/accountSync/index','','',1,0,'C','0','0','system:accountSync:list','sync','admin','2026-12-17 22:22:56','',NULL,'账号同步管理菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2561,'教师同步',2560,1,'','','','',1,0,'F','0','0','system:accountSync:teacher','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2562,'学生同步',2560,2,'','','','',1,0,'F','0','0','system:accountSync:student','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2620,'排课优化',2105,4,'scheduleOpt','tpm/scheduleOpt/index','','',1,0,'C','0','0','tpm:scheduleOpt:list','tool','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2700,'OA管理',0,8,'oa',NULL,'','',1,0,'M','0','0','','tree','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2701,'工作流程',2700,1,'workflow-group',NULL,'','',1,0,'M','0','0','','cascader','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2702,'流程定义',2701,1,'definition','oa/definition/index','','',1,0,'C','0','0','oa:definition:list','tree-table','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2703,'流程实例',2701,2,'instance','oa/instance/index','','',1,0,'C','0','0','oa:instance:list','list','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2704,'待办任务',2701,3,'task','oa/task/index','','',1,0,'C','0','0','oa:task:list','edit','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2705,'公文管理',2700,2,'document-group',NULL,'','',1,0,'M','0','0','','documentation','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2706,'公文管理',2705,1,'document','oa/document/index','','',1,0,'C','0','0','oa:document:list','form','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2707,'待办公文',2705,2,'documentTodo','oa/document/todo','','',1,0,'C','0','0','oa:document:todo','tab','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2708,'会议管理',2700,3,'meeting-group',NULL,'','',1,0,'M','0','0','','date','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2709,'会议室管理',2708,1,'meetingRoom','oa/meetingRoom/index','','',1,0,'C','0','0','oa:meetingRoom:list','tree','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2710,'会议管理',2708,2,'meeting','oa/meeting/index','','',1,0,'C','0','0','oa:meeting:list','time','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2711,'通知公告',2700,4,'notice-group',NULL,'','',1,0,'M','0','0','','message','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2712,'公告管理',2711,1,'oaNotice','oa/notice/index','','',1,0,'C','0','0','oa:notice:list','edit','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2713,'日程安排',2700,5,'oaSchedule-group',NULL,'','',1,0,'M','0','0','','calendar','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2714,'日程管理',2713,1,'oaSchedule','oa/schedule/index','','',1,0,'C','0','0','oa:schedule:list','date','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2715,'流程定义查询',2702,1,'','','','',1,0,'F','0','0','oa:definition:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2716,'流程定义新增',2702,2,'','','','',1,0,'F','0','0','oa:definition:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2717,'流程定义修改',2702,3,'','','','',1,0,'F','0','0','oa:definition:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2718,'流程定义删除',2702,4,'','','','',1,0,'F','0','0','oa:definition:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2719,'流程定义部署',2702,5,'','','','',1,0,'F','0','0','oa:definition:deploy','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2720,'流程实例查询',2703,1,'','','','',1,0,'F','0','0','oa:instance:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2721,'待办任务查询',2704,1,'','','','',1,0,'F','0','0','oa:task:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2722,'待办任务审批',2704,2,'','','','',1,0,'F','0','0','oa:task:approve','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2723,'公文查询',2706,1,'','','','',1,0,'F','0','0','oa:document:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2724,'公文新增',2706,2,'','','','',1,0,'F','0','0','oa:document:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2725,'公文修改',2706,3,'','','','',1,0,'F','0','0','oa:document:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2726,'公文删除',2706,4,'','','','',1,0,'F','0','0','oa:document:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2727,'公文导出',2706,5,'','','','',1,0,'F','0','0','oa:document:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2728,'公文提交',2706,6,'','','','',1,0,'F','0','0','oa:document:submit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2729,'待办公文查询',2707,1,'','','','',1,0,'F','0','0','oa:document:todo','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2730,'待办公文审批',2707,2,'','','','',1,0,'F','0','0','oa:document:approve','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2731,'会议室查询',2709,1,'','','','',1,0,'F','0','0','oa:meetingRoom:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2732,'会议室新增',2709,2,'','','','',1,0,'F','0','0','oa:meetingRoom:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2733,'会议室修改',2709,3,'','','','',1,0,'F','0','0','oa:meetingRoom:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2734,'会议室删除',2709,4,'','','','',1,0,'F','0','0','oa:meetingRoom:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2735,'会议室导出',2709,5,'','','','',1,0,'F','0','0','oa:meetingRoom:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2736,'会议查询',2710,1,'','','','',1,0,'F','0','0','oa:meeting:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2737,'会议新增',2710,2,'','','','',1,0,'F','0','0','oa:meeting:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2738,'会议修改',2710,3,'','','','',1,0,'F','0','0','oa:meeting:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2739,'会议删除',2710,4,'','','','',1,0,'F','0','0','oa:meeting:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2740,'会议导出',2710,5,'','','','',1,0,'F','0','0','oa:meeting:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2741,'公告查询',2712,1,'','','','',1,0,'F','0','0','oa:notice:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2742,'公告新增',2712,2,'','','','',1,0,'F','0','0','oa:notice:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2743,'公告修改',2712,3,'','','','',1,0,'F','0','0','oa:notice:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2744,'公告删除',2712,4,'','','','',1,0,'F','0','0','oa:notice:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2745,'公告导出',2712,5,'','','','',1,0,'F','0','0','oa:notice:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2746,'公告发布',2712,6,'','','','',1,0,'F','0','0','oa:notice:publish','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2747,'日程查询',2714,1,'','','','',1,0,'F','0','0','oa:schedule:query','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2748,'日程新增',2714,2,'','','','',1,0,'F','0','0','oa:schedule:add','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2749,'日程修改',2714,3,'','','','',1,0,'F','0','0','oa:schedule:edit','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2750,'日程删除',2714,4,'','','','',1,0,'F','0','0','oa:schedule:remove','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2751,'日程导出',2714,5,'','','','',1,0,'F','0','0','oa:schedule:export','#','admin','2026-12-17 22:22:55','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2760,'消息中心',0,9,'msgcenter',NULL,'','',1,0,'M','0','0','','message','admin','2026-12-17 22:23:01','',NULL,'统一消息与待办目录');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2761,'我的消息',2760,1,'message','system/msgcenter/message','','',1,0,'C','0','0','system:msg:list','email','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2762,'我的待办',2760,2,'todo','system/msgcenter/todo','','',1,0,'C','0','0','system:todo:list','form','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2763,'消息编辑',2761,1,'','','','',1,0,'F','0','0','system:msg:edit','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2764,'待办办理',2762,1,'','','','',1,0,'F','0','0','system:todo:edit','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2765,'异动审批',2100,6,'','','','',1,0,'F','0','0','sam:statusChange:approve','#','admin','2026-12-17 22:23:01','',NULL,'S5 学籍异动多级审批');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2766,'毕业自动审核',2306,6,'','','','',1,0,'F','0','0','sam:graduationReview:audit','#','admin','2026-12-17 22:23:01','',NULL,'S1 单人/批量自动审核');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2767,'学位自动审核',2307,6,'','','','',1,0,'F','0','0','sam:degreeReview:audit','#','admin','2026-12-17 22:23:01','',NULL,'S1 单人/批量自动审核');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2800,'门户内容管理',0,8,'portal-cms',NULL,'','',1,0,'M','0','0','','documentation','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2801,'栏目管理',2800,1,'columnManage','portal/columnManage/index','','',1,0,'C','0','0','portal:column:list','tree','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2802,'文章管理',2800,2,'articleManage','portal/articleManage/index','','',1,0,'C','0','0','portal:article:list','edit','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2803,'轮播管理',2800,3,'bannerManage','portal/bannerManage/index','','',1,0,'C','0','0','portal:banner:list','slider','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2811,'栏目查询',2801,1,'','','','',1,0,'F','0','0','portal:column:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2812,'栏目新增',2801,2,'','','','',1,0,'F','0','0','portal:column:add','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2813,'栏目修改',2801,3,'','','','',1,0,'F','0','0','portal:column:edit','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2814,'栏目删除',2801,4,'','','','',1,0,'F','0','0','portal:column:remove','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2821,'文章查询',2802,1,'','','','',1,0,'F','0','0','portal:article:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2822,'文章新增',2802,2,'','','','',1,0,'F','0','0','portal:article:add','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2823,'文章修改',2802,3,'','','','',1,0,'F','0','0','portal:article:edit','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2824,'文章删除',2802,4,'','','','',1,0,'F','0','0','portal:article:remove','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2825,'文章发布',2802,5,'','','','',1,0,'F','0','0','portal:article:publish','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2826,'文章审核',2802,6,'','','','',1,0,'F','0','0','portal:article:review','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2831,'轮播查询',2803,1,'','','','',1,0,'F','0','0','portal:banner:query','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2832,'轮播新增',2803,2,'','','','',1,0,'F','0','0','portal:banner:add','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2833,'轮播修改',2803,3,'','','','',1,0,'F','0','0','portal:banner:edit','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2834,'轮播删除',2803,4,'','','','',1,0,'F','0','0','portal:banner:remove','#','admin','2026-12-17 22:22:56','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2900,'GPA算法',2200,4,'gpa-group',NULL,'','',1,0,'M','0','0','','example','admin','2026-12-17 22:22:57','',NULL,'GPA算法目录');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2901,'GPA算法配置',2900,1,'gpaConfig','aem/gpaConfig/index','','',1,0,'C','0','0','aem:gpaConfig:list','edit','admin','2026-12-17 22:22:57','',NULL,'GPA算法配置菜单');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2902,'GPA配置查询',2901,1,'','','','',1,0,'F','0','0','aem:gpaConfig:query','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2903,'GPA配置新增',2901,2,'','','','',1,0,'F','0','0','aem:gpaConfig:add','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2904,'GPA配置修改',2901,3,'','','','',1,0,'F','0','0','aem:gpaConfig:edit','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2905,'GPA配置删除',2901,4,'','','','',1,0,'F','0','0','aem:gpaConfig:remove','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2906,'GPA配置导出',2901,5,'','','','',1,0,'F','0','0','aem:gpaConfig:export','#','admin','2026-12-17 22:22:57','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2920,'成绩权重配置',2205,5,'gradeWeight','aem/gradeWeight/index','','',1,0,'C','0','0','aem:gradeWeight:list','slider','admin','2026-12-17 22:23:01','',NULL,'成绩权重配置菜单（A4）');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2921,'权重查询',2920,1,'','','','',1,0,'F','0','0','aem:gradeWeight:query','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2922,'权重新增',2920,2,'','','','',1,0,'F','0','0','aem:gradeWeight:add','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2923,'权重修改',2920,3,'','','','',1,0,'F','0','0','aem:gradeWeight:edit','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2924,'权重删除',2920,4,'','','','',1,0,'F','0','0','aem:gradeWeight:remove','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2925,'权重导出',2920,5,'','','','',1,0,'F','0','0','aem:gradeWeight:export','#','admin','2026-12-17 22:23:01','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2950,'成绩提交',2206,6,'','','','',1,0,'F','0','0','aem:gradeRecord:submit','#','admin','2026-12-17 22:23:03','',NULL,'A5 教师提交成绩');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2951,'成绩审核锁定',2206,7,'','','','',1,0,'F','0','0','aem:gradeRecord:audit','#','admin','2026-12-17 22:23:03','',NULL,'A5 教研室审核并锁定');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2952,'成绩解锁',2206,8,'','','','',1,0,'F','0','0','aem:gradeRecord:unlock','#','admin','2026-12-17 22:23:03','',NULL,'A5 解锁回退至驳回');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2953,'自动编排',2202,6,'','','','',1,0,'F','0','0','aem:examPlan:arrange','#','admin','2026-12-17 22:23:03','',NULL,'A1 考试自动编排');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2960,'学位条件配置',2305,9,'degreeConfig','sam/degreeConfig/index','','',1,0,'C','0','0','sam:degreeConfig:list','setting','admin','2026-12-17 22:23:03','',NULL,'S3 学位审核条件配置化');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2961,'配置查询',2960,1,'','','','',1,0,'F','0','0','sam:degreeConfig:query','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2962,'配置新增',2960,2,'','','','',1,0,'F','0','0','sam:degreeConfig:add','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2963,'配置修改',2960,3,'','','','',1,0,'F','0','0','sam:degreeConfig:edit','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2964,'配置删除',2960,4,'','','','',1,0,'F','0','0','sam:degreeConfig:remove','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2970,'评教统计',2209,5,'evaluationStat','aem/evaluationStat/index','','',1,0,'C','0','0','aem:evaluationStat:list','chart','admin','2026-12-17 22:23:03','',NULL,'A6 评教多维统计与反馈分析');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2971,'统计查询',2970,1,'','','','',1,0,'F','0','0','aem:evaluationStat:query','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2972,'资源利用分析',2001,9,'resourceStat','brm/resourceStat/index','','',1,0,'C','0','0','brm:resourceStat:list','tree-table','admin','2026-12-17 22:23:03','',NULL,'B2 教室利用率/设备维保/教师工作量');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2973,'分析查询',2972,1,'','','','',1,0,'F','0','0','brm:resourceStat:query','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2980,'提交审批',2016,6,'','','','',1,0,'F','0','0','brm:borrow:submit','#','admin','2026-12-17 22:23:03','',NULL,'B1 提交进入两级审批流程');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2981,'借用审批',2016,7,'','','','',1,0,'F','0','0','brm:borrow:approve','#','admin','2026-12-17 22:23:03','',NULL,'B1 院系/教务处两级审批');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2982,'教室借用申请',2509,7,'borrow','portal/borrow/index','','',1,0,'C','0','0','portal:borrow:list','office-building','admin','2026-12-17 22:23:03','',NULL,'B1 门户教师教室借用申请入口');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2983,'提交借用申请',2982,1,'','','','',1,0,'F','0','0','portal:borrow:add','#','admin','2026-12-17 22:23:03','',NULL,'B1 门户提交借用申请并启动流程');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2990,'教师导入',2011,6,'','','','',1,0,'F','0','0','brm:teacher:import','#','admin','2026-12-17 22:23:03','',NULL,'P7 教师 Excel 导入');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2991,'教室导入',2009,6,'','','','',1,0,'F','0','0','brm:classroom:import','#','admin','2026-12-17 22:23:03','',NULL,'P7 教室 Excel 导入');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2992,'学籍导入',2302,6,'','','','',1,0,'F','0','0','sam:student:import','#','admin','2026-12-17 22:23:03','',NULL,'P7 学籍 Excel 导入');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3000,'方案导入',2102,6,'','','','',1,0,'F','0','0','tpm:plan:import','#','admin','2026-12-17 22:23:03','',NULL,'P7 培养方案Excel导入');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3010,'学期注册',2301,4,'registration','sam/registration/index','','',1,0,'C','0','0','sam:registration:list','form','admin','2026-12-17 22:23:03','',NULL,'S8 学期注册与报到管理');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3011,'注册查询',3010,1,'','','','',1,0,'F','0','0','sam:registration:query','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3012,'报到初始化',3010,2,'','','','',1,0,'F','0','0','sam:registration:init','#','admin','2026-12-17 22:23:03','',NULL,'按学期为在读学生批量生成注册记录');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3013,'注册办理',3010,3,'','','','',1,0,'F','0','0','sam:registration:register','#','admin','2026-12-17 22:23:03','',NULL,'单条/批量报到注册或标记延迟');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3014,'注册导出',3010,4,'','','','',1,0,'F','0','0','sam:registration:export','#','admin','2026-12-17 22:23:03','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3020,'生成证书',2308,6,'','','','',1,0,'F','0','0','sam:certificate:generate','#','admin','2026-12-17 22:23:04','',NULL,'S7a 批量生成证书');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3021,'证书补办',2305,5,'certReissue','sam/certReissue/index','','',1,0,'C','0','0','sam:certReissue:list','refresh','admin','2026-12-17 22:23:04','',NULL,'S7b 证书补办申请与受理');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3022,'补办查询',3021,1,'','','','',1,0,'F','0','0','sam:certReissue:query','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3023,'补办申请',3021,2,'','','','',1,0,'F','0','0','sam:certReissue:add','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3024,'补办受理',3021,3,'','','','',1,0,'F','0','0','sam:certReissue:audit','#','admin','2026-12-17 22:23:04','',NULL,'受理通过/驳回');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3025,'补办导出',3021,4,'','','','',1,0,'F','0','0','sam:certReissue:export','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3026,'补办删除',3021,5,'','','','',1,0,'F','0','0','sam:certReissue:remove','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3030,'离校环节配置',2305,6,'procedureStep','sam/procedureStep/index','','',1,0,'C','0','0','sam:procedureStep:list','tree-table','admin','2026-12-17 22:23:04','',NULL,'S7c 离校环节可配置');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3031,'环节查询',3030,1,'','','','',1,0,'F','0','0','sam:procedureStep:query','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3032,'环节新增',3030,2,'','','','',1,0,'F','0','0','sam:procedureStep:add','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3033,'环节修改',3030,3,'','','','',1,0,'F','0','0','sam:procedureStep:edit','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3034,'环节删除',3030,4,'','','','',1,0,'F','0','0','sam:procedureStep:remove','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3035,'环节导出',3030,5,'','','','',1,0,'F','0','0','sam:procedureStep:export','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3040,'手续初始化',2309,6,'','','','',1,0,'F','0','0','sam:graduationProcedure:init','#','admin','2026-12-17 22:23:04','',NULL,'S7c 为毕业生生成手续与环节明细');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3041,'环节办理',2309,7,'','','','',1,0,'F','0','0','sam:graduationProcedure:handle','#','admin','2026-12-17 22:23:04','',NULL,'S7c 人工勾选环节');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3042,'自动判定',2309,8,'','','','',1,0,'F','0','0','sam:graduationProcedure:autoCheck','#','admin','2026-12-17 22:23:04','',NULL,'S7c 按数据源自动完成');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3050,'打印模板',1,11,'printTemplate','system/printTemplate/index','','',1,0,'C','0','0','system:printTemplate:list','print','admin','2026-12-17 22:23:04','',NULL,'P4 打印凭证模板管理');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3051,'模板查询',3050,1,'','','','',1,0,'F','0','0','system:printTemplate:query','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3052,'模板新增',3050,2,'','','','',1,0,'F','0','0','system:printTemplate:add','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3053,'模板修改',3050,3,'','','','',1,0,'F','0','0','system:printTemplate:edit','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3054,'模板删除',3050,4,'','','','',1,0,'F','0','0','system:printTemplate:remove','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3055,'模板导出',3050,5,'','','','',1,0,'F','0','0','system:printTemplate:export','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3056,'电子凭证',1,12,'credential','system/credential/index','','',1,0,'C','0','0','system:credential:list','documentation','admin','2026-12-17 22:23:04','',NULL,'P4 电子凭证发放记录与验真');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3057,'凭证查询',3056,1,'','','','',1,0,'F','0','0','system:credential:query','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3058,'凭证发放',3056,2,'','','','',1,0,'F','0','0','system:credential:issue','#','admin','2026-12-17 22:23:04','',NULL,'单张/批量发放电子凭证');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3059,'凭证作废',3056,3,'','','','',1,0,'F','0','0','system:credential:revoke','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3060,'凭证导出',3056,4,'','','','',1,0,'F','0','0','system:credential:export','#','admin','2026-12-17 22:23:04','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3070,'主题分析',1,11,'subjectStat','system/subjectStat/index','','',1,0,'C','0','0','system:subjectStat:list','chart','admin','2026-12-17 22:23:05','',NULL,'P3 学生结构/成绩分析/师资分析主题看板');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3071,'分析查询',3070,1,'','','','',1,0,'F','0','0','system:subjectStat:query','#','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3072,'上报导出',3070,2,'','','','',1,0,'F','0','0','system:subjectStat:export','#','admin','2026-12-17 22:23:05','',NULL,'P3 师生数据上报Excel导出');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3080,'预警帮扶',2301,5,'warningAssist','sam/warningAssist/index','','',1,0,'C','0','0','sam:warningAssist:list','peoples','admin','2026-12-17 22:23:05','',NULL,'S6 学业预警帮扶闭环');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3081,'帮扶查询',3080,1,'','','','',1,0,'F','0','0','sam:warningAssist:query','#','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3082,'帮扶派发',3080,2,'','','','',1,0,'F','0','0','sam:warningAssist:dispatch','#','admin','2026-12-17 22:23:05','',NULL,'手动派发帮扶任务');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3083,'帮扶认领',3080,3,'','','','',1,0,'F','0','0','sam:warningAssist:claim','#','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3084,'帮扶跟踪',3080,4,'','','','',1,0,'F','0','0','sam:warningAssist:follow','#','admin','2026-12-17 22:23:05','',NULL,'登记帮扶跟踪记录');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3085,'帮扶完结',3080,5,'','','','',1,0,'F','0','0','sam:warningAssist:finish','#','admin','2026-12-17 22:23:05','',NULL,'完结/关闭帮扶任务');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3086,'帮扶删除',3080,6,'','','','',1,0,'F','0','0','sam:warningAssist:remove','#','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3087,'帮扶导出',3080,7,'','','','',1,0,'F','0','0','sam:warningAssist:export','#','admin','2026-12-17 22:23:05','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3090,'复核提交',2207,6,'','','','',1,0,'F','0','0','aem:gradeReview:submit','#','admin','2026-12-17 22:23:06','',NULL,'O1 提交进入Flowable审批流程/撤销');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3091,'复核审批',2207,7,'','','','',1,0,'F','0','0','aem:gradeReview:audit','#','admin','2026-12-17 22:23:06','',NULL,'O1 课程负责人初审/教务处终审');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3100,'待办任务协同',2704,3,'','','','',1,0,'F','0','0','oa:task:coSign','#','admin','2026-12-17 22:23:06','',NULL,'O1 加签/会签/委托发起权限');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3110,'毕业论文管理',2300,3,'thesis-group','','','',1,0,'M','0','0','','education','admin','2026-12-17 22:23:06','',NULL,'毕业论文（设计）全过程管理');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3111,'选题库管理',3110,1,'thesisTopic','sam/thesisTopic/index','','',1,0,'C','0','0','sam:thesisTopic:list','#','admin','2026-12-17 22:23:06','',NULL,'毕业论文选题库');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3112,'题目查询',3111,1,'','','','',1,0,'F','0','0','sam:thesisTopic:query','#','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3113,'题目新增',3111,2,'','','','',1,0,'F','0','0','sam:thesisTopic:add','#','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3114,'题目修改',3111,3,'','','','',1,0,'F','0','0','sam:thesisTopic:edit','#','admin','2026-12-17 22:23:06','',NULL,'含题目审核上架');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3115,'题目删除',3111,4,'','','','',1,0,'F','0','0','sam:thesisTopic:remove','#','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3116,'题目导出',3111,5,'','','','',1,0,'F','0','0','sam:thesisTopic:export','#','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3120,'论文过程管理',3110,2,'thesis','sam/thesis/index','','',1,0,'C','0','0','sam:thesis:list','#','admin','2026-12-17 22:23:06','',NULL,'开题/中期/查重/答辩/成绩归档');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3121,'论文查询',3120,1,'','','','',1,0,'F','0','0','sam:thesis:query','#','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3122,'论文登记',3120,2,'','','','',1,0,'F','0','0','sam:thesis:add','#','admin','2026-12-17 22:23:06','',NULL,'管理员代学生建立论文档案');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3123,'论文修改',3120,3,'','','','',1,0,'F','0','0','sam:thesis:edit','#','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3124,'论文删除',3120,4,'','','','',1,0,'F','0','0','sam:thesis:remove','#','admin','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3125,'论文导出',3120,5,'','','','',1,0,'F','0','0','sam:thesis:export','#','admin','2026-12-17 22:23:06','',NULL,'含抽检数据导出');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3126,'环节审核',3120,6,'','','','',1,0,'F','0','0','sam:thesis:audit','#','admin','2026-12-17 22:23:06','',NULL,'开题/中期/查重/答辩审核与成绩归档');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3127,'抽检管理',3120,7,'','','','',1,0,'F','0','0','sam:thesis:sample','#','admin','2026-12-17 22:23:06','',NULL,'送检与抽检结果回填');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3140,'毕业论文',2501,10,'thesis','portal/thesis/index','','',1,0,'C','0','0','portal:thesis:list','#','admin','2026-12-17 22:23:06','',NULL,'学生选题与过程提交、教师指导审核');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3141,'论文过程提交',3140,1,'','','','',1,0,'F','0','0','portal:thesis:submit','#','admin','2026-12-17 22:23:06','',NULL,'学生选题与材料提交');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3142,'论文指导审核',3140,2,'','','','',1,0,'F','0','0','portal:thesis:audit','#','admin','2026-12-17 22:23:06','',NULL,'指导教师环节审核');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3150,'状态数据上报',1,12,'statusReport','system/statusReport/index','','',1,0,'C','0','0','system:statusReport:list','upload','system','2026-12-17 22:23:06','',NULL,'教育部状态数据字段映射与报盘导出');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3151,'上报查询',3150,1,'','','','',1,0,'F','0','0','system:statusReport:query','#','system','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3152,'批次生成',3150,2,'','','','',1,0,'F','0','0','system:statusReport:generate','#','system','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3153,'报盘导出',3150,3,'','','','',1,0,'F','0','0','system:statusReport:export','#','system','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3154,'批次作废',3150,4,'','','','',1,0,'F','0','0','system:statusReport:remove','#','system','2026-12-17 22:23:06','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3160,'AI知识库',1,13,'aiKnowledge','system/aiKnowledge/index','','',1,0,'C','0','0','system:aiKnowledge:list','documentation','system','2026-12-17 22:23:07','',NULL,'教务政策智能问答知识库维护');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3161,'知识查询',3160,1,'','','','',1,0,'F','0','0','system:aiKnowledge:query','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3162,'知识新增',3160,2,'','','','',1,0,'F','0','0','system:aiKnowledge:add','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3163,'知识修改',3160,3,'','','','',1,0,'F','0','0','system:aiKnowledge:edit','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3164,'知识删除',3160,4,'','','','',1,0,'F','0','0','system:aiKnowledge:remove','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3165,'知识导出',3160,5,'','','','',1,0,'F','0','0','system:aiKnowledge:export','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3166,'问答自测',3160,6,'','','','',1,0,'F','0','0','system:aiKnowledge:ask','#','system','2026-12-17 22:23:07','',NULL,'管理端知识库问答自测');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3170,'AI问答分析',1,14,'aiChatStat','system/aiChatStat/index','','',1,0,'C','0','0','system:aiChat:list','chart','system','2026-12-17 22:23:07','',NULL,'AI问答留痕、命中率与来源分布分析');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3171,'记录查询',3170,1,'','','','',1,0,'F','0','0','system:aiChat:query','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3172,'记录导出',3170,2,'','','','',1,0,'F','0','0','system:aiChat:export','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3180,'AI智能问答',2501,11,'aiChat','portal/aiChat/index','','',1,0,'C','0','0','portal:ai:chat','message','system','2026-12-17 22:23:07','',NULL,'教务政策智能问答');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3181,'提问',3180,1,'','','','',1,0,'F','0','0','portal:ai:ask','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3182,'AI选课推荐',2501,12,'aiRecommend','portal/aiRecommend/index','','',1,0,'C','0','0','portal:ai:recommend','star','system','2026-12-17 22:23:07','',NULL,'个性化选课推荐');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3183,'学业画像',2501,13,'aiProfile','portal/aiProfile/index','','',1,0,'C','0','0','portal:ai:portrait','user','system','2026-12-17 22:23:07','',NULL,'学生学业画像与分析建议');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3200,'教师禁排',2105,5,'teacherForbidden','tpm/teacherForbidden/index','','',1,0,'C','0','0','tpm:teacherForbidden:list','ban','system','2026-12-17 22:23:07','',NULL,'F2-1 教师禁排时间片维护');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3201,'禁排查询',3200,1,'','','','',1,0,'F','0','0','tpm:teacherForbidden:query','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3202,'禁排新增',3200,2,'','','','',1,0,'F','0','0','tpm:teacherForbidden:add','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3203,'禁排修改',3200,3,'','','','',1,0,'F','0','0','tpm:teacherForbidden:edit','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3204,'禁排删除',3200,4,'','','','',1,0,'F','0','0','tpm:teacherForbidden:remove','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3205,'禁排导出',3200,5,'','','','',1,0,'F','0','0','tpm:teacherForbidden:export','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3210,'学业预测',2205,8,'gradePrediction','aem/gradePrediction/index','','',1,0,'C','0','0','aem:gradePrediction:list','chart','system','2026-12-17 22:23:07','',NULL,'F2-3 成绩趋势预测/课程难度画像/风险看板');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3211,'预测查询',3210,1,'','','','',1,0,'F','0','0','aem:gradePrediction:query','#','system','2026-12-17 22:23:07','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3220,'OBE达成度管理',2300,4,'obe-group','','','',1,0,'M','0','0','','education','admin','2026-12-17 22:23:08','',NULL,'OBE毕业要求达成度管理');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3221,'毕业要求',3220,1,'obeRequirement','sam/obeRequirement/index','','',1,0,'C','0','0','sam:obeRequirement:list','#','admin','2026-12-17 22:23:08','',NULL,'毕业要求配置');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3222,'毕业要求查询',3221,1,'','','','',1,0,'F','0','0','sam:obeRequirement:query','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3223,'毕业要求新增',3221,2,'','','','',1,0,'F','0','0','sam:obeRequirement:add','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3224,'毕业要求修改',3221,3,'','','','',1,0,'F','0','0','sam:obeRequirement:edit','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3225,'毕业要求删除',3221,4,'','','','',1,0,'F','0','0','sam:obeRequirement:remove','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3230,'指标点',3220,2,'obeIndicator','sam/obeIndicator/index','','',1,0,'C','0','0','sam:obeIndicator:list','#','admin','2026-12-17 22:23:08','',NULL,'毕业要求指标点拆分');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3231,'指标点查询',3230,1,'','','','',1,0,'F','0','0','sam:obeIndicator:query','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3232,'指标点新增',3230,2,'','','','',1,0,'F','0','0','sam:obeIndicator:add','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3233,'指标点修改',3230,3,'','','','',1,0,'F','0','0','sam:obeIndicator:edit','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3234,'指标点删除',3230,4,'','','','',1,0,'F','0','0','sam:obeIndicator:remove','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3240,'课程支撑矩阵',3220,3,'obeSupport','sam/obeSupport/index','','',1,0,'C','0','0','sam:obeSupport:list','#','admin','2026-12-17 22:23:08','',NULL,'课程对指标点支撑关系');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3241,'支撑查询',3240,1,'','','','',1,0,'F','0','0','sam:obeSupport:query','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3242,'支撑新增',3240,2,'','','','',1,0,'F','0','0','sam:obeSupport:add','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3243,'支撑修改',3240,3,'','','','',1,0,'F','0','0','sam:obeSupport:edit','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3244,'支撑删除',3240,4,'','','','',1,0,'F','0','0','sam:obeSupport:remove','#','admin','2026-12-17 22:23:08','',NULL,'');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3250,'达成度看板',3220,4,'obeAttainment','sam/obeAttainment/index','','',1,0,'C','0','0','sam:obeAttainment:list','chart','admin','2026-12-17 22:23:08','',NULL,'毕业要求达成度计算与看板');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3251,'达成度查询',3250,1,'','','','',1,0,'F','0','0','sam:obeAttainment:query','#','admin','2026-12-17 22:23:08','',NULL,'看板/计算');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3260,'学生数字档案',2301,6,'studentProfile','sam/studentProfile/index','','',1,0,'C','0','0','sam:studentProfile:list','user','admin','2026-12-17 22:23:08','',NULL,'N6 学生全息数字档案只读画像');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3261,'档案查询',3260,1,'','','','',1,0,'F','0','0','sam:studentProfile:query','#','admin','2026-12-17 22:23:08','',NULL,'按学生聚合各模块数据');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3270,'成绩录入矩阵',2205,9,'gradeEntryMatrix','aem/gradeEntryMatrix/index','','',1,0,'C','0','0','aem:gradeRecord:list','edit','admin','2026-12-17 22:23:08','',NULL,'V4 Excel 式批量成绩录入矩阵（行=学生，编辑平时/考试，批量保存/提交）');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3310,'服务大厅时效看板',2760,3,'serviceDesk','system/serviceDesk/index','','',1,0,'C','0','0','system:serviceDesk:view','chart','admin','2026-12-17 22:23:08','',NULL,'F6 服务事项办理时效分布/超时率看板与一键催办');
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query`, `route_name`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3311,'超时催办',3310,1,'','','','',1,0,'F','0','0','system:serviceDesk:urge','#','admin','2026-12-17 22:23:08','',NULL,'向全部超期待办承办人下发催办提醒（复用 A2 消息事件通道）');
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'ceo','董事长',1,'0','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'se','项目经理',2,'0','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'hr','人力资源',3,'0','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_post` (`post_id`, `post_code`, `post_name`, `post_sort`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'user','普通员工',4,'0','admin','2026-12-17 22:22:17','',NULL,'');
INSERT INTO `sys_print_template` (`template_id`, `template_code`, `template_name`, `biz_type`, `content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'TPL_GRADE_DEFAULT','成绩证明单默认模板','GRADE','<html><head><meta charset=\"utf-8\"/><style>body{font-family:\"Microsoft YaHei\",SimSun,sans-serif;margin:30px;color:#222}h1{text-align:center;font-size:22px;letter-spacing:6px}h3{text-align:center;font-weight:normal;margin-top:2px}.meta{display:flex;flex-wrap:wrap;font-size:13px;margin:12px 0}.meta div{width:33%;padding:3px 0}table{width:100%;border-collapse:collapse;font-size:12px}th,td{border:1px solid #666;padding:5px 6px;text-align:center}th{background:#f2f5f9}.sum{font-size:13px;margin-top:12px;line-height:1.9}.foot{margin-top:26px;font-size:12px;display:flex;justify-content:space-between}.sig{text-align:right;margin-top:36px;font-size:13px;padding-right:30px}</style></head><body>\n<h1>$!{schoolName}学生成绩证明单</h1>\n<h3>$!{semesterText}</h3>\n<div class=\"meta\"><div>姓名：$!{studentName}</div><div>学号：$!{studentNo}</div><div>性别：$!{gender}</div><div>专业：$!{majorName}</div><div>班级：$!{className}</div><div>院系：$!{deptName}</div><div>入学年份：$!{enrollmentYear}</div><div>层次：$!{educationLevel}</div></div>\n<table><thead><tr><th>序号</th><th>课程编码</th><th>课程名称</th><th>学期</th><th>学分</th><th>总学时</th><th>考试类型</th><th>平时</th><th>期末</th><th>总评</th><th>绩点</th><th>等级</th><th>通过</th></tr></thead><tbody>\n#foreach($r in $rows)<tr><td>$foreach.count</td><td>$!{r.courseCode}</td><td style=\"text-align:left\">$!{r.courseName}</td><td>$!{r.semesterName}</td><td>$!{r.credit}</td><td>$!{r.totalHours}</td><td>$!{r.examTypeText}</td><td>$!{r.regularScore}</td><td>$!{r.examScore}</td><td>$!{r.totalScore}</td><td>$!{r.gradePoint}</td><td>$!{r.gradeLevel}</td><td>$!{r.isPassText}</td></tr>\n#end</tbody></table>\n<div class=\"sum\">共 $!{courseCount} 门课程，总学分 $!{totalCredit}，通过学分 $!{passedCredit}，平均绩点 GPA $!{gpa}，加权平均分 $!{avgScore}。</div>\n<div class=\"sig\">教务处（盖章）<br/>$!{issueDate}</div>\n<div class=\"foot\"><span>$!{verifyTip}</span><span>凭证编号：$!{serialNo}</span><span>验证码：$!{verifyCode}</span></div>\n</body></html>','0','admin','2026-12-17 22:23:04','',NULL,'P4 默认模板：变量 studentName/studentNo/rows(courseCode,courseName,semesterName,credit,totalHours,examTypeText,regularScore,examScore,totalScore,gradePoint,gradeLevel,isPassText)/汇总 gpa,avgScore 等');
INSERT INTO `sys_print_template` (`template_id`, `template_code`, `template_name`, `biz_type`, `content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'TPL_CERT_DEFAULT','证书默认模板','CERTIFICATE','<html><head><meta charset=\"utf-8\"/><style>@page{size:A4 landscape;margin:10mm}body{font-family:\"Microsoft YaHei\",SimSun,serif;margin:40px 70px;color:#222;border:3px double #a00000;padding:40px 50px;text-align:center}h1{font-size:30px;letter-spacing:14px;color:#a00000;margin-bottom:4px}.sub{font-size:14px;letter-spacing:4px;color:#666}p.body{font-size:18px;line-height:2.3;text-align:left;margin-top:34px}.photo{float:right;width:130px;height:170px;border:1px dashed #999;font-size:12px;color:#999;line-height:160px;margin:6px 0 6px 24px}table.info{margin-top:28px;font-size:13px;border-collapse:collapse;text-align:left}table.info td{padding:4px 10px}table.info td.label{color:#666}.no{margin-top:26px;font-size:14px;letter-spacing:1px;text-align:left}.sig{display:flex;justify-content:space-between;margin-top:36px;font-size:15px;padding:0 30px}.verify{margin-top:28px;font-size:11px;color:#999;letter-spacing:.5px}</style></head><body>\n<div class=\"photo\">照片</div>\n<h1>$!{certTypeName}</h1>\n<div class=\"sub\">$!{schoolName}</div>\n<p class=\"body\">$!{studentName}，$!{gender}，$!{birthDate}生，$!{enrollmentYear}年入$!{educationLevel}学习，修完规定课程，成绩合格，准予发证。</p>\n<p class=\"body\">特发$!{certTypeName}。</p>\n<table class=\"info\"><tr><td class=\"label\">学　号：</td><td>$!{studentNo}</td><td class=\"label\">专　业：</td><td>$!{majorName}</td></tr><tr><td class=\"label\">学历层次：</td><td>$!{educationLevel}</td><td class=\"label\">发证日期：</td><td>$!{certDate}</td></tr></table>\n<div class=\"no\">证书编号：$!{certNumber}</div>\n<div class=\"sig\"><span>校长（签章）：＿＿＿＿＿＿</span><span>$!{schoolName}</span></div>\n<div class=\"verify\">$!{verifyTip}　编号 $!{serialNo}　验证码 $!{verifyCode}</div>\n</body></html>','0','admin','2026-12-17 22:23:04','',NULL,'P4 默认模板：变量 certTypeName/studentName/gender/birthDate/enrollmentYear/educationLevel/certNumber/certDate/majorName 等');
INSERT INTO `sys_print_template` (`template_id`, `template_code`, `template_name`, `biz_type`, `content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'TPL_TICKET_DEFAULT','准考证默认模板','EXAM_TICKET','<html><head><meta charset=\"utf-8\"/><style>body{font-family:\"Microsoft YaHei\",SimSun,sans-serif;margin:36px;color:#222}h1{text-align:center;font-size:20px;letter-spacing:4px}.tip{text-align:center;font-size:12px;color:#666;margin-bottom:12px}.box{display:flex;border:2px solid #333;padding:18px}.photo{width:120px;height:160px;border:1px dashed #999;font-size:12px;color:#999;text-align:center;line-height:150px;margin-right:18px;flex-shrink:0}table.info{width:100%;border-collapse:collapse;font-size:13px}table.info td{border:1px solid #999;padding:8px 10px}table.info td.label{width:15%;background:#f2f5f9;text-align:center}.seat{font-size:26px;font-weight:bold;color:#a00000;text-align:center}ol.rules{font-size:12px;color:#555;line-height:1.9;margin-top:14px}.verify{margin-top:16px;font-size:12px;color:#777;display:flex;justify-content:space-between}</style></head><body>\n<h1>$!{schoolName} $!{examName} 准考证</h1>\n<div class=\"tip\">请考生提前 30 分钟携带本准考证及学生证入场</div>\n<div class=\"box\">\n<div class=\"photo\">照片</div>\n<table class=\"info\">\n<tr><td class=\"label\">姓　名</td><td>$!{studentName}</td><td class=\"label\">学　号</td><td>$!{studentNo}</td></tr>\n<tr><td class=\"label\">专　业</td><td>$!{majorName}</td><td class=\"label\">班　级</td><td>$!{className}</td></tr>\n<tr><td class=\"label\">课程名称</td><td>$!{courseName}（$!{courseCode}）</td><td class=\"label\">考试日期</td><td>$!{examDate}</td></tr>\n<tr><td class=\"label\">考试时间</td><td>$!{startTime} - $!{endTime}（$!{duration}分钟）</td><td class=\"label\">考场</td><td>$!{classroomName}</td></tr>\n<tr><td class=\"label\">座位号</td><td colspan=\"3\"><span class=\"seat\">$!{seatNumber}</span>（第$!{rowNumber}行 第$!{colNumber}列）</td></tr>\n</table>\n</div>\n<ol class=\"rules\"><li>凭本准考证和有效证件入场，证件不齐不得进入考场。</li><li>开考后 15 分钟迟到者不得入场，考试 60 分钟内不得交卷离场。</li><li>严禁携带手机等通讯工具及资料入座，违者按作弊处理。</li></ol>\n<div class=\"verify\"><span>$!{verifyTip}</span><span>编号：$!{serialNo}　验证码：$!{verifyCode}</span></div>\n</body></html>','0','admin','2026-12-17 22:23:04','',NULL,'P4 默认模板：变量 examName/courseName/courseCode/examDate/startTime/endTime/duration/classroomName/seatNumber/rowNumber/colNumber 等');
INSERT INTO `sys_print_template` (`template_id`, `template_code`, `template_name`, `biz_type`, `content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'TPL_SCHEDULE_DEFAULT','课表默认模板','SCHEDULE','<html><head><meta charset=\"utf-8\"/><style>body{font-family:\"Microsoft YaHei\",SimSun,sans-serif;margin:30px;color:#222}h1{text-align:center;font-size:20px;letter-spacing:4px}h3{text-align:center;font-weight:normal;margin-top:2px}.meta{display:flex;flex-wrap:wrap;font-size:13px;margin:12px 0}.meta div{width:33%;padding:3px 0}table{width:100%;border-collapse:collapse;font-size:12px}th,td{border:1px solid #666;padding:5px 6px;text-align:center}th{background:#f2f5f9}.foot{margin-top:22px;font-size:12px;display:flex;justify-content:space-between}</style></head><body>\n<h1>$!{schoolName}学生课表</h1>\n<h3>$!{semesterText}</h3>\n<div class=\"meta\"><div>姓名：$!{studentName}</div><div>学号：$!{studentNo}</div><div>专业：$!{majorName}</div><div>班级：$!{className}</div><div>院系：$!{deptName}</div><div>共 $!{courseCount} 门课程</div></div>\n<table><thead><tr><th>序号</th><th>课程编码</th><th>课程名称</th><th>教师</th><th>教室</th><th>星期</th><th>节次</th><th>周次</th><th>学分</th></tr></thead><tbody>\n#foreach($r in $rows)<tr><td>$foreach.count</td><td>$!{r.courseCode}</td><td style=\"text-align:left\">$!{r.courseName}</td><td>$!{r.teacherName}</td><td>$!{r.classroomName}</td><td>$!{r.weekDayText}</td><td>$!{r.periodText}</td><td>$!{r.weekText}</td><td>$!{r.credit}</td></tr>\n#end</tbody></table>\n<div class=\"foot\"><span>$!{verifyTip}</span><span>打印日期：$!{issueDate}</span></div>\n</body></html>','0','admin','2026-12-17 22:23:04','',NULL,'P4 默认模板：rows(courseCode,courseName,teacherName,classroomName,weekDayText,periodText,weekText,credit)');
INSERT INTO `sys_print_template` (`template_id`, `template_code`, `template_name`, `biz_type`, `content`, `status`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,'TPL_INVIG_DEFAULT','监考通知单默认模板','INVIGILATION','<html><head><meta charset=\"utf-8\"/><style>body{font-family:\"Microsoft YaHei\",SimSun,sans-serif;margin:36px;color:#222}h1{text-align:center;font-size:22px;letter-spacing:6px}.meta{font-size:14px;line-height:2.1;margin-top:14px;padding:0 30px}b{min-width:90px;display:inline-block}table{width:100%;border-collapse:collapse;font-size:13px;margin-top:14px}th,td{border:1px solid #666;padding:7px 9px;text-align:center}th{background:#f2f5f9}ol.rules{font-size:12px;color:#555;line-height:1.9;margin-top:16px}.sig{display:flex;justify-content:space-between;font-size:14px;margin-top:40px;padding:0 20px}.verify{margin-top:18px;font-size:12px;color:#777}</style></head><body>\n<h1>$!{schoolName}监考工作通知单</h1>\n<div class=\"meta\">\n<b>$!{teacherName}</b> 老师（$!{deptName}，工号 $!{teacherCode}）：<br/>\n您被安排承担以下考试监考工作，职责：<b>$!{dutyTypeName}</b>，同场次监考人员：<b>$!{partners}</b>，请按时到场履行职责。\n</div>\n<table><thead><tr><th>考试名称</th><th>考试课程</th><th>考试日期</th><th>时间</th><th>考场</th><th>考场容量</th></tr></thead><tbody>\n<tr><td>$!{examName}</td><td>$!{courseName}</td><td>$!{examDate}</td><td>$!{startTime} - $!{endTime}</td><td>$!{classroomName}</td><td>$!{capacity}</td></tr>\n</tbody></table>\n<ol class=\"rules\"><li>提前 20 分钟到考务室领取试卷，提前 10 分钟组织考生入场。</li><li>核验考生证件，督促手机等违禁物品存放于指定位置。</li><li>监考期间不吸烟、不阅读、不使用手机，不做与监考无关的事情。</li><li>考试结束组织收卷，清点无误后交回答卷处。</li></ol>\n<div class=\"sig\"><span>教务处（盖章）</span><span>$!{issueDate}</span></div>\n<div class=\"verify\">$!{verifyTip}　编号：$!{serialNo}　验证码：$!{verifyCode}</div>\n</body></html>','0','admin','2026-12-17 22:23:04','',NULL,'P4 默认模板：变量 teacherName/teacherCode/deptName/dutyTypeName/partners/examName/courseName/examDate/startTime/endTime/classroomName/capacity');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (1,'超级管理员','admin',1,'1',1,1,'0','0','admin','2026-12-17 22:22:17','',NULL,'超级管理员');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (2,'普通角色','common',2,'2',1,1,'0','0','admin','2026-12-17 22:22:17','',NULL,'普通角色');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (3,'教务处管理员','dean',3,'1',1,1,'0','0','admin','2026-12-17 22:22:56','',NULL,'教务全局管理');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (4,'学院管理员','college_admin',4,'4',1,1,'0','0','admin','2026-12-17 22:22:56','',NULL,'管理本学院');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (5,'教学秘书','secretary',5,'3',1,1,'0','0','admin','2026-12-17 22:22:56','',NULL,'本系教务管理');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (6,'教师','teacher',6,'5',1,1,'0','0','admin','2026-12-17 22:22:56','',NULL,'教师角色');
INSERT INTO `sys_role` (`role_id`, `role_name`, `role_key`, `role_sort`, `data_scope`, `menu_check_strictly`, `dept_check_strictly`, `status`, `del_flag`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`) VALUES (7,'学生','student',7,'5',1,1,'0','0','admin','2026-12-17 22:22:56','',NULL,'学生角色');
INSERT INTO `sys_role_dept` (`role_id`, `dept_id`) VALUES (2,100);
INSERT INTO `sys_role_dept` (`role_id`, `dept_id`) VALUES (2,101);
INSERT INTO `sys_role_dept` (`role_id`, `dept_id`) VALUES (2,105);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2430);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2431);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2432);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2433);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2434);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2440);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2543);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2544);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2550);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2551);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2552);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2553);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2554);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2555);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2556);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2557);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2560);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2561);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2562);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2704);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2721);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2722);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2760);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2761);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2762);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2763);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2764);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2765);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2766);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2767);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2800);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2801);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2802);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2803);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2811);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2812);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2813);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2814);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2821);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2822);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2823);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2824);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2825);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2826);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2831);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2832);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2833);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2834);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2950);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2951);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2952);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2953);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2960);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2961);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2962);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2963);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2964);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2970);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2971);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2972);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2973);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2980);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2981);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2982);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2983);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2990);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2991);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,2992);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3010);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3011);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3012);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3013);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3014);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3020);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3021);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3022);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3023);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3024);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3025);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3026);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3030);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3031);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3032);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3033);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3034);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3035);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3040);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3041);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3042);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3050);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3051);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3052);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3053);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3054);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3055);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3056);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3057);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3058);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3059);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3060);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3070);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3071);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3072);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3080);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3081);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3082);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3083);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3084);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3085);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3086);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3087);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3090);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3091);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3100);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3110);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3111);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3112);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3113);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3114);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3115);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3116);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3120);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3121);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3122);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3123);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3124);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3125);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3126);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3127);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3140);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3141);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3142);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3220);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3221);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3222);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3223);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3224);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3225);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3230);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3231);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3232);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3233);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3234);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3240);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3241);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3242);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3243);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3244);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3250);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3251);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3260);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3261);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3310);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (1,3311);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,2);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,3);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,4);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,100);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,101);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,102);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,103);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,104);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,105);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,106);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,107);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,108);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,109);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,110);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,111);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,112);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,113);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,114);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,115);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,116);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,117);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,500);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,501);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1000);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1001);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1002);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1003);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1004);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1005);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1006);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1007);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1008);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1009);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1010);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1011);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1012);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1013);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1014);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1015);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1016);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1017);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1018);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1019);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1020);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1021);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1022);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1023);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1024);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1025);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1026);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1027);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1028);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1029);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1030);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1031);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1032);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1033);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1034);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1035);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1036);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1037);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1038);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1039);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1040);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1041);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1042);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1043);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1044);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1045);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1046);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1047);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1048);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1049);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1050);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1051);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1052);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1053);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1054);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1055);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1056);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1057);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1058);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1059);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (2,1060);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2207);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2234);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2235);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2236);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2238);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2550);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2551);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2552);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2553);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2554);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2555);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2556);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2557);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2560);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2561);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2562);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2704);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2721);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,2722);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3090);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3091);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3100);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3110);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3111);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3112);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3113);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3114);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3115);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3116);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3120);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3121);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3122);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3123);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3124);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3125);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3126);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3127);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3150);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3151);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3152);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3153);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3154);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3160);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3161);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3162);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3163);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3164);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3165);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3166);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3170);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3171);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3172);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3220);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3221);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3222);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3223);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3224);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3225);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3230);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3231);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3232);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3233);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3234);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3240);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3241);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3242);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3243);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3244);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3250);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3251);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3260);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (3,3261);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3110);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3111);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3112);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3113);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3114);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3115);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3116);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3120);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3121);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3122);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3123);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3124);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3125);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3126);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3127);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3150);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3151);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3160);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3161);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3170);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3171);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3220);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3221);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3222);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3223);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3224);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3225);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3230);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3231);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3232);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3233);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3234);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3240);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3241);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3242);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3243);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3244);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3250);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3251);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3260);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (4,3261);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3110);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3111);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3112);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3113);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3114);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3115);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3116);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3120);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3121);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3122);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3123);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3124);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3125);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3126);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3127);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3160);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3161);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3170);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3171);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3220);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3221);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3222);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3223);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3224);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3225);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3230);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3231);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3232);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3233);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3234);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3240);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3241);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3242);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3243);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3244);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3250);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3251);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3260);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (5,3261);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2500);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2508);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2509);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2510);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2511);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2512);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2513);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2514);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2515);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2526);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2527);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2528);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2529);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2530);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2531);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2532);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2533);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2534);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2535);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2545);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2546);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2982);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,2983);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3110);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3111);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3112);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3113);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3114);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3115);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3116);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3120);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3121);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3122);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3123);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3124);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3125);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3126);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3127);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3140);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3141);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3142);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3180);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (6,3181);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2500);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2501);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2502);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2503);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2504);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2505);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2506);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2507);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2508);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2517);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2518);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2519);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2520);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2521);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2522);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2523);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2524);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2525);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2526);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2541);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2542);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2543);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2544);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2545);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,2546);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,3140);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,3141);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,3142);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,3180);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,3181);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,3182);
INSERT INTO `sys_role_menu` (`role_id`, `menu_id`) VALUES (7,3183);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (1,'01','XH','学号','sam_student.student_no','原值直取','S','1',1,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (2,'01','XM','姓名','sam_student.student_name','原值直取','S','1',2,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (3,'01','XBDM','性别代码','sam_student.gender','0男→1，1女→2（GB/T 2261.1）','S','1',3,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (4,'01','CSRQ','出生日期','sam_student.birth_date','yyyy-MM-dd','D','0',4,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (5,'01','GMSFHM','公民身份号码','sam_student.id_card','原值直取，导出时按权限脱敏','S','0',5,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (6,'01','SZYX','所在院系','brm_department.dept_name','院系名称，代码列另行维护','S','1',6,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (7,'01','ZYMC','专业名称','brm_major.major_name','原值直取','S','1',7,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (8,'01','BJMC','班级名称','brm_class.class_name','原值直取','S','0',8,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (9,'01','RXNJ','入学年份','sam_student.enrollment_year','去除“级”后缀，保留4位年份','S','1',9,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (10,'01','XLCCDM','学历层次代码','sam_student.education_level','博士→10，硕士→20，本科→30，其他→90','S','1',10,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (11,'01','XJZTDM','学籍状态代码','sam_student.student_status','0在读→01在籍，1休学→03，2退学→05，3毕业→09，4转出→10，5保留学籍→02','S','1',11,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (12,'01','ZXNX','修业年限','sam_student.enrollment_year','本科按4年上报（无独立字段，按口径默认值）','N','0',12,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (13,'02','KCH','课程号','tpm_course_library.course_code','原值直取','S','1',1,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (14,'02','KCM','课程名','tpm_course_library.course_name','原值直取','S','1',2,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (15,'02','KCMCYW','课程英文名','tpm_course_library.course_name_en','可空','S','0',3,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (16,'02','XF','学分','tpm_course_library.credit','保留1位小数','N','1',4,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (17,'02','ZXS','总学时','tpm_course_library.total_hours','缺失时取理论+实践学时','N','1',5,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (18,'02','LLXS','理论学时','tpm_course_library.theory_hours','原值直取','N','0',6,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (19,'02','SJXS','实践学时','tpm_course_library.practice_hours','原值直取','N','0',7,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (20,'02','KCXZDM','课程性质代码','tpm_course_library.course_type','必修→1，选修→2，公选→3，其他→9','S','1',8,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (21,'02','KCLB','课程类别','tpm_course_library.course_category','原值直取（通识/学科基础/专业核心/实践环节）','S','0',9,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (22,'02','KSKFMS','考核方式','tpm_course_library.assessment_method','考试→1，考查→2','S','1',10,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (23,'02','SSYX','开设院系','tpm_course_library + brm_department','按课程归属方案院系汇总，缺省为教务处','S','0',11,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (24,'03','XH','学号','sam_student.student_no','原值直取','S','1',1,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (25,'03','XM','姓名','sam_student.student_name','原值直取','S','1',2,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (26,'03','KCH','课程号','tpm_course_library.course_code','原值直取','S','1',3,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (27,'03','KCM','课程名','tpm_course_library.course_name','原值直取','S','1',4,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (28,'03','XF','学分','tpm_course_library.credit','保留1位小数','N','1',5,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (29,'03','CJ','成绩','aem_grade_record.total_score','原始百分制成绩','N','1',6,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (30,'03','JD','绩点','aem_grade_record.grade_point','保留1位小数','N','1',7,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (31,'03','CJDJ','成绩等级','aem_grade_record.grade_level','A优 B良 C中 D及格 F不及格','S','0',8,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (32,'03','JGDM','结果代码','aem_grade_record.is_pass','1通过→Y，0未通过→N','S','1',9,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (33,'03','KCLX','考核类型','aem_grade_record.exam_type','0正考→1，1补考→2，2重修→3','S','1',10,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (34,'03','XQMC','学期','brm_semester.semester_name','原值直取','S','1',11,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (35,'04','JSGH','教工号','brm_teacher.teacher_code','原值直取','S','1',1,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (36,'04','XM','姓名','brm_teacher.teacher_name','原值直取','S','1',2,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (37,'04','XBDM','性别代码','brm_teacher.gender','0男→1，1女→2，2未知→9','S','1',3,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (38,'04','SSYX','所属院系','brm_department.dept_name','原值直取','S','1',4,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (39,'04','ZCDM','职称','brm_teacher.title','原值直取（教授/副教授/讲师/助教）','S','0',5,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (40,'04','XLDM','学历','brm_teacher.education','原值直取，值域转换在导出模板中标注','S','0',6,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (41,'04','LXDH','联系电话','brm_teacher.phone','导出时按权限脱敏','S','0',7,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (42,'04','DZYX','电子邮箱','brm_teacher.email','原值直取','S','0',8,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (43,'04','SFJS','是否在校','brm_teacher.status','0正常→Y，1停用→N','S','1',9,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_status_report_field` (`field_id`, `report_type`, `std_code`, `std_name`, `source_expr`, `convert_rule`, `data_type`, `required`, `order_num`, `create_by`, `create_time`, `update_by`, `update_time`) VALUES (64,'03','SZYX','所在院系','brm_department.dept_name','学生学籍所属院系','S','1',12,'system','2026-12-17 22:23:06','',NULL);
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (1,1);
INSERT INTO `sys_user_role` (`user_id`, `role_id`) VALUES (2,2);
INSERT INTO `sys_user_post` (`user_id`, `post_id`) VALUES (1,1);
INSERT INTO `sys_user_post` (`user_id`, `post_id`) VALUES (2,2);
INSERT INTO `sys_user` (`user_id`, `dept_id`, `user_name`, `nick_name`, `user_type`, `email`, `phonenumber`, `sex`, `avatar`, `password`, `status`, `del_flag`, `login_ip`, `login_date`, `pwd_update_date`, `create_by`, `create_time`, `update_by`, `update_time`, `remark`, `user_category`, `identity_id`, `account_status`, `enrollment_date`, `graduation_date`) VALUES (1,103,'admin','若依','00','admin@example.invalid','13800000000','1','','$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2','0','0','127.0.0.1','2026-12-17 22:22:17','2026-12-17 22:22:17','admin','2026-12-17 22:22:17','',NULL,'管理员','admin',NULL,'active',NULL,NULL);
-- -------------------------------------------------------------------------------------
-- 四、收尾
-- -------------------------------------------------------------------------------------

SET FOREIGN_KEY_CHECKS = 1;