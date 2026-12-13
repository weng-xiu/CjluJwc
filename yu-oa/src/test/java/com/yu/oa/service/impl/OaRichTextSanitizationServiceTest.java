package com.yu.oa.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.yu.common.core.domain.entity.SysUser;
import com.yu.common.core.domain.model.LoginUser;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.oa.domain.OaDocument;
import com.yu.oa.domain.OaMeetingMinutes;
import com.yu.oa.domain.OaNotice;
import com.yu.oa.mapper.OaDocumentAttachMapper;
import com.yu.oa.mapper.OaDocumentCopyMapper;
import com.yu.oa.mapper.OaDocumentMapper;
import com.yu.oa.mapper.OaMeetingMinutesMapper;
import com.yu.oa.mapper.OaNoticeDeptMapper;
import com.yu.oa.mapper.OaNoticeMapper;

/**
 * OA 富文本服务层测试：直调 Service 的旁路也必须在落库前完成白名单清洗。
 */
@ExtendWith(MockitoExtension.class)
class OaRichTextSanitizationServiceTest
{
    private static final String DIRTY_CONTENT = "<p class=\"ql-align-center\">正文</p><script>alert(1)</script>"
            + "<img src=\"/upload/x.png\" onerror=\"alert(2)\"><a href=\"javascript:alert(3)\">链接</a>";

    private static final String SAFE_CONTENT = "<p class=\"ql-align-center\">正文</p><img src=\"/upload/x.png\">"
            + "<a rel=\"noopener noreferrer\">链接</a>";

    @Mock
    private OaDocumentMapper oaDocumentMapper;

    @Mock
    private OaDocumentAttachMapper oaDocumentAttachMapper;

    @Mock
    private OaDocumentCopyMapper oaDocumentCopyMapper;

    @Mock
    private OaNoticeMapper oaNoticeMapper;

    @Mock
    private OaNoticeDeptMapper oaNoticeDeptMapper;

    @Mock
    private OaMeetingMinutesMapper oaMeetingMinutesMapper;

    @InjectMocks
    private OaDocumentServiceImpl oaDocumentService;

    @InjectMocks
    private OaNoticeServiceImpl oaNoticeService;

    @InjectMocks
    private OaMeetingServiceImpl oaMeetingService;

    @Test
    @DisplayName("公文新增与更新均先清洗正文再调用 Mapper")
    void documentWritePathsSanitizeBeforePersistence() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            when(oaDocumentMapper.insertOaDocument(any(OaDocument.class))).thenAnswer(invocation ->
            {
                assertSanitized(((OaDocument) invocation.getArgument(0)).getContent());
                return 1;
            });
            when(oaDocumentMapper.updateOaDocument(any(OaDocument.class))).thenAnswer(invocation ->
            {
                assertSanitized(((OaDocument) invocation.getArgument(0)).getContent());
                return 1;
            });

            OaDocument document = new OaDocument();
            document.setContent(DIRTY_CONTENT);
            assertEquals(1, oaDocumentService.insertOaDocument(document));

            document.setDocumentId(3L);
            document.setContent(DIRTY_CONTENT);
            assertEquals(1, oaDocumentService.updateOaDocument(document));
        }
    }

    @Test
    @DisplayName("公告新增与更新均先清洗正文再调用 Mapper")
    void noticeWritePathsSanitizeBeforePersistence() {
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");
            when(oaNoticeMapper.insertOaNotice(any(OaNotice.class))).thenAnswer(invocation ->
            {
                assertSanitized(((OaNotice) invocation.getArgument(0)).getNoticeContent());
                return 1;
            });
            when(oaNoticeMapper.updateOaNotice(any(OaNotice.class))).thenAnswer(invocation ->
            {
                assertSanitized(((OaNotice) invocation.getArgument(0)).getNoticeContent());
                return 1;
            });

            OaNotice notice = new OaNotice();
            notice.setNoticeContent(DIRTY_CONTENT);
            assertEquals(1, oaNoticeService.insertOaNotice(notice));

            notice.setNoticeId(4L);
            notice.setNoticeContent(DIRTY_CONTENT);
            assertEquals(1, oaNoticeService.updateOaNotice(notice));
        }
    }

    @Test
    @DisplayName("会议纪要新增与更新均先清洗正文再调用 Mapper")
    void minutesWritePathsSanitizeBeforePersistence() {
        OaMeetingMinutes exist = new OaMeetingMinutes();
        exist.setMinutesId(8L);
        when(oaMeetingMinutesMapper.selectOaMeetingMinutesByMeetingId(2L)).thenReturn(exist);
        when(oaMeetingMinutesMapper.updateOaMeetingMinutes(any(OaMeetingMinutes.class))).thenAnswer(invocation ->
        {
            assertSanitized(((OaMeetingMinutes) invocation.getArgument(0)).getContent());
            return 1;
        });

        OaMeetingMinutes minutes = new OaMeetingMinutes();
        minutes.setMeetingId(2L);
        minutes.setContent(DIRTY_CONTENT);
        assertEquals(1, oaMeetingService.saveMinutes(minutes));

        when(oaMeetingMinutesMapper.selectOaMeetingMinutesByMeetingId(3L)).thenReturn(null);
        when(oaMeetingMinutesMapper.insertOaMeetingMinutes(any(OaMeetingMinutes.class))).thenAnswer(invocation ->
        {
            assertSanitized(((OaMeetingMinutes) invocation.getArgument(0)).getContent());
            return 1;
        });
        try (MockedStatic<SecurityUtils> security = mockStatic(SecurityUtils.class))
        {
            security.when(SecurityUtils::getLoginUser).thenReturn(loginUser());
            security.when(SecurityUtils::getUsername).thenReturn("tester");

            minutes.setMeetingId(3L);
            minutes.setContent(DIRTY_CONTENT);
            assertEquals(1, oaMeetingService.saveMinutes(minutes));
        }
    }

    private static void assertSanitized(String content)
    {
        assertEquals(SAFE_CONTENT, content);
    }

    private static LoginUser loginUser()
    {
        SysUser user = new SysUser();
        user.setUserId(1L);
        user.setUserName("tester");
        return new LoginUser(1L, 10L, user, Set.of());
    }
}
