import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './styles/index.css'
import App from './App.tsx'
import './styles/auth.css'
import { HashRouter } from 'react-router-dom'
import { AuthProvider } from './auth/AuthProvider.tsx'
import { MusicProvider } from './context/MusicProvider.tsx'
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <HashRouter>
      <AuthProvider>
        <MusicProvider>
          <App />
        </MusicProvider>
      </AuthProvider>
    </HashRouter>
  </StrictMode>,
)
