import { app, BrowserWindow, protocol, net } from "electron";
import fs from "node:fs";
import path from "node:path";
import { pathToFileURL } from "node:url";

protocol.registerSchemesAsPrivileged([
  {
    scheme: "app",
    privileges: {
      standard: true,
      secure: true,
      supportFetchAPI: true,
      corsEnabled: true,
      stream: true,
    },
  },
]);

function createWindow() {
  const mainWindow = new BrowserWindow({
    width: 1024,
    height: 768,
    minWidth: 1024,
    minHeight: 600,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      nodeIntegration: false,
    },
  });

  const appRoot = path.resolve(__dirname, "..");
  const frontendDistPath = app.isPackaged ? path.join(process.resourcesPath, "frontend") 
    : path.resolve(__dirname, "..", "..", "frontend", "dist");
  const indexPath = path.join(frontendDistPath, "index.html");

  if (fs.existsSync(indexPath)) {
    protocol.handle("app", (request) => {
      const url = new URL(request.url);
      let pathname = decodeURIComponent(url.pathname);

      if (pathname === "/" || pathname === "") {
        pathname = "/index.html";
      }

      const filePath = path.join(frontendDistPath, pathname);
      return net.fetch(pathToFileURL(filePath).toString());
    });

    mainWindow.loadURL("app://thiefking/index.html");
  } else {
    mainWindow.loadURL("http://localhost:5173");
  }
}

app.whenReady().then(createWindow);