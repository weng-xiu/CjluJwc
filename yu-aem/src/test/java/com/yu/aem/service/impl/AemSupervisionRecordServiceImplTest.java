package com.yu.aem.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.aem.domain.AemSupervisionRecord;
import com.yu.aem.mapper.AemSupervisionRecordMapper;

/**
 * 督导听课记录服务测试：查询/新增补时间/修改补时间/单删/批删委托透传。
 */
@ExtendWith(MockitoExtension.class)
class AemSupervisionRecordServiceImplTest
{
    @Mock
    private AemSupervisionRecordMapper aemSupervisionRecordMapper;

    @InjectMocks
    private AemSupervisionRecordServiceImpl service;

    @Test
    @DisplayName("查询与新增：按ID/列表透传，新增补创建时间")
    void selectAndInsert()
    {
        AemSupervisionRecord record = new AemSupervisionRecord();
        when(aemSupervisionRecordMapper.selectAemSupervisionRecordByRecordId(1L)).thenReturn(record);
        when(aemSupervisionRecordMapper.selectAemSupervisionRecordList(record)).thenReturn(List.of(record));
        when(aemSupervisionRecordMapper.insertAemSupervisionRecord(record)).thenReturn(1);

        assertSame(record, service.selectAemSupervisionRecordByRecordId(1L));
        assertEquals(1, service.selectAemSupervisionRecordList(record).size());
        assertEquals(1, service.insertAemSupervisionRecord(record));
        assertNotNull(record.getCreateTime());
    }

    @Test
    @DisplayName("修改与删除：修改补更新时间，单删/批删透传影响行数")
    void updateAndDelete()
    {
        AemSupervisionRecord record = new AemSupervisionRecord();
        when(aemSupervisionRecordMapper.updateAemSupervisionRecord(record)).thenReturn(1);
        when(aemSupervisionRecordMapper.deleteAemSupervisionRecordByRecordId(1L)).thenReturn(1);
        when(aemSupervisionRecordMapper.deleteAemSupervisionRecordByRecordIds(any())).thenReturn(2);

        assertEquals(1, service.updateAemSupervisionRecord(record));
        assertNotNull(record.getUpdateTime());
        assertEquals(1, service.deleteAemSupervisionRecordByRecordId(1L));
        assertEquals(2, service.deleteAemSupervisionRecordByRecordIds(new Long[] { 1L, 2L }));
        verify(aemSupervisionRecordMapper).deleteAemSupervisionRecordByRecordIds(any());
    }
}
