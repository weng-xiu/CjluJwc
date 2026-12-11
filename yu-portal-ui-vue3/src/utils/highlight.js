/**
 * 搜索/菜单高亮输出（S-2 前端输出侧）。
 *
 * 高亮结果仍通过 v-html 渲染，因此必须先把服务端文本当纯文本转义，再插入唯一的高亮标签；
 * 禁止把标题、摘要、菜单名原样拼进 HTML。四栈（yu-ui / yu-ui-vue3 /
 * yu-portal-ui / yu-portal-ui-vue3）保持逐字节一致，由 bin/rich-text-contract-check.js 校验。
 */
const HTML_ESCAPES = {
  '&': '&amp;',
  '<': '&lt;',
  '>': '&gt;',
  '"': '&quot;',
  "'": '&#39;'
}
const SAFE_TAG = /^[a-z][a-z0-9-]*$/
const SAFE_CLASS = /^[a-z0-9_-]+$/
const REGEXP_META = /[.*+?^${}()|[\]\\]/g

export function escapeHtml(value) {
  if (value === null || value === undefined) return ''
  return String(value).replace(/[&<>"']/g, character => HTML_ESCAPES[character])
}

/**
 * 先转义再高亮：文本与关键词都转义后再匹配，避免 `<`、`&` 在两侧口径不一致。
 * 返回的 HTML 只包含转义后的文本与一个受控的高亮标签，可安全交给 v-html。
 */
export function highlightKeyword(text, keyword, tagName = 'em', className = 'search-highlight') {
  const escapedText = escapeHtml(text)
  const rawKeyword = String(keyword === null || keyword === undefined ? '' : keyword).trim()
  if (!escapedText || !rawKeyword) return escapedText

  const tag = SAFE_TAG.test(tagName) ? tagName : 'em'
  const cssClass = SAFE_CLASS.test(className) ? className : 'search-highlight'
  const pattern = new RegExp('(' + escapeHtml(rawKeyword).replace(REGEXP_META, '\\$&') + ')', 'gi')
  return escapedText.replace(pattern, `<${tag} class="${cssClass}">$1</${tag}>`)
}
