package com.yu.tpm.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.tpm.controller.dto.TpmTextbookSelectionAuditForm;
import com.yu.tpm.domain.TpmTextbookSelection;
import com.yu.tpm.mapper.TpmTextbookSelectionMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TpmTextbookSelectionServiceImplTest {

    @Mock
    private TpmTextbookSelectionMapper tpmTextbookSelectionMapper;

    @InjectMocks
    private TpmTextbookSelectionServiceImpl service;

    private TpmTextbookSelection record(String status) {
        TpmTextbookSelection s = new TpmTextbookSelection();
        s.setSelectionId(1L);
        s.setSemesterId(10L);
        s.setCourseId(20L);
        s.setTextbookId(30L);
        s.setSelectType("1");
        s.setStatus(status);
        return s;
    }

    @Test
    @DisplayName("查询直通 Mapper")
    void queries() {
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("0"));
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(any()))
                .thenReturn(Collections.singletonList(record("0")));
        assertEquals("0", service.selectTpmTextbookSelectionBySelectionId(1L).getStatus());
        assertEquals(1, service.selectTpmTextbookSelectionList(new TpmTextbookSelection()).size());
    }

    @Test
    @DisplayName("新增：重复选用拒绝；列表为空或不同类型放行并补齐默认值")
    void insert() {
        TpmTextbookSelection sel = record(null);
        sel.setSelectType(null);
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(any()))
                .thenReturn(Collections.singletonList(record("0")));
        assertThrows(ServiceException.class, () -> service.insertTpmTextbookSelection(sel));

        TpmTextbookSelection differentType = record("0");
        differentType.setSelectType("2");
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(any()))
                .thenReturn(Collections.singletonList(differentType));
        when(tpmTextbookSelectionMapper.insertTpmTextbookSelection(any())).thenReturn(1);
        TpmTextbookSelection fresh = record(null);
        fresh.setSelectType(null);
        assertEquals(1, service.insertTpmTextbookSelection(fresh));
        assertEquals("1", fresh.getSelectType());
        assertEquals("0", fresh.getStatus());
        assertEquals("0", fresh.getDelFlag());
        assertNotNull(fresh.getCreateTime());

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(any())).thenReturn(null);
        service.insertTpmTextbookSelection(record(null));
        verify(tpmTextbookSelectionMapper, org.mockito.Mockito.times(2)).insertTpmTextbookSelection(any());
    }

    @Test
    @DisplayName("修改：不存在或非草稿/退回拒绝，重复校验排除自身")
    void update() {
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(99L)).thenReturn(null);
        TpmTextbookSelection missing = record("0");
        missing.setSelectionId(99L);
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookSelection(missing));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("1"));
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookSelection(record("0")));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("4"));
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(any())).thenReturn(Collections.singletonList(record("4")));
        when(tpmTextbookSelectionMapper.updateTpmTextbookSelection(any())).thenReturn(1);
        TpmTextbookSelection self = record("4");
        assertEquals(1, service.updateTpmTextbookSelection(self));
        assertNotNull(self.getUpdateTime());

        TpmTextbookSelection duplicate = record("4");
        duplicate.setSelectionId(2L);
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(2L)).thenReturn(record("0"));
        assertThrows(ServiceException.class, () -> service.updateTpmTextbookSelection(duplicate));
    }

    @Test
    @DisplayName("删除：单条/批量均校验存在与可编辑状态")
    void delete() {
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.deleteTpmTextbookSelectionBySelectionId(1L));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("2"));
        assertThrows(ServiceException.class, () -> service.deleteTpmTextbookSelectionBySelectionId(1L));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("0"));
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(2L)).thenReturn(record("0"));
        when(tpmTextbookSelectionMapper.deleteTpmTextbookSelectionBySelectionId(1L)).thenReturn(1);
        when(tpmTextbookSelectionMapper.deleteTpmTextbookSelectionBySelectionIds(any(Long[].class))).thenReturn(2);
        assertEquals(1, service.deleteTpmTextbookSelectionBySelectionId(1L));
        assertEquals(2, service.deleteTpmTextbookSelectionBySelectionIds(new Long[] { 1L, 2L }));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(2L)).thenReturn(record("3"));
        assertThrows(ServiceException.class,
                () -> service.deleteTpmTextbookSelectionBySelectionIds(new Long[] { 1L, 2L }));
        verify(tpmTextbookSelectionMapper, org.mockito.Mockito.times(1))
                .deleteTpmTextbookSelectionBySelectionIds(any(Long[].class));
    }

    @Test
    @DisplayName("提交：仅草稿/退回可提交并写入提交人/时间")
    void submit() {
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("1"));
        assertThrows(ServiceException.class, () -> service.submit(1L, "admin"));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("0"));
        when(tpmTextbookSelectionMapper.updateTpmTextbookSelection(any())).thenReturn(1);
        assertEquals(1, service.submit(1L, "admin"));
        verify(tpmTextbookSelectionMapper).updateTpmTextbookSelection(org.mockito.ArgumentMatchers.argThat(s ->
                "1".equals(s.getStatus()) && "admin".equals(s.getSubmitBy()) && s.getSubmitTime() != null));
    }

    @Test
    @DisplayName("院系初审：状态必须为待院系审核，通过转待教务处审定，退回转已退回")
    void deptAudit() {
        TpmTextbookSelectionAuditForm form = new TpmTextbookSelectionAuditForm();
        form.setSelectionId(1L);
        form.setApproved(true);
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("0"));
        assertThrows(ServiceException.class, () -> service.deptAudit(form, "dept01"));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("1"));
        when(tpmTextbookSelectionMapper.updateTpmTextbookSelection(any())).thenReturn(1);
        assertEquals(1, service.deptAudit(form, "dept01"));
        verify(tpmTextbookSelectionMapper).updateTpmTextbookSelection(org.mockito.ArgumentMatchers.argThat(s ->
                "2".equals(s.getStatus()) && "dept01".equals(s.getDeptAuditBy())
                        && "".equals(s.getDeptAuditRemark()) && s.getDeptAuditTime() != null));

        form.setApproved(false);
        form.setRemark("退回修改");
        service.deptAudit(form, "dept01");
        verify(tpmTextbookSelectionMapper).updateTpmTextbookSelection(org.mockito.ArgumentMatchers.argThat(s ->
                "4".equals(s.getStatus()) && "退回修改".equals(s.getDeptAuditRemark())));
    }

    @Test
    @DisplayName("教务处审定：状态必须为待教务处审定，通过生效，退回退回")
    void eduAudit() {
        TpmTextbookSelectionAuditForm form = new TpmTextbookSelectionAuditForm();
        form.setSelectionId(1L);
        form.setApproved(true);
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("1"));
        assertThrows(ServiceException.class, () -> service.eduAudit(form, "edu01"));

        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionBySelectionId(1L)).thenReturn(record("2"));
        when(tpmTextbookSelectionMapper.updateTpmTextbookSelection(any())).thenReturn(1);
        assertEquals(1, service.eduAudit(form, "edu01"));
        verify(tpmTextbookSelectionMapper).updateTpmTextbookSelection(org.mockito.ArgumentMatchers.argThat(s ->
                "3".equals(s.getStatus()) && "edu01".equals(s.getEduAuditBy()) && s.getEduAuditTime() != null));

        form.setApproved(false);
        form.setRemark("不同意");
        service.eduAudit(form, "edu01");
        verify(tpmTextbookSelectionMapper).updateTpmTextbookSelection(org.mockito.ArgumentMatchers.argThat(s ->
                "4".equals(s.getStatus()) && "不同意".equals(s.getEduAuditRemark())));
    }

    @Test
    @DisplayName("重复选用校验：不同选用类型不冲突；列表含不同记录时可覆盖多条分支")
    void duplicateCheckBranches() {
        when(tpmTextbookSelectionMapper.insertTpmTextbookSelection(any())).thenReturn(1);
        TpmTextbookSelection s2 = record(null);
        s2.setSelectType("2");
        List<TpmTextbookSelection> list = Arrays.asList(record("0"), new TpmTextbookSelection());
        when(tpmTextbookSelectionMapper.selectTpmTextbookSelectionList(any())).thenReturn(list);
        assertEquals(1, service.insertTpmTextbookSelection(s2));
    }
}
