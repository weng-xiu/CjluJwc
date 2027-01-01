package com.yu.tpm.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.yu.common.exception.ServiceException;
import com.yu.common.utils.date.DateUtils;
import com.yu.common.utils.text.StringUtils;
import com.yu.tpm.domain.TpmTextbookOrder;
import com.yu.tpm.mapper.TpmTextbookOrderMapper;

/**
 * 班级教材征订汇总Service业务层处理（F9 首期）。
 */
@Service
public class TpmTextbookOrderServiceImpl
{
    @Autowired
    private TpmTextbookOrderMapper tpmTextbookOrderMapper;

    public TpmTextbookOrder selectTpmTextbookOrderByOrderId(Long orderId)
    {
        return tpmTextbookOrderMapper.selectTpmTextbookOrderByOrderId(orderId);
    }

    public List<TpmTextbookOrder> selectTpmTextbookOrderList(TpmTextbookOrder tpmTextbookOrder)
    {
        return tpmTextbookOrderMapper.selectTpmTextbookOrderList(tpmTextbookOrder);
    }

    @Transactional(rollbackFor = Exception.class)
    public int insertTpmTextbookOrder(TpmTextbookOrder order)
    {
        validateCounts(order.getStudentCount(), order.getOrderCount());
        checkDuplicate(order, null);
        if (order.getOrderCount() == null && order.getStudentCount() != null)
        {
            order.setOrderCount(order.getStudentCount());
        }
        if (StringUtils.isBlank(order.getStatus()))
        {
            order.setStatus("0");
        }
        order.setDelFlag("0");
        order.setCreateTime(DateUtils.getNowDate());
        return tpmTextbookOrderMapper.insertTpmTextbookOrder(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public int updateTpmTextbookOrder(TpmTextbookOrder order)
    {
        TpmTextbookOrder existing = requireExisting(order.getOrderId());
        validateCounts(order.getStudentCount(), order.getOrderCount());
        checkDuplicate(order, existing.getOrderId());
        order.setUpdateTime(DateUtils.getNowDate());
        return tpmTextbookOrderMapper.updateTpmTextbookOrder(order);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookOrderByOrderId(Long orderId)
    {
        return tpmTextbookOrderMapper.deleteTpmTextbookOrderByOrderId(orderId);
    }

    @Transactional(rollbackFor = Exception.class)
    public int deleteTpmTextbookOrderByOrderIds(Long[] orderIds)
    {
        return tpmTextbookOrderMapper.deleteTpmTextbookOrderByOrderIds(orderIds);
    }

    private TpmTextbookOrder requireExisting(Long orderId)
    {
        TpmTextbookOrder existing = orderId == null ? null : tpmTextbookOrderMapper.selectTpmTextbookOrderByOrderId(orderId);
        if (existing == null)
        {
            throw new ServiceException("教材征订记录不存在");
        }
        return existing;
    }

    private void validateCounts(Integer studentCount, Integer orderCount)
    {
        if ((studentCount != null && studentCount < 0) || (orderCount != null && orderCount < 0))
        {
            throw new ServiceException("学生数与征订册数不能为负数");
        }
    }

    private void checkDuplicate(TpmTextbookOrder order, Long excludeId)
    {
        TpmTextbookOrder query = new TpmTextbookOrder();
        query.setSemesterId(order.getSemesterId());
        query.setClassId(order.getClassId());
        query.setTextbookId(order.getTextbookId());
        List<TpmTextbookOrder> list = tpmTextbookOrderMapper.selectTpmTextbookOrderList(query);
        if (list == null)
        {
            return;
        }
        for (TpmTextbookOrder item : list)
        {
            if (excludeId == null || !excludeId.equals(item.getOrderId()))
            {
                throw new ServiceException("该班级在该学期已登记该教材的征订记录");
            }
        }
    }
}
