// 会话从 matrix.py 管道传入。真实请求只发往本机预览。
const {chromium,firefox}=require('playwright-core')
const assert=require('node:assert/strict')
const [token,id]=JSON.parse(require('node:fs').readFileSync(0,'utf8'))
const url='http://127.0.0.1:5183'
const name=process.argv[2]

async function run(){
  const browser=await (name==='firefox'?firefox:chromium).launch(name==='firefox'
    ?{firefoxUserPrefs:{'browser.cache.disk.enable':false}}
    :{channel:name,args:['--disable-background-networking','--disable-breakpad','--disable-crash-reporter']})
  try {
    const page=await browser.newPage()
    const errors=[]
    page.on('pageerror',e=>errors.push(e.name))
    page.on('request',r=>{
      if(r.url().startsWith('http')&&!r.url().startsWith(url+'/')) errors.push('external')
      if(r.url().endsWith('/faq')&&r.headers().authorization) errors.push('private FAQ')
    })
    page.setDefaultTimeout(12000)
    const btn=name=>page.getByRole('button',{name,exact:true})
    const panel=page.locator('.support-panel'), input=panel.locator('textarea')
    async function fits(){
      await page.waitForFunction(()=>{
        const panel=document.querySelector('.support-panel')
        const rect=panel.getBoundingClientRect()
        return getComputedStyle(panel).transform==='none' && rect.left>=-1 &&
          Math.abs(rect.right-innerWidth)<=1 && rect.top>=-1 && rect.bottom<=innerHeight+1
      })
      assert(await page.evaluate(()=>['html','.mast','.support-panel','.conversation','.editor'].every(s=>{
        const el=document.querySelector(s)
        return el.scrollWidth<=el.clientWidth+1
      }) && [...document.querySelectorAll('.editor textarea,.editor button')].every(el=>{
        const r=el.getBoundingClientRect()
        return el.contains(document.elementFromPoint(r.x+r.width/2,r.y+r.height/2))
      })))
    }
    await page.goto(url)
    await page.evaluate(t=>sessionStorage.setItem('token',t),token)
    for(const width of [375,768,1366,1920]){
      await page.setViewportSize({width,height:width===1366?768:900})
      await page.goto(url+'/orders/'+id)
      await btn('咨询这笔订单').click()
      await panel.locator('.current').waitFor()
      await input.fill('订单状态')
      await input.press('Shift+Enter')
      assert((await input.inputValue()).includes('\n'))
      // 暂缓第一次请求，停止后手动重试，重试必须来自真实服务。
      await page.route('**/ask',async route=>{
        await new Promise(resolve=>setTimeout(resolve,800))
        await route.abort().catch(()=>{})
      },{times:1})
      const first=page.waitForRequest('**/ask')
      await input.press('Enter')
      await first
      await btn('停止').click()
      const retry=page.waitForResponse(url+'/api/support/orders/'+id+'/ask')
      await btn('重试').click()
      const {data}=await (await retry).json()
      assert.equal(data.order.status,'PENDING_PAYMENT')
      await panel.locator('.response').filter({hasText:data.answer}).waitFor()
      await fits()
      await panel.screenshot({path:'tests/frontend/screenshots/e33-'+name+width+'.png'})
      await btn('返回公共客服').click()
      assert.equal(await panel.locator('article').count(),0)
      await page.keyboard.press('Escape')
      await input.waitFor({state:'hidden'})
      await btn('智能客服').click()
      await input.fill('订单怎么取消')
      const faq=page.waitForResponse('**/support/faq')
      await input.press('Enter')
      const reply=(await (await faq).json()).data
      assert.equal(reply.topicId,'ORDER_CANCEL')
      await panel.locator('.response').filter({hasText:reply.answer}).waitFor()
      await fits()
      await page.keyboard.press('Escape')
      await input.waitFor({state:'hidden'})
      assert.deepEqual(errors,[])
      console.log('PASS',name,browser.version(),width)
    }
  } finally {await browser.close()}
}
run().catch(e=>{console.error(e);process.exitCode=1})
