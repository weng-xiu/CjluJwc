<template>
  <div class="rich-text-view" v-html="sanitizedContent"></div>
</template>

<script>
import { sanitizeRichText } from '@/utils/richText'

export default {
  name: 'RichTextView',
  props: {
    content: {
      type: String,
      default: ''
    }
  },
  computed: {
    sanitizedContent() {
      return sanitizeRichText(this.content)
    }
  }
}
</script>

<style lang="scss" scoped>
.rich-text-view {
  color: inherit;
  line-height: 1.8;
  overflow-wrap: anywhere;
  word-break: break-word;

  ::v-deep p {
    margin: 0 0 0.8em;
  }

  ::v-deep h1,
  ::v-deep h2,
  ::v-deep h3,
  ::v-deep h4,
  ::v-deep h5,
  ::v-deep h6 {
    margin: 1.2em 0 0.6em;
    line-height: 1.4;
  }

  ::v-deep ul,
  ::v-deep ol {
    margin: 0 0 0.8em;
    padding-left: 1.6em;
  }

  ::v-deep blockquote {
    margin: 0.8em 0;
    padding: 0.4em 1em;
    border-left: 3px solid var(--dt-border-color, #dcdfe6);
    color: var(--dt-text-secondary, #606266);
  }

  ::v-deep pre {
    max-width: 100%;
    padding: 12px;
    overflow-x: auto;
    border-radius: 4px;
    background: var(--dt-fill-light, #f5f7fa);
    white-space: pre-wrap;
    word-break: normal;
  }

  ::v-deep code {
    padding: 2px 4px;
    border-radius: 3px;
    background: var(--dt-fill-light, #f5f7fa);
    font-family: Consolas, Monaco, monospace;
  }

  ::v-deep pre code {
    padding: 0;
    background: transparent;
  }

  ::v-deep a {
    color: var(--dt-color-primary, var(--color-primary, #007ab8));
    text-decoration: underline;
  }

  ::v-deep img {
    max-width: 100%;
    height: auto;
  }

  ::v-deep table {
    width: 100%;
    margin: 0.8em 0;
    border-collapse: collapse;
  }

  ::v-deep th,
  ::v-deep td {
    padding: 6px 8px;
    border: 1px solid var(--dt-border-color, #dcdfe6);
    text-align: left;
    vertical-align: top;
  }

  ::v-deep .ql-align-center {
    text-align: center;
  }

  ::v-deep .ql-align-right {
    text-align: right;
  }

  ::v-deep .ql-align-justify {
    text-align: justify;
  }

  ::v-deep .ql-indent-1 { padding-left: 3em; }
  ::v-deep .ql-indent-2 { padding-left: 6em; }
  ::v-deep .ql-indent-3 { padding-left: 9em; }
  ::v-deep .ql-indent-4 { padding-left: 12em; }
  ::v-deep .ql-indent-5 { padding-left: 15em; }
  ::v-deep .ql-indent-6 { padding-left: 18em; }
  ::v-deep .ql-indent-7 { padding-left: 21em; }
  ::v-deep .ql-indent-8 { padding-left: 24em; }
}
</style>
