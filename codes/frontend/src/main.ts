import { createApp } from 'vue'
import { createPinia } from 'pinia'
import 'element-plus/dist/index.css'
import './styles/main.css'
import App from './App.vue'
import router from './router'
import './styles/store.css'
import './styles/commerce.css'

createApp(App).use(createPinia()).use(router).mount('#app')
