const root=document.documentElement
const colors=[['Latar','group'],['Kartu','paper'],['Teks','ink'],['Sekunder','secondary'],['Aksen','accent'],['Langkah','green'],['Kalori','orange'],['Tenggat','red']]
const sample=(title,content)=>'<section class="sample"><h3 class="caption">'+title+'</h3>'+content+'</section>'
const groupButtons=(items,kind='seg')=>'<div class="'+kind+'">'+items.map((n,i)=>btn('select',n,(kind==='seg'?'':'chip ')+(i?'':'on'))).join('')+'</div>'
const demoRows=[['Kirim revisi desain','Hari ini 10:00'],['Belanja mingguan','Hari ini 17:00'],['Yoga pagi','Besok 07:00']]
const rows=()=>demoRows.map(([n,time],i)=>'<div class="taskrow">'+checkbox(false,i,n)+'<div class="tasktext between"><span class="name od-truncate">'+n+'</span><span class="deadline '+(i<2?'red':'dim')+'">'+time+'</span></div></div>').join('')
const taskExample=(active=false,empty=false)=>`<div class="card taskbox"><div class="bar"><h2>Tugas</h2><span class="link">Lihat semua</span></div>
 ${empty?'<p class="empty">Tidak ada tugas 🎉</p>':rows()}
 <div class="quick"><input aria-label="Judul tugas contoh" placeholder="Tambah tugas…" value="${active?'Baca buku':''}">${btn('add','<span class="addcircle">'+icon('plus')+'</span>','round','Tambah tugas')}</div>
 <div class="expand" ${active?'':'hidden'}>${groupButtons(['Hari ini','Besok','Pilih'],'row chips')}<div class="between">${btn('cancel','Batal','link')}${btn('add','Kirim','primary')}</div></div></div>`
const keys='<div id="keys" aria-hidden="true">'+['qwertyuiop','asdfghjkl','zxcvbnm'].map(s=>'<div class="keyrow">'+[...s].map(c=>'<span>'+c+'</span>').join('')+'</div>').join('')+'<div class="keyrow"><span class="space">spasi</span></div></div>'
const metricDemo=(n,total,title,unit,walk)=>'<div class="card metric '+(walk?'walk':'')+'"><h3>'+icon(walk?'steps':'flame')+title+icon('right','tiny')+'</h3>'+ring(n,total,unit,walk?'var(--green)':'var(--orange)')+'<small>dari '+num(total)+(walk?' langkah':' kkal')+'</small></div>'
function swatches(){
 const vars=getComputedStyle(root)
 $('#colors').innerHTML=colors.map(([label,k])=>'<div class="swatch"><i style="background:var(--'+k+')"></i><div class="od-field"><strong>'+label+'</strong><small>'+vars.getPropertyValue('--'+k).trim().replace(/^white$/,'#ffffff')+'</small></div></div>').join('')
}
$('#switchMode').innerHTML=groupButtons(['Terang','Gelap'])
$('#examples').innerHTML=
sample('Judul, pencarian & filter','<div class="bar"><h1>Jurnal</h1>'+ib('focusSearch','edit','Cari catatan')+'</div><div class="search">'+icon('search')+'<input type="search" aria-label="Cari catatan" placeholder="Cari catatan"></div>'+groupButtons(['Semua','Pribadi','Ide','Kerja'],'od-rail chips')+groupButtons(['Hari ini','Mendatang','Selesai']))+
sample('Kartu & ring progres','<div class="metrics">'+metricDemo(1450,2000,'Kalori','kkal',false)+metricDemo(6820,10000,'Langkah','5,1 km',true)+'</div><div class="card pad between"><span class="badge red">Tinggi</span><span class="badge blue">Sedang</span><span class="badge good">Rendah</span></div>')+
sample('Kartu peta','<div class="map">'+mapArt()+'</div>')+
sample('Daftar & kontrol','<div class="card"><label class="field">Pagi<input type="time" value="07:30"></label><div class="between line">Set<div class="stepper">'+ib('less','minus','Kurangi set')+'<b>3</b>'+ib('more','plus','Tambah set')+'</div></div><div class="between line">Repetisi<div class="stepper">'+ib('less','minus','Kurangi repetisi')+'<b>10</b>'+ib('more','plus','Tambah repetisi')+'</div></div>'+btn('toggle','<span>Lacak rute</span><span class="switch on"></span>','line between wide')+'</div>')+
sample('Lembar bawah','<div class="sheetDemo"><div id="sheet"><div class="bar"><h2>Detail tugas</h2>'+ib('collapse','close','Tutup')+'</div><div class="card"><div class="line between">Prioritas<span class="badge red">Tinggi</span></div><div class="line between">Pengingat<small>15 menit sebelum</small></div></div></div>'+btn('reopen','Buka detail','primary wide')+'</div>')+
sample('Pintasan & navigasi','<div class="od-rail shortcuts">'+['YouTube','WhatsApp','Telegram','Spotify','Maps'].map(n=>'<div class="launch col" style="align-items:center">'+logo(n)+n+'</div>').join('')+'</div><nav id="tabs" class="blur">'+tabbar('Home')+'</nav>')
$('[data-a=reopen]').hidden=true
$('#states').innerHTML=sample('Normal',taskExample())+sample('Input aktif',taskExample(true)+keys)+sample('Kosong',taskExample(false,true))
swatches()
document.addEventListener('click',e=>{
 const b=e.target.closest('button');if(!b)return
 const [a,k]=b.dataset.a.split(':')
 if(a==='select'){
 Array.from(b.parentElement.children).forEach(c=>c.classList.toggle('on',c===b))
 if(b.closest('#switchMode')){root.dataset.mode=b.textContent==='Gelap'?'dark':'light';swatches()}
 }
 if(a==='focusSearch')$('.search input').focus()
 if(a==='tab')$('#tabs').innerHTML=tabbar(k)
 if(['more','less'].includes(a)){let n=b.parentElement.querySelector('b');n.textContent=Math.max(1,+n.textContent+(a==='more'?1:-1))}
 if(a==='toggle'){const sw=b.querySelector('.switch');sw.classList.toggle('on');b.setAttribute('aria-pressed',sw.classList.contains('on'))}
 if(a==='collapse'||a==='reopen'){$('#sheet').hidden=a==='collapse';$('[data-a=reopen]').hidden=a==='reopen'}
 if(a==='tick'){let on=b.classList.toggle('checked');b.querySelector('.check').innerHTML=on?icon('check','tiny'):''}
 if(a==='add'||a==='cancel'){
 let box=b.closest('.taskbox'),input=box.querySelector('input'),expand=box.querySelector('.expand')
 if(a==='add'&&input.value.trim()){
 const r=document.createElement('div');r.className='taskrow';r.innerHTML=checkbox(false,99,input.value)+'<span class="tasktext"><span class="name od-truncate">'+esc(input.value)+'</span><small>'+expand.querySelector('.on').textContent+'</small></span>';box.querySelector('.empty')?.remove();box.querySelector('.quick').before(r)
 }else if(a==='add'){input.focus();expand.hidden=false;return}
 input.value='';expand.hidden=true
 }
})
document.addEventListener('focusin',e=>{if(e.target.closest('.quick'))e.target.closest('.taskbox').querySelector('.expand').hidden=false})
