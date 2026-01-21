"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const electron_1 = require("electron");
const fs_1 = __importDefault(require("fs"));
const path_1 = __importDefault(require("path"));
function createWindow() {
    const mainWindow = new electron_1.BrowserWindow({
        width: 1024,
        height: 768,
        webPreferences: {
            preload: path_1.default.join(__dirname, 'preload.js'), // tu preload
            nodeIntegration: false
        }
    });
    const appRoot = path_1.default.resolve(__dirname, '..');
    const indexPath = path_1.default.resolve(appRoot, '..', 'frontend', 'dist', 'index.html');
    if (fs_1.default.existsSync(indexPath)) {
        console.log('Cargando index.html desde:', indexPath);
        mainWindow.loadFile(indexPath);
    }
    else {
        const devUrl = 'http://localhost:5173';
        console.warn('No se encontró dist. Cargando:', devUrl);
        mainWindow.loadURL(devUrl);
    }
}
electron_1.app.whenReady().then(createWindow);
