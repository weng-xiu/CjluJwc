/**
 * Jest 启动前置：关掉 Vue 开发期提示，避免每个用例刷启动横幅。
 */
import Vue from 'vue'

Vue.config.productionTip = false
Vue.config.devtools = false
