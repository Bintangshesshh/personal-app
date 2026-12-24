// Headless Chrome DevTools pipe, local HTML only. No npm packages or HTTP server.
import { spawn } from 'node:child_process'
import { resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import fs from 'node:fs'
import { setTimeout as pause } from 'node:timers/promises'

const screens = {
  home:[0], journal:[1], reading:[1,'readingLog()'], focus:[1,'focusSheet(null,2)'],
  task:[2], 'task-form':[2,'taskForm(0)'], habit:[2,'','taskMode=1'],
  'habit-form':[2,'habitForm(1)','taskMode=1'], workout:[3], 'workout-form':[3,'newSession(-1,true)'],
  nutrition:[3,'','fitness=1'], food:[3,'foodSheet(2)','fitness=1'], steps:[3,'','fitness=2'],
  you:[4], settings:[4,"go('settings')"]
}
const browser = process.env.CHROME_PATH || 'C:/Program Files/Google/Chrome/Application/chrome.exe'
const chrome = spawn(browser, ['--headless=new','--disable-background-networking','--no-first-run',
  '--no-default-browser-check','--user-data-dir='+resolve('build/shots/chrome'),'--remote-debugging-pipe'],
  { windowsHide:true,stdio:['ignore','ignore','ignore','pipe','pipe'] })
let rest='', next=0, sessionId
const pending = new Map()
chrome.stdio[4].setEncoding('utf8').on('data', data => {
  const parts=(rest+data).split('\0')
  rest=parts.pop()
  for (const part of parts) {
    const m=JSON.parse(part)
    if (!m.id) continue
    pending.get(m.id)?.(m)
    pending.delete(m.id)
  }
})
function call(method,params={}) {
  return new Promise((ok,fail) => {
    const id=++next
    const timeout=setTimeout(()=>fail(Error(method+' timeout')),15000)
    pending.set(id,m=>{
      clearTimeout(timeout)
      if(m.error) fail(Error(m.error.message))
      else ok(m.result)
    })
    chrome.stdio[3].write(JSON.stringify({id,method,params,sessionId})+'\0')
  })
}
try {
  const {targetId}=await call('Target.createTarget',{url:'about:blank'})
  sessionId=(await call('Target.attachToTarget',{targetId,flatten:true})).sessionId
  await call('Emulation.setDeviceMetricsOverride',{width:1440,height:1020,deviceScaleFactor:1,mobile:false})
  await call('Network.enable')
  await call('Network.setBlockedURLs',{urls:['http://*','https://*']})
  for(const mode of process.argv.slice(2)) {
    const dir='build/shots/ref-'+mode
    fs.mkdirSync(dir,{recursive:true})
    const [theme,scale]=mode.split('-')
    for(const [name,[tab,action='',setup='']] of Object.entries(screens)) {
      await call('Page.navigate',{url:pathToFileURL(resolve('docs/design/personal-life-v3.html')).href})
      await pause(520)
      const expression=`(async()=>{
        db=seed();db.theme=${theme==='dark'?1:0};showPage(0);switchTab(${tab});${setup};render();${action};
        await document.fonts.ready
        const phone=id('phone')
        if(${scale}>1) {
          const sizes=Array.from(phone.querySelectorAll('*')).filter(e=>!e.closest('svg,.ico,.ms'))
            .map(e=>[e,parseFloat(getComputedStyle(e).fontSize)])
          for(const [e,s] of sizes) e.style.fontSize=s*${scale}+'px'
        }
        return JSON.stringify(phone.getBoundingClientRect())
      })()`
      const r=await call('Runtime.evaluate',{expression,awaitPromise:true})
      if (r.exceptionDetails) throw Error(name+' '+r.result.description)
      const {x,y,width,height}=JSON.parse(r.result.value)
      await pause(425)
      const shot=await call('Page.captureScreenshot',{format:'png',clip:{x,y,width,height,scale:1}})
      fs.writeFileSync(dir+'/'+name+'.png',Buffer.from(shot.data,'base64'))
    }
  }
} finally { await call('Browser.close') }
