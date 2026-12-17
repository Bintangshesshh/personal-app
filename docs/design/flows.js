const field=(label,id,value='',type='text',attrs='')=>`<label class="field">${label}<input type="${type}" id="${id}" value="${esc(value)}" ${attrs}></label>`
const select=(label,id,options,value)=>`<label class="field">${label}<select id="${id}">${options.map(o=>'<option '+(value===o?'selected':'')+'>'+esc(o)+'</option>').join('')}</select></label>`
const seg=(act,opts,current)=>'<div class="seg">'+opts.map(o=>btn(act+':'+o,o,o===current?'on':'')).join('')+'</div>'
const chips=(act,opts,current)=>'<div class="od-rail chips">'+opts.map(o=>btn(act+':'+o,o,'chip '+(o===current?'on':''))).join('')+'</div>'
const val=id=>$('#'+id).value.trim()
const badge=p=>'<span class="badge '+({Tinggi:'red',Sedang:'blue',Rendah:'good'}[p])+'">'+esc(p)+'</span>'
function sheet(title,content,action='',label='Simpan'){
 previousFocus=document.activeElement
 $('#app').inert=true;$('#layer').hidden=false
 $('#sheet').innerHTML=`<div class="bar"><h2 id="sheetTitle">${title}</h2>${ib('close','close','Tutup')}</div><div class="col">${content}<p id="error" role="alert" class="error" hidden></p>${action?btn(action,label,'primary wide'):''}</div>`
 $('#sheet').scrollTop=0;$('#sheet button').focus({preventScroll:true})
}
function error(msg){$('#error').hidden=false;$('#error').textContent=msg;$('#error').scrollIntoView({block:'nearest'})}
function closeSheet(){
 $('#layer').hidden=true;$('#app').inert=false;$('#sheet').innerHTML=''
 if(previousFocus?.isConnected)previousFocus.focus({preventScroll:true})
 else $('#tabs .on')?.focus({preventScroll:true})
}
const keyRows=['qwertyuiop','asdfghjkl','zxcvbnm']
let shift=false,numbers=false,writing,range
function keyboard(){
 const rows=numbers?['1234567890','@#%&-+()/','.,?!:;']:keyRows
 return rows.map((s,i)=>'<div class="keyrow">'+(i===2?btn('shift','⇧','special','Kapital'):'')+[...s].map(k=>btn('key:'+k,shift?k.toUpperCase():k)).join('')+(i===2?btn('key:delete','⌫','special','Hapus karakter'):'')+'</div>').join('')+'<div class="keyrow">'+btn('numbers',numbers?'ABC':'123','special')+btn('key:space','spasi','space')+btn('key:enter',writing==='quick'?'Kirim':'Kembali','special')+'</div>'
}
function showKeys(target){
 writing=target
 const dock=$('#dock');dock.hidden=false
 dock.innerHTML=(view==='Editor'?toolbar():'')+'<div id="keys">'+keyboard()+'</div>'
}
function dates(){
 $('#dates').innerHTML=['Hari ini','Besok','Pilih'].map((v,i)=>btn('date:'+i,v,'chip '+((i===2?!$('#qdate').hidden:$('#qdate').hidden&&quickDate===date(i))?'on':''))).join('')
}
function expandQuick(){
 if(!$('.expand').hidden)return
 $('.expand').hidden=false;dates();showKeys('quick')
 $('#view').scrollTop=$('#view').scrollHeight
}
function quickSend(){
 let title=val('quick')
 if(!title){$('#quick').focus();toast('Tulis judul tugas dahulu.');return}
 if(!$('#qdate').hidden)quickDate=val('pickDate')
 if(!quickDate||quickDate<today){toast('Pilih tanggal mulai hari ini.');return}
 data.tasks.push({id:Date.now(),title,date:quickDate,time:'21:00',category:'Pribadi',priority:'Sedang'})
 draftText='';quickDate=today;refresh();toast('Tugas ditambahkan');$('.quick button').focus({preventScroll:true})
}
function press(k){
 let el=$('#'+writing);if(!el)return
 if(k==='enter'&&writing==='quick')return quickSend()
 if(k==='enter'&&writing==='noteTitle')return $('#bodyNote').focus()
 el.focus()
 let c=k==='space'?' ':k==='enter'?'\n':shift?k.toUpperCase():k
 if(el.isContentEditable){
  restoreRange()
  document.execCommand(k==='delete'?'delete':k==='enter'?'insertParagraph':'insertText',false,c)
 }else{
  let i=el.selectionStart,j=el.selectionEnd
  el.setRangeText(k==='delete'?'':c,k==='delete'&&i===j?Math.max(0,i-1):i,j,'end')
  el.dispatchEvent(new Event('input',{bubbles:true}))
 }
 if(shift){shift=false;$('#keys').innerHTML=keyboard()}
}
const categories=['Pribadi','Kerja','Belajar','Kesehatan'],priorities=['Tinggi','Sedang','Rendah']
function tasks(){
 let ts=ordered().filter(t=>(group==='Selesai'?t.done:!t.done&&(group==='Hari ini'?t.date<=today:t.date>today))&&(cat==='Semua'||cat===t.category)&&(prio==='Semua'||prio===t.priority))
 let list=[...new Set(ts.map(t=>t.date))].map(d=>'<h3 class="caption">'+short(d)+'</h3><div class="card list">'+ts.filter(t=>t.date===d).map(t=>taskRow(t)).join('')+'</div>').join('')
 return `<div class="page"><div class="bar"><h1>Task</h1>${ib('detail','plus','Tambah tugas')}</div>${seg('group',['Hari ini','Mendatang','Selesai'],group)}
 <div class="row">${btn('filter:cat',(cat==='Semua'?'Kategori':cat)+icon('down','tiny'),'chip')}${btn('filter:prio',(prio==='Semua'?'Prioritas':prio)+icon('down','tiny'),'chip')}</div>
 ${list||'<div class="card empty">Tidak ada tugas 🎉</div>'}${btn('detail',icon('plus')+'Tambah tugas','link left')}</div>`
}
function detail(id){
 const t=data.tasks.find(t=>t.id==id)||{date:date(group==='Mendatang'?1:0),time:'18:00',priority:'Sedang'}
 sheet(id?'Detail tugas':'Tambah tugas',`<div class="card">
 <label class="area">Judul *<input id="title" maxlength="150" placeholder="Nama tugas" value="${esc(t.title)}"></label>
 ${field('Tenggat *','due',t.date,'date')}${field('Jam *','time',t.time,'time')}${select('Kategori','category',categories,t.category)}${select('Prioritas','priority',priorities,t.priority)}</div>
 <div class="card">${select('Ulangi','repeat',['Tidak','Harian','Mingguan','Bulanan'],t.repeat)}${select('Pengingat','remind',['Tidak','Saat tenggat','15 menit sebelum','1 jam sebelum'],t.remind)}
 <label class="area">Catatan<textarea id="note" placeholder="Tambahkan detail">${esc(t.note)}</textarea></label></div>
 ${id?btn('delete:'+id,'Hapus tugas','red'):''}`,'saveTask:'+id)
}
function saveTask(id){
 if(!val('title')||!val('due')||!val('time'))return error('Isi judul, tanggal, dan jam tugas.')
 let t=data.tasks.find(t=>t.id==id)
 if(!t){t={id:Date.now()};data.tasks.push(t)}
 Object.assign(t,{title:val('title'),date:val('due'),time:val('time'),category:val('category'),priority:val('priority'),repeat:val('repeat'),remind:val('remind'),note:val('note')})
 group=t.done?'Selesai':t.date<=today?'Hari ini':'Mendatang';cat=prio='Semua';closeSheet();refresh();toast('Tugas disimpan')
}
function taskAction(a,x){
 switch(a){
 case 'quick': if(!val('quick'))$('#quick').focus();else quickSend();break
 case 'send':quickSend();break
 case 'date':$('#qdate').hidden=x!=='2';if(x!=='2')quickDate=date(+x);dates();$('#view').scrollTop=$('#view').scrollHeight;break
 case 'cancelQuick':draftText='';quickDate=today;render();break
 case 'shift':shift=!shift;$('#keys').innerHTML=keyboard();break
 case 'numbers':numbers=!numbers;$('#keys').innerHTML=keyboard();break
 case 'key':press(x);break
 case 'all':cat=prio='Semua';group=(x?data.tasks.find(t=>t.id==x):ordered().find(t=>!t.done))?.date>today?'Mendatang':'Hari ini';go('Task');if(x)detail(x);break
 case 'group':group=x;render();break
 case 'filter':sheet(x==='cat'?'Kategori':'Prioritas','<div class="card">'+['Semua',...(x==='cat'?categories:priorities)].map(o=>btn(x+':'+o,o+(o===(x==='cat'?cat:prio)?icon('check'):''),'line wide between')).join('')+'</div>');break
 case 'cat':case 'prio':if(a==='cat')cat=x;else prio=x;closeSheet();render();break
 case 'detail':detail(x);break
 case 'saveTask':saveTask(x);break
 case 'delete':sheet('Hapus tugas?','<p>'+esc(data.tasks.find(t=>t.id==x).title)+'</p>','erase:'+x,'Hapus');break
 case 'erase':data.tasks=data.tasks.filter(t=>t.id!=x);closeSheet();refresh();break
 case 'tick':{
 const t=data.tasks.find(t=>t.id==x);if(!t)break
 t.done=!t.done;save()
 const b=$('[data-a="tick:'+x+'"]')
 b.classList.toggle('checked',t.done);b.querySelector('.check').innerHTML=t.done?icon('check','tiny'):''
 setTimeout(()=>{if(b.isConnected){refresh();($('.tick')||$('#quick')||$('#tabs .on'))?.focus({preventScroll:true})}},240);break}
 }
}

