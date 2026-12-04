(() => {
 let csrfToken=null;
 async function csrf(){const r=await fetch('/api/auth/csrf',{credentials:'same-origin',cache:'no-store'});const d=await r.json().catch(()=>({}));if(!r.ok||!d.token)throw new Error('Could not establish a secure session. Reload the page and try again.');csrfToken=d.token;return csrfToken;}
 async function request(url,options={}){const method=(options.method||'GET').toUpperCase(),headers=new Headers(options.headers||{});if(options.body!==undefined){headers.set('Content-Type','application/json');}if(!['GET','HEAD','OPTIONS'].includes(method))headers.set('X-XSRF-TOKEN',await csrf());const r=await fetch(url,{...options,method,headers,credentials:'same-origin',cache:'no-store',body:options.body===undefined?undefined:JSON.stringify(options.body)});if(r.status===204)return null;const data=await r.json().catch(()=>({}));if(!r.ok){const e=new Error(data.error||`Request failed (${r.status}).`);e.status=r.status;throw e;}return data;}
 async function user(){try{return await request('/api/auth/me');}catch(e){if(e.status===401)return null;throw e;}}
 window.NS={request,user,csrf};
})();
