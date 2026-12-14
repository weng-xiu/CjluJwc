package com.yu.sam.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.exception.ServiceException;
import com.yu.sam.domain.SamThesisTopic;
import com.yu.sam.mapper.SamThesisMapper;
import com.yu.sam.mapper.SamThesisTopicMapper;
import com.yu.system.facade.SystemCollaborationFacade;

/**
 * 毕业论文选题库服务单元测试（G5 覆盖率爬坡 · V6.56）。
 *
 * <p>纯 Mockito 隔离选题库与论文档案 Mapper，覆盖申报默认值、修改容量校验、
 * 已被选用的删除保护、审核状态机与上架名额校验。</p>
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SamThesisTopicServiceImplTest {

    private static final Long TOPIC_ID = 11L;

    @Mock
    private SamThesisTopicMapper samThesisTopicMapper;

    @Mock
    private SamThesisMapper samThesisMapper;

    @Mock
    private SystemCollaborationFacade sysUserService;

    @InjectMocks
    private SamThesisTopicServiceImpl service;

    @BeforeEach
    void setUp() {
        when(samThesisTopicMapper.insertSamThesisTopic(any())).thenReturn(1);
        when(samThesisTopicMapper.updateSamThesisTopic(any())).thenReturn(1);
        when(samThesisTopicMapper.deleteSamThesisTopicByTopicIds(any())).thenReturn(2);
    }

    private SamThesisTopic topic() {
        SamThesisTopic topic = new SamThesisTopic();
        topic.setTopicId(TOPIC_ID);
        topic.setTopicName("基于知识图谱的选课推荐");
        topic.setPlanYear("2026");
        topic.setAdvisor("teacher01");
        return topic;
    }

    @Test
    @DisplayName("详情与列表查询直通 Mapper")
    void delegates() {
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(topic());
        when(samThesisTopicMapper.selectSamThesisTopicList(any()))
                .thenReturn(Collections.singletonList(topic()));

        assertEquals("基于知识图谱的选课推荐",
                service.selectSamThesisTopicByTopicId(TOPIC_ID).getTopicName());
        assertEquals(1, service.selectSamThesisTopicList(new SamThesisTopic()).size());
    }

    @Test
    @DisplayName("新增：清空主键，容量非法取 1，已选人数清零，状态默认待审核")
    void insertDefaults() {
        SamThesisTopic topic = topic();
        topic.setCapacity(null);
        topic.setStatus(null);
        topic.setElectedCount(9);

        assertEquals(1, service.insertSamThesisTopic(topic));

        assertNull(topic.getTopicId());
        assertEquals(1, topic.getCapacity());
        assertEquals(0, topic.getElectedCount());
        assertEquals("0", topic.getStatus());
        assertNotNull(topic.getCreateTime());
        verify(samThesisTopicMapper).insertSamThesisTopic(topic);
    }

    @Test
    @DisplayName("新增：容量为 0 时兜底为 1，显式状态保持")
    void insertZeroCapacity() {
        SamThesisTopic topic = topic();
        topic.setCapacity(0);
        topic.setStatus("1");

        service.insertSamThesisTopic(topic);

        assertEquals(1, topic.getCapacity());
        assertEquals("1", topic.getStatus());
    }

    @Test
    @DisplayName("新增：正数容量保持原值")
    void insertPositiveCapacity() {
        SamThesisTopic topic = topic();
        topic.setCapacity(3);

        service.insertSamThesisTopic(topic);

        assertEquals(3, topic.getCapacity());
    }

    @Test
    @DisplayName("新增：教师姓名与登录名都为空时不回查也不补姓名")
    void insertWithoutAdvisor() {
        SamThesisTopic topic = topic();
        topic.setAdvisorName(null);
        topic.setAdvisor("");

        service.insertSamThesisTopic(topic);

        assertNull(topic.getAdvisorName());
        verify(sysUserService, never()).selectUserByUserName(any());
    }

    @Test
    @DisplayName("新增：缺教师姓名时按登录名回查昵称")
    void insertResolvesAdvisorName() {
        SamThesisTopic topic = topic();
        topic.setAdvisorName(null);
        SysUser user = new SysUser();
        user.setNickName("张老师");
        when(sysUserService.selectUserByUserName("teacher01")).thenReturn(user);

        service.insertSamThesisTopic(topic);

        assertEquals("张老师", topic.getAdvisorName());
    }

    @Test
    @DisplayName("新增：教师不存在时回落登录名")
    void insertAdvisorNotFound() {
        SamThesisTopic topic = topic();
        topic.setAdvisorName("  ");
        when(sysUserService.selectUserByUserName("teacher01")).thenReturn(null);

        service.insertSamThesisTopic(topic);

        assertEquals("teacher01", topic.getAdvisorName());
    }

    @Test
    @DisplayName("新增：教师回查异常时降级为登录名且不阻断申报")
    void insertAdvisorLookupFails() {
        SamThesisTopic topic = topic();
        topic.setAdvisorName(null);
        when(sysUserService.selectUserByUserName("teacher01"))
                .thenThrow(new ServiceException("用户服务不可用"));

        assertEquals(1, service.insertSamThesisTopic(topic));
        assertEquals("teacher01", topic.getAdvisorName());
    }

    @Test
    @DisplayName("新增：已带教师姓名时不触发用户回查")
    void insertKeepsAdvisorName() {
        SamThesisTopic topic = topic();
        topic.setAdvisorName("李老师");

        service.insertSamThesisTopic(topic);

        assertEquals("李老师", topic.getAdvisorName());
        verify(sysUserService, never()).selectUserByUserName(any());
    }

    @Test
    @DisplayName("修改：题目不存在拒绝")
    void updateNotExist() {
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.updateSamThesisTopic(topic()));
        assertTrue(ex.getMessage().contains("选题不存在"));
    }

    @Test
    @DisplayName("修改：容量低于已选人数拒绝")
    void updateCapacityBelowElected() {
        SamThesisTopic exist = topic();
        exist.setElectedCount(3);
        exist.setCapacity(5);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(exist);

        SamThesisTopic update = topic();
        update.setCapacity(2);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.updateSamThesisTopic(update));
        assertTrue(ex.getMessage().contains("已有 3 人选定"));
    }

    @Test
    @DisplayName("修改：未传容量或已选人数为空时放行并刷新更新时间")
    void updateAllowed() {
        SamThesisTopic exist = topic();
        exist.setElectedCount(null);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(exist);

        SamThesisTopic update = topic();
        update.setCapacity(1);

        assertEquals(1, service.updateSamThesisTopic(update));
        assertNotNull(update.getUpdateTime());

        SamThesisTopic noCapacity = topic();
        assertEquals(1, service.updateSamThesisTopic(noCapacity));
        assertNotNull(noCapacity.getUpdateTime());
    }

    @Test
    @DisplayName("删除：空入参直接返回 0，不触发档案校验")
    void deleteEmpty() {
        assertEquals(0, service.deleteSamThesisTopicByTopicIds(null));
        assertEquals(0, service.deleteSamThesisTopicByTopicIds(new Long[0]));
        verify(samThesisMapper, never()).countByTopicId(any());
    }

    @Test
    @DisplayName("删除：已有论文档案时拒绝，并带出题目名称")
    void deleteUsedTopic() {
        when(samThesisMapper.countByTopicId(TOPIC_ID)).thenReturn(1);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(topic());

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.deleteSamThesisTopicByTopicIds(new Long[] { TOPIC_ID }));
        assertTrue(ex.getMessage().contains("基于知识图谱的选课推荐"));
        assertTrue(ex.getMessage().contains("不能删除"));
    }

    @Test
    @DisplayName("删除：已占用但题目记录缺失时用主键兜底提示")
    void deleteUsedTopicWithoutRecord() {
        when(samThesisMapper.countByTopicId(TOPIC_ID)).thenReturn(1);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(null);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.deleteSamThesisTopicByTopicIds(new Long[] { TOPIC_ID }));
        assertTrue(ex.getMessage().contains(String.valueOf(TOPIC_ID)));
    }

    @Test
    @DisplayName("删除：未被选用的题目批量删除")
    void deleteUnusedTopics() {
        when(samThesisMapper.countByTopicId(any())).thenReturn(0);

        assertEquals(2, service.deleteSamThesisTopicByTopicIds(new Long[] { 1L, 2L }));
        verify(samThesisTopicMapper).deleteSamThesisTopicByTopicIds(any());
    }

    @Test
    @DisplayName("审核：题目不存在拒绝")
    void auditNotExist() {
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(null);

        assertThrows(ServiceException.class,
                () -> service.auditTopic(TOPIC_ID, true, "同意", "admin"));
    }

    @Test
    @DisplayName("审核：非待审核状态拒绝并给出中文状态名")
    void auditAlreadyAudited() {
        SamThesisTopic exist = topic();
        exist.setStatus("1");
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(exist);
        assertTrue(assertThrows(ServiceException.class,
                () -> service.auditTopic(TOPIC_ID, true, null, "admin"))
                .getMessage().contains("可选题"));

        exist.setStatus("2");
        assertTrue(assertThrows(ServiceException.class,
                () -> service.auditTopic(TOPIC_ID, true, null, "admin"))
                .getMessage().contains("已选满"));

        exist.setStatus("3");
        assertTrue(assertThrows(ServiceException.class,
                () -> service.auditTopic(TOPIC_ID, true, null, "admin"))
                .getMessage().contains("已下架"));
    }

    @Test
    @DisplayName("审核：通过置为可选题并记录意见与操作人")
    void auditPass() {
        SamThesisTopic exist = topic();
        exist.setStatus("0");
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(exist);

        assertEquals(1, service.auditTopic(TOPIC_ID, true, "同意立项", "admin"));

        ArgumentCaptor<SamThesisTopic> captor = ArgumentCaptor.forClass(SamThesisTopic.class);
        verify(samThesisTopicMapper).updateSamThesisTopic(captor.capture());
        SamThesisTopic update = captor.getValue();
        assertEquals("1", update.getStatus());
        assertEquals("同意立项", update.getAuditOpinion());
        assertEquals("admin", update.getUpdateBy());
        assertNotNull(update.getUpdateTime());
    }

    @Test
    @DisplayName("审核：不通过置为已下架")
    void auditReject() {
        SamThesisTopic exist = topic();
        exist.setStatus("0");
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(exist);

        service.auditTopic(TOPIC_ID, false, "选题重复", "admin");

        ArgumentCaptor<SamThesisTopic> captor = ArgumentCaptor.forClass(SamThesisTopic.class);
        verify(samThesisTopicMapper).updateSamThesisTopic(captor.capture());
        assertEquals("3", captor.getValue().getStatus());
        assertEquals("选题重复", captor.getValue().getAuditOpinion());
    }

    @Test
    @DisplayName("状态变更：题目不存在或状态非法拒绝")
    void changeStatusValidation() {
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(null);
        assertThrows(ServiceException.class, () -> service.changeStatus(TOPIC_ID, "1", "admin"));

        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(topic());
        assertThrows(ServiceException.class, () -> service.changeStatus(TOPIC_ID, "2", "admin"));
        assertThrows(ServiceException.class, () -> service.changeStatus(TOPIC_ID, null, "admin"));
    }

    @Test
    @DisplayName("状态变更：名额已满不允许上架")
    void changeStatusFull() {
        SamThesisTopic exist = topic();
        exist.setElectedCount(2);
        exist.setCapacity(2);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(exist);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.changeStatus(TOPIC_ID, "1", "admin"));
        assertTrue(ex.getMessage().contains("名额已满"));
    }

    @Test
    @DisplayName("状态变更：名额未满或计数缺失时可上架")
    void changeStatusOnShelf() {
        SamThesisTopic exist = topic();
        exist.setElectedCount(1);
        exist.setCapacity(2);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(exist);

        assertEquals(1, service.changeStatus(TOPIC_ID, "1", "admin"));

        SamThesisTopic noCount = topic();
        noCount.setElectedCount(null);
        noCount.setCapacity(null);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(noCount);
        assertEquals(1, service.changeStatus(TOPIC_ID, "1", "admin"));

        SamThesisTopic noCapacity = topic();
        noCapacity.setElectedCount(1);
        noCapacity.setCapacity(null);
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(noCapacity);
        assertEquals(1, service.changeStatus(TOPIC_ID, "1", "admin"));
    }

    @Test
    @DisplayName("状态变更：下架或回到待审核时直写状态与操作人")
    void changeStatusOthers() {
        when(samThesisTopicMapper.selectSamThesisTopicByTopicId(TOPIC_ID)).thenReturn(topic());

        assertEquals(1, service.changeStatus(TOPIC_ID, "3", "admin"));
        assertEquals(1, service.changeStatus(TOPIC_ID, "0", "admin"));

        ArgumentCaptor<SamThesisTopic> captor = ArgumentCaptor.forClass(SamThesisTopic.class);
        verify(samThesisTopicMapper, org.mockito.Mockito.times(2)).updateSamThesisTopic(captor.capture());
        assertEquals("3", captor.getAllValues().get(0).getStatus());
        assertEquals("0", captor.getAllValues().get(1).getStatus());
        assertEquals("admin", captor.getAllValues().get(0).getUpdateBy());
        assertNotNull(captor.getAllValues().get(0).getUpdateTime());
    }
}
