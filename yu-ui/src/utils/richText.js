import DOMPurify from 'dompurify'

// 与服务端 RichTextSanitizer 保持同一白名单，避免历史脏数据在输出侧重新获得执行能力。
const ALLOWED_TAGS = [
  'p', 'br', 'span', 'strong', 'em', 'b', 'i', 'u', 's', 'sub', 'sup',
  'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  'ul', 'ol', 'li', 'blockquote', 'pre', 'code',
  'a', 'img',
  'table', 'thead', 'tbody', 'tr', 'td', 'th'
]
const ALLOWED_ATTR = ['href', 'title', 'target', 'src', 'alt', 'width', 'height', 'colspan', 'rowspan', 'class', 'rel']
const TAG_ATTRIBUTES = {
  a: new Set(['href', 'title', 'target', 'rel']),
  img: new Set(['src', 'alt', 'title', 'width', 'height']),
  td: new Set(['colspan', 'rowspan']),
  th: new Set(['colspan', 'rowspan']),
  p: new Set(['class']),
  span: new Set(['class']),
  li: new Set(['class']),
  pre: new Set(['class'])
}
const EMPTY_ATTRIBUTES = new Set()
const CLASS_TAGS = new Set(['p', 'span', 'li', 'pre'])
const SAFE_CLASS_TOKEN = /^ql-[a-z0-9-]+$/
const SAFE_PROTOCOLS = {
  a: { href: new Set(['http', 'https', 'mailto']) },
  img: { src: new Set(['http', 'https']) }
}

function stripUrlNoise(value) {
  return String(value).split('').filter(character => {
    const code = character.charCodeAt(0)
    return code > 0x20 && code !== 0x7f
  }).join('')
}

DOMPurify.addHook('afterSanitizeAttributes', node => {
  const tagName = String(node.nodeName || '').toLowerCase()
  const allowedAttributes = TAG_ATTRIBUTES[tagName] || EMPTY_ATTRIBUTES

  Array.from(node.attributes).forEach(attribute => {
    if (!allowedAttributes.has(attribute.name.toLowerCase())) {
      node.removeAttribute(attribute.name)
    }
  })

  if (node.hasAttribute('class')) {
    const classTokens = String(node.getAttribute('class') || '').split(/\s+/).filter(token => SAFE_CLASS_TOKEN.test(token))
    if (CLASS_TAGS.has(tagName) && classTokens.length > 0) {
      node.setAttribute('class', classTokens.join(' '))
    } else {
      node.removeAttribute('class')
    }
  }

  const attributes = SAFE_PROTOCOLS[tagName]
  if (!attributes) return

  Object.keys(attributes).forEach(attrName => {
    if (!node.hasAttribute(attrName)) return
    const value = stripUrlNoise(node.getAttribute(attrName) || '')
    const colonIndex = value.indexOf(':')
    if (colonIndex >= 0 && !attributes[attrName].has(value.slice(0, colonIndex).toLowerCase())) {
      node.removeAttribute(attrName)
    }
  })

  if (tagName === 'a') {
    node.setAttribute('rel', 'noopener noreferrer')
  }
})

export function sanitizeRichText(value) {
  if (value === null || value === undefined || value === '') return ''

  return DOMPurify.sanitize(String(value), {
    ALLOWED_TAGS,
    ALLOWED_ATTR,
    FORBID_TAGS: ['script', 'style', 'iframe', 'object', 'embed', 'form', 'input', 'button', 'textarea', 'select', 'svg', 'math'],
    FORBID_ATTR: ['style'],
    RETURN_TRUSTED_TYPE: false
  })
}
