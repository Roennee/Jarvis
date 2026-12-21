const fs=require('fs'),vm=require('vm'),assert=require('node:assert/strict');
class Element{
 constructor(){this.children=[];this.hidden=false;this.disabled=false;this.checked=true;this.value='';this.textContent='';this.classList={toggle(){}};this.dataset={};this.elements={backend:{value:'file'}}}
 append(...nodes){this.children.push(...nodes)}replaceChildren(...nodes){this.children=nodes}setAttribute(){}
}
(async()=>{
 const ids={},buttons=['check','fees','rewards'].map(name=>{const e=new Element();e.dataset.beesAction=name;return e});
 const get=id=>ids[id]??=(new Element());const calls=[],messages=[];let unreachable=false;
 const state={connected:true,process_running:false,credentials:{kraken_saved:true,backend:'file'},runtime:{phase:'stopped'},equity:'889.16',cash:'864',net:'-110.84',fees:'31',last_mark:'2026-12-12T13:47:43Z',days:[{day:'2026-12-11',equity:'890'},{day:'2026-12-12',equity:'889'}],bees:[{name:'trend',equity:'226',cash:'224',net:'-74',orders:95,assets:['SPACE'],review:'KEEP'}]};
 const ctx={window:{},document:{getElementById:get,createElement:()=>new Element(),createElementNS:()=>new Element(),querySelectorAll:()=>buttons,querySelector:()=>({hidden:false})},setInterval(){},Intl,Date,Number,Object,Math};
 vm.createContext(ctx);vm.runInContext(fs.readFileSync('bees-dashboard.js','utf8'),ctx);
 const ui=ctx.window.JarvisBees;
 ui.init({api:async(path,body)=>{if(unreachable)throw Error('offline');calls.push({path,body});if(body===undefined)return state;if(path.endsWith('/start'))state.process_running=true;if(path.endsWith('/stop'))state.process_running=false;return {ok:true}},toast:(...m)=>messages.push(m)});
 state.bees[0].trial={status:'observed_mixed',measurement_start_unix:1796282160,latest:{net_change_eur:'-2.37'}};
 state.review_details={bees:{trend:{message:'Zeitlimit beim Analysten erreicht',model:'gemini-3.8-flash',timeout_seconds:180,attempts:[{provider:'Strategy analyst',network_error:true,network_kind:'timeout'}],retry_not_before_unix:1800000000,reservations_24h:3}}};
 state.bees[0].entry_filter='rebound_confirmed';
 assert.equal(calls.length,0);await ui.refresh();assert.equal(calls.length,1);assert.equal(calls[0].body,undefined);
 assert(get('beesCards').children[0].children.some(e=>e.textContent==='Einstiegsfilter: Bestätigter Rebound'));
 assert(get('beesCards').children[0].children.some(e=>e.children.some(c=>c.textContent==='Zeitlimit beim Analysten erreicht')));
 assert(get('beesCards').children[0].children.some(e=>e.textContent.includes('Veränderung im Beobachtungszeitraum ab ')));
 assert(get('beesCards').children[0].children.some(e=>e.textContent.includes('seit Experimentstart')));
 assert.equal(get('beesStart').disabled,false);state.pending=true;await ui.refresh();assert.equal(get('beesStart').disabled,true);assert(buttons.every(b=>b.disabled));state.pending=false;
 await get('beesStart').onclick();assert.equal(calls.find(c=>c.body).path,'/api/bees/desktop/start');
 await get('beesStop').onclick();assert(calls.some(c=>c.path.endsWith('/stop')));
 const form=get('beesCredentials');for(const key of ['BEES_LIVE_API_KEY','BEES_LIVE_API_SECRET','GEMINI_API_KEY','TYPESAFE_API_KEY'])form.elements[key]={value:key.includes('LIVE')?'example':''};
 await form.onsubmit({preventDefault(){},currentTarget:form});
 assert.equal(form.elements.BEES_LIVE_API_KEY.value,'');assert(calls.some(c=>c.path.endsWith('/credentials')&&c.body.values.BEES_LIVE_API_KEY==='example'));
 await get('beesRestart').onclick();assert(calls.some(c=>c.path.endsWith('/restart')&&c.body.auto_rewards===true));
 state.control={active:true,phase:'stopping',message:'Neustart läuft'};state.stopping=true;await ui.refresh();
 assert.equal(get('beesRestart').disabled,true);assert.equal(get('beesStop').hidden,false);assert.equal(get('beesStop').disabled,false);
 delete state.control;unreachable=true;await assert.rejects(ui.refresh());
 assert.match(get('beesStatus').textContent,/Laufstatus unbekannt/);assert.equal(get('beesRestart').disabled,true);assert.equal(get('beesStart').disabled,true);
 unreachable=false;await ui.refresh();assert.equal(get('beesRestart').disabled,false);
 assert(get('beesSummary').children.length===4);assert(get('beesChart').children.length===2);
 console.log('Bees: read-only opening, pending gate, explicit start/stop, cards/chart and transient credential form passed.');
})().catch(e=>{console.error(e);process.exit(1)});
