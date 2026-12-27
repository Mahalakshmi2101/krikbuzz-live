const C='krikbuzz-v1';
self.addEventListener('fetch',e=>{
  const r=e.request, u=new URL(r.url);
  if(r.method!=='GET'||u.origin!==location.origin||u.pathname.startsWith('/api/auth'))return;
  e.respondWith(fetch(r).then(res=>{
    if(res.ok){const copy=res.clone(); caches.open(C).then(c=>c.put(r,copy));}
    return res;
  }).catch(()=>caches.match(r)));
});
