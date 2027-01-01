package com.yu.tpm.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.tpm.controller.dto.TpmTextbookSelectionAuditForm;
import com.yu.tpm.domain.TpmTextbookSelection;
import com.yu.tpm.mapper.TpmTextbookSelectionMapper;

/**
 * 课程教材选用与审批Service业务层处理（F9 首期）。
 *
 * <p>状态机：0 草稿 → 1 待院系审核 → 2 待教务处审定 → 3 已生效；任一步退回为 4 已退回，
 * 仅 0/4 允许修改、删除与重新提交。</p>
 */
@Service
public class TpmTextbookSelectionServiceImpl
{
    public static final String STATUS_DRAFT = "0";
    public static final String STATUS_DEPT_WAIT = "1";
    public static final String STATUS_EDU_WAIT = "2";
    public static final String STATUS_EFFECTIVE = "3";
    public static final String STATUS_RETURNED = "4";

    @Autowired
    private TpmTextbookSelectionMapper tpmTextbookSelectionMapper;

    public TpmTextbookSelection selectTpmTextbookSelectionBySelectionId(Long selectionId)
    {
        return tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(selectionId);
    }

    public List<TpmTextbookSelection> selectTpmTextbookSelectionList(TpmTextbookSelection tpmTextbookSelection)
    {
        return tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(tpmTextbookSelection);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertTpmTextbookSelection(TpmTextbookSelection selection)
    {
        checkDuplicate(selection, null);
        if (StringUtils.isBlank(selection.getSelectType()))
        {
            selection.setSelectType("1");
        }
        selection.setStatus(STATUS_DRAFT);
        selection.setDelFlag("0");
        selection.setCreateTime(DateUtils.getNowDate());
        return tpmTextbookSelectionMapper.insertTpmTextbookSelection(selection);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateTpmTextbookSelection(TpmTextbookSelection selection)
    {
        TpmTextbookSelection existing = requireExisting(selection.getSelectionId());
        requireEditable(existing.getStatus());
        checkDuplicate(selection, selection.getSelectionId());
        selection.setUpdateTime(DateUtils.getNowDate());
        return tpmTextbookSelectionMapper.updateTpmTextbookSelection(selection);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookSelectionBySelectionId(Long selectionId)
    {
        TpmTextbookSelection existing = requireExisting(selectionId);
        requireEditable(existing.getStatus());
        return tpmTextbookSelectionMapper.deleteTpmTextbookSelectionBySelectionId(selectionId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookSelectionBySelectionIds(Long[] selectionIds)
    {
        for (Long selectionId : selectionIds)
        {
            TpmTextbookSelection existing = requireExisting(selectionId);
            requireEditable(existing.getStatus());
        }
        return tpmTextbookSelectionMapper.deleteTpmTextbookSelectionBySelectionIds(selectionIds);
    }

    /** 提交院系审核：仅草稿/已退回可提交。 */
    @Transactional(rollbackFor = Exception.class)
    public int submit(Long selectionId, String operName)
    {
        TpmTextbookSelection existing = requireExisting(selectionId);
        requireEditable(existing.getStatus());
        Date now = DateUtils.getNowDate();
        TpmTextbookSelection update = new TpmTextbookSelection();
        update.setSelectionId(selectionId);
        update.setStatus(STATUS_DEPT_WAIT);
        update.setSubmitBy(operName);
        update.setSubmitTime(now);
        update.setUpdateBy(operName);
        update.setUpdateTime(now);
        return tpmTextbookSelectionMapper.updateTpmTextbookSelection(update);
    }

    /** 院系初审：通过转待教务处审定，退回转已退回。 */
    @Transactional(rollbackFor = Exception.class)
    public int deptAudit(TpmTextbookSelectionAuditForm form, String operName)
    {
        TpmTextbookSelection existing = requireExisting(form.getSelectionId());
        if (!STATUS_DEPT_WAIT.equals(existing.getStatus()))
        {
            throw new ServiceException("当前状态不允许院系审核");
        }
        Date now = DateUtils.getNowDate();
        TpmTextbookSelection update = new TpmTextbookSelection();
        update.setSelectionId(form.getSelectionId());
        update.setStatus(Boolean.TRUE.equals(form.getApproved()) ? STATUS_EDU_WAIT : STATUS_RETURNED);
        update.setDeptAuditBy(operName);
        update.setDeptAuditTime(now);
        update.setDeptAuditRemark(StringUtils.defaultString(form.getRemark()));
        update.setUpdateBy(operName);
        update.setUpdateTime(now);
        return tpmTextbookSelectionMapper.updateTpmTextbookSelection(update);
    }

    /** 教务处审定：通过转已生效，退回转已退回。 */
    @Transactional(rollbackFor = Exception.class)
    public int eduAudit(TpmTextbookSelectionAuditForm form, String operName)
    {
        TpmTextbookSelection existing = requireExisting(form.getSelectionId());
        if (!STATUS_EDU_WAIT.equals(existing.getStatus()))
        {
            throw new ServiceException("当前状态不允许教务处审定");
        }
        Date now = DateUtils.getNowDate();
        TpmTextbookSelection update = new TpmTextbookSelection();
        update.setSelectionId(form.getSelectionId());
        update.setStatus(Boolean.TRUE.equals(form.getApproved()) ? STATUS_EFFECTIVE : STATUS_RETURNED);
        update.setEduAuditBy(operName);
        update.setEduAuditTime(now);
        update.setEduAuditRemark(StringUtils.defaultString(form.getRemark()));
        update.setUpdateBy(operName);
        update.setUpdateTime(now);
        return tpmTextbookSelectionMapper.updateTpmTextbookSelection(update);
    }

    private TpmTextbookSelection requireExisting(Long selectionId)
    {
        TpmTextbookSelection existing = selectionId == null ? null
                : tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(selectionId);
        if (existing == null)
        {
            throw new ServiceException("教材选用记录不存在");
        }
        return existing;
    }

    private void requireEditable(String status)
    {
        if (!STATUS_DRAFT.equals(status) && !STATUS_RETURNED.equals(status))
        {
            throw new ServiceException("仅草稿或已退回的选用记录允许修改、删除或提交");
        }
    }

    private void checkDuplicate(TpmTextbookSelection selection, Long excludeId)
    {
        TpmTextbookSelection query = new TpmTextbookSelection();
        query.setSemesterId(selection.getSemesterId());
        query.setCourseId(selection.getCourseId());
        query.setTextbookId(selection.getTextbookId());
        query.setSelectType(StringUtils.isBlank(selection.getSelectType()) ? "1" : selection.getSelectType());
        List<TpmTextbookSelection> list = tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(query);
        if (list == null)
        {
            return;
        }
        for (TpmTextbookSelection item : list)
        {
            boolean sameType = query.getSelectType().equals(item.getSelectType());
            boolean notSelf = excludeId == null || !excludeId.equals(item.getSelectionId());
            if (sameType && notSelf)
            {
                throw new ServiceException("该课程在该学期已选用该教材");
            }
        }
    }
}
