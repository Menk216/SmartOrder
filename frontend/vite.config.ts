import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import path from 'path';

const apiGatewayTarget = process.env.API_GATEWAY_URL || 'http://localhost:8080';

// https://vitejs.dev/config/
export default defineConfig({
  envDir: path.resolve(__dirname, '..'),
  plugins: [react()],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, './src'),
    },
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          'vendor-react': ['react', 'react-dom', 'react-router-dom'],
          'vendor-icons': ['lucide-react'],
          'vendor-utils': ['axios', 'zustand'],
        },
      },
    },
    chunkSizeWarningLimit: 600,
  },
  server: {
    port: 5173,
    proxy: {
      // Kênh WebSocket STOMP đi qua API Gateway (Port 8080)
      '/api/v1/realtime': {
        target: apiGatewayTarget,
        ws: true,
      },
      // Toàn bộ REST API đi qua một điểm truy cập duy nhất API Gateway (Port 8080)
      '/api/v1': {
        target: apiGatewayTarget,
        changeOrigin: true,
      },
    },
  },
});
