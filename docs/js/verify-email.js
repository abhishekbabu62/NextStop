(() => {
 const token=new URLSearchParams(location.search).get('token'),button=document.getElementById('verifyButton'),message=document.getElementById('message');
 button.addEventListener('click',async()=>{button.disabled=true;try{if(!token)throw Error('This verification link is invalid or expired.');await NS.request('/api/auth/verify-email',{method:'POST',body:{token}});message.textContent='Email verified. Verify your phone with the SMS code before booking.';}catch(e){message.textContent=e.message;button.disabled=false;}});
})();
