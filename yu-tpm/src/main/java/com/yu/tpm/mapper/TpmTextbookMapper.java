package com.yu.tpm.mapper;

import java.util.List;
import com.yu.tpm.domain.TpmTextbook;

/**
 * 教材目录Mapper接口。
 */
public interface TpmTextbookMapper
{
    public TpmTextbook selectTpmTextbookByTextbookId(Long textbookId);

    public TpmTextbook selectTpmTextbookByTextbookCode(String textbookCode);

    public List<TpmTextbook> selectTpmTextbookList(TpmTextbook tpmTextbook);

    public int insertTpmTextbook(TpmTextbook tpmTextbook);

    public int updateTpmTextbook(TpmTextbook tpmTextbook);

    public int deleteTpmTextbookByTextbookId(Long textbookId);

    public int deleteTpmTextbookByTextbookIds(Long[] textbookIds);
}
