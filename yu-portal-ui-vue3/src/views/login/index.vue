<template>
  <div class="portal-login">
    <div class="login-bg"></div>
    <div class="login-panel">
      <div class="login-header">
        <h2>师生互动服务门户</h2>
        <p>长江大学教务处</p>
      </div>
      <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
        <!-- 迁移：prefix-icon="el-icon-user" 类名 → element-plus #prefix 插槽 + 图标组件；size medium→default -->
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" placeholder="请输入账号" size="default">
            <template #prefix><el-icon><User /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="password">
          <!-- 迁移：@keyup.enter.native → @keyup.enter（Vue3 移除 .native） -->
          <el-input v-model="loginForm.password" type="password" show-password placeholder="请输入密码" size="default" @keyup.enter="handleLogin">
            <template #prefix><el-icon><Lock /></el-icon></template>
          </el-input>
        </el-form-item>
        <el-form-item prop="code" v-if="captchaEnabled">
          <el-input v-model="loginForm.code" placeholder="验证码" size="default" style="width:60%" @keyup.enter="handleLogin">
            <template #prefix><el-icon><Picture /></el-icon></template>
          </el-input>
          <img :src="codeUrl" @click="getCode" class="captcha-img" title="点击刷新" />
        </el-form-item>
        <el-form-item>
          <!-- 迁移：@click.native.prevent → @click.prevent -->
          <el-button type="primary" size="default" style="width:100%" :loading="loading" @click.prevent="handleLogin">
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>
      </el-form>
      <div v-if="ssoProviders.length" class="sso-block">
        <div class="sso-divider"><span>第三方免登</span></div>
        <el-button v-for="p in ssoProviders" :key="p.code" class="sso-btn" size="default" @click="handleSso(p.code)">
          {{ p.name }}免登
        </el-button>
      </div>
      <div class="login-footer">© 2026 长江大学教务处 版权所有</div>
    </div>
  </div>
</template>

<script>
import { getCodeImg, getSsoProviders, getSsoAuthorizeUrl } from '@/api/login'

export default {
  name: 'Login',
  data() {
    return {
      loginForm: {
        // V4.0 §7.3/C3：清空硬编码测试凭证（原为 admin / admin123）。
        // 门户面向学生/教师，入口账号不得写进可 Clone 的前端源码。
        // rememberMe 同时改 false：本页无“记住我”控件，写 true 属于跟页面不一致的隐藏行为。
        username: '',
        password: '',
        rememberMe: false,
        code: '',
        uuid: ''
      },
      loginRules: {
        username: [{ required: true, trigger: 'blur', message: '请输入账号' }],
        password: [{ required: true, trigger: 'blur', message: '请输入密码' }],
        code: [{ required: true, trigger: 'change', message: '请输入验证码' }]
      },
      loading: false,
      captchaEnabled: true,
      codeUrl: '',
      ssoProviders: [],
      redirect: undefined
    }
  },
  watch: {
    $route: {
      handler(route) { this.redirect = route.query?.redirect },
      immediate: true
    }
  },
  created() {
    this.getCode()
    this.loadSsoProviders()
  },
  methods: {
    getCode() {
      getCodeImg().then(res => {
        this.captchaEnabled = res.captchaEnabled !== false
        if (this.captchaEnabled) {
          this.codeUrl = 'data:image/gif;base64,' + res.img
          this.loginForm.uuid = res.uuid
        }
      })
    },
    loadSsoProviders() {
      getSsoProviders().then(res => {
        this.ssoProviders = res.data || []
      }).catch(() => {})
    },
    handleSso(provider) {
      getSsoAuthorizeUrl(provider).then(res => {
        const url = res.data && res.data.authorizeUrl
        if (url) {
          window.location.href = url
        }
      }).catch(() => {})
    },
    handleLogin() {
      this.$refs.loginForm.validate(valid => {
        if (!valid) return
        this.loading = true
        this.$store.dispatch('Login', this.loginForm).then(() => {
          this.$store.dispatch('GetInfo')
          // vue-router4：push 返回 Promise，重复导航不再抛 NavigationDuplicated，无需 .catch 兜底
          this.$router.push({ path: this.redirect || '/' })
        }).catch(() => {
          this.loading = false
          if (this.captchaEnabled) this.getCode()
        })
      })
    }
  }
}
</script>

<style scoped>
.portal-login {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #003366 0%, #007ab8 50%, #008ed6 100%);
  position: relative;
  overflow: hidden;
}
.login-bg {
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(ellipse at 30% 50%, rgba(255,255,255,0.08) 0%, transparent 60%),
              radial-gradient(ellipse at 70% 30%, rgba(255,255,255,0.05) 0%, transparent 50%);
}
.login-panel {
  position: relative;
  z-index: 1;
  width: 420px;
  background: rgba(255,255,255,0.95);
  border-radius: 12px;
  padding: 40px;
  box-shadow: 0 20px 60px rgba(0,0,0,0.15);
}
.login-header {
  text-align: center;
  margin-bottom: 30px;
}
.login-header h2 {
  font-size: 24px;
  color: #007ab8;
  margin: 0 0 8px 0;
  font-weight: 600;
}
.login-header p {
  color: #7f8c8d;
  font-size: 14px;
  margin: 0;
}
.captcha-img {
  height: 36px;
  width: 35%;
  border-radius: 4px;
  cursor: pointer;
  margin-left: 5%;
  vertical-align: middle;
}
.sso-block { margin-top: 18px; }
.sso-divider { display: flex; align-items: center; color: #909399; font-size: 12px; margin-bottom: 12px; }
.sso-divider::before, .sso-divider::after { content: ''; flex: 1; height: 1px; background: #e4e7ed; }
.sso-divider span { padding: 0 10px; }
.sso-btn { width: 100%; margin-bottom: 8px; }
.login-footer {
  text-align: center;
  color: #b0b0b0;
  font-size: 12px;
  margin-top: 20px;
}
</style>
