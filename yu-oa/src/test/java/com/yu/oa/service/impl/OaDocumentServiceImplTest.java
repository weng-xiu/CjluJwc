package com.yu.oa.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.core.domain.entity.SysDept;
import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.oa.domain.OaDocument;
import com.yu.oa.domain.OaDocumentAttach;
import com.yu.oa.domain.OaDocumentCopy;
import com.yu.oa.domain.OaProcessInstance;
import com.yu.oa.domain.OaTaskRecord;
import com.yu.oa.mapper.OaDocumentAttachMapper;
import com.yu.oa.mapper.OaDocumentCopyMapper;
import com.yu.oa.mapper.OaDocumentMapper;
import com.yu.oa.mapper.OaProcessInstanceMapper;
import com.yu.oa.mapper.OaTaskRecordMapper;
import com.yu.oa.workflow.service.impl.OaWorkflowServiceImpl;
import com.yu.system.service.impl.SysDeptServiceImpl;

/**
 * 公文服务测试（V8.20 覆盖率爬坡 · yu-oa）：锁定增删改查子表联动、提交时的审批人解析与自审批拦截、
 * 审批/驳回/撤回的状态流转与待办已办聚合。Mapper、工作流服务、部门服务全部 Mock，不启容器不连库。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OaDocumentServiceImplTest
{
    private static final Long DOC_ID = 11L;
    private static final Long PROC_INST_ID = 5L;

    @Mock
    private OaDocumentMapper oaDocumentMapper;
    @Mock
    private OaDocumentAttachMapper oaDocumentAttachMapper;
    @Mock
    private OaDocumentCopyMapper oaDocumentCopyMapper;
    @Mock
    private OaProcessInstanceMapper oaProcessInstanceMapper;
    @Mock
    private OaTaskRecordMapper oaTaskRecordMapper;
    @Mock
    private OaWorkflowServiceImpl oaWorkflowService;
    @Mock
    private SysDeptServiceImpl sysDeptService;

    @InjectMocks
    private OaDocumentServiceImpl service;

    private static LoginUser loginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("tester");
        return new LoginUser(1L, 10L, user, Set.of());
    }

    private static OaDocument document(Long id, String originatorName, Long processInstanceId)
    {
        OaDocument doc = new OaDocument();
        doc.setDocumentId(id);
        doc.setOriginatorName(originatorName);
        doc.setProcessInstanceId(processInstanceId);
        return doc;
    }

    @Test
    @DisplayName("详情查询：命中时装配附件与抄送，未命中不查子表")
    void selectDetailLoadsChildrenOnlyWhenFound()
    {
        OaDocument doc = document(DOC_ID, "tester", null);
        List<OaDocumentAttach> attachList = List.of(new OaDocumentAttach());
        List<OaDocumentCopy> copyList = List.of(new OaDocumentCopy());
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaDocumentAttachMapper.selectOaDocumentAttachByDocumentId(DOC_ID)).thenReturn(attachList);
        when(oaDocumentCopyMapper.selectOaDocumentCopyByDocumentId(DOC_ID)).thenReturn(copyList);

        assertSame(doc, service.selectOaDocumentByDocumentId(DOC_ID));
        assertSame(attachList, doc.getAttachList());
        assertSame(copyList, doc.getCopyList());

        when(oaDocumentMapper.selectOaDocumentByDocumentId(99L)).thenReturn(null);
        assertNull(service.selectOaDocumentByDocumentId(99L));
        verify(oaDocumentAttachMapper, never()).selectOaDocumentAttachByDocumentId(99L);
    }

    @Test
    @DisplayName("列表查询直接委托 Mapper")
    void selectListDelegates()
    {
        OaDocument query = new OaDocument();
        List<OaDocument> list = List.of(document(DOC_ID, "tester", null));
        when(oaDocumentMapper.selectOaDocumentList(query)).thenReturn(list);
        assertSame(list, service.selectOaDocumentList(query));
    }

    @Test
    @DisplayName("新增：填充状态与发起人并写入附件/抄送，空子表不落库")
    void insertWritesChildrenAndDefaults()
    {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            when(oaDocumentMapper.insertOaDocument(any(OaDocument.class))).thenReturn(1, 0);

            OaDocument doc = new OaDocument();
            doc.setDocumentId(DOC_ID);
            OaDocumentAttach attach = new OaDocumentAttach();
            OaDocumentCopy copy = new OaDocumentCopy();
            doc.setAttachList(new ArrayList<>(List.of(attach)));
            doc.setCopyList(new ArrayList<>(List.of(copy)));

            assertEquals(1, service.insertOaDocument(doc));
            assertEquals("0", doc.getDocumentStatus());
            assertEquals(1L, doc.getOriginatorId());
            assertEquals("tester", doc.getOriginatorName());
            assertNotNull(doc.getCreateTime());
            assertEquals(DOC_ID, attach.getDocumentId());
            assertNotNull(attach.getCreateTime());
            assertEquals(DOC_ID, copy.getDocumentId());
            assertEquals("0", copy.getReadStatus());
            assertNotNull(copy.getCreateTime());
            verify(oaDocumentAttachMapper, times(1)).insertOaDocumentAttach(attach);
            verify(oaDocumentCopyMapper, times(1)).insertOaDocumentCopy(copy);

            OaDocument plain = new OaDocument();
            plain.setAttachList(Collections.emptyList());
            plain.setCopyList(null);
            assertEquals(0, service.insertOaDocument(plain));
            verify(oaDocumentAttachMapper, times(1)).insertOaDocumentAttach(any());
            verify(oaDocumentCopyMapper, times(1)).insertOaDocumentCopy(any());
        }
    }

    @Test
    @DisplayName("修改：先清空旧附件/抄送再重建")
    void updateReplacesChildren()
    {
        when(oaDocumentMapper.updateOaDocument(any(OaDocument.class))).thenReturn(1);
        OaDocument doc = new OaDocument();
        doc.setDocumentId(DOC_ID);
        doc.setAttachList(new ArrayList<>(List.of(new OaDocumentAttach())));
        doc.setCopyList(new ArrayList<>(List.of(new OaDocumentCopy())));

        assertEquals(1, service.updateOaDocument(doc));
        assertNotNull(doc.getUpdateTime());
        verify(oaDocumentAttachMapper).deleteOaDocumentAttachByDocumentId(DOC_ID);
        verify(oaDocumentCopyMapper).deleteOaDocumentCopyByDocumentId(DOC_ID);
        verify(oaDocumentAttachMapper).insertOaDocumentAttach(any(OaDocumentAttach.class));
        verify(oaDocumentCopyMapper).insertOaDocumentCopy(any(OaDocumentCopy.class));
    }

    @Test
    @DisplayName("单条与批量删除均先清子表")
    void deleteRemovesChildrenFirst()
    {
        when(oaDocumentMapper.deleteOaDocumentByDocumentId(DOC_ID)).thenReturn(1);
        assertEquals(1, service.deleteOaDocumentByDocumentId(DOC_ID));
        verify(oaDocumentAttachMapper).deleteOaDocumentAttachByDocumentId(DOC_ID);
        verify(oaDocumentCopyMapper).deleteOaDocumentCopyByDocumentId(DOC_ID);

        Long[] ids = { DOC_ID, 12L };
        when(oaDocumentMapper.deleteOaDocumentByDocumentIds(ids)).thenReturn(2);
        assertEquals(2, service.deleteOaDocumentByDocumentIds(ids));
        verify(oaDocumentAttachMapper).deleteOaDocumentAttachByDocumentId(12L);
        verify(oaDocumentCopyMapper).deleteOaDocumentCopyByDocumentId(12L);
    }

    @Test
    @DisplayName("提交：公文不存在或审批人为发起人本人时拦截")
    void submitRejectsMissingOrSelfApproval()
    {
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(null);
        RuntimeException missing = assertThrows(RuntimeException.class, () -> service.submitDocument(DOC_ID));
        assertEquals("公文不存在", missing.getMessage());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            OaDocument noDept = document(DOC_ID, "tester", null);
            when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(noDept);
            RuntimeException self = assertThrows(RuntimeException.class, () -> service.submitDocument(DOC_ID));
            assertEquals("审批人不能是发起人本人，请配置部门领导", self.getMessage());

            OaDocument withDept = document(DOC_ID, "tester", null);
            withDept.setOriginDeptId(20L);
            when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(withDept);
            SysDept blankLeader = new SysDept();
            blankLeader.setLeader("   ");
            when(sysDeptService.selectDeptById(20L)).thenReturn(blankLeader);
            assertThrows(RuntimeException.class, () -> service.submitDocument(DOC_ID));

            when(sysDeptService.selectDeptById(20L)).thenReturn(null);
            assertThrows(RuntimeException.class, () -> service.submitDocument(DOC_ID));
        }
        verify(oaWorkflowService, never()).startProcessInstance(anyString(), anyString(), anyMap());
    }

    @Test
    @DisplayName("提交成功：按部门领导装配变量并写入流程实例与公文状态")
    void submitSuccessWritesInstanceAndStatus()
    {
        OaDocument doc = document(DOC_ID, "tester", null);
        doc.setOriginDeptId(20L);
        SysDept dept = new SysDept();
        dept.setLeader("leader1");
        ProcessInstance processInstance = org.mockito.Mockito.mock(ProcessInstance.class);
        when(processInstance.getId()).thenReturn("pi-1");
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(sysDeptService.selectDeptById(20L)).thenReturn(dept);
        when(oaWorkflowService.startProcessInstance(eq("oa-document-flow"), eq("document:" + DOC_ID), anyMap()))
                .thenReturn(processInstance);
        when(oaDocumentMapper.updateOaDocument(any(OaDocument.class))).thenReturn(1);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");

            assertEquals(1, service.submitDocument(DOC_ID));
        }

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> variables = ArgumentCaptor.forClass(Map.class);
        verify(oaWorkflowService).startProcessInstance(eq("oa-document-flow"), eq("document:" + DOC_ID),
                variables.capture());
        assertEquals(DOC_ID, variables.getValue().get("documentId"));
        assertEquals("tester", variables.getValue().get("starter"));
        assertEquals("leader1", variables.getValue().get("deptLeader"));
        assertEquals("leader1", variables.getValue().get("officeApprover"));
        assertEquals("leader1", variables.getValue().get("publisher"));

        ArgumentCaptor<OaProcessInstance> instanceCaptor = ArgumentCaptor.forClass(OaProcessInstance.class);
        verify(oaProcessInstanceMapper).insertOaProcessInstance(instanceCaptor.capture());
        OaProcessInstance saved = instanceCaptor.getValue();
        assertEquals("document", saved.getBusinessType());
        assertEquals(DOC_ID, saved.getBusinessId());
        assertEquals("pi-1", saved.getProcInstId());
        assertEquals(1L, saved.getStarterId());
        assertEquals("tester", saved.getStarterName());
        assertEquals("0", saved.getProcessStatus());
        assertNotNull(saved.getStartTime());
        assertNotNull(saved.getCreateTime());

        ArgumentCaptor<OaDocument> updateCaptor = ArgumentCaptor.forClass(OaDocument.class);
        verify(oaDocumentMapper).updateOaDocument(updateCaptor.capture());
        assertEquals(DOC_ID, updateCaptor.getValue().getDocumentId());
        assertEquals("1", updateCaptor.getValue().getDocumentStatus());
        assertNotNull(updateCaptor.getValue().getUpdateTime());
    }

    @Test
    @DisplayName("审批：发起人本人审批被拦截")
    void approveRejectsSelfApproval()
    {
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(document(DOC_ID, "tester", PROC_INST_ID));
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> service.approveDocument(DOC_ID, "task1", "同意"));
            assertEquals("不能审批自己发起的公文", ex.getMessage());
        }
        verify(oaWorkflowService, never()).completeTask(anyString(), anyString(), anyMap(), anyString());
    }

    @Test
    @DisplayName("审批：流程未结束记录当前任务并回写审批中状态")
    void approveActiveTaskKeepsInstanceRunning()
    {
        OaDocument doc = document(DOC_ID, "other", PROC_INST_ID);
        OaProcessInstance instance = new OaProcessInstance();
        instance.setInstanceId(PROC_INST_ID);
        instance.setProcInstId("pi-1");
        instance.setProcessStatus("0");
        Task active = org.mockito.Mockito.mock(Task.class);
        when(active.getProcessInstanceId()).thenReturn("pi-1");
        when(active.getName()).thenReturn("领导审批");
        when(active.getAssignee()).thenReturn("leader1");
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(instance);
        when(oaWorkflowService.listTodoTasks("tester", null)).thenReturn(List.of(active));

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.approveDocument(DOC_ID, "task1", "同意"));
        }

        verify(oaWorkflowService).completeTask(eq("task1"), eq("tester"), anyMap(), eq("同意"));
        ArgumentCaptor<OaTaskRecord> recordCaptor = ArgumentCaptor.forClass(OaTaskRecord.class);
        verify(oaTaskRecordMapper).insertOaTaskRecord(recordCaptor.capture());
        OaTaskRecord record = recordCaptor.getValue();
        assertEquals(PROC_INST_ID, record.getInstanceId());
        assertEquals("task1", record.getTaskId());
        assertEquals(1L, record.getAssigneeId());
        assertEquals("tester", record.getAssigneeName());
        assertEquals("0", record.getActionType());
        assertEquals("同意", record.getComment());
        assertNotNull(record.getEndTime());
        assertNotNull(record.getCreateTime());

        assertEquals("领导审批", instance.getCurrentTaskName());
        assertEquals("leader1", instance.getCurrentAssignee());
        assertEquals("0", instance.getProcessStatus());
        assertNull(instance.getEndTime());
        verify(oaProcessInstanceMapper).updateOaProcessInstance(instance);

        ArgumentCaptor<OaDocument> updateCaptor = ArgumentCaptor.forClass(OaDocument.class);
        verify(oaDocumentMapper).updateOaDocument(updateCaptor.capture());
        assertEquals(DOC_ID, updateCaptor.getValue().getDocumentId());
        assertNull(updateCaptor.getValue().getDocumentStatus());
    }

    @Test
    @DisplayName("审批：无待办时流程结束并发布公文")
    void approveWithoutTodoCompletesAndPublishes()
    {
        OaDocument doc = document(DOC_ID, "other", PROC_INST_ID);
        OaProcessInstance instance = new OaProcessInstance();
        instance.setInstanceId(PROC_INST_ID);
        instance.setProcInstId("pi-1");
        instance.setProcessStatus("0");
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(instance);
        when(oaWorkflowService.listTodoTasks("tester", null)).thenReturn(Collections.emptyList());

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.approveDocument(DOC_ID, "task1", "同意"));
        }

        assertEquals("1", instance.getProcessStatus());
        assertNotNull(instance.getEndTime());
        ArgumentCaptor<OaDocument> updateCaptor = ArgumentCaptor.forClass(OaDocument.class);
        verify(oaDocumentMapper).updateOaDocument(updateCaptor.capture());
        assertEquals("2", updateCaptor.getValue().getDocumentStatus());
        assertNotNull(updateCaptor.getValue().getPublishTime());
    }

    @Test
    @DisplayName("审批：公文为空或未绑定流程时仅完成任务")
    void approveWithoutDocumentOrInstanceSkipsStatusUpdate()
    {
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(null);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.approveDocument(DOC_ID, "task1", "同意"));
        }
        verify(oaWorkflowService).completeTask(eq("task1"), eq("tester"), anyMap(), eq("同意"));
        verify(oaTaskRecordMapper, never()).insertOaTaskRecord(any());
        verify(oaProcessInstanceMapper, never()).updateOaProcessInstance(any());

        OaDocument noProcess = document(DOC_ID, "other", null);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(noProcess);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.approveDocument(DOC_ID, "task2", "同意"));
        }
        verify(oaDocumentMapper, never()).updateOaDocument(any());
    }

    @Test
    @DisplayName("审批：流程实例查不到时跳过实例与公文状态回写")
    void approveMissingInstanceSkipsUpdates()
    {
        OaDocument doc = document(DOC_ID, "other", PROC_INST_ID);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(null);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.approveDocument(DOC_ID, "task1", "同意"));
        }
        verify(oaTaskRecordMapper).insertOaTaskRecord(any());
        verify(oaProcessInstanceMapper, never()).updateOaProcessInstance(any());
        verify(oaDocumentMapper, never()).updateOaDocument(any());
    }

    @Test
    @DisplayName("驳回：自审批拦截，正常驳回置流程驳回并回写公文驳回状态")
    void rejectUpdatesInstanceAndDocument()
    {
        OaDocument self = document(DOC_ID, "tester", PROC_INST_ID);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(self);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            RuntimeException ex = assertThrows(RuntimeException.class,
                    () -> service.rejectDocument(DOC_ID, "task1", "不同意"));
            assertEquals("不能审批自己发起的公文", ex.getMessage());
        }
        verify(oaWorkflowService, never()).rejectTask(anyString(), anyString(), anyString());

        OaDocument doc = document(DOC_ID, "other", PROC_INST_ID);
        OaProcessInstance instance = new OaProcessInstance();
        instance.setInstanceId(PROC_INST_ID);
        instance.setProcessStatus("0");
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(instance);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.rejectDocument(DOC_ID, "task1", "不同意"));
        }

        verify(oaWorkflowService).rejectTask("task1", "tester", "不同意");
        ArgumentCaptor<OaTaskRecord> recordCaptor = ArgumentCaptor.forClass(OaTaskRecord.class);
        verify(oaTaskRecordMapper).insertOaTaskRecord(recordCaptor.capture());
        assertEquals("1", recordCaptor.getValue().getActionType());
        assertEquals("2", instance.getProcessStatus());
        assertNotNull(instance.getEndTime());
        verify(oaProcessInstanceMapper).updateOaProcessInstance(instance);
        ArgumentCaptor<OaDocument> updateCaptor = ArgumentCaptor.forClass(OaDocument.class);
        verify(oaDocumentMapper).updateOaDocument(updateCaptor.capture());
        assertEquals("4", updateCaptor.getValue().getDocumentStatus());
    }

    @Test
    @DisplayName("驳回：公文为空或流程实例缺失时仍回写公文驳回")
    void rejectHandlesMissingDocumentOrInstance()
    {
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(null);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.rejectDocument(DOC_ID, "task1", "不同意"));
        }
        verify(oaWorkflowService).rejectTask("task1", "tester", "不同意");
        verify(oaTaskRecordMapper, never()).insertOaTaskRecord(any());
        verify(oaDocumentMapper, never()).updateOaDocument(any());

        OaDocument doc = document(DOC_ID, "other", PROC_INST_ID);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(null);
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            assertEquals(1, service.rejectDocument(DOC_ID, "task2", "不同意"));
        }
        verify(oaProcessInstanceMapper, never()).updateOaProcessInstance(any());
        ArgumentCaptor<OaDocument> updateCaptor = ArgumentCaptor.forClass(OaDocument.class);
        verify(oaDocumentMapper).updateOaDocument(updateCaptor.capture());
        assertEquals("4", updateCaptor.getValue().getDocumentStatus());
    }

    @Test
    @DisplayName("撤回：无公文或无流程时返回 0，正常撤回取消流程并置草稿")
    void cancelHandlesProcessAndStatus()
    {
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(null);
        assertEquals(0, service.cancelDocument(DOC_ID));

        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(document(DOC_ID, "tester", null));
        assertEquals(0, service.cancelDocument(DOC_ID));

        OaDocument doc = document(DOC_ID, "tester", PROC_INST_ID);
        OaProcessInstance instance = new OaProcessInstance();
        instance.setInstanceId(PROC_INST_ID);
        instance.setProcInstId("pi-1");
        instance.setProcessStatus("0");
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(instance);
        when(oaDocumentMapper.updateOaDocument(any(OaDocument.class))).thenReturn(1);

        assertEquals(1, service.cancelDocument(DOC_ID));
        verify(oaWorkflowService).cancelProcessInstance("pi-1", "用户撤回");
        assertEquals("3", instance.getProcessStatus());
        assertNotNull(instance.getEndTime());
        verify(oaProcessInstanceMapper).updateOaProcessInstance(instance);
        ArgumentCaptor<OaDocument> updateCaptor = ArgumentCaptor.forClass(OaDocument.class);
        verify(oaDocumentMapper).updateOaDocument(updateCaptor.capture());
        assertEquals("0", updateCaptor.getValue().getDocumentStatus());
    }

    @Test
    @DisplayName("撤回：流程实例为空或未绑定引擎实例时跳过取消调用")
    void cancelSkipsEngineWhenInstanceMissing()
    {
        OaDocument doc = document(DOC_ID, "tester", PROC_INST_ID);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(doc);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(null);
        when(oaDocumentMapper.updateOaDocument(any(OaDocument.class))).thenReturn(1);
        assertEquals(1, service.cancelDocument(DOC_ID));
        verify(oaWorkflowService, never()).cancelProcessInstance(anyString(), anyString());

        OaProcessInstance noProcInst = new OaProcessInstance();
        noProcInst.setInstanceId(PROC_INST_ID);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(PROC_INST_ID)).thenReturn(noProcInst);
        assertEquals(1, service.cancelDocument(DOC_ID));
        verify(oaProcessInstanceMapper, never()).updateOaProcessInstance(any());
    }

    @Test
    @DisplayName("待办：仅返回业务类型为公文且公文存在的任务并回填任务 ID")
    void selectTodoFiltersByBusinessTypeAndExistence()
    {
        Task t1 = task("t1", "p1");
        Task t2 = task("t2", "p2");
        Task t3 = task("t3", "p3");
        Task t4 = task("t4", "p4");
        when(oaWorkflowService.listTodoTasks("tester", null)).thenReturn(List.of(t1, t2, t3, t4));
        when(oaProcessInstanceMapper.selectOaProcessInstanceList(any(OaProcessInstance.class))).thenAnswer(inv -> {
            OaProcessInstance query = inv.getArgument(0);
            if ("p1".equals(query.getProcInstId()))
            {
                return List.of(instance("document", DOC_ID));
            }
            if ("p3".equals(query.getProcInstId()))
            {
                return List.of(instance("meeting", 30L));
            }
            if ("p4".equals(query.getProcInstId()))
            {
                return List.of(instance("document", 12L));
            }
            return Collections.emptyList();
        });
        OaDocument found = document(DOC_ID, "tester", null);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(found);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(12L)).thenReturn(null);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            List<OaDocument> result = service.selectTodoList(new OaDocument());
            assertEquals(1, result.size());
            assertSame(found, result.get(0));
            assertEquals("t1", result.get(0).getRemark());
        }
    }

    @Test
    @DisplayName("已办：按已办实例过滤公文业务并跳过缺失记录")
    void selectDoneFiltersInstancesAndDocuments()
    {
        when(oaTaskRecordMapper.selectDoneInstanceIdsByAssigneeId(1L)).thenReturn(List.of(5L, 6L, 7L, 8L));
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(5L)).thenReturn(instance("document", DOC_ID));
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(6L)).thenReturn(null);
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(7L)).thenReturn(instance("meeting", 30L));
        when(oaProcessInstanceMapper.selectOaProcessInstanceByInstanceId(8L)).thenReturn(instance("document", 12L));
        OaDocument found = document(DOC_ID, "tester", null);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(DOC_ID)).thenReturn(found);
        when(oaDocumentMapper.selectOaDocumentByDocumentId(12L)).thenReturn(null);

        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            List<OaDocument> result = service.selectDoneList(new OaDocument());
            assertEquals(1, result.size());
            assertSame(found, result.get(0));
        }
    }

    private static Task task(String id, String procInstId)
    {
        Task task = org.mockito.Mockito.mock(Task.class);
        when(task.getId()).thenReturn(id);
        when(task.getProcessInstanceId()).thenReturn(procInstId);
        return task;
    }

    private static OaProcessInstance instance(String businessType, Long businessId)
    {
        OaProcessInstance instance = new OaProcessInstance();
        instance.setBusinessType(businessType);
        instance.setBusinessId(businessId);
        return instance;
    }
}
