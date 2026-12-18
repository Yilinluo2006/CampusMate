<script setup lang="ts">
import { Send } from 'lucide-vue-next'
import { message, token, signOut } from './api'
</script>
<template>
  <header><div class="wrap bar">
    <RouterLink to="/" class="brand"><i><Send :size="22"/></i>搭个伴 <small>CampusMate</small></RouterLink>
    <button v-if="token" @click="signOut">退出</button>
  </div></header>
  <main class="wrap"><RouterView :key="$route.path" /></main>
  <div class="toast" role="status" v-if="message">{{ message }}</div>
</template>
