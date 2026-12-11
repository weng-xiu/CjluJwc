package com.yu.portal.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.yu.common.exception.ServiceException;
import com.yu.portal.domain.PortalArticle;
import com.yu.portal.domain.PortalBanner;
import com.yu.portal.domain.PortalColumn;
import com.yu.portal.domain.PortalNotice;
import com.yu.portal.mapper.PortalArticleMapper;
import com.yu.portal.mapper.PortalBannerMapper;
import com.yu.portal.mapper.PortalColumnMapper;
import com.yu.portal.mapper.PortalNoticeMapper;

/**
 * 门户内容类服务单元测试（G5 覆盖率爬坡 · V6.42 · yu-portal）。
 *
 * <p>文章/栏目/通知/轮播四类内容服务此前零覆盖，本类以纯 Mockito 锁定其 CRUD 委托契约，
 * 并重点覆盖文章审核状态机（草稿→待审核→已发布→已撤回）在「文章不存在」「状态不符」时的拒绝分支，
 * 以及落库前富文本二次白名单清洗（S-2：挡住定时任务等旁路直调 Service 的注入内容）。</p>
 *
 * @author G5
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PortalContentServiceImplTest
{
    @Mock
    private PortalArticleMapper portalArticleMapper;

    @Mock
    private PortalColumnMapper portalColumnMapper;

    @Mock
    private PortalNoticeMapper portalNoticeMapper;

    @Mock
    private PortalBannerMapper portalBannerMapper;

    @InjectMocks
    private PortalArticleServiceImpl articleService;

    @InjectMocks
    private PortalColumnServiceImpl columnService;

    @InjectMocks
    private PortalNoticeServiceImpl noticeService;

    @InjectMocks
    private PortalBannerServiceImpl bannerService;

    private static PortalArticle article(String publishStatus)
    {
        PortalArticle a = new PortalArticle();
        a.setArticleId(7L);
        a.setColumnId(3L);
        a.setTitle("选课通知");
        a.setPublishStatus(publishStatus);
        return a;
    }

    @Nested
    @DisplayName("文章服务")
    class Article
    {
        @Test
        @DisplayName("查询类方法直接委托 Mapper")
        void queriesDelegate()
        {
            PortalArticle query = new PortalArticle();
            List<PortalArticle> rows = Collections.singletonList(article("2"));
            when(portalArticleMapper.selectPortalArticleList(query)).thenReturn(rows);
            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(rows.get(0));
            when(portalArticleMapper.selectPublishedArticlesByColumnCode("notice")).thenReturn(rows);
            when(portalArticleMapper.selectFeaturedArticles()).thenReturn(rows);
            when(portalArticleMapper.selectPrevArticle(3L, 7L)).thenReturn(rows.get(0));
            when(portalArticleMapper.selectNextArticle(3L, 7L)).thenReturn(rows.get(0));
            when(portalArticleMapper.incrementViewCount(7L)).thenReturn(1);
            when(portalArticleMapper.deletePortalArticleByIds(any())).thenReturn(2);

            assertEquals(rows, articleService.selectPortalArticleList(query));
            assertNotNull(articleService.selectPortalArticleById(7L));
            assertEquals(rows, articleService.selectPublishedArticlesByColumnCode("notice"));
            assertEquals(rows, articleService.selectFeaturedArticles());
            assertNotNull(articleService.selectPrevArticle(3L, 7L));
            assertNotNull(articleService.selectNextArticle(3L, 7L));
            assertEquals(1, articleService.incrementViewCount(7L));
            assertEquals(2, articleService.deletePortalArticleByIds(new Long[] { 7L, 8L }));
        }

        @Test
        @DisplayName("新增与更新落库前清洗富文本并写入时间戳")
        void insertAndUpdateSanitize()
        {
            when(portalArticleMapper.insertPortalArticle(any())).thenReturn(1);
            when(portalArticleMapper.updatePortalArticle(any())).thenReturn(1);

            PortalArticle create = article(null);
            create.setContent("<p>正文</p><script>alert(1)</script>");
            assertEquals(1, articleService.insertPortalArticle(create));
            assertNotNull(create.getCreateTime());
            assertTrue(!create.getContent().contains("<script>"), "落库前必须剔除脚本标签，实际：" + create.getContent());

            PortalArticle update = article("0");
            update.setContent("<img src=x onerror=alert(1)>正文");
            assertEquals(1, articleService.updatePortalArticle(update));
            assertNotNull(update.getUpdateTime());
            assertTrue(!update.getContent().contains("onerror"), "事件属性必须被清洗，实际：" + update.getContent());
        }

        @Test
        @DisplayName("提交审核：不存在与状态不符被拒绝，草稿置为待审核")
        void submitForReview()
        {
            when(portalArticleMapper.selectPortalArticleById(anyLong())).thenReturn(null);
            assertEquals("文章不存在",
                    assertThrows(ServiceException.class, () -> articleService.submitForReview(7L)).getMessage());

            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(article("2"));
            assertEquals("仅草稿状态的文章可以提交审核",
                    assertThrows(ServiceException.class, () -> articleService.submitForReview(7L)).getMessage());

            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(article("0"));
            ArgumentCaptor<PortalArticle> captor = ArgumentCaptor.forClass(PortalArticle.class);
            articleService.submitForReview(7L);
            verify(portalArticleMapper).updatePortalArticle(captor.capture());
            assertEquals("1", captor.getValue().getPublishStatus());
            assertNotNull(captor.getValue().getUpdateTime());
        }

        @Test
        @DisplayName("审核通过与驳回：仅待审核态可流转，并记录审核人、意见与时间")
        void approveAndReject()
        {
            when(portalArticleMapper.selectPortalArticleById(anyLong())).thenReturn(null);
            assertEquals("文章不存在",
                    assertThrows(ServiceException.class, () -> articleService.approveArticle(7L, 9L, "ok")).getMessage());
            assertEquals("文章不存在",
                    assertThrows(ServiceException.class, () -> articleService.rejectArticle(7L, 9L, "no")).getMessage());

            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(article("0"));
            assertEquals("仅待审核状态的文章可以审批通过",
                    assertThrows(ServiceException.class, () -> articleService.approveArticle(7L, 9L, "ok")).getMessage());
            assertEquals("仅待审核状态的文章可以驳回",
                    assertThrows(ServiceException.class, () -> articleService.rejectArticle(7L, 9L, "no")).getMessage());

            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(article("1"));
            ArgumentCaptor<PortalArticle> captor = ArgumentCaptor.forClass(PortalArticle.class);
            articleService.approveArticle(7L, 9L, "同意发布");
            articleService.rejectArticle(7L, 9L, "补充材料");
            verify(portalArticleMapper, org.mockito.Mockito.times(2)).updatePortalArticle(captor.capture());
            PortalArticle approved = captor.getAllValues().get(0);
            assertEquals("2", approved.getPublishStatus());
            assertEquals(9L, approved.getReviewerId());
            assertEquals("同意发布", approved.getReviewComment());
            assertNotNull(approved.getPublishDate());
            assertNotNull(approved.getReviewTime());
            PortalArticle rejected = captor.getAllValues().get(1);
            assertEquals("0", rejected.getPublishStatus());
            assertEquals("补充材料", rejected.getReviewComment());
        }

        @Test
        @DisplayName("发布与撤回：发布不看状态，撤回只允许已发布")
        void publishAndWithdraw()
        {
            when(portalArticleMapper.selectPortalArticleById(anyLong())).thenReturn(null);
            assertEquals("文章不存在",
                    assertThrows(ServiceException.class, () -> articleService.publishArticle(7L)).getMessage());
            assertEquals("文章不存在",
                    assertThrows(ServiceException.class, () -> articleService.withdrawArticle(7L)).getMessage());

            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(article("1"));
            ArgumentCaptor<PortalArticle> captor = ArgumentCaptor.forClass(PortalArticle.class);
            articleService.publishArticle(7L);
            verify(portalArticleMapper).updatePortalArticle(captor.capture());
            assertEquals("2", captor.getValue().getPublishStatus());
            assertNotNull(captor.getValue().getPublishDate());

            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(article("0"));
            assertEquals("仅已发布的文章可以撤回",
                    assertThrows(ServiceException.class, () -> articleService.withdrawArticle(7L)).getMessage());

            when(portalArticleMapper.selectPortalArticleById(7L)).thenReturn(article("2"));
            ArgumentCaptor<PortalArticle> withdraw = ArgumentCaptor.forClass(PortalArticle.class);
            articleService.withdrawArticle(7L);
            verify(portalArticleMapper, org.mockito.Mockito.times(2)).updatePortalArticle(withdraw.capture());
            assertEquals("3", withdraw.getValue().getPublishStatus());
        }
    }

    @Nested
    @DisplayName("栏目 / 通知 / 轮播服务")
    class SimpleCrud
    {
        @Test
        @DisplayName("栏目：查询与增删改委托 Mapper 并写入时间戳")
        void columnCrud()
        {
            PortalColumn column = new PortalColumn();
            column.setColumnId(3L);
            column.setColumnName("通知公告");
            when(portalColumnMapper.selectPortalColumnList(column)).thenReturn(Collections.singletonList(column));
            when(portalColumnMapper.selectPortalColumnById(3L)).thenReturn(column);
            when(portalColumnMapper.selectPortalColumnByCode("notice")).thenReturn(column);
            when(portalColumnMapper.insertPortalColumn(any())).thenReturn(1);
            when(portalColumnMapper.updatePortalColumn(any())).thenReturn(1);
            when(portalColumnMapper.deletePortalColumnByIds(any())).thenReturn(1);

            assertEquals(1, columnService.selectPortalColumnList(column).size());
            assertNotNull(columnService.selectPortalColumnById(3L));
            assertNotNull(columnService.selectPortalColumnByCode("notice"));
            assertEquals(1, columnService.insertPortalColumn(column));
            assertNotNull(column.getCreateTime());
            assertEquals(1, columnService.updatePortalColumn(column));
            assertNotNull(column.getUpdateTime());
            assertEquals(1, columnService.deletePortalColumnByIds(new Long[] { 3L }));
        }

        @Test
        @DisplayName("通知：查询与增删改委托 Mapper 并写入时间戳")
        void noticeCrud()
        {
            PortalNotice notice = new PortalNotice();
            notice.setNoticeId(5L);
            notice.setNoticeTitle("考试安排");
            when(portalNoticeMapper.selectPortalNoticeByNoticeId(5L)).thenReturn(notice);
            when(portalNoticeMapper.selectPortalNoticeList(notice)).thenReturn(Collections.singletonList(notice));
            when(portalNoticeMapper.insertPortalNotice(any())).thenReturn(1);
            when(portalNoticeMapper.updatePortalNotice(any())).thenReturn(1);
            when(portalNoticeMapper.deletePortalNoticeByNoticeId(5L)).thenReturn(1);
            when(portalNoticeMapper.deletePortalNoticeByNoticeIds(any())).thenReturn(2);

            assertNotNull(noticeService.selectPortalNoticeByNoticeId(5L));
            assertEquals(1, noticeService.selectPortalNoticeList(notice).size());
            assertEquals(1, noticeService.insertPortalNotice(notice));
            assertNotNull(notice.getCreateTime());
            assertEquals(1, noticeService.updatePortalNotice(notice));
            assertNotNull(notice.getUpdateTime());
            assertEquals(1, noticeService.deletePortalNoticeByNoticeId(5L));
            assertEquals(2, noticeService.deletePortalNoticeByNoticeIds(new Long[] { 5L, 6L }));
        }

        @Test
        @DisplayName("轮播：查询与增删改委托 Mapper 并写入时间戳")
        void bannerCrud()
        {
            PortalBanner banner = new PortalBanner();
            banner.setBannerId(9L);
            banner.setTitle("首页大图");
            when(portalBannerMapper.selectPortalBannerList(banner)).thenReturn(Collections.singletonList(banner));
            when(portalBannerMapper.selectPortalBannerById(9L)).thenReturn(banner);
            when(portalBannerMapper.selectActiveBanners()).thenReturn(Collections.singletonList(banner));
            when(portalBannerMapper.insertPortalBanner(any())).thenReturn(1);
            when(portalBannerMapper.updatePortalBanner(any())).thenReturn(1);
            when(portalBannerMapper.deletePortalBannerByIds(any())).thenReturn(1);

            assertEquals(1, bannerService.selectPortalBannerList(banner).size());
            assertNotNull(bannerService.selectPortalBannerById(9L));
            assertEquals(1, bannerService.selectActiveBanners().size());
            assertEquals(1, bannerService.insertPortalBanner(banner));
            assertNotNull(banner.getCreateTime());
            assertEquals(1, bannerService.updatePortalBanner(banner));
            assertNotNull(banner.getUpdateTime());
            assertEquals(1, bannerService.deletePortalBannerByIds(new Long[] { 9L }));
        }
    }
}
