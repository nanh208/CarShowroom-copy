import { createServer } from 'vite'
import vue from '@vitejs/plugin-vue'

// Run the copy alongside the main showroom using the canonical showroom API and database.
const server = await createServer({
  configFile: false,
  plugins: [vue()],
  server: { host: 'localhost', port: 5174, strictPort: true, proxy: { '/api': 'http://127.0.0.1:8080', '/uploads': 'http://127.0.0.1:8080' } }
})
await server.listen()
server.printUrls()
