import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from './App.vue'
import Login from './Login.vue'
import { token, report, api, isAdmin, notify } from './api'
import './style.css'

const router = createRouter({
  history: createWebHashHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: '/login', component: Login },
    { path: '/', component: () => import('./Browse.vue') },
    { path: '/square', component: () => import('./Browse.vue') },
    { path: '/mine', component: () => import('./Browse.vue') },
    { path: '/activity/:id', component: () => import('./Detail.vue') },
    { path: '/new', component: () => import('./Publish.vue') },
    { path: '/profile', component: () => import('./Profile.vue') },
    { path: '/admin', component: () => import('./Admin.vue') },
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})
router.beforeEach(async (to, from) => {
  if (!token.value && to.path !== '/login') return '/login'
  if (token.value && to.path === '/login') return '/'
  if (token.value && (!from.matched.length || from.path === '/login' || to.path === '/admin')) {
    try {
      const account = await api<{ role: string }>('users/me')
      isAdmin.value = account.role === 'ADMIN'
    } catch (error) {
      isAdmin.value = false
      report(error)
      if (!token.value) return '/login'
    }
  }
  if (to.path === '/admin' && !isAdmin.value) {
    notify('仅管理员可访问')
    return '/'
  }
})
const app = createApp(App)
app.config.errorHandler = report
app.use(router).mount('#app')
