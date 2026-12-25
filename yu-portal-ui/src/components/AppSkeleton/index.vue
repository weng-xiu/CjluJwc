<template>
  <!--
    U3 统一骨架屏（门户 Vue2 版；element-ui 2.15 已内置 el-skeleton / el-skeleton-item）：
    列表/详情首屏加载占位。loading 为 true 时按 rows 渲染矩形占位条，
    为 false 时直接渲染默认插槽里的真实内容（表格、分页等），不额外包壳。
  -->
  <el-skeleton :loading="loading" animated>
    <template slot="template">
      <div v-for="n in rows" :key="n" class="app-skeleton-row">
        <el-skeleton-item variant="rect" class="app-skeleton-bar" />
      </div>
    </template>
    <slot />
  </el-skeleton>
</template>

<script>
export default {
  name: 'AppSkeleton',
  props: {
    /** 是否处于加载态：true 显示骨架占位条，false 渲染默认插槽内容 */
    loading: { type: Boolean, default: false },
    /** 骨架占位行数（列表页常规给 6，与首屏一屏条数对齐） */
    rows: { type: Number, default: 6 }
  }
}
</script>

<style lang="scss" scoped>
.app-skeleton-row {
  margin-bottom: 10px;
}
.app-skeleton-bar {
  display: block;
  width: 100%;
  height: 40px;
}
</style>
