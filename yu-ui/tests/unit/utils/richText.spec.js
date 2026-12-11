/**
 * 富文本输出清洗测试（utils/richText.js，S-2 输出侧）。
 *
 * 后端已对 OA 公文/公告/门户文章做白名单清洗，但历史数据与旁路写入仍可能带脏；
 * 输出侧 DOMPurify 是最后一道防线，这里用常见 XSS 载荷钉住标签、属性与协议三层过滤。
 */
import { sanitizeRichText } from '@/utils/richText'

function render(html) {
  const container = document.createElement('div')
  container.innerHTML = sanitizeRichText(html)
  return container
}

describe('sanitizeRichText', () => {
  it('空值转为空字符串，普通正文原样输出', () => {
    expect(sanitizeRichText(null)).toBe('')
    expect(sanitizeRichText(undefined)).toBe('')
    expect(sanitizeRichText('')).toBe('')
    expect(sanitizeRichText('<p>选课<strong>通知</strong></p>')).toBe('<p>选课<strong>通知</strong></p>')
  })

  it('剥离 script/iframe/form/svg 与事件属性', () => {
    const root = render('<p onclick="alert(1)">正文</p><script>alert(2)</script>'
      + '<iframe src="https://evil.example"></iframe><form><input></form>'
      + '<svg><circle /></svg><img src="x" onerror="alert(3)" style="display:none">')

    expect(root.querySelector('p').textContent).toBe('正文')
    expect(root.querySelector('p').getAttributeNames()).toEqual([])
    expect(root.querySelectorAll('script,iframe,form,input,svg,circle').length).toBe(0)
    expect(root.innerHTML.includes('alert')).toBe(false)
    expect(root.querySelector('img').getAttributeNames()).toEqual(['src'])
  })

  it('剥离 javascript/data/vbscript 协议', () => {
    const root = render('<a href="javascript:alert(1)">a</a>'
      + '<a href="data:text/html;base64,PHNjcmlwdD4=">b</a>'
      + '<a href="vbscript:msgbox(1)">c</a>'
      + '<img src="data:image/svg+xml;base64,PHN2Zz4=">')

    root.querySelectorAll('a').forEach(link => expect(link.hasAttribute('href')).toBe(false))
    root.querySelectorAll('img').forEach(image => expect(image.hasAttribute('src')).toBe(false))
  })

  it('保留 http/https/mailto/相对地址并强制安全 rel', () => {
    const root = render('<a href="https://www.example.com" target="_blank" rel="opener">a</a>'
      + '<a href="/portal/article/1">b</a><a href="#top">c</a>'
      + '<img src="/upload/a.png" alt="通知">')

    const link = root.querySelector('a')
    expect(link.getAttribute('href')).toBe('https://www.example.com')
    expect(link.getAttribute('rel')).toBe('noopener noreferrer')
    expect(root.querySelectorAll('a')[1].getAttribute('href')).toBe('/portal/article/1')
    expect(root.querySelector('img').getAttribute('src')).toBe('/upload/a.png')
  })

  it('只保留白名单 ql 类名，其余 class 与跨标签属性被剥离', () => {
    const root = render('<p class="ql-align-center fake-overlay" href="/x">居中</p>'
      + '<table><tr><td colspan="2" class="ql-align-center">单元格</td></tr></table>')

    const paragraph = root.querySelector('p')
    expect(paragraph.getAttribute('class')).toBe('ql-align-center')
    expect(paragraph.hasAttribute('href')).toBe(false)
    expect(root.querySelector('td').hasAttribute('class')).toBe(false)
  })

  it('清洗结果幂等', () => {
    const once = sanitizeRichText('<p onclick="alert(1)" class="ql-align-center fake">正文</p>')
    expect(sanitizeRichText(once)).toBe(once)
  })
})
