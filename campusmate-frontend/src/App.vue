<script setup lang="ts">
import { Send, Plus, LogOut, UserRound } from 'lucide-vue-next'
import { message, token, signOut, isAdmin } from './api'
</script>
<template>
  <header><div class="wrap bar">
    <RouterLink to="/" class="brand"><i><Send :size="22"/></i>搭个伴 <small>CampusMate</small></RouterLink>
    <template v-if="token">
      <nav>
        <RouterLink to="/">首页</RouterLink>
        <RouterLink to="/square">搭子广场</RouterLink>
        <RouterLink to="/mine">我的搭子</RouterLink>
        <RouterLink v-if="isAdmin" to="/admin">管理后台</RouterLink>
      </nav>
      <div class="row actions">
        <RouterLink to="/new" class="primary"><Plus/>发布招募</RouterLink>
        <RouterLink to="/profile" aria-label="个人中心" title="个人中心"><UserRound/></RouterLink>
        <button @click="signOut" aria-label="退出登录" title="退出登录"><LogOut/></button>
      </div>
    </template>
  </div></header>
  <main class="wrap"><RouterView :key="$route.path" /></main>
  <div class="toast" role="status" v-if="message">{{ message }}</div>
</template>
