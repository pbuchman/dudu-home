import { test } from 'node:test';
import assert from 'node:assert/strict';
import { execFileSync, spawn } from 'node:child_process';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { createServer } from 'node:https';
import { tmpdir } from 'node:os';
import { join } from 'node:path';
import { createErrorReporter } from '../src/error-reporting.js';

test('reporting absent does not create a sender',()=>{
  assert.equal(createErrorReporter(),undefined);
});

test('scoped SDK sends only projected events over bounded direct HTTPS',async()=>{
  const dir=await mkdtemp(join(tmpdir(),'routebook-reporting-tls-'));
  const cert=join(dir,'cert.pem'), key=join(dir,'key.pem');
  const release='a'.repeat(40), fakeKey='1'.repeat(32);
  try{
    execFileSync('openssl',['req','-x509','-newkey','rsa:2048','-nodes','-days','1',
      '-subj','/CN=localhost','-addext','subjectAltName=IP:127.0.0.1','-keyout',key,'-out',cert],{stdio:'ignore'});
    const received:{body:string;url?:string;auth?:string}[]=[];
    const server=createServer({key:await readFile(key),cert:await readFile(cert)},(req,res)=>{
      const chunks:Buffer[]=[];
      req.on('data',chunk=>chunks.push(chunk));
      req.on('end',()=>{
        received.push({body:Buffer.concat(chunks).toString('utf8'),url:req.url,auth:req.headers['x-sentry-auth'] as string});
        if(received.length===1){res.writeHead(308,{location:'/must-not-follow'});res.end();}
        // Remaining requests deliberately hang until the sender's bounded deadline.
      });
    });
    await new Promise<void>(resolve=>server.listen(0,'127.0.0.1',resolve));
    try{
      const address=server.address();assert.ok(address&&typeof address!=='string');
      const origin=`https://127.0.0.1:${address.port}`;
      const script=`
        import { getGlobalScope } from '@sentry/node';
        import { createErrorReporter } from './src/error-reporting.ts';
        import { createServers } from './src/server.ts';
        import { MemoryStore,fixtureDevice } from './tests/helpers.ts';
        import assert from 'node:assert/strict';
        getGlobalScope().setUser({id:'synthetic-do-not-export'});
        getGlobalScope().setTag('private_marker','synthetic-do-not-export');
        const config={dsn:'https://${fakeKey}@127.0.0.1:${address.port}/42',origin:'${origin}',project_id:42,environment:'staging',release:'${release}'};
        const store=new MemoryStore();
        store.latestSnapshot=async()=>{throw Error('synthetic-do-not-export');};
        const {publicApp,privateApp}=createServers(store,{devices:[],reportUnexpected:createErrorReporter(config)});
        try {
          const replies=await Promise.all(Array.from({length:20},()=>privateApp.inject('/v1/latest?device_id='+fixtureDevice)));
          for(const reply of replies){assert.equal(reply.statusCode,503);assert.equal(reply.headers['retry-after'],'2');}
        } finally {await publicApp.close();await privateApp.close();}
      `;
      const run=async(trustFixture:boolean)=>{
        const child=spawn(process.execPath,['--import','tsx','--input-type=module','-e',script],
          {env:{...process.env,NODE_TLS_REJECT_UNAUTHORIZED:'0',NODE_EXTRA_CA_CERTS:trustFixture?cert:''},stdio:'ignore'});
        const status=await new Promise<number|null>((resolve,reject)=>{
          const timeout=setTimeout(()=>{child.kill();reject(Error('HTTPS transport did not terminate'));},5000);
          child.once('error',error=>{clearTimeout(timeout);reject(error);});
          child.once('exit',code=>{clearTimeout(timeout);resolve(code);});
        });
        assert.equal(status,0);
      };
      await run(false);
      assert.equal(received.length,0,'ambient TLS disable must not authorize an untrusted peer');
      await run(true);
      assert.ok(received.length>0&&received.length<=4);
      for(const row of received){
        assert.equal(row.url,'/api/42/envelope/');
        assert.equal(row.auth,`Sentry sentry_version=7, sentry_key=${fakeKey}`);
        assert.doesNotMatch(row.body,/synthetic-do-not-export|private_marker/);
        const lines=row.body.trimEnd().split('\n');assert.equal(lines.length,3);
        const [header,item,event]=lines.map(line=>JSON.parse(line));
        assert.equal(item.type,'event');assert.match(event.event_id,/^[a-f0-9]{32}$/);
        assert.equal(header.event_id,event.event_id);
        assert.equal(event.message,'Unexpected Routebook private API failure');
        assert.equal(event.environment,'staging');assert.equal(event.release,release);
        assert.deepEqual(event.tags,{surface:'private_api'});
        assert.deepEqual(event.fingerprint,['routebook-backend','private_api']);
        assert.deepEqual(Object.keys(event).sort(),['environment','event_id','fingerprint','level','message','platform','release','sdk','tags','timestamp']);
      }
    }finally{server.closeAllConnections();await new Promise<void>(resolve=>server.close(()=>resolve()));}
  }finally{await rm(dir,{recursive:true,force:true});}
});
