/**
 * 搜索/菜单高亮输出安全测试（utils/highlight.js，S-2 前端输出侧）。
 *
 * 高亮结果仍由 v-html 渲染，因此这里钉住两条硬约束：
 * 1) 服务端文本一律先转义，任何标签/事件属性都不能原样进入 DOM；
 * 2) 关键词先后经过 HTML 与正则两次转义，`<`、`&`、`.*` 等字符只能作为字面量匹配。
 */
import { escapeHtml, highlightKeyword } from '@/utils/highlight'

describe('escapeHtml', () => {
  it('空值与数字转为空串/字符串', () => {
    expect(escapeHtml(null)).toBe('')
    expect(escapeHtml(undefined)).toBe('')
    expect(escapeHtml(0)).toBe('0')
  })

  it('转义五个 HTML 特殊字符', () => {
    expect(escapeHtml('&<>"\'')).toBe('&amp;&lt;&gt;&quot;&#39;')
  })
})

describe('highlightKeyword', () => {
  it('标题中的标签与事件属性被转义，关键词仍能高亮', () => {
    const html = highlightKeyword('<img src=x onerror=alert(1)>选课通知', '选课')
    expect(html).toContain('&lt;img src=x onerror=alert(1)&gt;')
    expect(html).not.toContain('<img')
    expect(html).toContain('<em class="search-highlight">选课</em>通知')
  })

  it('关键词含尖括号时按字面量匹配', () => {
    expect(highlightKeyword('选课 <重要> 说明', '<重要>'))
      .toBe('选课 <em class="search-highlight">&lt;重要&gt;</em> 说明')
  })

  it('关键词含正则元字符时按字面量匹配', () => {
    expect(highlightKeyword('a.*b 与 aXXb', '.*')).toBe('a<em class="search-highlight">.*</em>b 与 aXXb')
  })

  it('关键词为空或文本为空时只返回转义结果', () => {
    expect(highlightKeyword('<b>正文</b>', '')).toBe('&lt;b&gt;正文&lt;/b&gt;')
    expect(highlightKeyword('<b>正文</b>', '   ')).toBe('&lt;b&gt;正文&lt;/b&gt;')
    expect(highlightKeyword('', '正文')).toBe('')
  })

  it('支持自定义标签与类名，匹配不区分大小写', () => {
    expect(highlightKeyword('Notice notice', 'NOTICE', 'span', 'highlight'))
      .toBe('<span class="highlight">Notice</span> <span class="highlight">notice</span>')
  })

  it('非法标签与类名回退到安全默认值', () => {
    const html = highlightKeyword('正文', '正文', '<script>', 'x" onclick="alert(1)')
    expect(html).toBe('<em class="search-highlight">正文</em>')
  })
})
