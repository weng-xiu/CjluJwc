import assert from 'node:assert/strict'
import test from 'node:test'
import { JSDOM } from 'jsdom'

const dom = new JSDOM('')
globalThis.window = dom.window
globalThis.document = dom.window.document
globalThis.Node = dom.window.Node
globalThis.Element = dom.window.Element
globalThis.HTMLElement = dom.window.HTMLElement
globalThis.DocumentFragment = dom.window.DocumentFragment
globalThis.NamedNodeMap = dom.window.NamedNodeMap

const { sanitizeRichText } = await import('../src/utils/richText.js')

function render(html) {
  const container = document.createElement('div')
  container.innerHTML = sanitizeRichText(html)
  return container
}

test('空值转为空字符串，数字与普通文本可正常输出', () => {
  assert.equal(sanitizeRichText(null), '')
  assert.equal(sanitizeRichText(undefined), '')
  assert.equal(sanitizeRichText(''), '')
  assert.equal(sanitizeRichText(0), '0')
  assert.equal(sanitizeRichText('普通正文'), '普通正文')
})

test('正常 Quill 排版、表格与站内图片保持可用', () => {
  const source = '<h2>选课通知</h2><p>请于<strong>本周五</strong>前完成<em>选课</em></p>'
    + '<ul><li>第一轮</li><li>第二轮</li></ul><blockquote>逾期不再受理</blockquote><br>'
    + '<table><thead><tr><th colspan="2">阶段</th></tr></thead><tbody><tr><td>第一轮</td><td>第二轮</td></tr></tbody></table>'
    + '<img src="/upload/notice.png" alt="通知" width="120" height="80">'

  assert.equal(sanitizeRichText(source), source)
})

test('script、iframe、form、svg 等危险标签及事件属性被剥离', () => {
  const root = render('<p onclick="alert(1)" onmouseover="alert(2)">正文</p>'
    + '<script>alert(3)</script><iframe src="https://evil.example"></iframe>'
    + '<form action="/x"><input name="p"></form><svg><circle /></svg>'
    + '<img src="x" onerror="alert(4)" style="display:none" srcset="x 1x">')

  assert.equal(root.querySelector('p').textContent, '正文')
  assert.deepEqual(root.querySelector('p').getAttributeNames(), [])
  assert.equal(root.querySelectorAll('script,iframe,form,input,svg,circle').length, 0)
  assert.equal(root.innerHTML.includes('alert'), false)
  const image = root.querySelector('img')
  assert.equal(image.getAttribute('src'), 'x')
  assert.deepEqual(image.getAttributeNames(), ['src'])
})

test('javascript、data、vbscript 与混淆协议被剥离', () => {
  const root = render('<a href="javascript:alert(1)">a</a>'
    + '<a href="java&#9;script:alert(2)">b</a>'
    + '<a href="data:text/html;base64,PHNjcmlwdD4=">c</a>'
    + '<a href="vbscript:msgbox(1)">d</a>'
    + '<a href="java&#0;script:alert(5)">e</a>'
    + '<img src="data:image/svg+xml;base64,PHN2Zz4=">'
    + '<img src="mailto:jwc@example.com">')

  root.querySelectorAll('a').forEach(link => assert.equal(link.hasAttribute('href'), false))
  root.querySelectorAll('img').forEach(image => assert.equal(image.hasAttribute('src'), false))
})

test('http、https、mailto 与相对地址保留，链接强制安全 rel', () => {
  const root = render('<a href="https://www.example.com/jwc" target="_blank" rel="opener">https</a>'
    + '<a href="http://www.example.com">http</a>'
    + '<a href="mailto:jwc@example.com">mail</a>'
    + '<a href="/portal/article/1">站内</a><a href="#top">锚点</a>'
    + '<img src="/upload/a.png"><img src="../images/b.png">')

  const links = root.querySelectorAll('a')
  assert.equal(links[0].getAttribute('href'), 'https://www.example.com/jwc')
  assert.equal(links[0].getAttribute('target'), '_blank')
  links.forEach(link => assert.equal(link.getAttribute('rel'), 'noopener noreferrer'))
  assert.equal(links[3].getAttribute('href'), '/portal/article/1')
  assert.equal(links[4].getAttribute('href'), '#top')
  assert.equal(root.querySelectorAll('img')[0].getAttribute('src'), '/upload/a.png')
  assert.equal(root.querySelectorAll('img')[1].getAttribute('src'), '../images/b.png')
})

test('仅指定标签保留 ql 类名，其他类名与跨标签属性被剥离', () => {
  const root = render('<p class="ql-align-center fake-overlay ql-indent-1" href="/x" style="color:red">居中</p>'
    + '<span class="ql-size-large ql-font-serif">大字</span>'
    + '<a class="ql-align-center" href="/x">链接</a>'
    + '<img class="ql-align-center" src="/x.png">'
    + '<table><tr><td colspan="2" rowspan="3" class="ql-align-center">单元格</td></tr></table>')

  const paragraph = root.querySelector('p')
  assert.equal(paragraph.getAttribute('class'), 'ql-align-center ql-indent-1')
  assert.equal(paragraph.hasAttribute('href'), false)
  assert.equal(paragraph.hasAttribute('style'), false)
  assert.equal(root.querySelector('span').getAttribute('class'), 'ql-size-large ql-font-serif')
  assert.equal(root.querySelector('a').hasAttribute('class'), false)
  assert.equal(root.querySelector('img').hasAttribute('class'), false)
  const cell = root.querySelector('td')
  assert.equal(cell.getAttribute('colspan'), '2')
  assert.equal(cell.getAttribute('rowspan'), '3')
  assert.equal(cell.hasAttribute('class'), false)
})

test('突变型 XSS 样本不会残留可执行标签或事件', () => {
  const root = render('<math><mtext><table><mglyph><style><!--</style>'
    + '<img title="--><img src=1 onerror=alert(1)>">')

  assert.equal(root.querySelectorAll('script,style,math,mglyph').length, 0)
  assert.equal(/\son[a-z]+\s*=/i.test(root.innerHTML), false)
})

test('清洗结果幂等', () => {
  const once = sanitizeRichText('<p onclick="alert(1)" class="ql-align-center fake">正文</p><script>alert(2)</script>')
  assert.equal(sanitizeRichText(once), once)
})
