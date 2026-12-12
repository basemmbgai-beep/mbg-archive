const { app, BrowserWindow, Tray, Menu, nativeImage, session, shell } = require('electron');
const path = require('path');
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
    webPreferences: { backgroundThrottling: false, contextIsolation: true }
  });
  win.setMenu(null);
  win.loadFile(path.join(__dirname, 'index.html'));
  win.once('ready-to-show', () => { if (!hidden) win.show(); });
  win.on('close', (e) => { if (!quitting) { e.preventDefault(); win.hide(); } });
  win.webContents.setWindowOpenHandler(({ url }) => { shell.openExternal(url); return { action: 'deny' }; });
}
function show() { if (!win) create(false); win.show(); win.focus(); }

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
