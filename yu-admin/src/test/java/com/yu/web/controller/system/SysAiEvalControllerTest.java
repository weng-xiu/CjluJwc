package com.yu.web.controller.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.mock.web.MockHttpServletResponse;

import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.system.domain.SysAiEvalCase;
import com.yu.system.domain.SysAiEvalResult;
import com.yu.system.domain.SysAiEvalRun;
import com.yu.system.facade.SystemAiFacade;
import com.yu.system.facade.SystemConfigFacade;
import com.yu.web.domain.dto.SysAiEvalCaseForm;

/**
 * 智能体发布前评测控制器单元测试（G5 覆盖率爬坡 · V6.44 · yu-admin）。
 *
 * <p>评测控制器是发布门禁的最后一公里，重点不在 CRUD 而在三态门禁：</p>
 * <p>① 开关显式关闭（{@code ai.eval.publish.enabled=false}）→ 只留痕、放行；
 * ② 开关开启且评测结果为 BLOCK → 拦截并回传通过率/阈值（缺值按 0 展示，不能出现 "null%"）；
 * ③ 开关开启且通过 → 放行。另有两条导出（用例导出、逐条结果导出）走真实 POI 写出。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysAiEvalControllerTest
{
    @Mock
    private SystemAiFacade evalService;

    @Mock
    private SystemConfigFacade configService;

    @InjectMocks
    private SysAiEvalController controller;

    private MockedStatic<SecurityUtils> security;

    @BeforeEach
    void setUp()
    {
        security = mockStatic(SecurityUtils.class);
        LoginUser loginUser = mock(LoginUser.class);
        when(loginUser.getUsername()).thenReturn("admin");
        security.when(SecurityUtils::getLoginUser).thenReturn(loginUser);
    }

    @AfterEach
    void tearDown()
    {
        security.close();
    }

    @Test
    @DisplayName("用例 CRUD：新增/修改回填操作人，删除按 ID 数组，详情返回实体")
    void caseCrud()
    {
        SysAiEvalCaseForm form = new SysAiEvalCaseForm();
        form.setCaseId(3L);
        form.setQuestion("如何办理休学");
        SysAiEvalCase evalCase = evalCase(3L);
        when(evalService.insertEvalCase(any())).thenReturn(1);
        when(evalService.updateEvalCase(any())).thenReturn(1);
        when(evalService.deleteEvalCaseByIds(any())).thenReturn(2);
        when(evalService.selectEvalCaseById(3L)).thenReturn(evalCase);

        assertEquals(200, controller.addCase(form).get(AjaxResult.CODE_TAG));
        ArgumentCaptor<SysAiEvalCase> insertCaptor = ArgumentCaptor.forClass(SysAiEvalCase.class);
        verify(evalService).insertEvalCase(insertCaptor.capture());
        assertEquals("admin", insertCaptor.getValue().getCreateBy());
        assertEquals("如何办理休学", insertCaptor.getValue().getQuestion());

        assertEquals(200, controller.editCase(form).get(AjaxResult.CODE_TAG));
        ArgumentCaptor<SysAiEvalCase> updateCaptor = ArgumentCaptor.forClass(SysAiEvalCase.class);
        verify(evalService).updateEvalCase(updateCaptor.capture());
        assertEquals("admin", updateCaptor.getValue().getUpdateBy());
        assertEquals(3L, updateCaptor.getValue().getCaseId());

        assertEquals(200, controller.removeCase(new Long[] { 3L, 4L }).get(AjaxResult.CODE_TAG));
        assertSame(evalCase, controller.getCase(3L).get(AjaxResult.DATA_TAG));
    }

    @Test
    @DisplayName("用例导出：真实写出 xlsx 字节")
    void caseExport()
    {
        when(evalService.selectEvalCaseList(any())).thenReturn(new ArrayList<>(List.of(evalCase(3L))));
        MockHttpServletResponse response = new MockHttpServletResponse();

        controller.caseExport(response, new SysAiEvalCase());

        assertTrue(response.getContentAsByteArray().length > 0);
    }

    @Test
    @DisplayName("手动评测：返回批次实体并携带操作人")
    void runManual()
    {
        SysAiEvalRun run = new SysAiEvalRun();
        run.setRunId(11L);
        when(evalService.evaluate(SysAiEvalRun.TRIGGER_MANUAL, "admin")).thenReturn(run);

        assertSame(run, controller.run().get(AjaxResult.DATA_TAG));
        verify(evalService).evaluate(SysAiEvalRun.TRIGGER_MANUAL, "admin");
    }

    @Test
    @DisplayName("发布门禁：开关关闭时只留痕并放行")
    void publishCheckDisabled()
    {
        SysAiEvalRun run = new SysAiEvalRun();
        when(configService.selectConfigByKey("ai.eval.publish.enabled")).thenReturn(" FALSE ");
        when(evalService.evaluate(SysAiEvalRun.TRIGGER_PUBLISH, "admin")).thenReturn(run);

        AjaxResult result = controller.publishCheck();

        assertEquals("发布门禁已关闭，本次仅评测留痕", result.get("msg"));
        assertSame(run, result.get(AjaxResult.DATA_TAG));
    }

    @Test
    @DisplayName("发布门禁：评测不通过时拦截，回传通过率与阈值（缺值按 0）")
    void publishCheckBlocked()
    {
        SysAiEvalRun run = new SysAiEvalRun();
        run.setResult(SysAiEvalRun.RESULT_BLOCK);
        run.setPassRate(null);
        run.setPassThreshold(80d);
        when(configService.selectConfigByKey(anyString())).thenReturn(null);
        when(evalService.evaluate(SysAiEvalRun.TRIGGER_PUBLISH, "admin")).thenReturn(run);

        AjaxResult result = controller.publishCheck();

        assertEquals(500, result.get(AjaxResult.CODE_TAG));
        String msg = String.valueOf(result.get("msg"));
        assertTrue(msg.contains("发布被拦截"), msg);
        assertTrue(msg.contains("0%"), "缺通过率按 0 展示，不能出现 null%：" + msg);
        assertTrue(msg.contains("80.0%"));
        assertSame(run, result.get("run"));
    }

    @Test
    @DisplayName("发布门禁：评测通过时放行")
    void publishCheckPassed()
    {
        SysAiEvalRun run = new SysAiEvalRun();
        run.setResult(SysAiEvalRun.RESULT_PASS);
        when(configService.selectConfigByKey(anyString())).thenReturn("true");
        when(evalService.evaluate(SysAiEvalRun.TRIGGER_PUBLISH, "admin")).thenReturn(run);

        AjaxResult result = controller.publishCheck();

        assertEquals("评测通过，允许发布", result.get("msg"));
        assertSame(run, result.get(AjaxResult.DATA_TAG));
    }

    @Test
    @DisplayName("批次详情与逐条结果：明细落 data，逐条结果可真实导出")
    void runDetailAndResultsExport()
    {
        SysAiEvalRun run = new SysAiEvalRun();
        run.setRunId(11L);
        SysAiEvalResult row = new SysAiEvalResult();
        List<SysAiEvalResult> rows = new ArrayList<>(List.of(row));
        when(evalService.selectEvalRunById(11L)).thenReturn(run);
        when(evalService.selectResultsByRunId(11L)).thenReturn(rows);

        assertSame(run, controller.getRun(11L).get(AjaxResult.DATA_TAG));
        assertEquals(rows, controller.runResults(11L).get(AjaxResult.DATA_TAG));

        MockHttpServletResponse response = new MockHttpServletResponse();
        controller.exportResults(response, 11L);
        assertTrue(response.getContentAsByteArray().length > 0);
    }

    private static SysAiEvalCase evalCase(Long caseId)
    {
        SysAiEvalCase evalCase = new SysAiEvalCase();
        evalCase.setCaseId(caseId);
        return evalCase;
    }
}
