const CACHE='kasir-warung-shell-v102';
const FILES=['./','./index.html','./manifest.webmanifest'];
self.addEventListener('install',event=>{
  event.waitUntil(caches.open(CACHE).then(cache=>cache.addAll(FILES)).then(()=>self.skipWaiting()));
});
self.addEventListener('activate',event=>{
  event.waitUntil(caches.keys().then(keys=>Promise.all(
    keys.filter(key=>key.startsWith('kasir-warung-shell-')&&key!==CACHE).map(key=>caches.delete(key))
  )).then(()=>self.clients.claim()));
});
self.addEventListener('fetch',event=>{
  if(event.request.method!=='GET'||new URL(event.request.url).origin!==self.location.origin)return;
  if(event.request.mode==='navigate'){
    event.respondWith(fetch(new Request(event.request,{cache:'no-store'})).then(async response=>{
      if(response.ok){
        const cache=await caches.open(CACHE);
        const rootUrl=new URL('./',self.registration.scope).href;
        const indexUrl=new URL('./index.html',self.registration.scope).href;
        await cache.put(indexUrl,response.clone());
        await cache.put(rootUrl,response.clone());
      }
      return response;
    }).catch(async()=>{
      const cached=await caches.match(event.request);
      return cached||caches.match(new URL('./index.html',self.registration.scope).href);
    }));
    return;
  }
  event.respondWith(caches.match(event.request).then(cached=>cached||fetch(event.request).then(response=>{
    if(response.ok){
      const copy=response.clone();
      caches.open(CACHE).then(cache=>cache.put(event.request,copy));
    }
    return response;
  }).catch(()=>caches.match(new URL('./index.html',self.registration.scope).href))));
});
