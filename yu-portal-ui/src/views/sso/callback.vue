<template>
  <div class="sso-callback">
    <div class="sso-box">
      <p class="sso-msg">{{ message }}</p>
      <el-button v-if="failed" type="primary" size="small" @click="$router.replace('/login')">返回登录</el-button>
    </div>
  </div>
</template>

<script>
export default {
  name: 'SsoCallback',
  data() {
    return {
      message: '正在完成第三方登录...',
      failed: false
    }
  },
  mounted() {
    const code = this.$route.query.code
    const state = this.$route.query.state
    if (!code || !state) {
      this.fail('第三方登录参数缺失')
      return
    }
    this.$store.dispatch('SsoLogin', { code, state }).then(() => {
      this.$router.replace({ path: this.$route.query.redirect || '/home' }).catch(() => {})
    }).catch(err => {
      this.fail((err && err.message) ? String(err.message) : '第三方登录失败')
    })
  },
  methods: {
    fail(msg) {
      this.failed = true
      this.message = msg
    }
  }
}
</script>

<style scoped>
.sso-callback { display: flex; align-items: center; justify-content: center; min-height: 100vh; background: #f5f7fa; }
.sso-box { background: #fff; padding: 24px 32px; border-radius: 8px; text-align: center; box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08); }
.sso-msg { color: #606266; margin-bottom: 12px; }
</style>
