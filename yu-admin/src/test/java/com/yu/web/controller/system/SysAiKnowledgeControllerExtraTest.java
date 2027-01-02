package com.yu.web.controller.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.page.TableDataInfo;
import com.yu.common.utils.poi.ExcelUtil;
import com.yu.common.utils.web.PageUtils;
import com.yu.system.domain.SysAiKnowledge;
import com.yu.system.facade.SystemAiFacade;
import com.yu.web.domain.dto.SysAiKnowledgeForm;

/**
 * AI 知识库控制器补充测试：列表/导出/增删改与推荐问法。
 */
@ExtendWith(MockitoExtension.class)
@SuppressWarnings({ "rawtypes", "unchecked" })
class SysAiKnowledgeControllerExtraTest
{
    @Mock
    private SystemAiFacade sysAiKnowledgeService;

    @Mock
    private SystemAiFacade sysAiChatService;

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    private SysAiKnowledgeController controller()
    {
        SysAiKnowledgeController ctrl = new SysAiKnowledgeController();
        ReflectionTestUtils.setField(ctrl, "sysAiKnowledgeService", sysAiKnowledgeService);
        ReflectionTestUtils.setField(ctrl, "sysAiChatService", sysAiChatService);
        ReflectionTestUtils.setField(ctrl, "aiChatTaskService", sysAiKnowledgeService);
        ReflectionTestUtils.setField(ctrl, "aiLlmClient", sysAiKnowledgeService);
        return ctrl;
    }

    private void loginAdmin()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    @Test
    @DisplayName("list/export：列表返回分页表格，导出构造 ExcelUtil")
    void listAndExport()
    {
        List<SysAiKnowledge> data = new ArrayList<>(List.of(new SysAiKnowledge()));
        when(sysAiKnowledgeService.selectSysAiKnowledgeList(any(SysAiKnowledge.class))).thenReturn(data);

        try (MockedStatic<PageUtils> pageUtils = mockStatic(PageUtils.class))
        {
            TableDataInfo info = controller().list(new SysAiKnowledge());
            assertEquals(200, info.getCode());
            assertEquals(1, info.getRows().size());
        }

        try (MockedConstruction<ExcelUtil> construction = mockConstruction(ExcelUtil.class))
        {
            controller().export(new MockHttpServletResponse(), new SysAiKnowledge());
            assertEquals(1, construction.constructed().size());
        }
    }

    @Test
    @DisplayName("add/edit/remove：记录操作人并委托服务执行")
    void addEditRemove()
    {
        loginAdmin();
        when(sysAiKnowledgeService.insertSysAiKnowledge(any(SysAiKnowledge.class))).thenReturn(1);
        when(sysAiKnowledgeService.updateSysAiKnowledge(any(SysAiKnowledge.class))).thenReturn(1);
        when(sysAiKnowledgeService.deleteSysAiKnowledgeByKnowledgeIds(any())).thenReturn(2);

        SysAiKnowledgeForm add = new SysAiKnowledgeForm();
        add.setCategory("教务");
        add.setTitle("如何办理休学");
        add.setContent("提交休学申请");
        AjaxResult addRes = controller().add(add);
        assertTrue(addRes.isSuccess());
        ArgumentCaptor<SysAiKnowledge> addCaptor = ArgumentCaptor.forClass(SysAiKnowledge.class);
        verify(sysAiKnowledgeService).insertSysAiKnowledge(addCaptor.capture());
        assertEquals("admin", addCaptor.getValue().getCreateBy());
        assertEquals("如何办理休学", addCaptor.getValue().getTitle());

        SysAiKnowledgeForm edit = new SysAiKnowledgeForm();
        edit.setKnowledgeId(9L);
        AjaxResult editRes = controller().edit(edit);
        assertTrue(editRes.isSuccess());
        ArgumentCaptor<SysAiKnowledge> editCaptor = ArgumentCaptor.forClass(SysAiKnowledge.class);
        verify(sysAiKnowledgeService).updateSysAiKnowledge(editCaptor.capture());
        assertEquals("admin", editCaptor.getValue().getUpdateBy());
        assertEquals(9L, editCaptor.getValue().getKnowledgeId());

        AjaxResult removeRes = controller().remove(new Long[] { 1L, 2L });
        assertTrue(removeRes.isSuccess());
        verify(sysAiKnowledgeService).deleteSysAiKnowledgeByKnowledgeIds(new Long[] { 1L, 2L });
    }

    @Test
    @DisplayName("suggest：未传 limit 默认取 6，传值时按传入值查询")
    void suggestDefaultLimit()
    {
        when(sysAiChatService.suggestQuestions(6)).thenReturn(List.of("如何办理休学"));
        when(sysAiChatService.suggestQuestions(10)).thenReturn(List.of("如何办理休学", "成绩复核"));
        SysAiKnowledgeController ctrl = controller();

        AjaxResult def = ctrl.suggest(null);
        assertTrue(def.isSuccess());
        verify(sysAiChatService).suggestQuestions(eq(6));

        AjaxResult custom = ctrl.suggest(10);
        assertEquals(2, ((List<?>) custom.get(AjaxResult.DATA_TAG)).size());
        verify(sysAiChatService).suggestQuestions(eq(10));
    }
}
