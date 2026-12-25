// Headless Chrome DevTools pipe, local HTML only. No npm packages or HTTP server.
import { spawn } from 'node:child_process'
import { resolve } from 'node:path'
import { pathToFileURL } from 'node:url'
import fs from 'node:fs'
import { setTimeout as pause } from 'node:timers/promises'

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
  const dir='docs/design/states'
  fs.mkdirSync(dir,{recursive:true})
  const states=[]
  const rows=fs.readFileSync('docs/DESIGN_COVERAGE.md','utf8').split('\n').filter(s=>/^\| \d/.test(s))
  if(rows.length!==45) throw Error('Expected 45 states')
  for(const row of rows) {
    const [,num,name,,path,ref]=row.split('|').map(x=>x.trim())
    const image=ref.split('/')[1].split('`')[0]
    const tab='HJTFY'.indexOf(image[0])
    const index=Number(image.slice(1,3))
    await call('Page.navigate',{url:pathToFileURL(resolve('docs/design/personal-life-v3.html')).href})
    await pause(500)
    const run=async expression=>{
      const r=await call('Runtime.evaluate',{expression,awaitPromise:true,returnByValue:true})
      if(r.exceptionDetails) throw Error(image+JSON.stringify(r.exceptionDetails))
      return r.result.value
    }
    await run(`db=seed();showPage(0);switchTab(${tab});state(${index});document.fonts.ready.then(()=>true)`)
    await pause(500)
    const {box,ids}=await run(`({box:id('phone').getBoundingClientRect().toJSON(),ids:[...id('phone').querySelectorAll('[data-testid]')].map(e=>e.dataset.testid)})`)
    const {x,y,width,height}=box
    const shot=await call('Page.captureScreenshot',{format:'png',clip:{x,y,width,height,scale:1}})
    fs.writeFileSync(dir+'/'+image,Buffer.from(shot.data,'base64'))
    const base=states.find(s=>s.tab===tab)?.testids||[]
    states.push({number:+num,name,tab,index,image,testids:ids,new_testids:ids.filter(id=>!base.includes(id)&&index!==0)})
    fs.writeFileSync(dir+'/states.json',JSON.stringify(states,null,2)+'\n')
  }
} finally { await call('Browser.close') }
