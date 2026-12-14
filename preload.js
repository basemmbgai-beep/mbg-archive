const { contextBridge, ipcRenderer } = require('electron');
contextBridge.exposeInMainWorld('mbgFs', {
  choose: () => ipcRenderer.invoke('mbg:choose'),
  write: (root, rel, b64) => ipcRenderer.invoke('mbg:write', root, rel, b64)
});
