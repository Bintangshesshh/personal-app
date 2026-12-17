const allApps=['YouTube','WhatsApp','Telegram','Spotify','Maps','Game','Chrome','Gmail']
const contacts=[['Dina Putri','WhatsApp'],['Raka Pratama','Telegram'],['Nadia Utami','WhatsApp'],['Adi Wijaya','Telegram']]
const permissionNames=['Lokasi','Health Connect','Notifikasi']
const checklist=['Aktifkan Autostart','Pilih Tanpa batasan (No restrictions)','Kunci aplikasi di Recents','Atur izin lokasi ke “Selalu”']
const initials=n=>esc(n.trim().split(/\s+/).slice(0,2).map(w=>w[0]).join('').toUpperCase())
const backTitle=(v,extra='')=>'<div class="bar">'+btn('return',icon('back')+'You','link')+extra+'</div><h1>'+v+'</h1>'
const menuItem=(k,title,sub,act)=>btn(act,'<span class="tileIcon">'+icon(k)+'</span><span class="od-field fill"><b>'+title+'</b><small>'+sub+'</small></span>'+icon('right','tiny'),'line wide left')
function profile(){
 return '<div class="card pad row profile"><span class="avatar">'+initials(data.name)+'</span><div class="od-field fill"><h2 class="od-truncate">'+esc(data.name)+'</h2><small>'+num(data.steps)+' langkah · '+num(data.cal)+' kkal</small></div></div>'
}
function personal(){
 if(view==='Chat')return `<div class="page">${backTitle(view)}<div class="chatapps">${launch('WhatsApp')}${launch('Telegram')}</div>
 <h2>Kontak favorit</h2><section class="card menu">${contacts.map(([name,service],i)=>btn('contact:'+i,'<span class="avatar">'+initials(name)+'</span><span class="od-field fill"><strong>'+name+'</strong><small>'+service+'</small></span>'+icon('right','tiny'),'line wide left')).join('')}</section><small>Hanya pintasan, isi chat tidak dibaca.</small></div>`
 if(view==='Apps')return `<div class="page">${backTitle(view,btn('editApps',editing?'Selesai':'Edit','link'))}
 <div class="appgrid">${data.apps.map((n,i)=>launch(n,editing?'reorder:'+i:'launch:'+n)).join('')}${launch('Tambah','appsAdd')}</div>
 ${editing?'<h3 class="caption">Urutan di Home</h3><div class="card">'+data.apps.map((n,i)=>'<div class="row line chooser"><span class="fill">'+n+'</span>'+(i?ib('moveUp:'+i,'up','Naikkan '+n):'')+(i<data.apps.length-1?ib('moveDown:'+i,'down','Turunkan '+n):'')+ib('removeApp:'+i,'minus','Hapus '+n,'red')+'</div>').join('')+'</div>':''}</div>`
 if(view==='Pengaturan')return settings()
 return `<div class="page"><h1>You</h1>${profile()}<div class="card menu">
 ${menuItem('chat','Chat','WhatsApp, Telegram, dan kontak favorit','sub:Chat')}
 ${menuItem('apps','Apps','Atur pintasan di Home','sub:Apps')}
 ${menuItem('settings','Pengaturan','Profil, tema, izin, dan cadangan','sub:Pengaturan')}</div></div>`
}
function settings(){return `<div class="page">${backTitle(view)}<section class="card menu">${menuItem('You','Profil & target',esc(data.name)+' · '+num(data.steps)+' langkah','profile')}</section>
 <h3 class="caption">Tema</h3>${seg('theme',['Terang','Gelap','Otomatis'],data.theme)}
 <h3 class="caption">Izin perangkat · simulasi</h3><div class="card">${permissionNames.map((v,i)=>toggle('perm:'+i,v,data.permissions[i])).join('')}</div>
 <h2>Optimasi baterai Xiaomi</h2><small>Tandai langkah yang sudah dilakukan di pengaturan ponsel. Nama menu dapat berbeda menurut versi sistem.</small>
 <div class="card">${checklist.map((v,i)=>btn('battery:'+i,'<span class="check od-fixed">'+(data.battery[i]?icon('check','tiny'):'')+'</span><span>'+v+'</span>','line wide left '+(data.battery[i]?'checked':''))).join('')}</div>
 <h3 class="caption">Cadangan lokal</h3><div class="card">${btn('backup','Buat cadangan','line wide blue left')}${btn('restore','Pulihkan cadangan','line wide blue left')}</div><small id="backupTime">${backupLabel()}</small></div>`}
