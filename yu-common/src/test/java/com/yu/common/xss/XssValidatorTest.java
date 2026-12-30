package com.yu.common.xss;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * XSS 校验器测试：空值/纯文本放行，HTML 标签拒绝。
 */
class XssValidatorTest
{
    private final XssValidator validator = new XssValidator();

    @Test
    @DisplayName("isValid：null/空串/纯文本返回 true，含 HTML 标签返回 false")
    void validatesBlankAndPlainText()
    {
        assertTrue(validator.isValid(null, null));
        assertTrue(validator.isValid("", null));
        assertTrue(validator.isValid("   ", null));
        assertTrue(validator.isValid("正常文本 123", null));
        assertFalse(validator.isValid("<script>alert(1)</script>", null));
        assertFalse(validator.isValid("前文<div>内容</div>", null));
        assertFalse(validator.isValid("<br/>", null));
    }

    @Test
    @DisplayName("containsHtml：无标签返回 false，标签片段返回 true")
    void containsHtmlDetection()
    {
        assertFalse(XssValidator.containsHtml(""));
        assertFalse(XssValidator.containsHtml("abc"));
        assertTrue(XssValidator.containsHtml("<a href='x'>link</a>"));
        assertTrue(XssValidator.containsHtml("<img src=x />"));
    }
}
