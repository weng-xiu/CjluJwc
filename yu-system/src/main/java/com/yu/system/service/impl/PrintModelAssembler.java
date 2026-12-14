package com.yu.system.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.yu.common.exception.ServiceException;
import com.yu.common.utils.text.StringUtils;
import com.yu.system.mapper.SysPrintDataMapper;
import com.yu.system.service.impl.SysConfigServiceImpl;

/**
 * 打印凭证数据模型装配器（A-9：从 {@link SysPrintServiceImpl} 拆出的数据装配逻辑）。
 *
 * <p>只做“业务主键 → 模板模型”的只读装配与汇总，不渲染、不落库。</p>
 *
 * @author yu
 */
final class PrintModelAssembler
{
    private static final String DEFAULT_SCHOOL = "长江大学";

    private PrintModelAssembler()
    {
    }

    /**
     * 按业务类型装配渲染数据模型（未转义原值）。
     */
    static Map<String, Object> assemble(SysPrintDataMapper mapper, SysConfigServiceImpl configService, String bizType,
            Long bizId, Long semesterId)
    {
        if (bizId == null)
        {
            throw new ServiceException("业务主键不能为空");
        }
        Map<String, Object> model = new HashMap<>();
        model.put("schoolName", schoolName(configService));
        model.put("issueDate", new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        model.put("semesterId", semesterId);
        model.put("title", PrintBizTypes.labelOf(bizType));
        switch (bizType)
        {
            case PrintBizTypes.GRADE:
            {
                Map<String, Object> info = mapper.selectStudentInfo(bizId);
                if (info == null || info.isEmpty())
                {
                    throw new ServiceException("学生不存在：" + bizId);
                }
                List<Map<String, Object>> rows = mapper.selectTranscriptRows(bizId, semesterId);
                if (rows.isEmpty())
                {
                    throw new ServiceException("该学生暂无成绩记录");
                }
                model.putAll(info);
                model.put("rows", rows);
                model.put("personName", str(info.get("studentName")));
                model.put("semesterText",
                        semesterText(mapper.selectTranscriptSemesterNames(bizId, semesterId), semesterId));
                // 汇总：修读门次/总学分/通过学分/GPA/加权平均分
                double totalCredit = 0, passedCredit = 0, gpaWeightSum = 0, creditForGpa = 0, scoreWeightSum = 0,
                        scoreTotal = 0;
                int passedCount = 0;
                for (Map<String, Object> r : rows)
                {
                    double credit = toDouble(r.get("credit"));
                    double gradePoint = toDouble(r.get("gradePoint"));
                    double totalScore = toDouble(r.get("totalScore"));
                    totalCredit += credit;
                    if ("是".equals(str(r.get("isPassText"))))
                    {
                        passedCredit += credit;
                        passedCount++;
                    }
                    if (gradePoint > 0 && credit > 0)
                    {
                        gpaWeightSum += gradePoint * credit;
                        creditForGpa += credit;
                    }
                    scoreWeightSum += totalScore * credit;
                    scoreTotal += credit;
                }
                model.put("courseCount", rows.size());
                model.put("passedCount", passedCount);
                model.put("totalCredit", round2(totalCredit));
                model.put("passedCredit", round2(passedCredit));
                model.put("gpa", creditForGpa > 0 ? round2(gpaWeightSum / creditForGpa) : 0);
                model.put("avgScore", scoreTotal > 0 ? round2(scoreWeightSum / scoreTotal) : 0);
                model.put("title", "学生成绩证明单");
                break;
            }
            case PrintBizTypes.CERTIFICATE:
            {
                Map<String, Object> data = mapper.selectCertificateData(bizId);
                if (data == null || data.isEmpty())
                {
                    throw new ServiceException("证书记录不存在：" + bizId);
                }
                model.putAll(data);
                model.put("personName", str(data.get("studentName")));
                model.put("title", str(data.get("certTypeName")));
                break;
            }
            case PrintBizTypes.EXAM_TICKET:
            {
                Map<String, Object> data = mapper.selectExamTicketData(bizId);
                if (data == null || data.isEmpty())
                {
                    throw new ServiceException("考场座位记录不存在：" + bizId);
                }
                model.putAll(data);
                model.put("personName", str(data.get("studentName")));
                model.put("title", "准考证");
                model.put("semesterText", str(data.get("semesterName")));
                break;
            }
            case PrintBizTypes.SCHEDULE:
            {
                List<Map<String, Object>> rows;
                String personName;
                // 优先按教师解析（教师用户ID），否则按学生选课口径
                rows = mapper.selectTeacherScheduleRows(bizId, semesterId);
                personName = teacherScheduleName(rows);
                Map<String, Object> info = mapper.selectStudentInfo(bizId);
                if (info != null)
                {
                    model.putAll(info);
                }
                if (personName == null)
                {
                    rows = mapper.selectScheduleRows(bizId, semesterId);
                    personName = info == null ? "" : str(info.get("studentName"));
                }
                if (rows.isEmpty())
                {
                    throw new ServiceException("该人员本学期暂无课表数据");
                }
                fillScheduleText(rows);
                model.put("rows", rows);
                model.put("personName", personName);
                model.put("semesterText", semesterText(
                        java.util.Collections.singletonList(mapper.selectSemesterName(semesterId)), semesterId));
                model.put("title", "学生课表");
                model.put("courseCount", distinctCourse(rows));
                break;
            }
            case PrintBizTypes.INVIGILATION:
            {
                Map<String, Object> data = mapper.selectInvigilationData(bizId);
                if (data == null || data.isEmpty())
                {
                    throw new ServiceException("监考安排不存在：" + bizId);
                }
                model.putAll(data);
                model.put("personName", str(data.get("teacherName")));
                model.put("title", "监考工作通知单");
                model.put("semesterText", str(data.get("semesterName")));
                break;
            }
            default:
                throw new ServiceException("不支持的凭证类型：" + bizType);
        }
        model.putIfAbsent("serialNo", "");
        model.putIfAbsent("verifyCode", "");
        model.putIfAbsent("verifyTip", "预览版 · 未发放");
        return model;
    }

    /** 教师课表解析：能查到课表行则返回教师姓名，否则返回 null 走学生口径 */
    private static String teacherScheduleName(List<Map<String, Object>> teacherRows)
    {
        if (teacherRows != null && !teacherRows.isEmpty())
        {
            String name = str(teacherRows.get(0).get("teacherName"));
            return StringUtils.isNotEmpty(name) ? name : "教师";
        }
        return null;
    }

    private static void fillScheduleText(List<Map<String, Object>> rows)
    {
        String[] weekNames = { "", "星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日" };
        for (Map<String, Object> r : rows)
        {
            int wd = (int) toDouble(r.get("weekDay"));
            r.put("weekDayText", wd >= 1 && wd <= 7 ? weekNames[wd] : "");
            r.put("periodText", toDouble(r.get("startPeriod")) == toDouble(r.get("endPeriod"))
                    ? (int) toDouble(r.get("startPeriod")) + "节"
                    : (int) toDouble(r.get("startPeriod")) + "-" + (int) toDouble(r.get("endPeriod")) + "节");
            r.put("weekText", (int) toDouble(r.get("startWeek")) + "-" + (int) toDouble(r.get("endWeek")) + "周");
        }
    }

    private static int distinctCourse(List<Map<String, Object>> rows)
    {
        return (int) rows.stream().map(r -> str(r.get("courseName"))).distinct().count();
    }

    private static String semesterText(List<String> names, Long semesterId)
    {
        List<String> valid = new ArrayList<>();
        for (String n : names)
        {
            if (StringUtils.isNotEmpty(n) && !valid.contains(n))
            {
                valid.add(n);
            }
        }
        if (valid.isEmpty())
        {
            return semesterId == null ? "全部学期" : "";
        }
        return valid.size() == 1 ? valid.get(0) : "共" + valid.size() + "个学期";
    }

    static String schoolName(SysConfigServiceImpl configService)
    {
        String name = configService.selectConfigByKey("sys.school.name");
        return StringUtils.isNotEmpty(name) ? name : DEFAULT_SCHOOL;
    }

    static String str(Object o)
    {
        return o == null ? "" : String.valueOf(o);
    }

    static double toDouble(Object o)
    {
        if (o == null)
        {
            return 0;
        }
        if (o instanceof Number)
        {
            return ((Number) o).doubleValue();
        }
        try
        {
            return Double.parseDouble(String.valueOf(o));
        }
        catch (NumberFormatException e)
        {
            // empty-catch-ok: 打印模板中的空值或非法数字按 0 展示
            return 0;
        }
    }

    static double round2(double d)
    {
        return Math.round(d * 100) / 100.0;
    }
}
