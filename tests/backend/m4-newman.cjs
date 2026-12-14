// 仅从 stdin 读取隔离测试会话，不输出环境变量和请求报文。
const newman = require('newman')
const env = JSON.parse(require('node:fs').readFileSync(0, 'utf8'))
const checks = [
  ['users/me', 'user', 0],
  ['users/me', 'invalid', 40102],
  ['admin/users', 'user', 40301],
  ['admin/users', 'admin', 0],
  ['products?keyword=%27%25', null, 0],
  ['products?size=101', null, 40001],
  ['admin/files/images', 'admin', 41301, 'multipart/form-data'],
  ['admin/files/images', 'admin', 40001, 'multipart/form-data; boundary=m4'],
  ['auth/logout', 'logoutUser', 0, 'application/json'],
  ['users/me', 'logoutUser', 40102],
]
const collection = {
  info: { name: 'M4', schema: 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json' },
  item: checks.map(([path, role, code, type]) => {
    const request = { method: type ? 'POST' : 'GET', url: '{{base}}/' + path, header: [] }
    if (role) request.header.push({ key: 'Authorization', value: 'Bearer {{' + role + '}}' })
    if (type) request.header.push({ key: 'Content-Type', value: type })
    if (type?.startsWith('multipart')) request.body = {
      mode: 'raw', raw: '--m4\r\nContent-Disposition: form-data; name="file"; filename="bad.png"\r\nContent-Type: image/png\r\n\r\nbad\r\n--m4--\r\n'
    }
    return { name: path + ' ' + code, request, event: [{ listen: 'test', script: { exec: [
      'pm.test("HTTP", () => pm.response.to.have.status(' + (Math.floor(code/100)||200) + '))',
      'pm.test("code", () => pm.expect(pm.response.json().code).to.eql(' + code + '))'
    ] } }] }
  })
}
const envVar = Object.entries({ ...env, invalid: 'invalid', base: 'http://127.0.0.1:18080/api' })
  .map(([key, value]) => ({key, value}))
for (const suite of [require('./M2.postman_collection.json'), require('./M3.postman_collection.json'), collection]) {
  newman.run({collection: suite, envVar, reporters: []}, (err, result) => {
    if (err) throw err
    const {requests, assertions} = result.run.stats
    console.log(suite.info.name, requests.total, assertions.total, result.run.failures.map(f => f.source.name))
    if (result.run.failures.length) process.exitCode = 1
  })
}
