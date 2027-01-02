package com.yu.quartz.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.quartz.domain.SysJob;
import com.yu.quartz.service.impl.SysJobServiceImpl;

/**
 * 定时任务接口层测试（G5 覆盖率爬坡 · V6.30 · yu-quartz，MockMvc standalone）。
 *
 * <p>校验路由 {@code /monitor/job}：list/getInfo 只读委托；add/edit 的六道安全守卫（非法 cron、
 * rmi/ldap(s)/http(s) 调用、违规类、白名单外目标）在进入登录上下文前即返回 500 且不落库；
 * 合法请求经 {@link SecurityContextHolder} 注入登录态后透传服务层（白名单用多点全包名绕开容器查找）；
 * changeStatus/run/remove 的状态机与立即执行契约。Excel 导出依赖真实 POI，不属纯接口层契约故不模拟。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SysJobControllerMockMvcTest
{
    @Mock
    private SysJobServiceImpl jobService;

    @InjectMocks
    private SysJobController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp()
    {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @AfterEach
    void tearDown()
    {
        SecurityContextHolder.clearContext();
    }

    /** 注入一个登录用户，使 BaseController.getUsername() 可取到 createBy/updateBy。 */
    private void loginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("admin");
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(loginUser, null));
    }

    private String jobJson(String cron, String invokeTarget)
    {
        return "{\"jobName\":\"同步任务\",\"jobGroup\":\"DEFAULT\",\"cronExpression\":\"" + cron
                + "\",\"invokeTarget\":\"" + invokeTarget + "\"}";
    }

    @Test
    @DisplayName("list：查询条件绑定进域对象并返回表格分页结构")
    void list_bindsQueryFields() throws Exception
    {
        when(jobService.selectJobList(any(SysJob.class))).thenReturn(List.of());

        mockMvc.perform(get("/monitor/job/list").param("jobName", "同步任务"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.rows").isArray());

        verify(jobService).selectJobList(any(SysJob.class));
    }

    @Test
    @DisplayName("getInfo：路径变量绑定 jobId 并返回任务")
    void getInfo_returnsJob() throws Exception
    {
        SysJob job = new SysJob();
        job.setJobId(5L);
        job.setJobName("同步任务");
        when(jobService.selectJobById(5L)).thenReturn(job);

        mockMvc.perform(get("/monitor/job/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.jobId").value(5))
                .andExpect(jsonPath("$.data.jobName").value("同步任务"));
    }

    @Test
    @DisplayName("add：缺 jobName 被 @NotBlank 拦截返回 400，不落库")
    void add_missingJobNameRejected() throws Exception
    {
        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cronExpression\":\"0/5 * * * * ?\",\"invokeTarget\":\"com.yu.quartz.task.ryTask.ryNoParams()\"}"))
                .andExpect(status().isBadRequest());

        verify(jobService, never()).insertJob(any());
    }

    @Test
    @DisplayName("add：Cron 表达式非法时返回 500 且不落库")
    void add_invalidCron_rejected() throws Exception
    {
        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("not-a-cron", "ryTask.ryNoParams()")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).insertJob(any());
    }

    @Test
    @DisplayName("add：invokeTarget 含 rmi 调用被安全守卫拦截返回 500 且不落库")
    void add_rmiTarget_rejected() throws Exception
    {
        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0/5 * * * * ?", "rmi://evil/obj")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).insertJob(any());
    }

    @Test
    @DisplayName("add：invokeTarget 含 ldap 调用被安全守卫拦截返回 500 且不落库")
    void add_ldapTarget_rejected() throws Exception
    {
        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0/5 * * * * ?", "ldap://evil/o")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).insertJob(any());
    }

    @Test
    @DisplayName("add：invokeTarget 含 http 调用被安全守卫拦截返回 500 且不落库")
    void add_httpTarget_rejected() throws Exception
    {
        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0/5 * * * * ?", "http://evil.example/x")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).insertJob(any());
    }

    @Test
    @DisplayName("add：invokeTarget 含违规类被安全守卫拦截返回 500 且不落库")
    void add_forbiddenClass_rejected() throws Exception
    {
        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0/5 * * * * ?", "java.net.URL.open()")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).insertJob(any());
    }

    @Test
    @DisplayName("add：多点全包名不在白名单（点数>1 走字符串前缀判断，不触容器查找）返回 500 且不落库")
    void add_nonWhitelistTarget_rejected() throws Exception
    {
        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0/5 * * * * ?", "com.evil.task.run()")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).insertJob(any());
    }

    @Test
    @DisplayName("add：合法 cron + 白名单全包名目标，注入登录态后透传落库返回 200")
    void add_validWhitelistTarget_persists() throws Exception
    {
        loginUser();
        when(jobService.insertJob(any(SysJob.class))).thenReturn(1);

        mockMvc.perform(post("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0/5 * * * * ?", "com.yu.quartz.task.ryTask.ryNoParams()")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(jobService).insertJob(any(SysJob.class));
    }

    @Test
    @DisplayName("edit：Cron 非法返回 500 且不更新")
    void edit_invalidCron_rejected() throws Exception
    {
        mockMvc.perform(put("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("bad", "ryTask.ryNoParams()")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).updateJob(any());
    }

    @Test
    @DisplayName("edit：多点全包名不在白名单返回 500 且不更新")
    void edit_nonWhitelistTarget_rejected() throws Exception
    {
        mockMvc.perform(put("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0 0/2 * * * ?", "com.evil.task.run()")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));

        verify(jobService, never()).updateJob(any());
    }

    @Test
    @DisplayName("edit：合法请求注入登录态后透传更新返回 200")
    void edit_validTarget_updates() throws Exception
    {
        loginUser();
        when(jobService.updateJob(any(SysJob.class))).thenReturn(1);

        mockMvc.perform(put("/monitor/job")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jobJson("0 0/2 * * * ?", "com.yu.quartz.task.ryTask.ryNoParams()")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(jobService).updateJob(any(SysJob.class));
    }

    @Test
    @DisplayName("changeStatus：查回任务后置新状态并委托服务层")
    void changeStatus_delegatesWithNewStatus() throws Exception
    {
        SysJob stored = new SysJob();
        stored.setJobId(8L);
        when(jobService.selectJobById(8L)).thenReturn(stored);
        when(jobService.changeStatus(any(SysJob.class))).thenReturn(1);

        mockMvc.perform(put("/monitor/job/changeStatus")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":8,\"status\":\"1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(jobService).changeStatus(any(SysJob.class));
    }

    @Test
    @DisplayName("run：服务层确认存在时返回成功")
    void run_exists_returnsSuccess() throws Exception
    {
        when(jobService.run(any(SysJob.class))).thenReturn(true);

        mockMvc.perform(put("/monitor/job/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":9,\"jobGroup\":\"DEFAULT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(jobService).run(any(SysJob.class));
    }

    @Test
    @DisplayName("run：服务层返回不存在/过期时降级为 500 错误消息")
    void run_missing_returnsError() throws Exception
    {
        when(jobService.run(any(SysJob.class))).thenReturn(false);

        mockMvc.perform(put("/monitor/job/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":9,\"jobGroup\":\"DEFAULT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    @Test
    @DisplayName("changeStatus：缺 status 被 @NotBlank 拦截返回 400，不查库不改状态")
    void changeStatus_missingStatusRejected() throws Exception
    {
        mockMvc.perform(put("/monitor/job/changeStatus")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":8}"))
                .andExpect(status().isBadRequest());

        verify(jobService, never()).changeStatus(any());
    }

    @Test
    @DisplayName("run：缺 jobId 被 @NotNull 拦截返回 400，不触发执行")
    void run_missingJobIdRejected() throws Exception
    {
        mockMvc.perform(put("/monitor/job/run")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobGroup\":\"DEFAULT\"}"))
                .andExpect(status().isBadRequest());

        verify(jobService, never()).run(any());
    }

    @Test
    @DisplayName("remove：逗号路径变量批量删除绑定 Long[] 并返回成功")
    void remove_bindsCommaArray() throws Exception
    {
        mockMvc.perform(delete("/monitor/job/1,2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(jobService).deleteJobByIds(any(Long[].class));
    }
}
