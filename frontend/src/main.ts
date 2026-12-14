import { createPinia } from 'pinia'
import { createApp } from 'vue'

import App from '@/App.vue'
import router, { followSession } from '@/router/main-routes'

import '@/assets/styles/theme.css'
import '@/assets/styles/main.css'

const app = createApp(App)

app.use(createPinia())
followSession(router)
app.use(router)

app.mount('#app')
