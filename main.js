const { app, BrowserWindow, Tray, Menu, nativeImage, session, shell, ipcMain, dialog } = require('electron');
const path = require('path');
const fs = require('fs');
let win, tray, quitting = false;

if (!app.requestSingleInstanceLock()) { app.quit(); }
app.on('second-instance', () => show());

function create(hidden) {
  win = new BrowserWindow({
    width: 1280, height: 820, minWidth: 480, show: false,
    title: 'أرشيف الجهات الرسمية',
    icon: path.join(__dirname, 'build', 'icon.png'),
    backgroundColor: '#F5F3EE',
    autoHideMenuBar: true,
    webPreferences: { backgroundThrottling: false, contextIsolation: true, preload: path.join(__dirname, 'preload.js') }
  });
  win.setMenu(null);
  win.loadFile(path.join(__dirname, 'index.html'));
  win.once('ready-to-show', () => { if (!hidden) win.show(); });
  win.on('close', (e) => { if (!quitting) { e.preventDefault(); win.hide(); } });
  win.webContents.setWindowOpenHandler(({ url }) => { shell.openExternal(url); return { action: 'deny' }; });
}
function show() { if (!win) create(false); win.show(); win.focus(); }

/* نسخة الملفات على مجلد بالكمبيوتر: كتابة فقط، لا حذف أبداً */
const clean = (s) => String(s || '').replace(/[\\\/:*?"<>|\r\n\t]+/g, ' ').replace(/\s+/g, ' ').replace(/^\.+/, '').trim().slice(0, 80) || 'x';
ipcMain.handle('mbg:choose', async () => {
  const r = await dialog.showOpenDialog(win, { properties: ['openDirectory', 'createDirectory'] });
  return r.canceled || !r.filePaths[0] ? null : r.filePaths[0];
});
ipcMain.handle('mbg:write', async (_e, root, rel, b64) => {
  if (!root || !fs.existsSync(root)) throw new Error('المجلد غير موجود');
  const parts = String(rel).split('/').map(clean);
  const dest = path.join(root, ...parts);
  if (!path.resolve(dest).startsWith(path.resolve(root) + path.sep)) throw new Error('مسار غير مسموح');
  const buf = Buffer.from(b64, 'base64');
  if (fs.existsSync(dest) && fs.statSync(dest).size === buf.length) return 'same';
  fs.mkdirSync(path.dirname(dest), { recursive: true });
  fs.writeFileSync(dest, buf);
  return 'written';
});

app.whenReady().then(() => {
  app.setAppUserModelId('com.mbg.archive');
  session.defaultSession.setPermissionRequestHandler((wc, perm, cb) => cb(['media', 'notifications'].includes(perm)));
  session.defaultSession.webRequest.onHeadersReceived({ urls: ['https://translate.googleapis.com/*'] }, (d, cb) => {
    const h = d.responseHeaders; h['Access-Control-Allow-Origin'] = ['*']; cb({ responseHeaders: h });
  });
  create(process.argv.includes('--hidden'));
  const icon = nativeImage.createFromPath(path.join(__dirname, 'build', 'icon.png')).resize({ width: 16, height: 16 });
  tray = new Tray(icon);
  tray.setToolTip('أرشيف الجهات الرسمية');
  tray.setContextMenu(Menu.buildFromTemplate([
    { label: 'فتح', click: show },
    { label: 'خروج', click: () => { quitting = true; app.quit(); } }
  ]));
  tray.on('click', show);
  // يبقى يعمل بالخلفية عند تشغيل الكمبيوتر حتى تصل تنبيهات المواعيد
  app.setLoginItemSettings({ openAtLogin: true, args: ['--hidden'] });
});
app.on('window-all-closed', () => { /* يبقى بالخلفية */ });
