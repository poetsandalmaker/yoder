import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  // The dev server is reached through a proxied host, which Vite refuses unless it is named.
  // A leading dot covers the sandbox's rotating subdomains.
  server: { host: '0.0.0.0', port: 12000, allowedHosts: ['.all-hands.dev', 'localhost', '127.0.0.1'] },
  preview: { host: '0.0.0.0', port: 12001, allowedHosts: ['.all-hands.dev', 'localhost', '127.0.0.1'] },
});
