// 由 tests/backend/E3/orders.py --browser 通过标准输入提供隔离会话。
const { chromium } = require('playwright-core')
const assert = require('node:assert/strict')
const [buyer,admin,first,second] = JSON.parse(require('node:fs').readFileSync(0,'utf8'))
const base='http://127.0.0.1:5182'
const btn=(p,name)=>p.getByRole('button',{name,exact:true})

async function run(){
  const browser=await chromium.launch({channel:'chrome',args:['--disable-background-networking','--disable-breakpad','--disable-crash-reporter']})
  try {
    console.log(browser.version())
    const errors=[]
    async function login(token,path){
      const p=await browser.newPage({viewport:{width:1366,height:768}})
      p.setDefaultTimeout(9500)
      p.on('pageerror',e=>errors.push(e.name))
      p.on('request',r=>{
        if(r.url().startsWith('http')&&!r.url().startsWith(base+'/')) errors.push('external')
        if(r.url().endsWith('/ask')){
          if(r.headers().authorization!=='Bearer '+buyer) errors.push('auth')
          assert.deepEqual(Object.keys(r.postDataJSON()),['message'])
        }
      })
      await p.goto(base)
      await p.evaluate(t=>sessionStorage.setItem('token',t),token)
      await p.goto(base+path)
      return p
    }
    const page=await login(buyer,'/orders/'+first)
    const panel=page.locator('.support-panel'), input=panel.locator('textarea')
    const open=async()=>{
      await btn(page,'咨询这笔订单').click()
      await panel.locator('.current').waitFor()
      assert.equal(await panel.locator('article').count(),0)
      assert.match(await panel.locator('.current strong').innerText(),/^订单 •••• .{4}$/)
    }
    const close=async()=>{
      await panel.locator('.link').last().click()
      await panel.waitFor({state:'hidden'})
    }
    async function ask(question,state,id=first,retry=false){
      const res=page.waitForResponse(base+'/api/support/orders/'+id+'/ask')
      if(retry) await btn(page,'重试').click()
      else { await input.fill(question); await input.press('Enter') }
      const {data}=await (await res).json()
      assert.equal(data.order.status,state)
      await panel.locator('article:last-child .response').filter({hasText:data.answer}).waitFor()
      assert(await panel.evaluate(e=>e.scrollWidth<=e.clientWidth && e.getBoundingClientRect().left>=-1))
      console.log(state,data.intent)
    }
    async function act(p,name,action){
      await btn(p,name).click()
      const res=p.waitForResponse(r=>r.url().endsWith('/'+action))
      await btn(p,'确定').click()
      assert.equal((await res).status(),200)
    }
    await open()
    await ask('可以取消吗','PENDING_PAYMENT')
    await close()
    await act(page,'模拟支付','pay')
    await open()
    await ask('发货了吗','PENDING_SHIPMENT')
    await panel.screenshot({path:'tests/frontend/screenshots/e32-desktop.png'})
    const staff=await login(admin,'/admin/orders/'+first)
    await btn(staff,'确认发货').waitFor()
    for(const name of ['智能客服','咨询这笔订单']) assert.equal(await btn(staff,name).count(),0)
    // 首次拿到待发货响应后延迟交付，停止等待。管理员发货后重试应返回新状态。
    let release,ready
    const gate=new Promise(r=>release=r), started=new Promise(r=>ready=r)
    const hold=async route=>{
      const response=await route.fetch()
      assert.equal((await response.json()).data.order.status,'PENDING_SHIPMENT')
      ready()
      await gate
      await route.fulfill({response}).catch(()=>{})
    }
    await page.route('**/ask',hold,{times:1})
    await input.fill('订单状态')
    await input.press('Enter')
    await started
    await btn(page,'停止').click()
    await act(staff,'确认发货','ship')
    await ask('','SHIPPED',first,true)
    release()
    await page.waitForTimeout(450)
    assert.match(await panel.locator('article:last-child').innerText(),/待收货/)
    await btn(page,'返回公共客服').click()
    await panel.getByText('有什么可以帮你？').waitFor()
    assert.equal(await panel.locator('article').count(),0)
    const faq=page.waitForResponse('**/support/faq')
    await input.fill('这单发货了吗')
    await input.press('Enter')
    const result=await faq
    assert.equal(result.request().headers().authorization,undefined)
    assert.equal((await result.json()).data.intent,'ORDER_REQUIRED')
    await page.keyboard.press('Escape')
    await panel.waitFor({state:'hidden'})
    // 不刷新浏览器，详情应已按客服查到的新状态重新加载。
    await act(page,'确认收货','receive')
    await open()
    await ask('订单状态','COMPLETED')
    await close()
    await page.setViewportSize({width:375,height:812})
    await page.getByText('← 返回订单列表').click()
    await page.locator('a[href="/orders/'+second+'"]').click()
    await open()
    await ask('这笔订单多少钱','PENDING_PAYMENT',second)
    await close()
    await act(page,'取消订单','cancel')
    await open()
    await ask('取消时间','CANCELLED',second)
    await page.locator('.el-message').first().waitFor({state:'hidden'})
    await panel.screenshot({path:'tests/frontend/screenshots/e32-mobile.png'})
    assert(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth &&
      !JSON.stringify([localStorage,sessionStorage]).includes('取消时间')))
    const logout=await page.request.post(base+'/api/auth/logout',{headers:{Authorization:'Bearer '+buyer}})
    assert.equal(logout.status(),200)
    await input.fill('订单状态')
    await input.press('Enter')
    await page.waitForURL(base+'/login')
    await btn(page,'智能客服').click()
    await panel.getByText('有什么可以帮你？').waitFor()
    assert.equal(await panel.locator('article').count(),0)
    assert.deepEqual(errors,[])
    console.log('desktop/mobile, admin, retry, stale response, mode, order switch, logout OK')
  } finally {await browser.close()}
}
run().catch(e=>{console.error(e);process.exitCode=1})
