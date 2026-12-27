import request from '@/utils/request'

export function login(username, password, code, uuid, totpCode) {
  return request({
    url: '/login',
    headers: { isToken: false, repeatSubmit: false },
    method: 'post',
    data: { username, password, code, uuid, totpCode }
  })
}

export function getInfo() {
  return request({ url: '/getInfo', method: 'get' })
}

export function logout() {
  return request({ url: '/logout', method: 'post' })
}

export function getCodeImg() {
  return request({
    url: '/captchaImage',
    headers: { isToken: false },
    method: 'get',
    timeout: 20000
  })
}

// F8：已启用的第三方免登渠道
export function getSsoProviders() {
  return request({ url: '/sso/providers', headers: { isToken: false }, method: 'get' })
}

// F8：获取指定渠道的授权地址（内含一次性 state）
export function getSsoAuthorizeUrl(provider) {
  return request({ url: '/sso/authorize/' + provider, headers: { isToken: false }, method: 'get' })
}

// F8：第三方回调换取令牌
export function ssoLogin(code, state) {
  return request({
    url: '/sso/login',
    headers: { isToken: false, repeatSubmit: false },
    method: 'post',
    params: { code, state }
  })
}
