import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    {
      name: 'manual-directory-index',
      configureServer(server) {
        server.middlewares.use((req, _res, next) => {
          const path = req.url?.split('?')[0]
          if (path?.startsWith('/manual/') && path.endsWith('/')) {
            req.url = path + 'index.html' + (req.url?.slice(path.length) ?? '')
          }
          next()
        })
      },
    },
  ],
  server: {
    proxy: {
      '/webSocket': {
        target: 'http://127.0.0.1:18080',
        changeOrigin: true,
        ws: true,
      },
      '/api': {
        target: 'http://127.0.0.1:18080',
        changeOrigin: true,
      },
    },
  },
})
