const $=id=>document.getElementById(id)
const songs=[
 ['clockwork-kingdom','Clockwork Kingdom',120,48,'#f7c865','A pipe calls across the rooftops. Double-course lute and a low reed answer over a lopsided procession of gears. The tune takes a breath before the new hand at bar 13.'],
 ['tiny-armies','Tiny Armies',150,51.2,'#91e599','An octave-hopping bass and clipped FM chords propel a cheeky square-like lead. The reed takes the bridge, then the whole parade tumbles back in. The shop cuts across the 32-bar tune.'],
 ['the-ancient-engine','The Ancient Engine',80,48,'#86cfff','A struck bronze vessel echoes over a low choir. Drums gather in groups of 3 + 3 + 2 eighths. After the reset the horns climb and the harmony slips up a semitone. Mix four layers in the player.'],
 ['frog-tax','Frog Tax',120,48,'#b3ed73','A four-channel 8-bit march. Two pulse voices haggle over a skipping triangle bass and a rattling noise drum. At the reset the second voice gets the last word.'],
 ['lanterns-below','Lanterns Below',100,48,'#ffad82','A softer chip tune in 5/4. A pulse melody winds through plucked harp and bowed strings. Count three steps, then two. A second chip voice joins as the market turns.']
]
const icons=[
 '<path d="M-43 24V-15h8v8h9v-8h8v39m36 0v-39h8v8h9v-8h8v39M-18 0h36M-9 24v-8a9 9 0 0 1 18 0v8M-49 24H49M-13 0v-18L0-35l13 17V0M0-35v-10l12 4L0-38"/><circle r="5" cy="-11"/>',
 '<path d="M-32 22h-9V9h-7V-7h8v-12h18v-9h12v10h-6v10h16V0h-11v9h-14v7h10v7h-17M23 22H10V4h7V-8h8v-9h16v9h8v18h-9v12H23Zm-1-2v-9h10v9M-32-6h4m57 2h4M-58 4h-12m6-10h-14M8-24v-9m8 12 6-7"/>',
 '<ellipse rx="52" ry="16" transform="rotate(-22)"/><ellipse rx="52" ry="16" transform="rotate(22)"/><circle r="32"/><path d="M0-40V-20L13 0 0 20v20M0-20-13 0 0 20M-62 0h25M37 0h25"/><circle r="5" fill="currentColor"/>'
]
icons.push(
 '<path d="M-35 7v-17h6v-12h17v12h24v-12h17v12h6V7h-6v7H18v7h10v7H8v-7H-8v7h-20v-7h10v-7h-11V7Z M-21-16v6m42-6v6M-15 1v5h30V1M-42 14h-6V2h-6m96 12h6V2h6" stroke-width="3"/>',
 '<path d="M-25-18h50L14-28h-28ZM-21-14l7 32h28l7-32M-15 23h30M-7 28H7M0-28v-8M-34-7l-12-5m12 14h-16m18 10-12 6M34-7l12-5M34 2h16M32 12l12 6"/><path d="M0-12 7 3 0 12-7 3Z" fill="currentColor"/>')