function backupLabel(){try{let copy=JSON.parse(localStorage.getItem('personal-backup'));return copy?'Terakhir disimpan '+copy.when:'Belum ada cadangan di peramban ini.'}catch{return 'Penyimpanan lokal tidak tersedia.'}}
function appsAdd(){
 const available=allApps.filter(n=>!data.apps.includes(n))
 sheet('Tambah pintasan','<small>Daftar aplikasi terpasang · simulasi</small><div class="card">'+(available.map(n=>btn('install:'+n,logo(n)+'<span class="fill">'+n+'</span>'+icon('plus'),'line wide chooser')).join('')||'<p class="empty">Semua aplikasi sudah ditambahkan.</p>')+'</div>')
}
function youAction(a,x){
 const i=+x
 switch(a){
 case 'sub':go(x);break
 case 'return':editing=false;go('You',true);break
 case 'settings':go('Pengaturan');break
 case 'launch':sheet(x,'<div class="card pad row">'+logo(x)+'<div class="od-field"><b>'+x+'</b><small>Simulasi pintasan aplikasi Android</small></div></div>','close','Kembali');break
 case 'contact':{
 const [n,s]=contacts[i]
 sheet('Buka chat','<div class="card pad row">'+logo(s)+'<div class="od-field"><b>'+n+'</b><small>'+s+' · Simulasi pintasan</small></div></div><small>Hanya pintasan, isi chat tidak dibaca.</small>','close','Kembali');break}
 case 'editApps':editing=!editing;render();break
 case 'appsAdd':appsAdd();break
 case 'install':data.apps.push(x);closeSheet();refresh();if(view==='Home')$('.shortcuts').scrollLeft=999;toast('Pintasan ditambahkan');break
 case 'reorder':sheet(data.apps[i],(i?btn('moveUp:'+i,'Pindahkan ke depan','blue'):'')+(i<data.apps.length-1?btn('moveDown:'+i,'Pindahkan ke belakang','blue'):'')+btn('removeApp:'+i,'Hapus pintasan','red'));break
 case 'moveUp':case 'moveDown':{
 const j=i+(a==='moveUp'?-1:1)
 if(!$('#layer').hidden)closeSheet()
 const n=data.apps.splice(i,1)[0];data.apps.splice(j,0,n);refresh();break}
 case 'removeApp':sheet('Hapus pintasan?',data.apps[i]+' tetap terpasang di perangkat.','uninstall:'+i,'Hapus pintasan');break
 case 'uninstall':data.apps.splice(i,1);closeSheet();refresh();break
 case 'theme':data.theme=x;refresh();break
 case 'perm':data.permissions[i]=!data.permissions[i];refresh();break
 case 'battery':data.battery[i]=!data.battery[i];refresh();break
 case 'profile':sheet('Profil & target','<div class="card">'+field('Nama','pname',data.name,'text','maxlength="35"')+field('Target langkah','psteps',data.steps,'number','min="1" max="99999"')+field('Target kkal','pcal',data.cal,'number','min="1" max="99999"')+'</div>','saveProfile');break
 case 'saveProfile':if(!val('pname')||['psteps','pcal'].some(k=>!val(k)||!$('#'+k).checkValidity()))return error('Lengkapi nama dan gunakan bilangan bulat 1–99.999 untuk kedua target.')
 data.name=val('pname');data.steps=+val('psteps');data.cal=+val('pcal');closeSheet();refresh();break
 case 'backup':sheet('Buat cadangan?','Salinan data saat ini akan menggantikan cadangan sebelumnya di peramban ini.','makeBackup','Simpan');break
 case 'makeBackup':try{localStorage.setItem('personal-backup',JSON.stringify({when:new Date().toLocaleString('id-ID'),data}));closeSheet();refresh();toast('Cadangan disimpan')}catch{error('Peramban tidak dapat menyimpan cadangan.')};break
 case 'restore':try{const b=localStorage.getItem('personal-backup');if(!b)return toast('Belum ada cadangan.');sheet('Pulihkan data?','Data saat ini akan diganti dengan cadangan '+esc(JSON.parse(b).when)+'.','doRestore','Pulihkan')}catch{toast('Cadangan tidak dapat dibuka.')};break
 case 'doRestore':try{data=JSON.parse(localStorage.getItem('personal-backup')).data;closeSheet();refresh();toast('Data dipulihkan')}catch{toast('Gagal memulihkan data.')};break
 }
}