const tags=['Pribadi','Ide','Kerja','Mood'],moods=['😞','🙁','😐','🙂','😄']
function noteList(){
 const notes=data.notes.filter(n=>(tag==='Semua'||tag===n.tag)&&[n.title,n.body,n.tag].join(' ').toLowerCase().includes(query.trim().toLowerCase())).sort((a,b)=>b.date.localeCompare(a.date)||b.id-a.id)
 return [true,false].map(p=>{
 const rows=notes.filter(n=>!!n.pin===p).map(n=>btn('edit:'+n.id,`<strong class="od-truncate">${esc(n.title||'Tanpa judul')}</strong><span class="excerpt od-truncate">${esc(n.body||'Foto')}</span><span class="between"><small>${short(n.date)}</small><span class="badge blue">${n.tag}</span></span>`,'line note')).join('')
 return rows?'<h2>'+(p?'Disematkan':'Terbaru')+'</h2><div class="card">'+rows+'</div>':''
 }).join('')||'<div class="empty">Tidak ada catatan yang cocok.</div>'
}
function journal(){return `<div class="page"><div class="bar"><h1>Jurnal</h1>${ib('edit','edit','Catatan baru')}</div>
 <div class="search">${icon('search')}<input id="search" type="search" aria-label="Cari catatan" placeholder="Cari catatan" value="${esc(query)}"></div>
 ${chips('tag',['Semua',...tags],tag)}<section class="card pad"><h3>Bagaimana perasaanmu hari ini?</h3>
 <div class="moods">${moods.map((m,i)=>btn('mood:'+i,m,data.moods[today]==i?'on':'',['Sangat sedih','Sedih','Biasa','Senang','Sangat senang'][i])).join('')}</div></section>
 <div class="col" id="notes">${noteList()}</div></div>`}
