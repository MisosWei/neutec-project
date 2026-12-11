import { createPinia } from 'pinia'
import { createApp } from 'vue'

import App from '@/App.vue'
import router from '@/router/main-routes'
import { setupSession } from '@/router/session'

import '@/assets/styles/theme.css'
import '@/assets/styles/main.css'

const app = createApp(App)

app.use(createPinia())
setupSession(router)
app.use(router)

app.mount('#app')
