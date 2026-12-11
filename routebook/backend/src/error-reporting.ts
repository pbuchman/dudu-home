import { request } from 'node:https';
import { createTransport, NodeClient, Scope } from '@sentry/node';
import type { ReportingConfig } from './config.js';
import type { ErrorSurface } from './server.js';

const messages: Record<ErrorSurface,string> = {
  ingest:'Unexpected Routebook ingest failure',
  private_api:'Unexpected Routebook private API failure',
};
const deadlineMs=1500;
const maxInFlight=4;

export function createErrorReporter(config?:ReportingConfig): ((surface:ErrorSurface)=>void) | undefined {
  if(!config)return undefined;
  const endpoint=new URL(`/api/${config.project_id}/envelope/`,config.origin);
  const auth=`Sentry sentry_version=7, sentry_key=${new URL(config.dsn).username}`;
  const client=new NodeClient({
    dsn:config.dsn, environment:config.environment, release:config.release,
    integrations:[], sendDefaultPii:false, sendClientReports:false,
    stackParser:()=>[],
    beforeSend(event){
      const surface=event.tags?.surface;
      if(surface!=='ingest'&&surface!=='private_api')return null;
      return {
        type:undefined, event_id:event.event_id, timestamp:event.timestamp, level:'error', platform:'node',
        environment:config.environment, release:config.release, message:messages[surface],
        tags:{surface}, fingerprint:['routebook-backend',surface],
      };
    },
    transport:options=>createTransport({...options,bufferSize:maxInFlight},({body})=>new Promise((resolve,reject)=>{
      // Direct Node HTTPS: no SDK proxy environment, redirect following, or retries.
      const req=request(endpoint,{
        method:'POST',agent:false,rejectUnauthorized:true,signal:AbortSignal.timeout(deadlineMs),
        headers:{'content-type':'application/x-sentry-envelope','x-sentry-auth':auth},
      },res=>{
        res.once('error',reject);
        res.once('end',()=>resolve({statusCode:res.statusCode}));
        res.resume();
      });
      req.once('error',reject);
      req.end(body);
    })),
  });
  return surface=>{
    if(surface!=='ingest'&&surface!=='private_api')return;
    client.captureEvent({message:messages[surface],level:'error',tags:{surface}},undefined,new Scope());
  };
}
