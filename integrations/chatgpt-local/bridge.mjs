// Personal, local Windows integration. No tokens are returned to Java or the browser.
import { createChatGPT } from './devkit/packages/local/dist/index.js';
import { spawn } from 'node:child_process';
import { homedir } from 'node:os';
import { join } from 'node:path';

const commands = {
  encrypt: 'Add-Type -AssemblyName System.Security; $b=[Convert]::FromBase64String([Console]::In.ReadToEnd()); $r=[Security.Cryptography.ProtectedData]::Protect($b,$null,[Security.Cryptography.DataProtectionScope]::CurrentUser); [Console]::Write([Convert]::ToBase64String($r))',
  decrypt: 'Add-Type -AssemblyName System.Security; $b=[Convert]::FromBase64String([Console]::In.ReadToEnd()); $r=[Security.Cryptography.ProtectedData]::Unprotect($b,$null,[Security.Cryptography.DataProtectionScope]::CurrentUser); [Console]::Write([Convert]::ToBase64String($r))'
};
function dpapi(operation, value) {
  return new Promise((resolve, reject) => {
    const child = spawn('powershell.exe', ['-NoProfile','-NonInteractive','-Command',commands[operation]], {windowsHide:true, stdio:['pipe','pipe','ignore']});
    let output = '';
    const timer = setTimeout(() => { child.kill(); reject(new Error('Credential protection timed out')); }, 15000);
    child.stdout.setEncoding('utf8');
    child.stdout.on('data', chunk => { output += chunk; });
    child.on('error', error => { clearTimeout(timer); reject(error); });
    child.on('close', code => {
      clearTimeout(timer);
      if (code !== 0 || !output.trim()) reject(new Error('Windows credential protection failed'));
      else resolve(Buffer.from(output.trim(), 'base64'));
    });
    child.stdin.on('error', () => {});
    child.stdin.end(Buffer.from(value).toString('base64'));
  });
}
const encryption = {
  id:'windows-dpapi-current-user-v1',
  isAvailable: () => process.platform === 'win32',
  encrypt: value => dpapi('encrypt', Buffer.from(value,'utf8')),
  decrypt: async value => (await dpapi('decrypt',value)).toString('utf8')
};
const chunks=[];
for await (const chunk of process.stdin) chunks.push(chunk);
try {
  if (process.platform !== 'win32') throw new Error('Windows only');
  const req=JSON.parse(Buffer.concat(chunks).toString('utf8'));
  if (!/^[1-9][0-9]{0,18}$/.test(String(req.userId))) throw new Error('Invalid local user');
  const chatgpt=createChatGPT({
    appName:'Sports Training Assistant', appId:'sports-training-assistant',
    redirectPort:0, sendHostId:true, credentialEncryption:encryption,
    storageDir:join(homedir(),'AppData','Local','SportsTrainingAssistant','chatgpt',String(req.userId))
  });
  const safe = s => ({connected:s.status==='connected',sharing:s.sharing===true});
  let result;
  if(req.action==='status') result=safe(await chatgpt.getSession());
  else if(req.action==='connect') result=safe(await chatgpt.signIn({reconsent:true,signal:AbortSignal.timeout(180000)}));
  else if(req.action==='disconnect') { await chatgpt.disconnect(); result=safe(await chatgpt.getSession()); }
  else if(req.action==='infer') {
    const session=await chatgpt.getSession();
    if(!session.sharing) throw new Error('sharing_not_enabled');
    const models=await chatgpt.listModels({signal:AbortSignal.timeout(30000)});
    const selected=models.find(m=>m.slug===req.model)||models.find(m=>m.slug.includes('mini'))||models[0];
    if(!selected) throw new Error('no_models');
    const response=await chatgpt.streamResponse({model:selected.slug,input:req.input,instructions:req.instructions,signal:AbortSignal.timeout(180000)});
    result={text:response.text,model:selected.slug};
  } else throw new Error('Invalid operation');
  console.log(JSON.stringify({ok:true,...result}));
} catch(error) {
  // Never expose provider errors containing private training data or credentials.
  const code=typeof error?.code==='string'&&/^[a-z0-9_]{1,80}$/.test(error.code)?error.code:'local_connection_failed';
  console.log(JSON.stringify({ok:false,error:code}));
}