function art(i){
 let teeth=Array.from({length:32},(_,j)=>'<path transform="rotate('+j*11.25+')" d="M0-49v'+(j%4?3:7)+'"/>').join('')
 return '<svg aria-hidden="true" viewBox="-130 -52 260 104" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"><g opacity=".43">'+teeth+'<path d="M-124 0h38m172 0h38M-107-4l4 4-4 4-4-4zm214 0 4 4-4 4-4-4z"/></g>'+icons[i]+'</svg>'
}
const layerNames=['vault','march','combat','alarm'],labels=['Vault & melody','March','Combat','Base in danger']
let index=3,playing=false,pos=0,origin=0,token=0,ctx,music,signal,voices=[],scheduled=[],next=24,loading=false
const cache={},pending={},enabled=[true,true,true,true],gains=[]
function init(){
 if(!ctx){
  ctx=new AudioContext({sampleRate:44100});music=ctx.createGain();signal=ctx.createGain()
  music.connect(ctx.destination);signal.connect(ctx.destination);volume()
 }
 ctx.resume()
}
function volume(){if(ctx){music.gain.value=$('vol').value/100;signal.gain.value=$('fx').value/100}}
function receive(id,body){
 let raw=Uint8Array.from(atob(body),c=>c.charCodeAt(0))
 ctx.decodeAudioData(raw.buffer).then(b=>pending[id].ok(b),e=>pending[id].fail(e))
}
function get(id){
 return cache[id]??=new Promise((ok,fail)=>{
  pending[id]={ok,fail};let s=document.createElement('script');s.src='data/'+id+'.js'
  s.onerror=()=>fail(Error(id));document.head.append(s)
 })
}
const cards=songs.map(([file,name,bpm,d,c,note],i)=>{
 let el=document.createElement('article');el.style.setProperty('--c',c)
 let folder='../../assets/audio/music/'
 el.innerHTML='<div class="line"><small>0'+(i+1)+' / '+bpm+' BPM</small><small>'+d+' s</small></div>'+art(i)+'<h3>'+name+'</h3><p>'+note+'</p><div class="actions"><button>▶ Play</button><a href="'+folder+file+'.wav" download>WAV ↓</a></div>'
 el.querySelector('button').onclick=()=>index==i?toggle():start(i,0)
 $(i<3?'cards':'new').append(el)
 return el
})
// Recreate the PCM downloads from the lossless playback data. The gallery
// needs neither the private studio directory nor a second set of stem WAVs.
async function downloadLayer(id){
 init()
 let b=await get(id),bytes=new ArrayBuffer(44+4*b.length),view=new DataView(bytes)
 function tag(offset,s){for(let i=0;i<s.length;i++)view.setUint8(offset+i,s.charCodeAt(i))}
 tag(0,'RIFF');tag(8,'WAVEfmt ');tag(36,'data')
 for(let [offset,value] of [[4,bytes.byteLength-8],[16,16],[24,b.sampleRate],[28,4*b.sampleRate],[40,4*b.length]])view.setUint32(offset,value,true)
 for(let [offset,value] of [[20,1],[22,2],[32,4],[34,16]])view.setUint16(offset,value,true)
 for(let c=0;c<2;c++){
  let x=b.getChannelData(c)
  for(let j=0;j<x.length;j++)view.setInt16(44+4*j+2*c,Math.round(x[j]*32768),true)
 }
 let a=document.createElement('a')
 a.href=URL.createObjectURL(new Blob([bytes],{type:'audio/wav'}))
 a.download=id+'.wav';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),10000)
}
layerNames.forEach((id,i)=>{
 let l=document.createElement('label')
 l.innerHTML='<input type="checkbox" checked>'+labels[i]
 l.firstChild.onchange=e=>{enabled[i]=e.target.checked;if(gains[i])gains[i].gain.setTargetAtTime(enabled[i]?1:0,ctx.currentTime,.055)}
 let button=document.createElement('button')
 button.setAttribute('aria-label','Download '+labels[i]);button.textContent='↓'
 button.onclick=()=>downloadLayer(id).catch(e=>$('msg').textContent=String(e))
 let group=document.createElement('span');group.className='row';group.append(l,button)
 $('stems').append(group)
})
function duration(){return songs[index][3]}
function position(){return playing?Math.max(0,ctx.currentTime-origin):pos}
function stop(){
 token++;pos=position();playing=loading=false
 for(let s of [...voices,...scheduled])s.stop()
 voices=[];scheduled=[];gains.length=0;refresh()
}
function cueAt(b,t){
 let s=ctx.createBufferSource();s.buffer=b;s.connect(signal);s.start(t);scheduled.push(s)
 s.onended=()=>scheduled=scheduled.filter(x=>x!=s)
}
let hit,opening
function schedule(){
 if(!playing||!$('events').checked)return
 while(next<position()+2.5&&($('loop').checked||next<(Math.floor(position()/duration())+1)*duration())){
  if(origin+next>=ctx.currentTime)cueAt(hit,origin+next)
  next+=24
 }
}
async function start(i,offset){
 init();stop();index=i;pos=offset;loading=true;refresh();let key=token
 $('msg').textContent=''
 try{
  let parts=i==2?layerNames:[songs[i][0]]
  let [a,h,...buffers]=await Promise.all(['confirm','reset',...parts].map(get))
  if(key!=token)return
  opening=a;hit=h
  let target=music
  if(i==2){
   target=ctx.createWaveShaper()
   target.curve=Float32Array.from({length:8193},(_,n)=>.87*Math.tanh((n/4096-1)/(.53*.87)))
   target.connect(music)
  }
  let when=ctx.currentTime+.045;origin=when-offset;loading=false;playing=true
  buffers.forEach((b,j)=>{
   let s=ctx.createBufferSource();s.buffer=b;s.loop=$('loop').checked;s.loopEnd=duration()
   let g=ctx.createGain();g.gain.value=i!=2||enabled[j]?1:0;gains.push(g);s.connect(g);g.connect(target)
   s.start(when,offset%duration());voices.push(s)
   if(!j)s.onended=()=>{if(token==key){stop();pos=0;refresh()}}
  })
  if(offset==0&&$('events').checked)cueAt(opening,when)
  next=Math.max(24,Math.ceil(offset/24)*24);schedule();refresh()
 }catch(e){if(token==key){stop();$('msg').textContent='Could not decode audio. Use the WAV links. '+e}}
}
function toggle(){if(playing||loading)stop();else start(index,pos)}
function refresh(){
 let [file,name,bpm,d,c]=songs[index]
 $('now').textContent=name;$('desk').style.setProperty('--c',c)
 $('stems').hidden=index!=2;$('seek').max=d
 $('toggle').textContent=loading?'Loading…':playing?'Ⅱ Pause':'▶ Play'
 cards.forEach((el,i)=>{
  el.classList.toggle('selected',i==index)
  el.querySelector('button').textContent=i==index?$('toggle').textContent:'▶ Play'
 })
 draw()
}
function stamp(x){return Math.floor(x/60)+':'+String(Math.floor(x%60)).padStart(2,'0')}
function draw(){
 let absolute=position(),d=duration(),t=absolute%d,[id,,,__,c]=songs[index],a=waves[id],peak=Math.max(...a)
 let canvas=$('wave'),w=canvas.width=canvas.clientWidth*2,h=canvas.height=152,g=canvas.getContext('2d')
 a.forEach((v,i)=>{let y=65*v/peak;g.fillStyle=i/a.length<t/d?c:'#40535c';g.fillRect(i*w/a.length,76-y,Math.max(2,w/a.length-3),2*y)})
 let lap=absolute-t
 g.fillStyle='#f4c25c';for(let j=24-lap%24;j<=d;j+=24)g.fillRect(w*j/d-3,0,3,h)
 g.fillStyle='#fff';g.fillRect(w*t/d,0,3,h)
 if(!$('seek').matches(':active'))$('seek').value=t
 $('read').textContent=stamp(t)+' / '+stamp(d)
 $('marker').textContent=['12 bars per reset · 2 cycles','15 bars per reset · 32 bars total','8 bars per reset · 2 cycles','12 bars per reset · 4/4','8 bars per reset · 5/4'][index]
}
$('toggle').onclick=toggle;$('again').onclick=()=>start(index,0)
$('jump').onclick=()=>{$('events').checked=true;start(index,21)}
$('seek').onchange=e=>{let t=Math.floor(position()/duration())*duration()+Math.min(+e.target.value,duration()-.01);if(playing||loading)start(index,t);else{pos=t;draw()}}
$('loop').onchange=e=>voices.forEach(s=>s.loop=e.target.checked)
$('events').onchange=()=>{if(playing){scheduled.forEach(s=>s.stop());next=24*(Math.floor(position()/24)+1);schedule()}}
setInterval(()=>{if(playing){draw();schedule()}},65)
window.onresize=draw
refresh()
let sound=null,button=null,timer
function quiet(){clearTimeout(timer);if(sound)sound.pause();if(button)button.classList.remove('on');sound=button=null}
function playFX(src,btn){
 let was=button==btn;quiet();if(was)return
 sound=new Audio(src);button=btn;btn.classList.add('on');sound.volume=$('fx').value/100
 sound.onended=()=>{if($('repeat').checked)timer=setTimeout(()=>sound?.play(),520);else quiet()}
 sound.play().catch(e=>{if(e.name!='AbortError')$('msg').textContent=String(e)})
}
$('silence').onclick=()=>{quiet();stop();pos=0;refresh()}
$('vol').oninput=volume;$('fx').oninput=()=>{volume();if(sound)sound.volume=$('fx').value/100}
function section(side,title,desc,rows,color){
 let box=document.createElement('section');box.className='panel';box.style.setProperty('--c',color)
 box.innerHTML='<small>'+title+'</small><p>'+desc+'</p>'
 for(let [id,label,count=1] of rows){
  let el=document.createElement('div');el.className='cue';el.innerHTML='<span>'+label+'</span><div class="row"></div>'
  for(let j=1;j<=count;j++){
   let url=id=='clunk'?'../../assets/market-clunk.wav':'../../assets/audio/sfx/'+id+(j==1?'':'-'+j)+'.wav'
   let btn=document.createElement('button');btn.textContent=count==1?'▶ Play':'▶ '+j
   btn.setAttribute('aria-label',label+' take '+j);btn.onclick=()=>playFX(url,btn);el.lastChild.append(btn)
   let a=document.createElement('a');a.href=url;a.download='';a.title='Save '+label+' '+j;a.textContent='↓';el.lastChild.append(a)
  }
  box.append(el)
 }
 $(side).append(box)
}
section('left','01 / The market clock','Compare the standalone latch and brass rebound with the full reset including coins and four cards.',[['confirm','Confirm opening hand'],['reset','Cycle reset · 24 s'],['clunk','Market clunk · new'],['refill','Four-card refill · isolated'],['wave','Reset + chest wave · 72 s']],'#f7c865')
section('left','02 / Orders & cards','A rising whistle sends troops out. A low latch calls for Hold.',[['place','Place card'],['gold','Insufficient gold'],['full','Purchase slot full'],['road','Select road'],['hold','Hold'],['equip','Equip sword']],'#86cfff')
section('right','03 / Trade & treasure','The slot closes 480 ms after purchase. One chest signal covers all new sites. Capture pays two coins after 12 seconds of accumulated progress.',[['purchase','Market purchase'],['slot','Slot arrival'],['delivery','Purchase → arrival'],['chest','Chest arrival'],['capture','Chest captured']],'#92e4a0')
section('right','04 / On the field','Three performances of each sound. Try them against the music. Repeat leaves a short gap between takes.',[['bird','Bird chirp',3],['frog','Frog hop',3],['fish','Fish flop',3],['golem','Golem footstep',3],['cannon','Cannon shot',3]],'#ff9b85')