let currentNote
function toolbar(){return '<div class="tools between">'+btn('format:heading','Aa','round blue','Judul bagian')+btn('format:bold','<b>B</b>','round blue','Tebal')+ib('format:list','Task','Daftar centang')+ib('attach','photo','Tambahkan foto')+ib('hideKeys','down','Tutup papan ketik')+'</div>'}
function editor(){
 let n=currentNote
 $('#dock').hidden=false;$('#dock').innerHTML=toolbar()
 return `<div class="page editor"><div class="bar">${btn('doneNote',icon('back')+'Jurnal','link')}<div class="row">${ib('pin','pin',n.pin?'Lepas sematan':'Sematkan',n.pin?'pinned':'')}${btn('doneNote','Selesai','link')}</div></div>
 <div class="between"><small id="autosave">Tersimpan otomatis</small><select aria-label="Tag" id="ntag" style="width:94px;font-size:15px;color:var(--link)">${tags.map(t=>'<option '+(n.tag===t?'selected':'')+'>'+t+'</option>').join('')}</select></div>
 <input id="noteTitle" aria-label="Judul catatan" placeholder="Judul" value="${esc(n.title)}">
 <div id="bodyNote" contenteditable="true" role="textbox" aria-multiline="true" aria-label="Isi catatan">${n.html||esc(n.body)}</div><input hidden id="photo" type="file" accept="image/png,image/jpeg,image/webp"></div>`
}
function autoNote(){
 const n=currentNote,body=$('#bodyNote')
 n.title=val('noteTitle');n.tag=val('ntag');n.body=body.innerText.trim();n.html=body.innerHTML;n.date=today
 data.notes=data.notes.filter(o=>o.id!==n.id)
 if(n.title||n.body||body.querySelector('img,input'))data.notes.unshift(n)
 try{localStorage.setItem('personal-v1',JSON.stringify(data));$('#autosave').textContent='Tersimpan otomatis'}catch{$('#autosave').textContent='Tersimpan di sesi ini'}
}
function restoreRange(){
 const ed=$('#bodyNote');ed.focus()
 if(range&&ed.contains(range.commonAncestorContainer)){
 const sel=getSelection();sel.removeAllRanges();sel.addRange(range)
 }
}
document.addEventListener('selectionchange',()=>{
 const sel=getSelection()
 if(sel?.rangeCount&&$('#bodyNote')?.contains(sel.anchorNode))range=sel.getRangeAt(0).cloneRange()
})
document.addEventListener('paste',e=>{if(e.target.closest('#bodyNote')){e.preventDefault();document.execCommand('insertText',false,e.clipboardData.getData('text/plain'))}})
document.addEventListener('drop',e=>{if(e.target.closest('#bodyNote'))e.preventDefault()})
function journalAction(a,x){
 switch(a){
 case 'tag':tag=x;render();$('.chips .on').scrollIntoView({block:'nearest',inline:'nearest'});break
 case 'mood':data.moods[today]=+x;save();$$('.moods button').forEach((b,i)=>b.classList.toggle('on',i===+x));toast('Mood hari ini tersimpan');break
 case 'edit':currentNote=data.notes.find(n=>n.id==x)||{id:Date.now(),title:'',body:'',date:today,tag:tag==='Semua'?'Pribadi':tag};range=null;go('Editor');if(!x)$('#noteTitle').focus();break
 case 'pin':currentNote.pin=!currentNote.pin;autoNote();$('[data-a=pin]').classList.toggle('pinned',currentNote.pin);toast(currentNote.pin?'Catatan disematkan':'Sematan dilepas');break
 case 'doneNote':autoNote();go('Jurnal',true);break
 case 'hideKeys':document.activeElement.blur();$('#dock').innerHTML=toolbar();break
 case 'format':restoreRange()
 if(x==='list')document.execCommand('insertHTML',false,'<div><input type="checkbox" aria-label="Selesai"> &nbsp;</div>')
 else if(x==='bold')document.execCommand('bold')
 else document.execCommand('formatBlock',false,document.queryCommandValue('formatBlock')==='h2'?'div':'h2')
 autoNote();break
 case 'attach':$('#photo').click();break
 }
}
document.addEventListener('focusin',e=>{
 if(e.target.id==='quick')expandQuick()
 if(['bodyNote','noteTitle'].includes(e.target.id))showKeys(e.target.id)
})
document.addEventListener('mousedown',e=>{if(e.target.closest('#keys,.tools'))e.preventDefault()})
document.addEventListener('input',e=>{
 if(e.target.id==='search'){query=e.target.value;$('#notes').innerHTML=noteList()}
 if(e.target.id==='quick')draftText=e.target.value
 if(e.target.closest('#bodyNote,#noteTitle,#ntag'))autoNote()
})
document.addEventListener('change',e=>{
 if(e.target.closest('#bodyNote')&&e.target.type==='checkbox'){e.target.toggleAttribute('checked',e.target.checked);autoNote()}
 if(e.target.id==='photo'&&e.target.files[0]){
 const f=e.target.files[0],id=currentNote.id
 if(!['image/png','image/jpeg','image/webp'].includes(f.type))return toast('Pilih JPG, PNG, atau WebP.')
 const r=new FileReader();r.onload=()=>{if(view==='Editor'&&currentNote.id===id){restoreRange();document.execCommand('insertHTML',false,'<img alt="Foto catatan" src="'+r.result+'"><br>');autoNote()}};r.readAsDataURL(f)
 }
})
document.addEventListener('keydown',e=>{
 if(e.key==='Escape'){
 if(!$('#layer').hidden)closeSheet()
 else if(view==='Editor')journalAction('doneNote')
 else if(view==='Home'&&!$('.expand').hidden){render()}
 else if(['Apps','Chat','Pengaturan'].includes(view))go('You',true)
 }
 if(e.key==='Enter'&&e.target.id==='quick'){e.preventDefault();quickSend()}
 else if(e.key==='Enter'&&e.target.matches('#sheet input:not([type=date],[type=time],[type=file])')){e.preventDefault();$('#sheet .primary')?.click()}
 if(e.key==='Tab'&&!$('#layer').hidden){
 const nodes=$$('#sheet button:not(:disabled),#sheet input:not([hidden]),#sheet select,#sheet textarea')
 if(e.shiftKey&&document.activeElement===nodes[0]){e.preventDefault();nodes.at(-1).focus()}
 else if(!e.shiftKey&&document.activeElement===nodes.at(-1)){e.preventDefault();nodes[0].focus()}
 }
})
document.addEventListener('click',e=>{
 if(e.target===$('#layer'))return closeSheet()
 const b=e.target.closest('[data-a]');if(!b)return
 const [a,...rest]=b.dataset.a.split(':'),x=rest.join(':')
 if(a==='tab'){editing=false;go(x);return}
 if(a==='close')return closeSheet()
 taskAction(a,x);journalAction(a,x)
 if(typeof fitnessAction==='function')fitnessAction(a,x)
 if(typeof youAction==='function')youAction(a,x)
})
