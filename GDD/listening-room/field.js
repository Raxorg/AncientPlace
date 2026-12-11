// A fixed performance makes A/B comparisons repeatable. Cue times use the
// Web Audio music clock. Only the meter and activity text use browser timers.
let fieldData,finishBank,fieldToken=0,fieldSources=[],fieldTimer
function loadField(raw){
 const bank={}
 for(let [id,data] of Object.entries(raw)){
  bank[id]=ctx.decodeAudioData(Uint8Array.from(atob(data),c=>c.charCodeAt(0)).buffer)
 }
 finishBank(bank)
}
function fieldBank(){
 return fieldData??=new Promise((resolve,reject)=>{
  finishBank=resolve
  let s=document.createElement('script')
  s.src='data/field.js';s.onerror=()=>reject(Error('Missing field audio'))
  document.head.append(s)
 })
}
function cancelField(){
 fieldToken++
 clearInterval(fieldTimer)
 for(let s of fieldSources)s.stop()
 fieldSources=[]
 for(let el of document.querySelectorAll('[data-mix]'))el.classList.remove('active')
 $('meter').value=0;$('counter').textContent='4 positional voices maximum'
 $('activity').textContent='Simulated encounters using the actual audio takes. No game session required.'
}
const oldCues={bird:[.22,3],frog:[.24,3],fish:[.24,3],golem:[.28,3],cannon:[.4,3]}
function performanceFor(level){
 let events=[],takes={}
 function add(time,id,x){
  let spec=passTwo.find(r=>r.id===id)
  let [gain,count]=spec?[spec.gain,spec.count]:oldCues[id]
  let j=takes[id]||0;takes[id]=(j+1)%count
  events.push({time,id,take:id+(j?'-'+(j+1):''),x,gain:gain*(1-Math.abs(x)*.64)**2,
   category:spec?.priority||(id==='cannon'?'feature':'background')})
 }
 for(let row of [[.08,'bird',-.38],[.56,'horse',-.53],[1.66,'mine',.24],[2.38,'horse',-.19],[3.84,'frog',.33],[4.67,'mine',.24],[5.39,'horse',.16],[6.28,'stag',-.42],[7.47,'mine',.24],[8.36,'bird',-.14],[9.07,'horse',.53],[10.41,'mine',.24],[11.09,'frog',.48]])add(...row)
 if(level>=1)for(let i=0;i<5;i++){
  let a=.27+2.29*i
  add(a,'tower',.45);add(a+.238,'projectile',.18);add(a+.62,'melee',-.19)
  add(a+1.05,'spider',-.53);add(a+1.37,'heavy',-.14);add(a+1.76,i%2?'vanish':'melee',.13)
 }
 if(level==2){
  for(let j=0;j<11;j++){
   let a=.17+j*1.015
   add(a,'sentinel',-.38);add(a+.209,'projectile',-.12);add(a+.348,'melee',.25)
   add(a+.51,'heavy',-.15);add(a+.61,'vanish',-.17);add(a+.89,'melee',.14)
   add(a+.04,j%2?'fish':'golem',.38)
  }
  for(let t of [.88,2.73,5.38,8.01,10.22]){add(t,'cannon',-.34);add(t+.29,'wall',.12)}
  for(let t of [.16,4.09,7.88]){add(t,'dragon-wing',.38);add(t+1.19,'airship',-.51);add(t+1.59,'vent',-.34);add(t+2.13,'heal',.31)}
 }
 return events.sort((a,b)=>a.time-b.time)
}
// Decide which voices survive before scheduling any audio. Times here are
// relative to the scene so the same plan is inspectable without a browser.
function planField(events){
 let live=[],heard=[]
 for(let e of events){
  let t=e.time
  live=live.filter(v=>v.end>t)
  let detail=live.find(v=>v.category==='detail')
  if(e.category==='detail'&&detail){
   if(e.id!=='vanish'||detail.id==='vanish')continue
   detail.end=t;live=live.filter(v=>v!==detail)
  }
  if(live.length>=(e.category==='feature'?4:3)){
   if(e.category!=='feature')continue
   let victim=live.filter(v=>v.category!=='feature').sort((a,b)=>a.gain-b.gain)[0]
   if(!victim)continue
   victim.end=t;live=live.filter(v=>v!==victim)
  }
  e.end=Math.min(12,t+e.buffer.duration);live.push(e);heard.push(e)
 }
 return heard
}
async function runField(btn){
 quiet();stop();init()
 let request=fieldToken,level=Number(btn.dataset.mix),events=performanceFor(level)
 $('activity').textContent='Preparing '+btn.textContent+'…'
 try{
  let bank=await fieldBank()
  await Promise.all(events.map(async e=>{e.buffer=await bank[e.take];if(!e.buffer)throw Error(e.take)}))
  if(request!=fieldToken)return
  $('events').checked=true
  let expected=token+1
  await start(index,21)
  if(!playing||expected!==token)return
  btn.classList.add('active')
  let heard=planField(events),t0=origin+21
  for(let e of heard){
   let t=t0+e.time
   let s=ctx.createBufferSource(),p=ctx.createStereoPanner(),g=ctx.createGain()
   s.buffer=e.buffer;p.pan.value=e.x
   g.gain.setValueAtTime(e.gain,t)
   g.gain.setValueAtTime(e.gain,Math.max(t,t0+e.end-.013))
   g.gain.linearRampToValueAtTime(0,t0+e.end)
   s.connect(p);p.connect(g);g.connect(signal);s.start(t);s.stop(t0+e.end)
   fieldSources.push(s)
  }
  let last=''
  fieldTimer=setInterval(()=>{
   let now=ctx.currentTime-t0
   if(now>=12){
    stop();pos=21;refresh();$('meter').value=12
    $('activity').textContent=btn.textContent+' complete · '+heard.length+' of '+events.length+' field sounds played. Replay or compare another density.'
    return
   }
   $('meter').value=Math.max(0,now)
   let active=heard.filter(e=>e.time<=now&&e.end>now)
   $('counter').textContent=active.length+' / 4 voices  ·  '+Math.max(0,now).toFixed(1)+' s'
   let note=now>=3&&now<3.75?'Market reset · income and four cards':now<3?'Approaching the market reset':btn.textContent+' · '+heard.length+' of '+events.length+' sounds selected'
   if(note!=last){$('activity').textContent=note;last=note}
  },65)
 }catch(e){$('msg').textContent=String(e);stop()}
}
for(let btn of document.querySelectorAll('[data-mix]'))btn.onclick=()=>runField(btn)
$('stopMix').onclick=$('silence').onclick
