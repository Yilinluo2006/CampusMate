<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowLeft, CalendarDays, MapPin, Users } from 'lucide-vue-next'
import { api, notify } from './api'
import { time, labels, type Activity } from './model'

const path = 'activities/'+useRoute().params.id
const activity = ref<Activity>(), owner = ref(false), busy = ref(false)
const applicants = ref<{userId:number; nickname:string; status:string}[]>([])
const failure = ref('')
async function load() {
  failure.value = ''
  try {
    const [a, me] = await Promise.all([api<Activity>(path), api<{id:number}>('users/me')])
    activity.value = a
    owner.value = a.ownerId === me.id
    if (owner.value) applicants.value = await api(path+'/applications')
  } catch (e) {
    activity.value = undefined
    failure.value = (e as Error).message
  }
}
async function act(method:string, suffix = '') {
  busy.value = true
  try {
    const state = await api<string>(path+'/applications'+suffix, method)
    if (method === 'PUT') notify(state === 'APPROVED' ? '已同意申请' : '已拒绝申请')
    else notify(state === 'PENDING' ? '已提交申请' : state === 'APPROVED' ? '报名成功' : labels[state])
  } finally {
    try { await load() } finally { busy.value = false }
  }
}
onMounted(load)
</script>
<template>
  <div class="stack narrow">
    <RouterLink to="/square" class="back"><ArrowLeft/> 搭子广场</RouterLink>
    <div v-if="failure" class="panel empty" role="alert">
      <h3>{{ failure }}</h3><button class="outline" @click="load">重试</button>
    </div>
    <section v-if="activity" class="panel stack">
      <div class="row between"><span class="pill">{{activity.category}}</span>{{labels[activity.state]}}</div>
      <div><h1>{{activity.title}}</h1><p>{{activity.nickname}} 发起 · {{activity.joinMode==='DIRECT'?'直接加入':'需审核'}}</p></div>
      <img v-if="activity.coverUrl?.startsWith('https://')" :src="activity.coverUrl" alt="活动封面" referrerpolicy="no-referrer">
      <div class="row"><CalendarDays/>{{time(activity.startsAt)}} – {{time(activity.endsAt)}}</div>
      <div class="row"><MapPin/>{{activity.area}} · {{activity.location}}</div>
      <div class="row"><Users/>已加入 {{activity.joinedCount}} / {{activity.capacity}} 人 · {{time(activity.signupDeadline)}} 截止</div>
      <div class="description">{{activity.description}}</div>
      <span v-if="activity.tags" class="pill">{{activity.tags}}</span>
      <template v-if="!owner">
        <b v-if="activity.myStatus">我的状态 · {{labels[activity.myStatus]}}</b>
        <button class="outline" v-if="activity.myStatus==='PENDING'" :disabled="busy" @click="act('DELETE','/me')">撤回申请</button>
        <button class="outline" v-else-if="activity.myStatus==='APPROVED' && Date.parse(activity.startsAt)>Date.now()" :disabled="busy" @click="act('DELETE','/me')">退出活动</button>
        <button v-else-if="activity.state==='OPEN'" class="primary" :disabled="busy" @click="act('POST')">{{activity.joinMode==='DIRECT'?'直接加入':'申请加入'}}</button>
      </template>
      <template v-else>
        <h3>报名管理</h3>
        <p v-if="!applicants.length">暂时没有报名申请</p>
        <div class="row between" v-for="u in applicants" :key="u.userId">
          <b>{{u.nickname}}</b>
          <div class="row" v-if="u.status==='PENDING'">
            <button :disabled="busy" @click="act('PUT','/'+u.userId+'?accept=false')">拒绝</button>
            <button class="primary" :disabled="busy||activity.state!=='OPEN'" @click="act('PUT','/'+u.userId+'?accept=true')">同意</button>
          </div>
          <span v-else>{{labels[u.status]}}</span>
        </div>
      </template>
    </section>
  </div>
</template>
