// Assembles MBG-Archive-Setup.exe (v1.48) from setup148.b85.* chunks.
// Chunks are base85(xz(exe)); Python stdlib decodes both and verifies SHA256.
const { execFileSync } = require('child_process');
const code = [
  "import base64, glob, hashlib, lzma, os",
  "enc = b''.join(open(f,'rb').read() for f in sorted(glob.glob('setup148.b85.*')))",
  "data = lzma.decompress(base64.b85decode(enc))",
  "assert hashlib.sha256(data).hexdigest() == 'e6297d56ee1049ff5451b226c5939fcb6e132aae947f0e418628eea5145db74a', 'sha256 mismatch'",
  "os.makedirs('dist', exist_ok=True)",
  "open('dist/MBG-Archive-Setup.exe','wb').write(data)",
  "print('Setup exe assembled:', len(data), 'bytes')"
].join('\n');
let lastErr;
for (const py of ['python', 'py', 'python3']) {
  try { execFileSync(py, ['-c', code], { stdio: 'inherit' }); lastErr = null; break; }
  catch (e) { lastErr = e; }
}
if (lastErr) { console.error('No working Python found'); process.exit(1); }
