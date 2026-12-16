// 只对交接记录中的本机隔离实例运行，等待上一次限流窗口结束。
const assert = require('node:assert/strict')
const http = require('node:http')
const faq = '/api/support/faq'
async function check(port, body, code=0, path=faq, method='POST', invalidToken=false) {
  const headers = {'Content-Type':'application/json'}
  if (invalidToken) headers.Authorization = 'Bearer invalid'
  const res = await fetch('http://127.0.0.1:'+port+path, {
    method, headers, body:method==='GET'?undefined:typeof body==='string'?body:JSON.stringify(body)
  })
  assert.equal(res.status, code ? Math.floor(code/100) : 200)
  const reply = await res.json()
  assert.equal(reply.code,code)
  if (code) assert.equal(reply.data,null)
  return reply.data
}
async function main() {
  const q = {message:'如何取消订单'}
  const reply = await check(18091,q,0,faq,'POST',true)
  assert.equal(reply.topicId,'ORDER_CANCEL')
  assert.equal(reply.mode,'LOCAL')
  assert.deepEqual(reply.evidence,[{id:'ORDER_CANCEL',title:'订单取消规则'}])
  assert(!JSON.stringify(reply).includes('sources'))
  assert.equal((await check(18091,{message:'怎么操作',topicId:'OLD'})).topicId,null)
  await check(18091,{message:'字'.repeat(300)})
  for (const bad of [{},{message:'　 '},{message:'字'.repeat(301)},{message:1},{...q,topicId:2},
      ...['userId','status','amount','receiver','model','orderId'].map(key=>({...q,[key]:'x'})),
      '{','{"message":"a","message":"b"}','{"message":"x"}{}'])
    await check(18091,bad,40001)
  await check(18091,null,40102,faq,'GET')
  await check(18091,q,40102,faq+'/extra')
  await check(18091,null,40102,'/api/orders','GET')
  console.log('FAQ anonymous / strict validation / protected paths OK')
  await check(18092,q,50302)
  assert((await check(18092,null,0,'/api/categories','GET')).length)
  assert((await check(18092,{message:'耳机'},0,'/api/assistant/chat')).products.length)
  console.log('damaged knowledge: 50302 / catalog and guide OK')
  let calls=0
  const server=http.createServer((req,res)=>{ calls++; res.writeHead(500);res.end() })
  await new Promise(resolve=>server.listen(18991,'127.0.0.1',resolve))
  try {
    for(const port of [18093,18094]) {
      for(let i=0;i<20;i++) assert.equal((await check(port,q)).mode,'LOCAL')
      await check(port,q,42902)
      assert.equal(calls,0)
      console.log(port,'20 accepted, 21st 42902, upstream 0')
    }
    assert((await check(18094,{message:'耳机'},0,'/api/assistant/chat')).products.length)
    assert(calls>0)
    console.log('independent guide quota and local listener positive control OK')
  } finally { server.close() }
}
main().catch(e=>{console.error(e);process.exitCode=1})
