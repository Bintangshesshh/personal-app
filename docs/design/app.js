const date=(delta=0)=>{const d=new Date();d.setDate(d.getDate()+delta);return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-')}
const today=date(),week=(new Date().getDay()+6)%7
const short=d=>d===today?'Hari ini':d===date(1)?'Besok':d===date(-1)?'Kemarin':new Date(d+'T12:00').toLocaleDateString('id-ID',{day:'numeric',month:'short'})
const seed={theme:'Terang',name:'Alya',steps:10000,cal:2000,apps:['YouTube','WhatsApp','Telegram','Spotify','Maps','Game'],tasks:[
 {id:1,title:'Kirim revisi desain',date:today,time:'10:00',priority:'Tinggi',category:'Kerja',note:'Kirim berkas final ke tim kreatif.'},
 {id:2,title:'Belanja mingguan',date:today,time:'17:00',priority:'Sedang',category:'Pribadi',repeat:'Mingguan'},
 {id:3,title:'Yoga pagi',date:date(1),time:'07:00',priority:'Rendah',category:'Pribadi'},
 {id:4,title:'Baca buku 15 menit',date:today,time:'08:00',priority:'Rendah',category:'Pribadi',done:true}],
 meals:[{time:'07:30',items:[['Bubur ayam',360],['Pisang',90]]},{time:'12:15',items:[['Nasi, ayam bakar, dan lalapan',620],['Jus alpukat',220],['Yoghurt',160]]},{time:'18:30',items:[]}],
 notes:[{id:11,title:'Ide untuk akhir pekan',body:'Jalan pagi ke taman, lalu mampir ke toko buku. Cari buku tentang desain dan arsitektur.',date:today,tag:'Ide',pin:true},{id:12,title:'Hal kecil yang aku syukuri',body:'Pagi ini udara sejuk. Sempat sarapan bareng keluarga sebelum mulai beraktivitas.',date:today,tag:'Mood'},{id:13,title:'Rapat tim desain',body:'Prioritaskan alur utama dan rapikan ikon navigasi.',date:date(-1),tag:'Kerja'},{id:14,title:'Daftar bacaan',body:'Selesaikan dua bab sebelum akhir minggu.',date:date(-3),tag:'Pribadi'}],
 moods:{},workouts:[{date:date(-1),time:'17:00',moves:[{name:'Squat',sets:3,reps:12,kg:''},{name:'Push-up',sets:2,reps:8,kg:''}]}],permissions:[true,true,true],battery:[true,false,false,false],tracking:true}
let data=seed
try{data=JSON.parse(localStorage.getItem('personal-v1'))||seed}catch{}
let view='Home',fit='Aktivitas',day=week,group='Hari ini',cat='Semua',prio='Semua',tag='Semua',query='',editing=false,scrolls={},quickDate=today,draftText='',toastTimer,previousFocus
const save=()=>{try{localStorage.setItem('personal-v1',JSON.stringify(data))}catch{}}
const media=matchMedia('(prefers-color-scheme:dark)')
function theme(){document.documentElement.dataset.mode=data.theme==='Gelap'||data.theme==='Otomatis'&&media.matches?'dark':'light'}
media.addEventListener?.('change',theme)
const kcal=()=>data.meals.reduce((t,m)=>t+(m.skip?0:m.items.reduce((s,f)=>s+Number(f[1]),0)),0)
const ordered=()=>data.tasks.slice().sort((a,b)=>(a.date+a.time).localeCompare(b.date+b.time))
function taskRow(t,mini=false){
 const due=t.date<=today&&!t.done,late=t.date<today&&!t.done
 return `<div class="taskrow">${checkbox(t.done,t.id,t.title)}${btn(mini?'all:'+t.id:'detail:'+t.id,mini?`<span class="name od-truncate">${esc(t.title)}</span><span class="deadline ${due?'red':'dim'}">${late?'Terlambat':short(t.date)}${t.date<=date(1)&&!late?' '+t.time:''}</span>`:`<span class="fill od-field"><span class="name od-clamp-2">${esc(t.title)}</span><small class="${due?'red':''}">${late?'Terlambat · ':''}${short(t.date)} · ${t.time} ${t.repeat&&t.repeat!=='Tidak' ?icon('repeat','tiny'):''}</small></span>${badge(t.priority)}`,'tasktext',t.title)}</div>`
}
function homeCard(items=ordered().filter(t=>!t.done).slice(0,3)){
 return `<section class="card taskbox"><div class="bar">${btn('all','<h2>Tugas</h2>')}${btn('all','Lihat semua','link')}</div>
 ${items.length?items.map(t=>taskRow(t,true)).join(''):'<div class="empty">Tidak ada tugas 🎉</div>'}
 <div class="quick"><input id="quick" aria-label="Tambah tugas" placeholder="Tambah tugas…" maxlength="150" value="${esc(draftText)}">${btn('quick','<span class="addcircle">'+icon('plus')+'</span>','round','Tambah tugas')}</div>
 <div class="expand" hidden><div id="dates" class="row"></div><div id="qdate" hidden><label class="line between">Tanggal<input type="date" id="pickDate" value="${quickDate}" min="${today}"></label></div><div class="between">${btn('cancelQuick','Batal','link')}${btn('send','Kirim','primary')}</div></div></section>`
}
function metric(walk){
 const title=walk?'Langkah':'Kalori',target=walk?data.steps:data.cal
 return btn(walk?'fit:Aktivitas':'fit:Nutrisi','<h3>'+icon(walk?'steps':'flame')+title+icon('right','tiny')+'</h3>'+ring(walk?6820:kcal(),target,walk?'5,1 km':'kkal',walk?'var(--green)':'var(--orange)')+'<small>dari '+num(target)+(walk?' langkah':' kkal')+'</small>','card metric '+(walk?'walk':''))
}
function home(){return `<div class="page home">${btn('route',mapArt(),'map','Buka rute Menteng di Fitness')}<div class="od-rail shortcuts">${data.apps.map(n=>launch(n)).join('')}${launch('Tambah','appsAdd')}</div><div class="metrics">${metric(false)}${metric(true)}</div>${homeCard()}</div>`}
function render(pos=0){
 theme()
 const active=['Chat','Apps','Pengaturan'].includes(view)?'You':view==='Editor'?'Jurnal':view
 $('#tabs').innerHTML=tabbar(active);$('#tabs').hidden=view==='Editor'
 $('#dock').hidden=true
 $('#view').innerHTML=view==='Home'?home():view==='Jurnal'?journal():view==='Task'?tasks():view==='Fitness'?fitness():view==='Editor'?editor():personal()
 $('#view').scrollTop=pos
}
function go(v,back=false){scrolls[view]=$('#view').scrollTop;view=v;render(back?scrolls[v]||0:0)}
function refresh(){save();render($('#view').scrollTop)}
function toast(msg){const t=$('#toast');t.textContent=msg;t.hidden=false;clearTimeout(toastTimer);toastTimer=setTimeout(()=>t.hidden=true,2300)}
render()
