"use strict";
var __importDefault = (this && this.__importDefault) || function (mod) {
    return (mod && mod.__esModule) ? mod : { "default": mod };
};
Object.defineProperty(exports, "__esModule", { value: true });
const electron_1 = require("electron");
const node_fs_1 = __importDefault(require("node:fs"));
const node_path_1 = __importDefault(require("node:path"));
function createWindow() {
    const mainWindow = new electron_1.BrowserWindow({
        width: 1024,
        height: 768,
        webPreferences: {
            preload: node_path_1.default.join(__dirname, 'preload.js'), // tu preload
            nodeIntegration: false
        }
    });
    const appRoot = node_path_1.default.resolve(__dirname, '..');
    const indexPath = node_path_1.default.resolve(appRoot, '..', 'frontend', 'dist', 'index.html');
    if (node_fs_1.default.existsSync(indexPath)) {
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
