// 只对已关闭外发的本地验收实例运行。使用项目外已有的 Playwright Core。
const assert = require('node:assert/strict')
const { chromium } = require('playwright-core')

async function main() {
  assert.equal(process.env.E1_OFFLINE, '1', '请先核实后端禁用真实模型，再设置 E1_OFFLINE=1')
  const port = Number(process.env.E1_PORT || 5173)
  const browser = await chromium.launch({channel:'chrome',args:['--disable-background-networking','--disable-breakpad']})
  try {
    const page = await browser.newPage({viewport:{width:375,height:850}})
    page.setDefaultTimeout(6000)
    const find = selector => page.locator(selector)
    const input = find('.compose textarea')
    const open = async () => { await find('.guide').click(); await input.waitFor() }
    let calls = 0
    page.on('request', request => { if (request.url().endsWith('/assistant/chat')) calls++ })
    async function ask(text) {
      await input.fill(text)
      const response = page.waitForResponse(r => r.url().endsWith('/assistant/chat'))
      await input.press('Enter')
      const r = await response
      assert(!r.request().headers().authorization)
      const {code,data} = await r.json()
      assert.equal(code,0)
      assert.equal(data.mode,'LOCAL')
      await find('.history article:last-child .answer').waitFor()
      return data
    }
    await page.goto('http://127.0.0.1:' + port)
    await open()
    const first = await ask('200元以内的黑色耳机')
    assert(first.products.length >= 2, '需预置两款在售黑色耳机')
    const second = first.products[1]
    const price = await ask('第二款多少钱？')
    assert.deepEqual(price.context.references,first.context.references)
    assert.equal(price.products[0].skuId,second.skuId)
    await find('.history article:first-child .pick').nth(1).click()
    await find('.offer').waitFor()
    assert(page.url().endsWith('/products/'+second.id+'?skuId='+second.skuId))
    assert((await find('.offer').innerText()).includes(second.price))
    await open()
    const white = (await ask('这款还有白色吗？')).products[0]
    assert.equal(white.id,second.id)
    assert.equal(white.color,'白色')
    await find('.history article:last-child .pick').click()
    await page.waitForURL('**/*?skuId='+white.skuId)
    await open()
    assert.equal((await ask('这款多少钱？')).products[0].skuId,white.skuId)
    const clear = page.getByRole('button',{name:'清空对话'})
    await clear.click()
    await page.route('**/assistant/chat', async route => {
      await new Promise(resolve=>setTimeout(resolve,800))
      await route.continue()
    })
    await input.fill('耳机')
    const returned = page.waitForResponse(r=>r.url().endsWith('/assistant/chat'))
    await input.press('Enter')
    await input.fill('鼠标')
    await input.press('Enter')
    await clear.click()
    await (await returned).finished()
    await page.waitForTimeout(200)
    assert.equal(calls,5)
    assert.equal(await find('.history article').count(),0)
    console.log('PASS: price, references, SKU, duplicate send, stale response')
  } finally { await browser.close() }
}
main().catch(error=>{ console.error(error); process.exitCode=1 })
