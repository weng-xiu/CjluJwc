package com.yu.sam.service.impl;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamStudent;
import com.yu.sam.domain.SamThesis;
import com.yu.sam.mapper.SamStudentMapper;
import com.yu.sam.mapper.SamThesisMapper;
import com.yu.sam.service.impl.SamThesisServiceImpl;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 论文环节状态与等级换算（A-9：从 {@link SamThesisServiceImpl} 拆出的纯状态逻辑）。
 *
 * @author yu
 */
final class SamThesisStageSupport
{
    private SamThesisStageSupport()
    {
    }

    /** 加载论文档案，不存在直接抛出业务异常 */
    static SamThesis requireThesis(SamThesisMapper mapper, Long thesisId)
    {
        SamThesis thesis = thesisId == null ? null : mapper.selectSamThesisByThesisId(thesisId);
        if (thesis == null)
        {
            throw new ServiceException("论文档案不存在");
        }
        return thesis;
    }

    /** 下一环节；答辩之后为成绩归档，归档无后继 */
    static String nextStage(String stage)
    {
        if (SamThesisServiceImpl.STAGE_TOPIC.equals(stage)) return SamThesisServiceImpl.STAGE_PROPOSAL;
        if (SamThesisServiceImpl.STAGE_PROPOSAL.equals(stage)) return SamThesisServiceImpl.STAGE_MIDTERM;
        if (SamThesisServiceImpl.STAGE_MIDTERM.equals(stage)) return SamThesisServiceImpl.STAGE_CHECK;
        if (SamThesisServiceImpl.STAGE_CHECK.equals(stage)) return SamThesisServiceImpl.STAGE_DEFENSE;
        return SamThesisServiceImpl.STAGE_ARCHIVE;
    }

    static String stageName(String stage)
    {
        if (SamThesisServiceImpl.STAGE_TOPIC.equals(stage)) return "选题";
        if (SamThesisServiceImpl.STAGE_PROPOSAL.equals(stage)) return "开题";
        if (SamThesisServiceImpl.STAGE_MIDTERM.equals(stage)) return "中期检查";
        if (SamThesisServiceImpl.STAGE_CHECK.equals(stage)) return "查重";
        if (SamThesisServiceImpl.STAGE_DEFENSE.equals(stage)) return "答辩";
        if (SamThesisServiceImpl.STAGE_ARCHIVE.equals(stage)) return "成绩归档";
        return "环节" + stage;
    }

    /** 总评分数折算等级（与字典 sam_thesis_grade 一致） */
    static String gradeLevelOf(Double score)
    {
        if (score >= 90) return "0";
        if (score >= 80) return "1";
        if (score >= 70) return "2";
        if (score >= 60) return "3";
        return "4";
    }

    static String gradeName(String level)
    {
        if ("0".equals(level)) return "优秀";
        if ("1".equals(level)) return "良好";
        if ("2".equals(level)) return "中等";
        if ("3".equals(level)) return "及格";
        return "不及格";
    }

    /** 论文所属学生的登录名（优先 user_id 关联，兼底学号即账号） */
    static String studentLoginName(SamStudentMapper studentMapper, SystemCollaborationFacade sysUserService, SamThesis thesis)
    {
        SamStudent student = thesis.getStudentId() == null ? null
                : studentMapper.selectSamStudentByStudentId(thesis.getStudentId());
        if (student == null)
        {
            return thesis.getCreateBy();
        }
        if (student.getUserId() != null)
        {
            SysUser user = sysUserService.selectUserById(student.getUserId());
            if (user != null)
            {
                return user.getUserName();
            }
        }
        return student.getStudentNo();
    }
}
