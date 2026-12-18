import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import App from './App.vue'
import Login from './Login.vue'
import { token, report } from './api'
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
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ]
})
router.beforeEach(to => {
  if (!token.value && to.path !== '/login') return '/login'
  if (token.value && to.path === '/login') return '/'
})
const app = createApp(App)
app.config.errorHandler = report
app.use(router).mount('#app')
