import { contextBridge } from 'electron';

contextBridge.exposeInMainWorld('myAPI', {
  greet: () => 'Hola desde Electron!'
});
