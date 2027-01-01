package com.yu.tpm.service.impl;

import java.math.BigDecimal;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.tpm.domain.TpmTextbook;
import com.yu.tpm.mapper.TpmTextbookMapper;

/**
 * 教材目录Service业务层处理（F9 首期）。
 */
@Service
public class TpmTextbookServiceImpl
{
    private static final Logger log = LoggerFactory.getLogger(TpmTextbookServiceImpl.class);

    @Autowired
    private TpmTextbookMapper tpmTextbookMapper;

    public TpmTextbook selectTpmTextbookByTextbookId(Long textbookId)
    {
        return tpmTextbookMapper.selectTpmTextbookByTextbookId(textbookId);
    }

    public List<TpmTextbook> selectTpmTextbookList(TpmTextbook tpmTextbook)
    {
        return tpmTextbookMapper.selectTpmTextbookList(tpmTextbook);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertTpmTextbook(TpmTextbook tpmTextbook)
    {
        TpmTextbook existing = tpmTextbookMapper.selectTpmTextbookByTextbookCode(tpmTextbook.getTextbookCode());
        if (existing != null)
        {
            throw new ServiceException("教材编码'" + tpmTextbook.getTextbookCode() + "'已存在");
        }
        if (StringUtils.isBlank(tpmTextbook.getStatus()))
        {
            tpmTextbook.setStatus("0");
        }
        tpmTextbook.setDelFlag("0");
        tpmTextbook.setCreateTime(DateUtils.getNowDate());
        return tpmTextbookMapper.insertTpmTextbook(tpmTextbook);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateTpmTextbook(TpmTextbook tpmTextbook)
    {
        TpmTextbook existing = tpmTextbookMapper.selectTpmTextbookByTextbookCode(tpmTextbook.getTextbookCode());
        if (existing != null && !existing.getTextbookId().equals(tpmTextbook.getTextbookId()))
        {
            throw new ServiceException("教材编码'" + tpmTextbook.getTextbookCode() + "'已存在");
        }
        tpmTextbook.setUpdateTime(DateUtils.getNowDate());
        return tpmTextbookMapper.updateTpmTextbook(tpmTextbook);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookByTextbookId(Long textbookId)
    {
        return tpmTextbookMapper.deleteTpmTextbookByTextbookId(textbookId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookByTextbookIds(Long[] textbookIds)
    {
        return tpmTextbookMapper.deleteTpmTextbookByTextbookIds(textbookIds);
    }

    /**
     * Excel 批量导入教材：逐行校验必填与编码唯一，返回校验报告。
     */
    @Transactional(rollbackFor = Exception.class)
    public String importTextbook(List<TpmTextbook> textbookList, String operName, boolean updateSupport)
    {
        if (textbookList == null || textbookList.isEmpty())
        {
            throw new ServiceException("导入教材数据不能为空！");
        }
        int successNum = 0;
        int updateNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        int row = 0;
        for (TpmTextbook textbook : textbookList)
        {
            row++;
            if (StringUtils.isBlank(textbook.getTextbookCode()))
            {
                failureNum++;
                failureMsg.append("<br/>第 ").append(row).append(" 行：教材编码不能为空");
                continue;
            }
            if (StringUtils.isBlank(textbook.getTitle()))
            {
                failureNum++;
                failureMsg.append("<br/>第 ").append(row).append(" 行：教材名称不能为空");
                continue;
            }
            if (textbook.getPrice() != null && textbook.getPrice().compareTo(BigDecimal.ZERO) < 0)
            {
                failureNum++;
                failureMsg.append("<br/>第 ").append(row).append(" 行：单价不能为负数");
                continue;
            }
            try
            {
                TpmTextbook existing = tpmTextbookMapper.selectTpmTextbookByTextbookCode(textbook.getTextbookCode());
                if (existing == null)
                {
                    textbook.setStatus(StringUtils.isBlank(textbook.getStatus()) ? "0" : textbook.getStatus());
                    textbook.setDelFlag("0");
                    textbook.setCreateBy(operName);
                    textbook.setCreateTime(DateUtils.getNowDate());
                    tpmTextbookMapper.insertTpmTextbook(textbook);
                    successNum++;
                    successMsg.append("<br/>").append(successNum).append("、教材 ").append(textbook.getTextbookCode()).append(" 导入成功");
                }
                else if (updateSupport)
                {
                    textbook.setTextbookId(existing.getTextbookId());
                    textbook.setUpdateBy(operName);
                    textbook.setUpdateTime(DateUtils.getNowDate());
                    tpmTextbookMapper.updateTpmTextbook(textbook);
                    updateNum++;
                    successMsg.append("<br/>").append(updateNum).append("、教材 ").append(textbook.getTextbookCode()).append(" 更新成功");
                }
                else
                {
                    failureNum++;
                    failureMsg.append("<br/>第 ").append(row).append(" 行：教材编码 ").append(textbook.getTextbookCode()).append(" 已存在");
                }
            }
            catch (Exception e)
            {
                log.warn("教材导入第 {} 行失败，教材编码={}", row, textbook.getTextbookCode(), e);
                failureNum++;
                failureMsg.append("<br/>第 ").append(row).append(" 行：").append(e.getMessage());
            }
        }
        if (failureNum > 0)
        {
            failureMsg.insert(0, "很抱歉，导入失败！共 " + failureNum + " 条数据格式不正确，错误如下：");
            if (successNum > 0 || updateNum > 0)
            {
                return "导入完成：成功 " + successNum + " 条，更新 " + updateNum + " 条，失败 " + failureNum + " 条。" + failureMsg;
            }
            throw new ServiceException(failureMsg.toString());
        }
        successMsg.insert(0, "恭喜您，数据已全部导入成功！共 " + successNum + " 条"
                + (updateNum > 0 ? "，更新 " + updateNum + " 条" : "") + "，数据如下：");
        return successMsg.toString();
    }
}
