const $=(s,r=document)=>r.querySelector(s),$$=(s,r=document)=>[...r.querySelectorAll(s)],rm=matchMedia('(prefers-reduced-motion:reduce)').matches;
const cv=$('#fx'),cx=cv.getContext('2d');let W,H,mx=-999,my=-999;const P=[];
const rs=()=>{W=cv.width=innerWidth;H=cv.height=innerHeight};rs();addEventListener('resize',rs);addEventListener('pointermove',e=>{mx=e.clientX;my=e.clientY});
const mk=f=>({x:Math.random()*W,y:f?Math.random()*H:H+10,r:1+Math.random()*2.4,v:.3+Math.random()*.9,s:Math.random()*6,c:Math.random()<.5?'255,106,0':'255,176,0'});
for(let i=0;i<(innerWidth<700?40:85);i++)P.push(mk(1));
function dr(t){cx.clearRect(0,0,W,H);for(const p of P){p.y-=p.v;p.x+=Math.sin(t/900+p.s)*.4;const dx=p.x-mx,dy=p.y-my;if(dx*dx+dy*dy<14000){p.x+=dx/80;p.y+=dy/80}if(p.y<-12)Object.assign(p,mk(0));cx.shadowColor='rgba('+p.c+',.9)';cx.shadowBlur=12;cx.fillStyle='rgba('+p.c+','+Math.min(.85,p.y/H+.15)+')';cx.fillRect(p.x,p.y,p.r*2,p.r*2)}requestAnimationFrame(dr)}
if(!rm)requestAnimationFrame(dr);
const ph=['BedWars HUDs','ClickGUI power users','accessibility first','private-world testing','Fabric on Java Edition'];let pi=0,ci=0,del=0;
if($('#ty'))(function ty(){const w=ph[pi];ci+=del?-1:1;$('#ty').textContent=w.slice(0,ci);let t=del?35:75;if(!del&&ci===w.length){del=1;t=1400}else if(del&&ci===0){del=0;pi=(pi+1)%ph.length;t=350}setTimeout(ty,rm?9e9:t)})();
const io=new IntersectionObserver(es=>es.forEach(e=>{if(e.isIntersecting){e.target.classList.add('in');$$('[data-n]',e.target).forEach(c=>{const n=+c.dataset.n;let k=0;const id=setInterval(()=>{k+=Math.ceil(n/40);if(k>=n){k=n;clearInterval(id)}c.textContent=k},30)})}}),{threshold:.15});$$('.rv').forEach(e=>io.observe(e));
$$('.card').forEach(c=>c.addEventListener('pointermove',e=>{const b=c.getBoundingClientRect();c.style.setProperty('--x',e.clientX-b.left+'px');c.style.setProperty('--y',e.clientY-b.top+'px')}));
const mods=[['hf','FPS counter','F6'],['hc','Coordinates','F7'],['hk','Keystrokes','F8']],mc=$('#mc'),kd=new Set();let vis=0,pos=[128,64,-342];
if($('#mc')){$('#gui').innerHTML=mods.map(m=>'<label><span>'+m[1]+'<small>'+m[2]+'</small></span><input type=checkbox data-t="'+m[0]+'" checked><i></i></label>').join('');
$$('#gui input').forEach(i=>i.addEventListener('change',()=>$('#'+i.dataset.t).classList.toggle('off',!i.checked)));
new IntersectionObserver(es=>vis=es[0].isIntersecting).observe(mc);
const sync=()=>$$('[data-c]').forEach(k=>k.classList.toggle('dn',kd.has(k.dataset.c)));
addEventListener('keydown',e=>{if(!vis)return;if(e.code==='ShiftRight')mc.classList.toggle('open');if(e.code==='AltLeft'){e.preventDefault();$('#fo').classList.add('on')}kd.add(e.code);sync()});
addEventListener('keyup',e=>{kd.delete(e.code);if(e.code==='AltLeft')$('#fo').classList.remove('on');sync()});
mc.addEventListener('click',e=>{if(!e.target.closest('.pn'))mc.classList.toggle('open')});
setInterval(()=>{if(!vis)return;if(kd.has('KeyW'))pos[2]-=.4;if(kd.has('KeyS'))pos[2]+=.4;if(kd.has('KeyA'))pos[0]-=.4;if(kd.has('KeyD'))pos[0]+=.4;$('#hf').textContent='FPS '+(236+Math.floor(Math.random()*9));$('#hc').textContent='XYZ '+pos[0].toFixed(1)+' / '+pos[1]+' / '+pos[2].toFixed(1)},120);}
let PH=[['Architecture and engineering',25],['Premium GUI',25],['Core HUD and quality of life',35],['BedWars and minigames',35],['Visual customization and accessibility',20],['Private-world lab',25],['Minecraft version support',20],['Bedrock companion',15],['Distribution and publishing',25],['Quality and security',25],['Extensibility and community',20],['Legacy compatibility and in-game HUD',10],['Navigation and orientation',10]];
function draw(d){if(!$('#ph'))return;let v=0,n=0;$('#ph').innerHTML=PH.map((p,i)=>{v+=d[i][0];n+=p[1];const k=d[i][0];return '<div class="ph"><span>'+p[0]+'</span><b>'+k+'/'+p[1]+(d[i][1]?' ('+d[i][1]+' in progress)':'')+'</b><div class="bar"><i style="width:'+(100*k/p[1])+'%"></i></div></div>'}).join('');$('#vd').textContent=v;$('#tt').textContent=n}
if($('#ph')){draw(PH.map(()=>[0,0]));
fetch('https://raw.githubusercontent.com/manit6752025/EMBER-Client/main/ROADMAP.md').then(r=>r.text()).then(t=>{const nm=[],tot=[],d=[];let p=-1;t.split('\n').forEach(l=>{const m=l.match(/^## Phase (\d+)\s+\S\s+(.*?)(?:\s*\(F\d+.*\))?\s*$/);if(m){p=nm.length;nm.push(m[2]);tot.push(0);d.push([0,0])}else if(p>=0){if(/^- \[x\]/i.test(l)){d[p][0]++;tot[p]++}else if(/^- \[~\]/.test(l)){d[p][1]++;tot[p]++}else if(/^- \[ \]/.test(l))tot[p]++}});if(nm.length){PH=nm.map((n,i)=>[n,tot[i]]);draw(d)}}).catch(()=>{})}
fetch('https://api.github.com/repos/manit6752025/EMBER-Client').then(r=>r.json()).then(j=>{if(j.stargazers_count!=null&&$('#stars'))$('#stars').textContent=j.stargazers_count}).catch(()=>{});
fetch('https://api.github.com/repos/manit6752025/EMBER-Client/releases/latest').then(r=>r.status===404?{}:r.ok?r.json():null).then(j=>{const t=j?(j.tag_name||'none yet'):'-';$$('.rel').forEach(e=>e.textContent=t)}).catch(()=>{});
$('.bg')&&$('.bg').addEventListener('click',()=>$('.nav-l').classList.toggle('open'));
if($('#dl'))fetch('https://api.github.com/repos/manit6752025/EMBER-Client/releases/latest').then(r=>r.ok?r.json():null).then(j=>{if(!j||!j.assets||!j.assets.length)return;$('#dl').innerHTML=j.assets.map(a=>'<div class="card dl"><div><b>'+a.name+'</b><br><small>'+(a.size/1048576).toFixed(1)+' MB</small></div><a class="btn p" href="'+a.browser_download_url+'">Download</a></div>').join('');$('#dt').textContent=j.name}).catch(()=>{});
if($('#vn'))fetch('https://raw.githubusercontent.com/manit6752025/EMBER-Client/main/ROADMAP.md').then(r=>r.text()).then(t=>{$('#vn').textContent=(t.match(/^- \[x\]/gim)||[]).length;$('#tn').textContent=(t.match(/^- \[[ x~]\]/gim)||[]).length}).catch(()=>{});
