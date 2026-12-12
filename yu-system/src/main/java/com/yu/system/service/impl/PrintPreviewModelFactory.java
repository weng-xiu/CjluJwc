package com.yu.system.service.impl;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 打印模板预览示例数据（A-9：从 {@link SysPrintServiceImpl} 拆出）。
 *
 * @author yu
 */
final class PrintPreviewModelFactory
{
    private PrintPreviewModelFactory()
    {
    }

    static Map<String, Object> build(String bizType, String schoolName)
    {
        Map<String, Object> model = new HashMap<>();
        model.put("schoolName", schoolName);
        model.put("issueDate", new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        model.put("title", PrintBizTypes.labelOf(bizType) + "（预览）");
        model.put("personName", "张某某");
        model.put("semesterText", "2025-2026学年第一学期");
        model.put("studentNo", "20231234567");
        model.put("studentName", "张某某");
        model.put("gender", "男");
        model.put("birthDate", "2005-01-01");
        model.put("enrollmentYear", "2023级");
        model.put("educationLevel", "本科");
        model.put("majorName", "计算机科学与技术");
        model.put("className", "计算机23001");
        model.put("deptName", "计算机与科学技术学院");
        model.put("courseCount", 2);
        model.put("passedCount", 2);
        model.put("totalCredit", 6.0);
        model.put("passedCredit", 6.0);
        model.put("gpa", 3.8);
        model.put("avgScore", 88.5);
        model.put("certNumber", "10489202600001");
        model.put("certDate", "2026-06-30");
        model.put("certTypeName", "毕业证书");
        model.put("examName", "2025-2026学年第一学期期末考试");
        model.put("courseName", "数据结构");
        model.put("courseCode", "CS2001");
        model.put("examDate", "2026-01-08");
        model.put("startTime", "14:30");
        model.put("endTime", "16:30");
        model.put("duration", 120);
        model.put("classroomName", "一教101");
        model.put("seatNumber", 12);
        model.put("rowNumber", 3);
        model.put("colNumber", 6);
        model.put("teacherName", "李某某");
        model.put("teacherCode", "T0001");
        model.put("dutyTypeName", "主监考");
        model.put("partners", "王某某（副）");
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> r1 = new HashMap<>();
        r1.put("courseCode", "CS2001");
        r1.put("courseName", "数据结构");
        r1.put("credit", 4.0);
        r1.put("totalHours", 64);
        r1.put("courseType", "必修");
        r1.put("semesterName", "2025-2026学年第一学期");
        r1.put("examTypeText", "正考");
        r1.put("regularScore", 85.0);
        r1.put("examScore", 91.0);
        r1.put("totalScore", 89.2);
        r1.put("gradePoint", 3.9);
        r1.put("gradeLevel", "A");
        r1.put("isPassText", "是");
        r1.put("teacherName", "李某某");
        r1.put("classroomName", "一教101");
        r1.put("weekDayText", "星期一");
        r1.put("periodText", "1-2节");
        r1.put("weekText", "1-16周");
        Map<String, Object> r2 = new HashMap<>();
        r2.put("courseCode", "CS2002");
        r2.put("courseName", "操作系统");
        r2.put("credit", 2.0);
        r2.put("totalHours", 32);
        r2.put("courseType", "选修");
        r2.put("semesterName", "2025-2026学年第一学期");
        r2.put("examTypeText", "正考");
        r2.put("regularScore", 78.0);
        r2.put("examScore", 82.0);
        r2.put("totalScore", 80.8);
        r2.put("gradePoint", 3.0);
        r2.put("gradeLevel", "B");
        r2.put("isPassText", "是");
        r2.put("teacherName", "王某某");
        r2.put("classroomName", "二教202");
        r2.put("weekDayText", "星期三");
        r2.put("periodText", "3-4节");
        r2.put("weekText", "1-16周");
        rows.add(r1);
        rows.add(r2);
        model.put("rows", rows);
        return model;
    }
}
