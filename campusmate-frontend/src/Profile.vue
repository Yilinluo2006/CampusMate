<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { api, notify } from './api'
import type { Tag } from './model'

const path='users/me/profile'
type Slot = {dayOfWeek:number; startMinute:number; endMinute:number}
const profile=ref<{nickname:string;bio:string;preferredArea:string;avatarUrl:string}>()
const tags=ref<Tag[]>([]), slots=ref<Slot[]>([]), busy=ref(false)
const weeks=['周一','周二','周三','周四','周五','周六','周日']
const clock=(n:number)=>[Math.floor(n/60),n%60].map(x=>String(x).padStart(2,'0')).join(':')
const minutes=(s:string)=>Number(s.slice(0,2))*60+Number(s.slice(3))
onMounted(async()=>{
  const [info,interests,availability]=await Promise.all([
    api<NonNullable<typeof profile.value>>(path),api<Tag[]>(path+'/interests'),api<Slot[]>(path+'/availability')
  ])
  profile.value=info
  tags.value=interests
  slots.value=availability
})
async function save(suffix:string,body:unknown) {
  busy.value=true
  try {
    await api(path+suffix,'PUT',body)
    notify('已保存')
  } finally { busy.value=false }
}
</script>
<template>
  <div class="stack narrow" v-if="profile">
    <h1>个人中心</h1>
    <form class="panel stack" @submit.prevent="save('',profile)">
      <h3>个人资料</h3>
      <div class="two">
        <label>昵称<input required maxlength="48" v-model.trim="profile.nickname"></label>
        <label>常用区域<input maxlength="64" v-model.trim="profile.preferredArea"></label>
      </div>
      <label>头像地址<input type="url" maxlength="512" v-model.trim="profile.avatarUrl" placeholder="https://"></label>
      <label>个人简介<textarea maxlength="300" v-model="profile.bio"></textarea></label>
      <button class="primary" :disabled="busy">保存资料</button>
    </form>
    <section class="panel stack">
      <h3>兴趣标签</h3>
      <div class="row filters">
        <button v-for="t in tags" :key="t.id" :class="{active:t.chosen}" :aria-pressed="t.chosen" @click="t.chosen=!t.chosen">{{t.name}}</button>
      </div>
      <button class="primary" :disabled="busy" @click="save('/interests',{tagIds:tags.filter(t=>t.chosen).map(t=>t.id)})">保存兴趣</button>
    </section>
    <form class="panel stack" @submit.prevent="save('/availability',{slots})">
      <div class="row between"><h3>每周空闲时间</h3>
        <button type="button" @click="slots.push({dayOfWeek:1,startMinute:840,endMinute:960})">＋ 添加时段</button>
      </div>
      <div class="slot" v-for="(s,i) in slots" :key="i">
        <select aria-label="星期" v-model="s.dayOfWeek"><option v-for="(day,index) in weeks" :value="index+1" :key="day">{{day}}</option></select>
        <input aria-label="开始" required type="time" :value="clock(s.startMinute)" @change="s.startMinute=minutes(($event.target as HTMLInputElement).value)">
        <input aria-label="结束" required type="time" :value="clock(s.endMinute%1440)" @change="s.endMinute=minutes(($event.target as HTMLInputElement).value)||1440">
        <button type="button" @click="slots.splice(i,1)">删除</button>
      </div>
      <p>按校园当地时间填写，结束时间 00:00 表示当天午夜。</p>
      <button class="primary" :disabled="busy">保存时段</button>
    </form>
  </div>
</template>
