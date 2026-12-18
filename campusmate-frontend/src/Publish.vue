<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { api, notify } from './api'
import type { Category, Tag } from './model'

const router = useRouter()
const categories = ref<Category[]>([]), tags = ref<Tag[]>([]), busy = ref(false)
const form = reactive({
  title:'', description:'', categoryId:'', area:'', location:'', startsAt:'', endsAt:'',
  signupDeadline:'', capacity:2, joinMode:'REVIEW', tagIds:[] as number[]
})
onMounted(async () => {
  categories.value = await api('activities/categories')
  tags.value = await api('users/me/profile/interests')
})
async function submit() {
  if (Date.parse(form.signupDeadline)<=Date.now() || form.signupDeadline>form.startsAt || form.startsAt>=form.endsAt)
    return notify('截止时间须晚于现在且不晚于开始时间，结束时间须在开始后')
  busy.value = true
  try {
    const id = await api<number>('activities','POST',{
      ...form, startsAt:new Date(form.startsAt), endsAt:new Date(form.endsAt), signupDeadline:new Date(form.signupDeadline)
    })
    notify('招募已发布')
    await router.replace('/activity/'+id)
  } finally { busy.value=false }
}
</script>
<template>
  <form class="stack narrow panel" @submit.prevent="submit">
    <h1>发布招募</h1>
    <label>活动标题<input v-model.trim="form.title" placeholder="周末一起去打羽毛球" maxlength="100" required></label>
    <div class="two">
      <label>搭子分类<select v-model="form.categoryId" required><option disabled value="">选择分类</option>
        <option v-for="c in categories" :key="c.id" :value="c.id">{{c.name}}</option></select></label>
      <label>招募人数（不含自己）<input v-model="form.capacity" type="number" min="1" max="10000" required></label>
      <label>区域<input v-model.trim="form.area" placeholder="东区" maxlength="64" required></label>
      <label>具体地点<input v-model.trim="form.location" placeholder="体育馆一楼" maxlength="160" required></label>
      <label>开始时间<input type="datetime-local" v-model="form.startsAt" required></label>
      <label>结束时间<input type="datetime-local" v-model="form.endsAt" required></label>
      <label>报名截止<input type="datetime-local" v-model="form.signupDeadline" required></label>
      <label>加入方式<select v-model="form.joinMode"><option value="REVIEW">审核加入</option><option value="DIRECT">直接加入</option></select></label>
    </div>
    <div>兴趣标签（可多选）</div>
    <div class="row filters"><button v-for="t in tags" :key="t.id" type="button" :aria-pressed="form.tagIds.includes(t.id)"
      :class="{active:form.tagIds.includes(t.id)}" @click="form.tagIds=form.tagIds.includes(t.id)?form.tagIds.filter(id=>id!==t.id):[...form.tagIds,t.id]">{{t.name}}</button></div>
    <label>活动说明<textarea v-model.trim="form.description" rows="4" maxlength="3000" required placeholder="介绍活动安排和需要准备的物品"></textarea></label>
    <button class="primary" :disabled="busy">确认发布</button>
  </form>
</template>
