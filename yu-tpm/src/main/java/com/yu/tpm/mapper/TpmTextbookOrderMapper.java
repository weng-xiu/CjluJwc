package com.yu.tpm.mapper;

import java.util.List;
import com.yu.tpm.domain.TpmTextbookOrder;

/**
 * 班级教材征订汇总Mapper接口。
 */
public interface TpmTextbookOrderMapper
{
    public TpmTextbookOrder selectTpmTextbookOrderByOrderId(Long orderId);

    public List<TpmTextbookOrder> selectTpmTextbookOrderList(TpmTextbookOrder tpmTextbookOrder);

    public int insertTpmTextbookOrder(TpmTextbookOrder tpmTextbookOrder);

    public int updateTpmTextbookOrder(TpmTextbookOrder tpmTextbookOrder);

    public int deleteTpmTextbookOrderByOrderId(Long orderId);

    public int deleteTpmTextbookOrderByOrderIds(Long[] orderIds);
}
