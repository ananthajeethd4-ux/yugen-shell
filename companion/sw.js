"use strict";
const CACHE="yugen-companion-v2";
const FILES=["./","./index.html","./style.css","./app.js","./manifest.webmanifest","./icon-192.png","./icon-512.png"];
self.addEventListener("install",e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(FILES))));
self.addEventListener("activate",e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith("yugen-companion-")&&k!==CACHE).map(k=>caches.delete(k))))));
self.addEventListener("fetch",e=>{
  if(e.request.method!=="GET"||new URL(e.request.url).origin!==self.location.origin)return;
  if(!e.request.url.startsWith(self.registration.scope))return;
  const allowed=FILES.map(f=>new URL(f,self.registration.scope).href);
  if(!allowed.includes(e.request.url))return;
  e.respondWith(caches.match(e.request).then(hit=>hit||fetch(e.request)));
});
