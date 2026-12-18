<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Users, UserRoundX, CalendarCheck, EyeOff, Search, RefreshCw } from 'lucide-vue-next'
import { api, notify } from './api'

type Stats = { users:number; disabled:number; recruiting:number; removed:number }
type Account = { id:number; nickname:string; username:string; enabled:boolean }
type Activity = { id:number; nickname:string; title:string; location:string; description:string;
  status:string; joinedCount:number; capacity:number }
type Row = Account | Activity
const stats = ref<Stats>()
const cards = computed(() => [
  { label:'普通用户', value:stats.value?.users, icon:Users },
  { label:'已禁用账号', value:stats.value?.disabled, icon:UserRoundX },
  { label:'招募中', value:stats.value?.recruiting, icon:CalendarCheck },
  { label:'已下架活动', value:stats.value?.removed, icon:EyeOff }
])
const tab = ref<'users'|'activities'>('users')
const rows = ref<Row[]>([]), keyword = ref(''), query = ref('')
const page = ref(1), total = ref(0), busy = ref(false)
const dialog = ref<HTMLDialogElement>(), selected = ref<Row>()
const action = (r:Row) => 'enabled' in r ? (r.enabled?'禁用':'启用') : (r.status==='REMOVED'?'恢复':'下架')
const description = (r:Row) => 'enabled' in r ? r.username : r.title

async function load(n=1) {
  busy.value = true
  try {
    const params = new URLSearchParams({ page:String(n), keyword:query.value })
    const [summary, list] = await Promise.all([
      api<Stats>('admin/stats'),
      api<{ records:Row[]; total:number }>('admin/'+tab.value+'?'+params)
    ])
    stats.value = summary
    rows.value = list.records
    total.value = list.total
    page.value = n
  } finally { busy.value = false }
}
function switchTab(next: 'users'|'activities') {
  tab.value = next
  keyword.value = query.value = ''
  rows.value = []
  total.value = 0
  return load()
}
async function confirmChange() {
  const r = selected.value
  if (!r || busy.value) return
  busy.value = true
  const path = 'enabled' in r ? 'users/'+r.id+'/enabled?enabled='+!r.enabled
    : 'activities/'+r.id+'/visible?visible='+(r.status==='REMOVED')
  try {
    await api('admin/'+path,'PUT')
    notify('已'+action(r))
  } finally {
    dialog.value?.close()
    await load(page.value)
  }
}
onMounted(() => load())
</script>

<template>
  <div class="stack admin">
    <div class="row between">
      <h1>管理后台</h1>
      <button class="outline" :disabled="busy" @click="load(page)"><RefreshCw/>刷新</button>
    </div>
    <div class="metrics">
      <div class="panel" v-for="c in cards" :key="c.label">
        <div class="row"><component :is="c.icon"/>{{ c.label }}</div>
        <strong>{{ c.value ?? '—' }}</strong>
      </div>
    </div>
    <section class="panel">
      <div class="toolbar row between">
        <div class="row filters">
          <button :disabled="busy" :class="{active:tab==='users'}" @click="switchTab('users')">用户管理</button>
          <button :disabled="busy" :class="{active:tab==='activities'}" @click="switchTab('activities')">活动管理</button>
        </div>
        <form class="row" @submit.prevent="!busy && (query=keyword,load())">
          <span class="field"><Search/><input v-model.trim="keyword" type="search"
            :placeholder="tab==='users'?'用户名或昵称':'活动标题或发起人'" maxlength="100"></span>
          <button class="primary" :disabled="busy">搜索</button>
        </form>
      </div>
      <div v-if="!rows.length" class="empty">{{ busy?'正在加载…':'没有匹配的记录' }}</div>
      <div v-for="r in rows" :key="tab+r.id" class="record">
        <div v-if="'enabled' in r"><b>{{ r.nickname }}</b><p>@{{ r.username }}</p></div>
        <div v-else>
          <b>{{ r.title }}</b>
          <p>{{ r.nickname }} · {{ r.location }} · 已加入 {{ r.joinedCount }}/{{ r.capacity }}</p>
          <details><summary>活动说明</summary><p class="description">{{ r.description }}</p></details>
        </div>
        <span v-if="'enabled' in r" :class="{muted:!r.enabled}">{{ r.enabled?'正常':'已禁用' }}</span>
        <span v-else :class="{muted:r.status!=='PUBLISHED'}">{{ r.status==='PUBLISHED'?'已发布':r.status==='REMOVED'?'已下架':'已取消' }}</span>
        <button class="outline" :disabled="busy || ('status' in r && r.status==='CANCELLED')"
          @click="selected=r; dialog?.showModal()">{{ 'status' in r && r.status==='CANCELLED'?'不可用':action(r) }}</button>
      </div>
      <div class="row between footer">
        共 {{ total }} 条
        <div class="row" v-if="total>10">
          <button :disabled="busy||page===1" @click="load(page-1)">上一页</button>
          {{page}} / {{Math.ceil(total/10)}}
          <button :disabled="busy||page*10>=total" @click="load(page+1)">下一页</button>
        </div>
      </div>
    </section>
    <dialog ref="dialog" class="panel" aria-labelledby="confirm-title">
      <template v-if="selected">
        <h3 id="confirm-title">确认{{action(selected)}}「{{description(selected)}}」？</h3>
        <p v-if="'enabled' in selected">{{ selected.enabled?'禁用后，该账号将无法登录或继续操作。':'启用后，该账号可以重新登录。' }}</p>
        <p v-else>{{ selected.status==='REMOVED'?'活动将重新展示，仍按原来的时间和名额报名。':'活动将从用户端隐藏，已有申请和成员记录会保留。' }}</p>
        <div class="row"><button class="outline" :disabled="busy" @click="dialog?.close()">取消</button>
          <button class="primary" :disabled="busy" @click="confirmChange">确认{{ action(selected) }}</button></div>
      </template>
    </dialog>
  </div>
</template>

<style scoped>
.metrics{display:grid;grid-template-columns:repeat(4,1fr);gap:16px}
.metrics .row,.footer,.record p,summary{color:var(--muted);font-size:14px}
.metrics svg,summary{color:var(--brand)}
.metrics strong{font-size:32px}
.toolbar,.record{padding-bottom:18px;border-bottom:1px solid var(--line)}
.toolbar .filters{margin:0}
.toolbar button{white-space:nowrap}
.record{display:grid;grid-template-columns:1fr 90px 84px;align-items:center;gap:14px;padding-top:18px;overflow-wrap:anywhere}
.record span{color:#167555;font-size:14px}
.record .muted{color:#a94837}
.footer,dialog .row{margin-top:20px}
summary{cursor:pointer;width:fit-content}
dialog{width:min(420px,90%);color:inherit;overflow-wrap:anywhere}
dialog::backdrop{background:#17143866}
dialog .row{justify-content:flex-end}
@media(max-width:880px){
  .metrics{grid-template-columns:repeat(2,1fr);gap:10px}
  .metrics .panel{padding:14px}
  .toolbar{flex-wrap:wrap}
  .record{grid-template-columns:1fr 52px 62px;gap:8px}
  .record button{padding:8px}
}
</style>
