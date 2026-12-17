const $=s=>document.querySelector(s), $$=s=>[...document.querySelectorAll(s)]
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))
const paths={
 Home:'M2 11 11 3Q12 2 13 3L22 11M5 9v11q0 1 1 1h4v-7h4v7h4q1 0 1-1V9',
 Jurnal:'M12 6Q7 2 2 5v15q5-3 10 1 5-4 10-1V5Q17 2 12 6Zm0 0v15',
 Task:'m2 5 1.6 1.6L7 3M10 5h12M2 12l1.6 1.6L7 10M10 12h12M2 19l1.6 1.6L7 17M10 19h12',
 Fitness:'M12 21C7 17 2 13 2 8a5.4 5.4 0 0 1 10-3 5.4 5.4 0 0 1 10 3c0 5-5 9-10 13Z',
 You:'M22 12A10 10 0 1 1 2 12A10 10 0 0 1 22 12ZM5 19a7.9 6 0 0 1 14 0M15.5 9.5a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0Z',
 HomeOn:'M2 10 11 2q1-1 2 0l9 8q1 2-2 2v8q0 2-2 2h-4v-8h-4v8H6q-2 0-2-2v-8q-3 0-2-2Z',
 JurnalOn:'M1 4q5-3 10 1v16Q6 17 1 20ZM13 5q5-4 10-1v16q-5-3-10 1Z',
 TaskOn:'M2 4q0-3 3-3h14q3 0 3 3v16q0 3-3 3H5q-3 0-3-3Z M5 6l2 2 3-4-1-1-2 3-1-1Zm6-1v2h8V5ZM5 12l2 2 3-4-1-1-2 3-1-1Zm6-1v2h8v-2ZM5 18l2 2 3-4-1-1-2 3-1-1Zm6-1v2h8v-2Z',
 YouOn:'M23 12A11 11 0 1 1 1 12 11 11 0 0 1 23 12ZM15.8 9a3.8 3.8 0 1 1-7.6 0 3.8 3.8 0 1 1 7.6 0ZM5 18Q12 24 19 18C18 12 6 12 5 18Z',
 flame:'M11 1C12 7 5 8 6 13Q4 12 4 9C-1 20 10 24 14 22 25 19 21 8 17 6Q18 10 15 11C17 6 14 3 11 1Z',
 steps:'M6 2C2 2 1 8 3 12l6-1C10 7 10 2 6 2ZM3.5 14l5.5-1 0 2c0 4-5 5-5.5-1ZM18 6c4 0 5 6 3 10l-6-1C14 11 14 6 18 6ZM20.5 18 15 17v2c0 4 5 5 5.5-1Z',
 arrow:'M2 12 22 2l-9 20-2-9Z',right:'M9 5l7 7-7 7',back:'m15 5-7 7 7 7',up:'m5 15 7-7 7 7',down:'m5 9 7 7 7-7',
 plus:'M12 4v16M4 12h16',minus:'M5 12h14',check:'m4 12 5 5L20 6',close:'M5 5l14 14M5 19 19 5',
 search:'M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0Zm-2 5 6 6',
 edit:'M13 4H5q-2 0-2 2v13q0 2 2 2h13q2 0 2-2v-7M9 15l1-4L20 1l3 3-10 10Z',
 repeat:'M3 10V8q0-3 3-3h14l-3-3m3 3-3 3m4 6v2q0 3-3 3H4l3 3m-3-3 3-3',
 chat:'M8 19 3 22l1-6Q1 13 2 9C4-1 22 0 22 11q0 10-14 8Z',
 apps:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h7v7h-7z',
 settings:'M3 6h4m4 0h10M3 18h10m4 0h4M11 6a2 2 0 1 1-4 0 2 2 0 0 1 4 0ZM17 18a2 2 0 1 1-4 0 2 2 0 0 1 4 0Z',
 photo:'M3 4h18v16H3zM3 16l6-6 6 6 3-3 3 3M17 8a1 1 0 1 1-2 0 1 1 0 1 1 2 0Z',
 game:'M6 6h12c4 0 7 20 0 12l-2-3H8l-2 3C-1 26 2 6 6 6ZM6 10h4m-2-2v4m8-2h.2m2 2h.2',
 pin:'m6 11 3-3V3h6v5l3 3v2H6ZM12 13v8',clock:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM12 6v6l4 2'
}
function icon(k,c='',active=false){
 const fill=active||['flame','steps','arrow'].includes(k)
 return '<svg class="od-icon '+c+'" aria-hidden="true" viewBox="0 0 24 24" fill="'+(fill?'currentColor':'none')+'" fill-rule="evenodd" stroke="'+(fill?'none':'currentColor')+'" stroke-linecap="round" stroke-linejoin="round" stroke-width="1.9"><path d="'+(active&&paths[k+'On']||paths[k])+'"/></svg>'
}
const btn=(a,html,c='',label='')=>'<button type="button" class="'+c+'" data-a="'+esc(a)+'" '+(label?'aria-label="'+esc(label)+'"':'')+'>'+html+'</button>'
const ib=(a,k,label,c='')=>btn(a,icon(k),'round blue '+c,label)
const num=n=>Number(n).toLocaleString('id-ID')
const ring=(n,total,unit,tone='var(--orange)')=>`<div class="ring" style="--tone:${tone}"><svg viewBox="0 0 112 112" aria-hidden="true"><g stroke="currentColor" fill="none" stroke-width="11"><circle cx="56" cy="56" r="49" opacity=".16"/><circle class="arc" cx="56" cy="56" r="49" stroke-linecap="round" pathLength="100" stroke-dasharray="100" stroke-dashoffset="${100-Math.min(100,n/Math.max(total,1)*100)}" ${!n?'opacity="0"':''}/></g></svg><div class="value" style="font-size:${num(n).length>5?18:23}px">${num(n)}<span>${unit}</span></div></div>`
function mapArt(day=-1){
 const route=['M32 50L86 73 157 62 181 99','M302 166 236 140 181 99','M74 32 86 73 150 125 181 99','M264 18 231 68 181 99','M220 184 236 140 181 99','M22 117 86 73 150 125 181 99','M330 88 231 68 181 99'][day]
 return `<svg viewBox="0 0 361 198" preserveAspectRatio="xMidYMid slice" role="img" aria-label="Peta ilustrasi Menteng">
 <defs><pattern id="blocks${day}" width="56" height="43" patternUnits="userSpaceOnUse" patternTransform="rotate(-17)"><path fill="var(--building)" opacity=".62" d="M4 5h10v7H4zM18 4h15v13H18zM5 22h15v12H5zM38 3h13v29H38zM23 24h10v14H23z"/><path stroke="var(--road)" stroke-width="2.6" fill="none" d="M0 0H56V43H0ZM0 18h35M35 0v43"/></pattern></defs>
 <rect width="361" height="198" fill="var(--land)"/><rect width="361" height="198" fill="url(#blocks${day})"/>
 <path fill="var(--park)" d="M0 0h57L37 38 0 48ZM97 20l58-18 8 30-57 18ZM202 155l31-12 38 20-18 35h-68ZM315 0h46v49l-22-10ZM42 103l32-14 17 22-32 24Z"/>
 <path d="M304-12Q268 26 298 52T322 88Q310 114 342 132T357 171L334 208" stroke="var(--water)" stroke-width="13" fill="none"/>
 <g fill="none" stroke="var(--road)" stroke-linejoin="round"><path stroke-width="5" d="M69-20 86 73 150 125 181 99 231 68 264 18 280-4M104-10l22 83 42 31 68 36 101 41M10 207 74 141 150 125 236 140 220 206M158-8l23 107-55 106M270-2l-8 70 36 60 51 9M190-12l-6 48 28 46M-5 31 86 73l71-11 74 6 137 23M199 88l20 31 45-13M0 170l58-38 28-59"/>
 <path stroke-width="10" d="M-8 115 99 79Q136 67 150 79L236 140 370 192M15-10 35 49 55 95 82 209M-12 64 105 34 228-3"/>
 <path stroke="var(--main)" stroke-width="5" d="M-8 115 99 79Q136 67 150 79L236 140 370 192M15-10 35 49 55 95 82 209M-12 64 105 34 228-3"/>
 <circle cx="55" cy="94" r="9" stroke-width="5" fill="var(--park)"/></g>
 <g font-family="Inter,sans-serif" font-size="8.5" font-weight="550" fill="var(--maplabel)" stroke="var(--land)" stroke-width="2.5" paint-order="stroke">
 <text transform="translate(10 54) rotate(-15)">Jl. Imam Bonjol</text><text transform="translate(245 136) rotate(21)">Jl. Diponegoro</text>
 <text x="180" y="45" text-anchor="middle" font-size="11" letter-spacing="2" opacity=".85">MENTENG</text>
 <text x="72" y="119" text-anchor="middle" fill="var(--parklabel)">Taman Menteng</text>
 <text x="227" y="177" text-anchor="middle" fill="var(--parklabel)">Taman Suropati</text>
 <text x="272" y="76" text-anchor="middle">Cikini</text></g>
 ${route?`<path d="${route}" stroke="white" stroke-width="8" fill="none"/><path d="${route}" stroke="var(--accent)" stroke-width="5" stroke-linejoin="round" stroke-linecap="round" fill="none"/>`:''}
 <circle cx="181" cy="99" r="30" fill="var(--accent)" opacity=".16"/><circle cx="181" cy="100" r="13" fill="#000" opacity=".12"/>
 <circle cx="181" cy="99" r="10" stroke="white" stroke-width="3.5" fill="var(--accent)"/></svg><span class="location blur">${icon('arrow')}Menteng, Jakarta</span>`
}
const logo=name=>name==='Game'||name==='Tambah'?'<span class="logo custom">'+icon(name==='Game'?'game':'plus','big')+'</span>':'<span class="logo"><img width="512" height="512" src="assets/'+esc(name)+'.png" alt=""></span>'
const launch=(name,a='launch:'+name)=>btn(a,logo(name)+'<span>'+esc(name)+'</span>','launch')
const checkbox=(done,id,name)=>btn('tick:'+id,'<span class="check">'+(done?icon('check','tiny'):'')+'</span>','tick '+(done?'checked':''),(done?'Buka kembali ':'Selesaikan ')+name)
const tabs=['Home','Jurnal','Task','Fitness','You']
function tabbar(active){return tabs.map(t=>btn('tab:'+t,icon(t,'',active===t)+'<span>'+t+'</span>',active===t?'on':'')).join('')}
