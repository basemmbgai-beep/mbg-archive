"""Add the MBG logo intro to a program.
python3 add.py app.html logo.png '{"color":"#1f62d0","hi":"#3d8bf4","shade":"#123f8f","line":"#3d8bf4","bg":"#0b0f17","name":"","title":"MBG X","anchor":"header img"}'
Needs: pillow numpy opencv-python-headless. logo.png = the program's OWN logo, transparent background."""
import sys,re,json,base64,io,pathlib,numpy as np,cv2
from PIL import Image
page,logo,cfg=sys.argv[1],sys.argv[2],json.loads(sys.argv[3])
im=Image.open(logo).convert('RGBA'); im=im.crop(im.getbbox()); s=max(im.size)
c=Image.new('RGBA',(s,s),(0,0,0,0)); c.alpha_composite(im,((s-im.width)//2,(s-im.height)//2)); im=c.resize((1024,1024),Image.LANCZOS)
bg=Image.new('RGBA',im.size,(128,128,128,255)); bg.alpha_composite(im); g=np.array(bg.convert('RGB'))
e=np.zeros(g.shape[:2],np.uint8)
for ch in range(3): e|=cv2.Canny(cv2.GaussianBlur(g[:,:,ch],(3,3),0),40,110)
e|=cv2.Canny(np.array(im)[:,:,3],40,110)
cs,_=cv2.findContours(e,cv2.RETR_LIST,cv2.CHAIN_APPROX_NONE)
lines=[]
for k in sorted(cs,key=lambda k:-cv2.arcLength(k,True)):
    if cv2.arcLength(k,True)<70 or len(lines)>=90: break
    p=cv2.approxPolyDP(k,1.6,True)[:,0]; lines.append('M'+' L'.join(f'{x} {y}' for x,y in p)+'Z')
b=io.BytesIO(); im.resize((384,384),Image.LANCZOS).save(b,'WEBP',quality=92,method=6)
cfg.update(lines=lines,logo='data:image/webp;base64,'+base64.b64encode(b.getvalue()).decode())
js=(pathlib.Path(__file__).parent/'logo-anim.js').read_text(encoding='utf-8').rstrip()
h=pathlib.Path(page).read_text(encoding='utf-8')
h=re.sub(r'\n?<script id="mbg-logo-anim">.*?</script>','',h,flags=re.S)
block='\n<script id="mbg-logo-anim">\n'+js+'('+json.dumps(cfg,separators=(',',':'))+');\n</script>'
i=h.rfind('</body>'); h=h[:i]+block+h[i:] if i>=0 else h+block
pathlib.Path(page).write_text(h,encoding='utf-8')
print('added',len(lines),'lines')
