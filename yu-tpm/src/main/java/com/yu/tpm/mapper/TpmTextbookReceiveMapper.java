package com.yu.tpm.mapper;

import java.util.List;
import com.yu.tpm.domain.TpmTextbookReceive;

/**
 * 教材领用发放台账Mapper接口。
 */
public interface TpmTextbookReceiveMapper
{
    public TpmTextbookReceive selectTpmTextbookReceiveByReceiveId(Long receiveId);

    public List<TpmTextbookReceive> selectTpmTextbookReceiveList(TpmTextbookReceive tpmTextbookReceive);

    public int insertTpmTextbookReceive(TpmTextbookReceive tpmTextbookReceive);

    public int updateTpmTextbookReceive(TpmTextbookReceive tpmTextbookReceive);

    public int deleteTpmTextbookReceiveByReceiveId(Long receiveId);

    public int deleteTpmTextbookReceiveByReceiveIds(Long[] receiveIds);
}
