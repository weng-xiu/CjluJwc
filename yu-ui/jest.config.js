/**
 * yu-ui 单元测试配置（G5 覆盖率爬坡 · V6.45）。
 *
 * Vue 2.6.12 + element-ui 2.15 主栈原先没有任何前端单测工具链，本配置引入
 * Jest 29 + @vue/vue2-jest + @vue/test-utils@1：
 * - transform 走项目既有的 babel.config.js（@vue/cli-plugin-babel/preset 在 NODE_ENV=test
 *   下会把 ESM 转成 commonjs），因此测试环境与生产构建共用同一套语法/降级口径；
 * - @ 别名与 webpack 的 vue.config.js 保持一致；
 * - 覆盖率只统计「单元可测层」（utils / store / 通用展示组件）：views 下的页面组件
 *   依赖路由、权限指令与大量接口，单测价值低、维护成本高，仍由生产构建 + E2E 兜底，
 *   不纳入本门禁，避免用棘轮倒逼写无意义断言（与后端各模块同口径）。
 */
module.exports = {
  testEnvironment: 'jsdom',
  testEnvironmentOptions: { url: 'http://localhost/' },
  moduleFileExtensions: ['js', 'json', 'vue'],
  transform: {
    '^.+\\.vue$': '@vue/vue2-jest',
    '^.+\\.js$': 'babel-jest'
  },
  moduleNameMapper: {
    '^@/(.*)$': '<rootDir>/src/$1',
    '\\.(css|scss|sass|less)$': '<rootDir>/tests/unit/__mocks__/styleMock.js'
  },
  testMatch: ['<rootDir>/tests/unit/**/*.spec.js'],
  setupFiles: ['<rootDir>/tests/unit/setup.js'],
  clearMocks: true,
  collectCoverageFrom: [
    'src/utils/index.js',
    'src/utils/validate.js',
    'src/utils/validateRules.js',
    'src/utils/ruoyi.js',
    'src/utils/i18n.js',
    'src/utils/auth.js',
    'src/utils/permission.js',
    'src/utils/dialogGuard.js',
    'src/utils/dynamicTitle.js',
    'src/utils/errorCode.js',
    'src/utils/passwordRule.js',
    'src/utils/theme.js',
    'src/plugins/cache.js',
    'src/store/getters.js',
    'src/store/modules/app.js',
    'src/store/modules/dict.js',
    'src/store/modules/lock.js',
    'src/store/modules/settings.js',
    'src/store/modules/tagsView.js',
    'src/components/AppSkeleton/index.vue',
    'src/components/AppEmpty/index.vue'
  ],
  coverageDirectory: '<rootDir>/../build-temp/yu-ui/coverage',
  coverageReporters: ['text-summary', 'json-summary', 'lcov'],
  /* 覆盖率防回归棘轮（V6.45 首次建立）：干净全量复跑 21 套件 / 159 例，
     实测 lines 95.63%（658/688）、branches 90.61%（425/469）、functions 94.02%、statements 95.39%，
     按后端各模块同一口径「实测 − 2 个百分点」取整：lines 93 / branches 88 / functions 92 / statements 93。
     统计范围见 collectCoverageFrom：views 下 234 个页面组件依赖路由/权限指令/接口，不纳入单测门禁，
     由 build:prod + E2E 兜底（避免用棘轮倒逼写只断言「渲染了」的空测试）。 */
  coverageThreshold: {
    global: {
      lines: 93,
      branches: 88,
      functions: 92,
      statements: 93
    }
  }
}
