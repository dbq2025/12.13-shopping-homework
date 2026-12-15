// 离线隔离环境，依赖已有 Playwright Core 及本机浏览器。
const assert=require('node:assert/strict')
const {chromium,firefox}=require('playwright-core')

async function main() {
  assert.equal(process.env.E2_OFFLINE,'1')
  const name=process.argv[2]||'chrome'
  const b=await (name==='firefox'?firefox:chromium).launch(name==='firefox'
    ?{firefoxUserPrefs:{'browser.cache.disk.enable':false}}
    :{channel:name,args:['--disable-background-networking','--disable-breakpad','--disable-crash-reporter']})
  try {
    const p=await b.newPage()
    p.setDefaultTimeout(8000)
    const l=s=>p.locator(s)
    const button=s=>p.getByRole('button',{name:s,exact:true})
    const input=l('.compose textarea')
    async function send(action) {
      const pending=p.waitForResponse(r=>r.url().endsWith('/assistant/chat'))
      await action()
      const res=await pending
      assert(!res.request().headers().authorization)
      const {code,data}=await res.json()
      assert.equal(code,0)
      assert.equal(data.mode,'LOCAL')
      await l('.history article:last-child .answer').waitFor()
      return data
    }
    const ask=q=>send(async()=>{await input.fill(q); await input.press('Enter')})
    for(const width of [375,768,1366,1920]) {
      await p.setViewportSize({width,height:width===1366?768:900})
      await p.goto('http://127.0.0.1:'+Number(process.env.E2_PORT||5173))
      await l('.guide').click()
      await input.waitFor()
      await l('.intro button').first().click()
      await input.press('Shift+Enter')
      assert((await input.inputValue()).includes('\n'))
      const first=await ask('两百以内黑色耳机')
      assert.equal(first.products.length,2)
      await l('.evidence button').first().click()
      await l('.evidence button').nth(1).click()
      const compare=await send(()=>l('.tray .el-button').click())
      assert.equal(compare.comparison.difference,'48.00')
      await l('.table-wrap').waitFor()
      assert(await p.evaluate(()=>['html','.history','.guide-panel','.compose','.filters'].every(s=>{
        const el=document.querySelector(s)
        return el.scrollWidth<=el.clientWidth+1
      })))
      if(process.env.E2_SHOTS) await p.screenshot({path:process.env.E2_SHOTS+'/'+name+width+'.png'})
      const refine=await send(()=>button('黑色 ×').click())
      assert(!refine.context.color && refine.context.maxPrice==='200.00')
      await button('清空对话').click()
      await ask('100以内黑色降噪耳机')
      const alt=await send(()=>l('.history article:last-child .actions button').filter({hasText:'预算'}).click())
      assert.equal(alt.products[0].price,'150.00')
      await l('article:last-child .pick').first().click()
      await l('.offer').waitFor()
      assert(p.url().endsWith('/products/5?skuId='+alt.products[0].skuId))
      await l('.guide').click()
      await l('.current').waitFor()
      assert.match((await send(()=>button('这款有什么参数？').click())).answer,/主动降噪/)
      await p.keyboard.press('Escape')
      await input.waitFor({state:'hidden'})
      console.log('PASS',name,b.version(),width)
    }
    await l('.guide').click()
    await p.route('**/assistant/chat',async r=>{await new Promise(resolve=>setTimeout(resolve,900));await r.abort()},{times:1})
    await input.fill('这款多少钱')
    await input.press('Enter')
    await button('停止').click()
    await p.getByText('已停止等待',{exact:false}).waitFor()
    assert.equal((await send(()=>button('重试').click())).intent,'PRICE')
    console.log('PASS stop and retry')
  } finally {await b.close()}
}
main().catch(e=>{console.error(e);process.exitCode=1})
