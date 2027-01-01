package com.yu.tpm.mapper;

import java.util.List;
import com.yu.tpm.domain.TpmTextbookSelection;

/**
 * 课程教材选用Mapper接口。
 */
public interface TpmTextbookSelectionMapper
{
    public TpmTextbookSelection selectTpmTextbookSelectionBySelectionId(Long selectionId);

    public List<TpmTextbookSelection> selectTpmTextbookSelectionList(TpmTextbookSelection tpmTextbookSelection);

    public int insertTpmTextbookSelection(TpmTextbookSelection tpmTextbookSelection);

    public int updateTpmTextbookSelection(TpmTextbookSelection tpmTextbookSelection);

    public int deleteTpmTextbookSelectionBySelectionId(Long selectionId);

    public int deleteTpmTextbookSelectionBySelectionIds(Long[] selectionIds);
}
