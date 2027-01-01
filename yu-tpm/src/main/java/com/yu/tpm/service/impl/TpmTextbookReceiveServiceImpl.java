package com.yu.tpm.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.tpm.domain.TpmTextbookReceive;
import com.yu.tpm.mapper.TpmTextbookReceiveMapper;

/**
 * 教材领用发放台账Service业务层处理（F9 首期）。
 */
@Service
public class TpmTextbookReceiveServiceImpl
{
    public static final String STATUS_NORMAL = "0";
    public static final String STATUS_REVOKED = "1";

    @Autowired
    private TpmTextbookReceiveMapper tpmTextbookReceiveMapper;

    public TpmTextbookReceive selectTpmTextbookReceiveByReceiveId(Long receiveId)
    {
        return tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(receiveId);
    }

    public List<TpmTextbookReceive> selectTpmTextbookReceiveList(TpmTextbookReceive tpmTextbookReceive)
    {
        return tpmTextbookReceiveMapper.selectTpmTextbookReceiveList(tpmTextbookReceive);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertTpmTextbookReceive(TpmTextbookReceive receive)
    {
        if (receive.getQuantity() == null || receive.getQuantity() <= 0)
        {
            throw new ServiceException("领用数量必须大于0");
        }
        Date now = DateUtils.getNowDate();
        if (StringUtils.isBlank(receive.getReceiverType()))
        {
            receive.setReceiverType("1");
        }
        receive.setStatus(STATUS_NORMAL);
        receive.setDelFlag("0");
        if (receive.getReceiveTime() == null)
        {
            receive.setReceiveTime(now);
        }
        receive.setCreateTime(now);
        return tpmTextbookReceiveMapper.insertTpmTextbookReceive(receive);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateTpmTextbookReceive(TpmTextbookReceive receive)
    {
        TpmTextbookReceive existing = requireExisting(receive.getReceiveId());
        if (STATUS_REVOKED.equals(existing.getStatus()))
        {
            throw new ServiceException("已撤销的领用记录不允许修改");
        }
        if (receive.getQuantity() != null && receive.getQuantity() <= 0)
        {
            throw new ServiceException("领用数量必须大于0");
        }
        receive.setUpdateTime(DateUtils.getNowDate());
        return tpmTextbookReceiveMapper.updateTpmTextbookReceive(receive);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookReceiveByReceiveId(Long receiveId)
    {
        return tpmTextbookReceiveMapper.deleteTpmTextbookReceiveByReceiveId(receiveId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookReceiveByReceiveIds(Long[] receiveIds)
    {
        return tpmTextbookReceiveMapper.deleteTpmTextbookReceiveByReceiveIds(receiveIds);
    }

    /** 撤销领用登记（保留记录，状态置为已撤销并写入操作人/时间留痕）。 */
    @Transactional(rollbackFor = Exception.class)
    public int revoke(Long receiveId, String operName)
    {
        TpmTextbookReceive existing = requireExisting(receiveId);
        if (STATUS_REVOKED.equals(existing.getStatus()))
        {
            throw new ServiceException("该领用记录已撤销");
        }
        TpmTextbookReceive update = new TpmTextbookReceive();
        update.setReceiveId(receiveId);
        update.setStatus(STATUS_REVOKED);
        update.setUpdateBy(operName);
        update.setUpdateTime(DateUtils.getNowDate());
        return tpmTextbookReceiveMapper.updateTpmTextbookReceive(update);
    }

    private TpmTextbookReceive requireExisting(Long receiveId)
    {
        TpmTextbookReceive existing = receiveId == null ? null
                : tpmTextbookReceiveMapper.selectTpmTextbookReceiveByReceiveId(receiveId);
        if (existing == null)
        {
            throw new ServiceException("教材领用记录不存在");
        }
        return existing;
    }
}
