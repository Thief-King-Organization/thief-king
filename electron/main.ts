import { app, BrowserWindow } from 'electron';
import fs from 'node:fs';
import path from 'node:path';

function createWindow() {
  const mainWindow = new BrowserWindow({
    width: 1024,
    height: 768,
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'), // tu preload
      nodeIntegration: false
    }
  });

  const appRoot = path.resolve(__dirname, '..');
  const indexPath = path.resolve(appRoot, '..', 'frontend', 'dist', 'index.html');

  if (fs.existsSync(indexPath)) {
    console.log('Cargando index.html desde:', indexPath);
    mainWindow.loadFile(indexPath);
  } else {
    const devUrl = 'http://localhost:5173';
    console.warn('No se encontró dist. Cargando:', devUrl);
    mainWindow.loadURL(devUrl);
  }
}

app.whenReady().then(createWindow);
