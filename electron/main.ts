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

  // A packaged build must read the frontend copied in by electron-builder's
  // extraResources. The dev server only makes sense when running unpackaged, so a
  // packaged build that cannot find its own files fails loudly instead of silently
  // pointing at localhost, which looks like a broken app rather than a broken package.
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
  } else if (app.isPackaged) {
    console.error(`[thief-king] packaged frontend missing at ${indexPath}`);
    const message = `
      <body style="font-family: system-ui; background:#14100c; color:#e8ddc0; padding:2rem">
        <h1>Thief King no pudo iniciar</h1>
        <p>El paquete no incluye el frontend compilado.</p>
        <p>Se esperaba en: <code>${indexPath}</code></p>
        <p>Revisá la configuración <code>extraResources</code> de electron-builder.</p>
      </body>`;
    mainWindow.loadURL(`data:text/html;charset=utf-8,${encodeURIComponent(message)}`);
  } else {
    mainWindow.loadURL("http://localhost:5173");
  }
}

app.whenReady().then(createWindow);