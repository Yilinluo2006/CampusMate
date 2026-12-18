<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { UserRound, LockKeyhole, ArrowRight, Eye, EyeOff } from 'lucide-vue-next'
import { api, token } from './api'

const router = useRouter()
const register = ref(false), busy = ref(false), show = ref(false)
const username = ref(''), nickname = ref(''), password = ref(''), error = ref('')
async function submit() {
  busy.value = true
  error.value = ''
  try {
    const credentials = { username: username.value, password: password.value }
    if (register.value) {
      await api('auth/register', 'POST', { ...credentials, nickname: nickname.value })
      register.value = false
    }
    const user = await api<{token:string}>('auth/login', 'POST', credentials)
    sessionStorage.setItem('token', user.token)
    token.value = user.token
    await router.replace('/')
  } catch (e) {
    error.value = (e as Error).message
  } finally { busy.value = false }
}
</script>
<template>
  <section class="login">
    <div class="poster">
      <b>CampusMate</b>
      <h1>遇见同频的人，<br>一起出发。</h1>
      <p>从一场球、一顿饭，到一整个学期的陪伴。</p>
    </div>
    <form @submit.prevent="submit" class="stack">
      <div><h2>{{ register ? '加入搭个伴' : '欢迎回来' }}</h2>
        <p>{{ register ? '创建账号，认识志同道合的同学' : '登录后，发现身边的校园活动' }}</p></div>
      <label v-if="register">昵称<input v-model.trim="nickname" required maxlength="48" placeholder="希望大家怎么称呼你？"></label>
      <label>用户名<span class="field"><UserRound/><input v-model.trim="username" required
        autocomplete="username" pattern="[A-Za-z0-9_]{4,32}" maxlength="32" placeholder="4–32 位字母、数字或下划线"></span></label>
      <label>密码<span class="field"><LockKeyhole/><input v-model="password" :type="show ? 'text':'password'"
        :autocomplete="register ? 'new-password':'current-password'" required minlength="8" maxlength="72" placeholder="至少 8 位">
        <button type="button" aria-label="切换密码可见性" @click="show=!show"><EyeOff v-if="show"/><Eye v-else/></button></span></label>
      <span v-if="error" role="alert">{{ error }}</span>
      <button class="primary" :disabled="busy">{{ busy ? '请稍候…' : register ? '注册并登录' : '登录' }} <ArrowRight/></button>
      <div class="switch">{{ register ? '已有账号？':'还没有账号？' }}
        <button type="button" :disabled="busy" @click="register=!register; error=''">{{ register ? '去登录':'立即注册' }}</button></div>
    </form>
  </section>
</template>
