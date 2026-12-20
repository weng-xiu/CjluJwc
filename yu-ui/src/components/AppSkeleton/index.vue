<template>
  <!--
    U3 统一骨架屏（Vue2 主栈版，element-ui 2.x 无 el-skeleton 故自建）：
    列表/详情首屏加载占位，行数/标题可配，非加载态直接渲染默认插槽。
  -->
  <div v-if="loading" class="app-skeleton" role="status" aria-busy="true" :aria-label="label">
    <div v-for="group in count" :key="'g' + group" class="sk-group">
      <div v-if="title" class="sk-block sk-title"></div>
      <!-- E4 列级骨架：columns 非空时按列宽排布 cell，还原宽表的列结构 -->
      <div v-if="hasColumns" class="sk-table">
        <div v-if="header" class="sk-tr sk-thead">
          <div v-for="(w, i) in columns" :key="'th' + i" class="sk-cell sk-cell-head" :style="cellStyle(w)"></div>
        </div>
        <div v-for="n in rows" :key="n" class="sk-tr">
          <div v-for="(w, i) in columns" :key="i" class="sk-cell" :style="cellStyle(w)"></div>
        </div>
      </div>
      <!-- 未配置列宽时保持原等宽行块外观 -->
      <template v-else>
        <div v-for="n in rows" :key="n" class="sk-block sk-row"></div>
      </template>
    </div>
  </div>
  <!-- Vue2 不允许 <slot> 作为根元素，非加载态用透传容器承载默认插槽 -->
  <div v-else class="app-skeleton-content"><slot /></div>
</template>

<script>
export default {
  name: 'AppSkeleton',
  props: {
    /** 是否处于加载态 */
    loading: { type: Boolean, default: false },
    /** 骨架行数 */
    rows: { type: Number, default: 6 },
    /** 重复组数 */
    count: { type: Number, default: 1 },
    /** 是否显示标题占位 */
    title: { type: Boolean, default: false },
    /** 读屏播报文案 */
    label: { type: String, default: '内容加载中' },
    /** 列宽配置：数字按 px，字符串可用 '18%' / '120px'；为空时回退等宽行块 */
    columns: { type: Array, default: () => [] },
    /** 是否渲染列头占位（仅在 columns 非空时生效） */
    header: { type: Boolean, default: false }
  },
  computed: {
    hasColumns() {
      return Array.isArray(this.columns) && this.columns.length > 0
    }
  },
  methods: {
    /** 把列宽归一成 CSS width（数字→px，字符串原样） */
    cellStyle(w) {
      return { width: typeof w === 'number' ? w + 'px' : String(w) }
    }
  }
}
</script>

<style lang="scss" scoped>
.sk-group + .sk-group {
  margin-top: 24px;
}
.sk-block,
.sk-cell {
  border-radius: 4px;
  /* 令牌化：亮色取浅填充 + 弱边框，暗色由 tokens.scss 重映射，无白块残留 */
  background: linear-gradient(
    90deg,
    var(--dt-fill-light) 25%,
    var(--dt-border-color-weak) 37%,
    var(--dt-fill-light) 63%
  );
  background-size: 400% 100%;
  animation: sk-shimmer 1.4s ease infinite;
}
.sk-title {
  height: 22px;
  width: 38%;
  margin-bottom: 16px;
}
.sk-row {
  height: 40px;
  margin-bottom: 10px;
}
/* —— 列级骨架：每行按列宽排布 cell —— */
.sk-table {
  width: 100%;
}
.sk-tr {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 40px;
  margin-bottom: 10px;
}
.sk-tr:last-child {
  margin-bottom: 0;
}
.sk-cell {
  flex: 0 1 auto;
  min-width: 0;
  height: 16px;
}
.sk-thead {
  height: 28px;
  margin-bottom: 12px;
  align-items: stretch;
}
/* 列头占位：略高、底色取弱边框令牌（较行块略深），不再闪烁 */
.sk-cell-head {
  height: 100%;
  background: var(--dt-border-color-weak);
  animation: none;
}
@keyframes sk-shimmer {
  0% {
    background-position: 100% 50%;
  }
  100% {
    background-position: 0 50%;
  }
}
/* 减少动态效果偏好下由 a11y.scss 统一降级；此处再兜底一次避免闪烁干扰后仍移动 */
@media (prefers-reduced-motion: reduce) {
  .sk-block,
  .sk-cell {
    animation: none;
  }
}
</style>
