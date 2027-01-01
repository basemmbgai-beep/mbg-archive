/* MBG logo animation: the program's own logo is drawn with lines, becomes a round face, flies to its place,
   and every little while turns into the face and back. */
(function(C){
if(window.MBG_PLAYER||window.__mbgLogo||matchMedia('(prefers-reduced-motion: reduce)').matches)return;window.__mbgLogo=1;
if(navigator.webdriver&&location.hash!=='#intro'&&location.hash!=='#splash')return;
const NS='http://www.w3.org/2000/svg',cl=x=>Math.max(0,Math.min(1,x));
const css=document.createElement('style');css.textContent=`
.mbgl{position:fixed;left:0;top:0;pointer-events:none;z-index:2147483000;width:300px;height:300px;transform-origin:0 0}
.mbgl>*{position:absolute!important;left:0;top:0;width:100%;height:100%}
.mbgl img{display:block;object-fit:contain}
.mbgl .ball{border-radius:50%;background:${C.color};box-shadow:inset 0 18px 0 ${C.hi},inset 0 -22px 0 ${C.shade};width:88%;height:88%;left:6%;top:6%}
.mbgl .eyes i{position:absolute;top:34%;width:12%;height:28%;border-radius:40px;background:#fff;left:32%;animation:mbgblink 3.1s infinite}
.mbgl .eyes i+i{left:56%}
.mbgl .eyes{animation:mbglook 4.3s ease-in-out infinite}
@keyframes mbgblink{0%,44%,52%,100%{transform:scaleY(1)}48%{transform:scaleY(.1)}}
@keyframes mbglook{0%,20%{translate:0}30%,55%{translate:-7% 0}65%,85%{translate:7% 0}95%{translate:0}}
.mbgov{position:fixed;inset:0;z-index:2147482999;background:${C.bg};display:flex;direction:ltr;font:800 clamp(20px,5vmin,40px) Cairo,system-ui,sans-serif;color:#fff}
.mbgnm{position:absolute;left:0;right:0;top:74%;text-align:center;white-space:pre}.mbgnm span{display:inline-block;margin:0 .14em;white-space:pre}
.mbgtt{position:fixed;z-index:2147482999;pointer-events:none;direction:ltr;font:800 20px Cairo,system-ui,sans-serif;white-space:nowrap;color:${C.ink||'#fff'}}
.mbgbob{animation:mbgbob 3s ease-in-out infinite}@keyframes mbgbob{50%{translate:0 -3px}}`;
document.head.append(css);
function make(){const m=document.createElement('div');m.className='mbgl';m.setAttribute('aria-hidden','true');
  m.innerHTML=`<img alt="" src="${C.logo}"><div class="face" style="opacity:0"><div class="ball" style="position:absolute"></div><div class="eyes" style="position:absolute;inset:0"><i></i><i></i></div></div>`;return m}
// toFace: the logo spins and becomes the face; otherwise the way back
function morph(m,toFace,ms=800){const img=m.querySelector('img'),face=m.querySelector('.face');
  const a=[{transform:'rotate(0deg) scale(1)',opacity:1},{transform:'rotate(200deg) scale(.7)',opacity:0,offset:.55},{transform:'rotate(360deg) scale(.7)',opacity:0}];
  const b=[{transform:'rotate(-360deg) scale(.7)',opacity:0},{transform:'rotate(-160deg) scale(.8)',opacity:0,offset:.45},{transform:'rotate(0deg) scale(1)',opacity:1}];
  const o={duration:ms,easing:'ease-in-out',fill:'both'};
  if(toFace){img.animate(a,o);face.animate(b,o)}else{face.animate(a,o);img.animate(b,o)}}
const at=(x,y,s,sx=1,sy=1)=>`translate(${x-s/2*sx}px,${y-s/2*sy}px) scale(${s/300*sx},${s/300*sy})`;
// the logo's place on screen, only while it is really visible there
function spot(covered){for(const el of document.querySelectorAll(C.anchor)){const r=el.getBoundingClientRect();
  if(r.width<12||r.height<12||r.bottom<0||r.top>innerHeight||!covered&&getComputedStyle(el).visibility==='hidden')continue;
  if(covered)return{el,x:r.left+r.width/2,y:r.top+r.height/2,s:Math.min(r.width,r.height)*1.12};
  const hit=document.elementFromPoint(r.left+r.width/2,r.top+r.height/2);
  if(hit&&(hit===el||el.contains(hit)||hit.contains(el)&&hit!==document.body))return{el,x:r.left+r.width/2,y:r.top+r.height/2,s:Math.min(r.width,r.height)*1.12}}}
let busy=false,corner=null;
const cornerPos=()=>({x:innerWidth-38,y:36,s:56,corner:true});
function syncCorner(){const want=!busy&&C.corner&&document.querySelector(C.corner);
  if(want&&!corner){const p=cornerPos();corner=make();corner.style.transform=at(p.x,p.y,p.s);corner.classList.add('mbgbob');document.body.append(corner)}
  else if(corner){if(!want&&!corner.dataset.turn){corner.remove();corner=null}else{const p=cornerPos();corner.style.transform=at(p.x,p.y,p.s)}}}
setInterval(syncCorner,300);
function visit(){ if(busy||document.hidden||C.noVisit)return;
  if(corner){const c=corner;if(c.dataset.turn)return;c.dataset.turn=1;morph(c,true);setTimeout(()=>morph(c,false),3600);setTimeout(()=>{delete c.dataset.turn},4500);return}
  const p=spot();if(!p)return;busy=true;
  const m=make();m.style.transform=at(p.x,p.y,p.s);document.body.append(m);p.el.style.opacity='0';morph(m,true);
  const end=()=>{p.el.style.opacity='';m.remove();busy=false};
  const follow=setInterval(()=>{const q=spot();if(!q||q.el!==p.el){clearInterval(follow);clearTimeout(back);end()}else m.style.transform=at(q.x,q.y,q.s)},200);
  const back=setTimeout(()=>{morph(m,false);setTimeout(()=>{clearInterval(follow);end()},820)},3600);}
setInterval(()=>{const p=spot();if(p)p.el.classList.add('mbgbob')},2000);
setInterval(visit,10000);
function intro(){
  if(busy)return;busy=true;if(corner){corner.remove();corner=null}const ov=document.createElement('div');ov.id=C.id||'mbgintro';ov.className='mbgov';ov.innerHTML='<div class="mbgnm"></div>';
  const nm=ov.firstChild,N=[...(C.name||'')];N.forEach((c,i)=>{const e=document.createElement('span');e.textContent=c;nm.append(e);
    e.animate([{opacity:0,transform:`translate(${(i-(N.length-1)/2)*14}px,14px)`},{opacity:1,transform:'none'}],{delay:2500+i*45,duration:450,easing:'ease-out',fill:'both'})});
  const m=make(),img=m.querySelector('img');img.style.opacity='0';
  const svg=document.createElementNS(NS,'svg');svg.setAttribute('viewBox','0 0 1024 1024');
  C.lines.forEach((d,i)=>{const p=document.createElementNS(NS,'path');
    for(const[k,v]of Object.entries({d,fill:'none',stroke:C.line,'stroke-width':6,'stroke-linejoin':'round',pathLength:1,'stroke-dasharray':1,'stroke-dashoffset':1}))p.setAttribute(k,v);svg.append(p);
    p.animate([{strokeDashoffset:1,opacity:0},{opacity:1,offset:.1},{strokeDashoffset:0,opacity:1}],{delay:100+Math.min(i,40)*22,duration:1000,easing:'ease-in-out',fill:'both'})});
  m.prepend(svg);
  const sh=document.createElement('div');sh.style.cssText=`background:linear-gradient(105deg,#0000 42%,#fffc 50%,#0000 58%) no-repeat;background-size:300% 100%;-webkit-mask:url(${C.logo}) center/contain no-repeat;opacity:0`;m.append(sh);const S=Math.min(innerWidth,innerHeight)*.5,cx=innerWidth/2,cy=innerHeight*.42;
  m.style.transform=at(cx,cy,S);ov.append(m);document.body.append(ov);if(C.id)document.body.classList.add('splashing');
  const T=[],later=(f,ms)=>T.push(setTimeout(f,ms));let done=false;
  const tt=document.createElement('div');tt.className='mbgtt';tt.textContent=C.title||'';
  const finish=()=>{if(done)return;done=true;setTimeout(()=>tt.remove(),2500);syncCorner();setTimeout(syncCorner,50);T.forEach(clearTimeout);ov.remove();m.remove();tt.style.transition='opacity .4s';setTimeout(()=>tt.style.opacity=0,1800);busy=false;if(C.id)document.body.classList.remove('splashing');removeEventListener('keydown',skip,true)};
  const skip=e=>{e.preventDefault();e.stopImmediatePropagation();finish()};
  addEventListener('keydown',skip,true);ov.onclick=finish;
  later(()=>{img.animate([{opacity:0,clipPath:'inset(100% 0 0 0)'},{opacity:1,clipPath:'inset(0% 0 0 0)'}],{duration:700,fill:'forwards'});
    svg.animate([{opacity:1},{opacity:0}],{duration:600,delay:300,fill:'forwards'})},1800);
  later(()=>sh.animate([{opacity:1,backgroundPosition:'100% 0'},{opacity:1,backgroundPosition:'0% 0'}],{duration:700,easing:'ease-in-out'}),2550);
  later(()=>{sh.remove();nm.animate([{opacity:1},{opacity:0}],{duration:400,delay:700,fill:'forwards'});img.getAnimations().forEach(a=>a.cancel());img.style.opacity='';svg.remove();morph(m,true)},3100);
  later(()=>{let p=spot(true);if(!p||p.y>innerHeight*.35)p=cornerPos();tt.style.cssText+=`;top:${p.y-18}px;right:${innerWidth-p.x+p.s/2+8}px`;if(p.corner&&C.title){document.body.append(tt);tt.animate([{opacity:0,translate:'30px 0'},{opacity:1,translate:'0 0'}],{duration:500,delay:900,fill:'both'})}ov.animate([{opacity:1},{opacity:0}],{duration:900,delay:200,fill:'forwards'});
    if(C.id)document.body.classList.remove('splashing');
    const mx=(cx+p.x)/2,my=Math.max(40,Math.min(cy,p.y)-90);
    m.animate([{transform:at(cx,cy,S)},{transform:at(cx,cy+20,S,1.12,.85),offset:.15},{transform:at(mx,my,(S+p.s)/2,.88,1.12),offset:.55},{transform:at(p.x,p.y,p.s,1.14,.88),offset:.87},{transform:at(p.x,p.y,p.s)}],{duration:1300,easing:'ease-in-out',fill:'forwards'})},4200);
  later(()=>{ov.style.background='none';ov.style.pointerEvents='none';nm.remove();morph(m,false,700)},5700);later(finish,6450);
}
if(C.replay)window[C.replay]=intro;
const go=()=>setTimeout(intro,0);
if(!C.id)document.readyState==='complete'?go():addEventListener('load',go);else if(!window.mbgNative)intro(); // the EXE's splash window needs #splash at once
})
