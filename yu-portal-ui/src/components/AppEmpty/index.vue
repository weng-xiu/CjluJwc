<template>
  <!--
    U3 统一空态（门户 Vue2 版）：列表无数据时的引导占位（element-ui 2.15 已内置 el-empty）。
    默认插槽可放「去申请」「去选题」等下一步操作按钮。
  -->
  <el-empty :description="description" :image-size="imageSize">
    <slot />
  </el-empty>
</template>

<script>
export default {
  name: 'AppEmpty',
  props: {
    /** 空态文案：按业务写成具体名字，如「暂无成绩数据」 */
    description: { type: String, default: '暂无数据' },
    /** 插图尺寸（px） */
    imageSize: { type: Number, default: 120 }
  }
}
</script>
