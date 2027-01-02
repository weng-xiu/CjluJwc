package com.yu.portal.controller;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.yu.common.annotation.Log;
import com.yu.common.core.controller.BaseController;
import com.yu.common.core.domain.response.AjaxResult;
import com.yu.common.enums.BusinessType;
import com.yu.common.utils.security.SecurityUtils;
import com.yu.common.utils.html.RichTextSanitizer;
import com.yu.portal.controller.dto.PortalArticleForm;
import com.yu.portal.controller.dto.PortalArticleReviewForm;
import com.yu.portal.domain.PortalArticle;
import com.yu.portal.service.impl.PortalArticleServiceImpl;
import com.yu.common.core.page.TableDataInfo;

/**
 * 门户文章管理Controller（后台管理）
 *
 * @author ruoyi
 * @date 2026-07-13
 */
@RestController
@RequestMapping("/portal/articleManage")
public class PortalArticleManageController extends BaseController
{
    @Autowired
    private PortalArticleServiceImpl portalArticleService;

    @PreAuthorize("@ss.hasPermi('portal:article:list')")
    @GetMapping("/list")
    public TableDataInfo list(PortalArticle portalArticle)
    {
        startPage();
        List<PortalArticle> list = portalArticleService.selectPortalArticleList(portalArticle);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('portal:article:query')")
    @GetMapping(value = "/{articleId}")
    public AjaxResult getInfo(@PathVariable("articleId") Long articleId)
    {
        return success(portalArticleService.selectPortalArticleById(articleId));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:add')")
    @Log(title = "门户文章", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody PortalArticleForm form)
    {
        PortalArticle portalArticle = new PortalArticle();
        BeanUtils.copyProperties(form, portalArticle);
        // S-2：/portal/articleManage 已从 XssFilter 排除（保留富文本），正文必须在此按白名单净化，
        // Service 落库前会再清洗一次，双重校验兜住直接调用 Service 的旁路。
        portalArticle.setContent(RichTextSanitizer.sanitize(portalArticle.getContent()));
        return toAjax(portalArticleService.insertPortalArticle(portalArticle));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:edit')")
    @Log(title = "门户文章", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody PortalArticleForm form)
    {
        PortalArticle portalArticle = new PortalArticle();
        BeanUtils.copyProperties(form, portalArticle);
        // S-2：同 add，编辑入口同样必须先过白名单清洗，避免“先存干净、再改脏”绕过。
        portalArticle.setContent(RichTextSanitizer.sanitize(portalArticle.getContent()));
        return toAjax(portalArticleService.updatePortalArticle(portalArticle));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:remove')")
    @Log(title = "门户文章", businessType = BusinessType.DELETE)
    @DeleteMapping("/{articleIds}")
    public AjaxResult remove(@PathVariable Long[] articleIds)
    {
        return toAjax(portalArticleService.deletePortalArticleByIds(articleIds));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:publish')")
    @Log(title = "门户文章", businessType = BusinessType.UPDATE)
    @PutMapping("/publish/{articleId}")
    public AjaxResult publish(@PathVariable("articleId") Long articleId)
    {
        return toAjax(portalArticleService.publishArticle(articleId));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:publish')")
    @Log(title = "门户文章", businessType = BusinessType.UPDATE)
    @PutMapping("/submit/{articleId}")
    public AjaxResult submit(@PathVariable("articleId") Long articleId)
    {
        return toAjax(portalArticleService.submitForReview(articleId));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:review')")
    @Log(title = "门户文章", businessType = BusinessType.UPDATE)
    @PutMapping("/approve/{articleId}")
    public AjaxResult approve(@PathVariable("articleId") Long articleId,
                              @Validated @RequestBody PortalArticleReviewForm form)
    {
        Long reviewerId = SecurityUtils.getUserId();
        return toAjax(portalArticleService.approveArticle(articleId, reviewerId, form.getReviewComment()));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:review')")
    @Log(title = "门户文章", businessType = BusinessType.UPDATE)
    @PutMapping("/reject/{articleId}")
    public AjaxResult reject(@PathVariable("articleId") Long articleId,
                             @Validated @RequestBody PortalArticleReviewForm form)
    {
        Long reviewerId = SecurityUtils.getUserId();
        return toAjax(portalArticleService.rejectArticle(articleId, reviewerId, form.getReviewComment()));
    }

    @PreAuthorize("@ss.hasPermi('portal:article:publish')")
    @Log(title = "门户文章", businessType = BusinessType.UPDATE)
    @PutMapping("/withdraw/{articleId}")
    public AjaxResult withdraw(@PathVariable("articleId") Long articleId)
    {
        return toAjax(portalArticleService.withdrawArticle(articleId));
    }
}
