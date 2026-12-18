<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { Search, CalendarDays, MapPin, Users, ArrowRight, Compass, Plus, Sparkles,
  BookOpen, Dumbbell, Utensils, Gamepad2, Palette, Bike, Trophy, Film, Shapes } from 'lucide-vue-next'
import { api } from './api'
import { labels, time, type Activity, type Category } from './model'

const route = useRoute()
const home = route.path === '/', mine = route.path === '/mine'
const icons = [BookOpen,Dumbbell,Utensils,Gamepad2,Palette,Bike,Trophy,Film,Shapes]
const categories = ref<Category[]>([]), items = ref<Activity[]>([])
const scope = ref(mine ? 'created' : 'all')
const keyword = ref(''), area = ref(''), category = ref(String(route.query.category || ''))
const failed = ref(false)
const page = ref(1), total = ref(0), loading = ref(true)
let serial = 0
async function load(n = 1) {
  const current = ++serial
  loading.value = true
  failed.value = false
  try {
    if (home) items.value = await api<Activity[]>('activities/recommendations')
    else {
      const params = new URLSearchParams({ page:String(n), size:'9', scope:scope.value,
        keyword:keyword.value, area:area.value })
      if (category.value) params.set('categoryId',category.value)
      const result = await api<{records:Activity[];total:number}>('activities?'+params)
      if (current !== serial) return
      items.value = result.records
      total.value = result.total
      page.value = n
    }
  } catch (e) {
    if (current !== serial) return
    failed.value = true
    items.value = []
    total.value = 0
    throw e
  } finally { if (current === serial) loading.value = false }
}
watch([category,scope], () => load())
onMounted(async () => {
  await Promise.all([api<Category[]>('activities/categories').then(c => categories.value=c),load()])
})
</script>
<template>
  <section v-if="home" class="hero">
    <h1>今天，一起去做点什么？</h1>
    <p>找到兴趣相投的同学，约一场属于你们的校园活动。</p>
    <RouterLink to="/square" class="primary">逛逛搭子广场 <ArrowRight/></RouterLink>
  </section>
  <h1 v-else>{{ mine?'我的搭子':'搭子广场' }}</h1>
  <div v-if="mine" class="row filters">
    <button v-for="s in ['created','applied']" :key="s" :class="{active:scope===s}" @click="scope=s">
      {{s==='created'?'我发布的':'我申请的'}}
    </button>
  </div>
  <form v-if="!mine&&!home" class="row search" @submit.prevent="load()">
    <span class="field"><Search/><input v-model.trim="keyword" placeholder="搜索活动标题或地点" type="search"></span>
    <input v-model.trim="area" placeholder="活动区域" type="search">
    <button class="primary">搜索</button>
  </form>
  <div v-if="!mine" class="row filters">
    <button v-if="!home" :class="{active:!category}" @click="category=''">全部</button>
    <template v-for="(c,i) in categories" :key="c.id">
      <RouterLink v-if="home" :to="'/square?category='+c.id"><component :is="icons[i] || Shapes"/>{{c.name.slice(0,2)}}</RouterLink>
      <button v-else :class="{active:category===String(c.id)}" @click="category=String(c.id)">{{c.name}}</button>
    </template>
  </div>
  <div class="row between section-title">
    <h2 v-if="home"><Sparkles/> 为你推荐</h2><h3 v-else>共 {{total}} 个活动</h3>
    <RouterLink v-if="home" to="/square">查看全部 <ArrowRight/></RouterLink>
  </div>
  <div v-if="loading" class="empty">正在加载活动…</div>
  <div v-else-if="failed" class="panel empty">
    <h3>活动加载失败</h3><button class="outline" @click="load()">重试</button>
  </div>
  <div v-else-if="!items.length" class="panel empty">
    <Compass/><h3>{{home?'暂时没有可推荐的活动':'这里还没有活动'}}</h3>
    <p>{{home?'试试自己发起活动，邀请同学一起参加。':'可以换个筛选条件，或发布自己的招募。'}}</p>
    <RouterLink to="/new" class="primary"><Plus/>发布招募</RouterLink>
  </div>
  <section v-else class="cards">
    <RouterLink v-for="a in items" :key="a.id" :to="'/activity/'+a.id" class="panel card" :data-category="a.category">
      <div class="row between"><span class="pill"><component :is="icons[categories.findIndex(c=>c.id===a.categoryId)] || Shapes"/>{{a.category}}</span>
      <span class="status" :class="{closed:a.state!=='OPEN'}">{{labels[a.state]}}</span></div>
      <h3>{{a.title}}</h3>
      <span><CalendarDays/>{{time(a.startsAt)}}</span>
      <span><MapPin/>{{a.area}} · {{a.location}}</span>
      <div class="row between foot"><span>{{a.nickname}}</span><span><Users/> {{a.joinedCount}} / {{a.capacity}} 人</span></div>
      <small v-if="mine && a.myStatus">我的申请 · {{labels[a.myStatus]}}</small>
      <small v-if="home && a.commonTags">有 {{a.commonTags}} 个共同兴趣</small>
    </RouterLink>
  </section>
  <div v-if="!home&&total>9" class="row pager">
    <button :disabled="page===1" @click="load(page-1)">上一页</button>{{page}} / {{Math.ceil(total/9)}}
    <button :disabled="page*9>=total" @click="load(page+1)">下一页</button>
  </div>
</template>
