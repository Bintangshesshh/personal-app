const weekdays=['Sen','Sel','Rab','Kam','Jum','Sab','Min']
const samples=[5320,8430,4320,7150,9460,7680,6820]
const counts=weekdays.map((d,i)=>samples[(i-week+6+7)%7])
const dayDate=i=>date(i-week-(i>week?7:0))
const dist=i=>(counts[i]*.00075).toFixed(1).replace('.',',')+' km'
const toggle=(a,title,state,desc='')=>btn(a,'<span class="od-field fill"><span>'+title+'</span><small>'+(desc||(state?'Aktif':'Nonaktif'))+'</small></span><span class="switch '+(state?'on':'')+'"></span>','between line wide',title+(state?' aktif':' nonaktif'))
function fitness(){
 return '<div class="page"><h1>Fitness</h1>'+seg('fit',['Aktivitas','Nutrisi','Workout'],fit)+(fit==='Aktivitas'?activity():fit==='Nutrisi'?nutrition():workouts())+'</div>'
}
function activity(){
 const sync=data.permissions[1],loc=data.permissions[0],track=loc&&data.tracking
 return `<div class="card summary">${ring(6820,data.steps,'langkah','var(--green)')}<div class="od-field"><h3>Hari ini</h3><h2>5,1 km</h2><small>Target ${num(data.steps)} langkah</small></div></div>
 <div class="card pad col"><h3>Langkah 7 hari terakhir</h3><div class="chart">${Array.from({length:7},(_,j)=>{
 const i=(week+1+j)%7
 return btn('bar:'+i,'<b>'+num(counts[i])+'</b><i style="height:'+Math.round(counts[i]/100)+'px"></i><span>'+weekdays[i]+'</span>',week===i?'today':'',short(dayDate(i))+', '+num(counts[i])+' langkah')
 }).join('')}</div></div>
 <section class="card pad col" id="route"><div class="between"><h2>Rute</h2><small>${short(dayDate(day))}</small></div>
 <div class="days">${weekdays.map((d,i)=>btn('day:'+i,d,i===day?'on':'')).join('')}</div>
 <div class="map routeMap">${mapArt(day)}</div>
 <div class="between"><span class="od-field"><b>${[3,4,2,4,5,3,4][day]} tempat</b><small>Dikunjungi</small></span><span class="od-field"><b>${dist(day)}</b><small>Jarak</small></span></div>
 ${toggle('track','Lacak rute',track,loc?(track?'Aktif':'Nonaktif'):'Nonaktif · Izin lokasi diperlukan')}</section>
 <div class="card pad col"><h3>Sumber data</h3><p>Mi Fitness via Health Connect</p><small class="${sync?'good':'red'}">${sync?'Tersinkron · 09.40':'Data baru belum masuk. Angka terakhir masih ditampilkan.'}</small>${btn('settings','Kelola izin','link left')}</div>`
}
const meals=['Pagi','Siang','Sore']
function nutrition(){
 return `<div class="card summary">${ring(kcal(),data.cal,'kkal')}<div><h3>Kalori hari ini</h3><h2>${num(kcal())} kkal</h2><small>dari ${num(data.cal)} kkal</small></div></div>`+
 data.meals.map((m,i)=>`<section class="card meal"><div class="bar"><h2>${meals[i]}</h2><input aria-label="Jam makan ${meals[i]}" type="time" data-meal="${i}" value="${m.time}"></div>
 ${m.skip?'<p class="line row good">'+icon('check')+'Tidak makan</p>':m.items.map((f,j)=>btn('food:'+i+':'+j,'<span class="fill">'+esc(f[0])+'</span><span class="dim od-nowrap">'+(f[1]===''?'Tanpa kalori tercatat':num(f[1])+' kkal')+'</span>','wide between line')).join('')||'<p class="row line dim">Belum ada makanan</p>'}
 <div class="between line">${btn('food:'+i,icon('plus','tiny')+'Tambah makanan','link')}${btn('skip:'+i,(m.skip?icon('check','tiny'):'')+'Tidak makan','chip '+(m.skip?'on':''))}</div></section>`).join('')
}
document.addEventListener('change',e=>{if(e.target.dataset.meal!==undefined){const m=data.meals[e.target.dataset.meal];if(e.target.value){m.time=e.target.value;save()}else e.target.value=m.time}})
function food(x){
 const [i,j]=x.split(':'),f=data.meals[i].items[j]||[]
 sheet(meals[i],'<div class="card">'+field('Makanan *','food',f[0])+field('Kalori (kkal)','energy',f[1],'number','min="0" placeholder="Opsional"')+'</div>'+(j!==undefined?btn('rmfood:'+x,'Hapus makanan','red'):'')+(data.meals[i].skip?'<small>Menambahkan makanan akan menonaktifkan pilihan “Tidak makan”.</small>':''),'saveFood:'+x)
}
function workouts(){
 return btn('newSession',icon('plus')+'Sesi baru','primary')+'<h2>Riwayat sesi</h2>'+data.workouts.map(w=>`<div class="card meal"><div class="bar"><h3>${short(w.date)}</h3><small>${w.time}</small></div>${w.moves.map(m=>'<div class="line between"><span class="fill">'+esc(m.name)+'</span><small>'+m.sets+' × '+m.reps+' repetisi'+(m.kg?' · '+esc(m.kg)+' kg':'')+'</small></div>').join('')}</div>`).join('')
}
let moves=[]
function stepper(i,k,label,n){
 return '<div class="line between">'+label+'<div class="stepper">'+ib('step:'+i+':'+k+':-1','minus','Kurangi '+label)+'<b id="'+k+i+'">'+n+'</b>'+ib('step:'+i+':'+k+':1','plus','Tambah '+label)+'</div></div>'
}
function addMove(){
 let i=moves.length;moves.push({sets:3,reps:10})
 $('#moves').insertAdjacentHTML('beforeend','<div class="card">'+field('Gerakan '+(i+1)+' *','move'+i,'','text','placeholder="Nama gerakan"')+stepper(i,'sets','Set',3)+stepper(i,'reps','Repetisi',10)+field('Beban (kg)','kg'+i,'','number','placeholder="Opsional" min="0"')+'</div>')
 if(i)$('#move'+i).focus()
}
function fitnessAction(a,x){
 const [i,j,d]=x.split(':'),m=data.meals[i]
 switch(a){
 case 'route':case 'fit':fit=a==='route'?'Aktivitas':x;day=week;go('Fitness');if(a==='route')$('#view').scrollTop=$('#route').offsetTop-16;break
 case 'bar':case 'day':day=+x;render($('#view').scrollTop);if(a==='bar')toast(short(dayDate(day))+' · '+num(counts[day])+' langkah');break
 case 'track':if(!data.permissions[0])return toast('Aktifkan lokasi di Pengaturan.');data.tracking=!data.tracking;refresh();break
 case 'skip':m.skip=!m.skip;refresh();break
 case 'food':food(x);break
 case 'rmfood':sheet('Hapus makanan?',esc(m.items[j][0]),'deleteFood:'+x,'Hapus');break
 case 'deleteFood':m.items.splice(+j,1);closeSheet();refresh();break
 case 'saveFood':{
 if(!val('food')||!$('#energy').validity.valid)return error('Isi nama dan gunakan angka kalori yang valid.')
 const entry=[val('food'),val('energy')];if(j===undefined)m.items.push(entry);else m.items[j]=entry
 m.skip=false;closeSheet();refresh();toast('Makanan disimpan');break}
 case 'newSession':moves=[];sheet('Sesi baru','<div class="card">'+field('Tanggal *','sessionDate',today,'date')+field('Jam *','sessionTime','09:00','time')+'</div><div class="col" id="moves"></div>'+btn('addMove',icon('plus')+'Tambah gerakan','link'),'finish','Selesai');addMove();break
 case 'addMove':addMove();break
 case 'step':moves[i][j]=Math.max(1,moves[i][j]+Number(d));$('#'+j+i).textContent=moves[i][j];break
 case 'finish':{
 const entries=moves.map((m,i)=>({...m,name:val('move'+i),kg:val('kg'+i)}))
 if(!val('sessionDate')||!val('sessionTime')||entries.some(m=>!m.name||+m.kg<0))return error('Lengkapi tanggal, jam, dan setiap nama gerakan. Beban minimal 0 kg.')
 data.workouts.push({date:val('sessionDate'),time:val('sessionTime'),moves:entries});data.workouts.sort((a,b)=>(b.date+b.time).localeCompare(a.date+a.time));closeSheet();refresh();toast('Sesi disimpan');break}
 }
}
