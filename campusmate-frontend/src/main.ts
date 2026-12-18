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
    { path: '/', component: { render: () => '校园首页' } },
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
