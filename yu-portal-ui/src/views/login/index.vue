<template>
  <div class="portal-login">
    <div class="login-bg"></div>
    <div class="login-panel">
      <div class="login-header">
        <h2>师生互动服务门户</h2>
        <p>长江大学教务处</p>
      </div>
      <el-form ref="loginForm" :model="loginForm" :rules="loginRules" class="login-form">
        <el-form-item prop="username">
          <el-input v-model="loginForm.username" placeholder="请输入账号" prefix-icon="el-icon-user" size="medium" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input v-model="loginForm.password" type="password" show-password placeholder="请输入密码" prefix-icon="el-icon-lock" size="medium" @keyup.enter.native="handleLogin" />
        </el-form-item>
        <el-form-item prop="code" v-if="captchaEnabled">
          <el-input v-model="loginForm.code" placeholder="验证码" prefix-icon="el-icon-picture" size="medium" style="width:60%" @keyup.enter.native="handleLogin" />
          <img :src="codeUrl" @click="getCode" class="captcha-img" title="点击刷新" />
        </el-form-item>
        <!-- K3 MFA：账号已启用多因子时由后端提示后浮现 -->
        <el-form-item prop="totpCode" v-if="mfaRequired">
          <el-input v-model="loginForm.totpCode" placeholder="动态口令（6位）" prefix-icon="el-icon-key" size="medium" maxlength="6" @keyup.enter.native="handleLogin" />
          <div class="mfa-tip">该账号已启用多因子鉴别，请输入身份验证器中的动态口令</div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="medium" style="width:100%" :loading="loading" @click.native.prevent="handleLogin">
            {{ loading ? '登录中...' : '登 录' }}
          </el-button>
        </el-form-item>
      </el-form>
      <div v-if="ssoProviders.length" class="sso-block">
        <div class="sso-divider"><span>第三方免登</span></div>
        <el-button v-for="p in ssoProviders" :key="p.code" class="sso-btn" size="medium" @click="handleSso(p.code)">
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
      // V4.0 §7.3/C3（与 yu-portal-ui-vue3 同步）：清空硬编码测试凭证（原为 admin / admin123）。
      // 账号不得写在前端源码里；联调需要时用「记住我」或本地 .env.local 自行带入。
      loginForm: { username: '', password: '', rememberMe: false, code: '', uuid: '', totpCode: '' },
      loginRules: {
        username: [{ required: true, trigger: 'blur', message: '请输入账号' }],
        password: [{ required: true, trigger: 'blur', message: '请输入密码' }],
        code: [{ required: true, trigger: 'change', message: '请输入验证码' }]
      },
      loading: false,
      captchaEnabled: true,
      // K3 MFA：首次登录被后端提示后显示动态口令输入框
      mfaRequired: false,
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
          // 登录后进入门户工作台；'/' 会被解析为公开门户首页（游客页），登录用户不应回落到那里
          this.$router.push({ path: this.redirect || '/home' }).catch(() => {})
        }).catch((err) => {
          // K3 MFA：后端判定已启用多因子（口令缺失/错误），浮现动态口令输入框
          const msg = (err && err.message) ? String(err.message) : String(err || '')
          if (msg.indexOf('MFA') !== -1) {
            this.mfaRequired = true
          }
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
  color: var(--dt-color-primary);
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
