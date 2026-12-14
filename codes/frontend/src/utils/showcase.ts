const images = import.meta.glob<string>('../assets/showcase/items*.webp', {
  eager:true, import:'default',
})

// 仅匹配初始化 SQL 中的 24 个原始路径，不修改接口对象。
export function illustration(cover:string,color?:string){
  const match=/^\/uploads\/0{30}([0-9a-f]{2})\.png$/.exec(cover)
  const id=match ? parseInt(match[1],16) : 0
  if(id<1 || id>24) return
  const offset=color?.includes('白')?4:color?.includes('黑')?0:undefined
  const index=offset===undefined?(id-1)%8:offset+(id-1)%4
  return images['../assets/showcase/items'+index+'.webp']
}
