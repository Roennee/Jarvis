/* Same-origin UI only: no account query, secret storage or automatic trade start. */
'use strict';
window.JarvisBees=(()=>{
 let api,toast,busy=false,latest=null,polling=false;
 const $=id=>document.getElementById(id);
 const node=(tag,text,cls)=>{const e=document.createElement(tag);e.textContent=text??'';if(cls)e.className=cls;return e};
 const money=v=>new Intl.NumberFormat('de-CH',{style:'currency',currency:'EUR'}).format(Number(v));
 const date=v=>v?new Intl.DateTimeFormat('de-CH',{dateStyle:'medium',timeStyle:'short',timeZone:'Europe/Zurich'}).format(new Date(v)):'noch kein Stand';
 const signed=v=>(Number(v)>0?'+':'')+money(v);
 const metric=(name,value)=>{const d=node('div','','bees-metric');d.append(node('small',name),node('strong',value));return d};
 function chart(days){
  const box=$('beesChart');box.replaceChildren();
  if(!days?.length){box.append(node('p','Noch kein gespeicherter Tagesverlauf.','bees-caption'));return}
  const svg=document.createElementNS('http://www.w3.org/2000/svg','svg');svg.setAttribute('viewBox','0 0 700 100');svg.setAttribute('role','img');svg.setAttribute('aria-label','Gespeicherter Portfolioverlauf, letzte '+days.length+' Tage');
  const values=days.map(d=>Number(d.equity)),lo=Math.min(...values),span=Math.max(...values)-lo||1;
  const line=document.createElementNS(svg.namespaceURI,'polyline');line.setAttribute('points',values.map((v,i)=>`${8+i*684/Math.max(1,values.length-1)},${90-(v-lo)/span*80}`).join(' '));svg.append(line);
  box.append(node('small','GESPEICHERTER VERLAUF · '+days[0].day+' — '+days.at(-1).day),svg);
 }
 const reviewLabels={KEEP:'Strategie beibehalten',ADOPT_PROPOSAL:'Strategie angepasst',analyst_pending:'Strategieprüfung läuft',review_failed_current_preserved:'Strategieprüfung fehlgeschlagen'};
 const trialLabels={observed_positive_vs_both:'Positiver Beobachtungszeitraum',observed_negative_vs_both:'Negativer Beobachtungszeitraum',observed_mixed:'Gemischter Beobachtungszeitraum',collecting:'Beobachtungszeitraum läuft',no_prospective_measurement_yet:'Noch kein neuer Messzeitraum'};
 function render(d){
  latest=d;
  const connected=d.connected,active=d.process_running,external=d.external_runner;
  $('beesConnect').hidden=!!connected;
  $('beesRestart').hidden=!connected;
  $('beesRestart').disabled=busy||!!d.control?.active||!!d.pending||!!d.state_error||!d.credentials?.kraken_saved||!!external||(active&&d.process_kind!=='watch');
  $('beesStart').hidden=!connected||!!active||!!external;
  $('beesStop').hidden=!connected||(!d.control?.active&&(!active||d.process_kind!=='watch'));
  $('beesStart').disabled=busy||!!d.control?.active||!!d.pending||!!d.state_error||!d.credentials?.kraken_saved;
  $('beesStop').disabled=busy||(!d.control?.active&&!!d.stopping);
  $('beesConnect').disabled=busy;
  const state=d.runtime||{};
  let label=!connected?d.message:d.state_error?d.state_error:d.pending?'Gesperrt · ungeklärte Order':d.group_stopped?'Gruppen-Risikolimit erreicht':external?'Bisheriger Terminal-Lauf aktiv · dort einmal Ctrl+C':active?(d.stopping?'Wird gestoppt …':d.process_kind==='watch'?'LIVE läuft · echtes Geld':'Kontoprüfung läuft …'):'Handel gestoppt';
  if(active&&state.phase==='public_data_paused')label='Marktdaten pausiert · Bewertung und Risikoausstiege derzeit nicht möglich';
  if(active&&state.phase==='reconciling_rewards')label='Prämien werden mit Kontobelegen geprüft …';
  if(connected&&!active&&!external&&state.phase==='halted')label='Angehalten · '+(state.message||'Kontohinweis prüfen');
  if(d.control?.active)label=d.control.message;
  else if(d.control?.phase==='failed'&&!active)label=d.control.message;
  $('beesStatus').textContent=label;$('beesStatus').classList.toggle('bees-warning',!!d.pending||state.phase==='halted');
  document.querySelectorAll('[data-bees-action]').forEach(b=>b.disabled=busy||!!d.control?.active||!connected||active||external||!!d.pending||!d.credentials?.kraken_saved);
  if(!connected){$('beesSummary').replaceChildren();$('beesCards').replaceChildren();$('beesChart').replaceChildren();$('beesTimestamp').textContent='Die Anzeige unten bleibt eine gespeicherte Momentaufnahme.';return}
  if(d.state_error)return;
  $('beesSummary').replaceChildren(metric('PORTFOLIO',money(d.equity)),metric('NETTO SEIT START',signed(d.net)),metric('CASH',money(d.cash)),metric('BEZAHLTE GEBÜHREN',money(d.fees)));
  chart(d.days);
  $('beesCards').replaceChildren(...(d.bees||[]).map(b=>{
   const card=node('article','','bees-card');card.append(node('h3',b.name),node('strong',money(b.equity)),node('p',signed(b.net)+' seit Experimentstart',Number(b.net)<0?'bees-negative':'bees-positive'),node('p','Cash '+money(b.cash)+' · '+b.orders+' Orders'),node('p',b.assets.length?b.assets.join(' · '):'Cash'));
   card.append(node('small',b.stopped?'Risikolimit erreicht · Bee gestoppt':(reviewLabels[b.review]||b.review||'Periodischer Pilot')+' · '+(b.strategy||'Parrondo')));
   const entryFilters={standard:'Standard',trend_confirmed:'Bestätigter Trend',rebound_confirmed:'Bestätigter Rebound'};
   if(entryFilters[b.entry_filter])card.append(node('p','Einstiegsfilter: '+entryFilters[b.entry_filter]));
   const review=d.review_details?.bees?.[b.name];
   if(review){
    const detail=node('details','','bees-review');detail.append(node('summary',b.review==='review_failed_current_preserved'?review.message:'Strategieprüfung · Details'));
    detail.append(node('p',review.message));
    if(review.time)detail.append(node('small','Bericht: '+date(review.time)));
    if(review.saved_status&&review.saved_status!==b.review)detail.append(node('p','Status wurde aktualisiert. Anzeige erneut laden.'));
    if(review.model)detail.append(node('p','Analyst: '+review.model+(review.timeout_seconds?' · Zeitlimit '+review.timeout_seconds+' s':'')));
    if(review.analyst_selection==='previously_validated_after_transient_failure')detail.append(node('p','Ausweichmodell: für diese Bee zuvor vollständig geprüft.'));
    if(review.analyst_selection==='no_verified_alternative')detail.append(node('p','Kein zuvor vollständig geprüftes Ausweichmodell gespeichert.'));
    for(const attempt of review.attempts||[])detail.append(node('p',(attempt.provider==='Strategy analyst'?'Analyst':'Jev')+': '+(attempt.http?'HTTP '+attempt.http:attempt.network_kind==='timeout'?'Zeitlimit erreicht':attempt.network_error?'Verbindung fehlgeschlagen':'keine HTTP-Angabe')));
    if(review.validation)detail.append(node('p','Ausgabeprüfung: '+review.validation));
    if(review.alternative_offered!==undefined)detail.append(node('p','Andere Strategie vorgeschlagen: '+(review.alternative_offered?'ja':'nein')));
    if(review.retry_not_before_unix)detail.append(node('p','Nächster Versuch frühestens: '+date(new Date(review.retry_not_before_unix*1000))+' · bei laufendem Watcher und erfolgreicher Kontoprüfung.'));
    if(review.reservations_24h!==undefined)detail.append(node('small','Reservierte Prüfungen im letzten Tag: '+review.reservations_24h+'/3'));
    card.append(detail);
   }
   if(b.trial){
    card.append(node('p',trialLabels[b.trial.status]||'Lernversuch dokumentiert','bees-caption'));
    if(b.trial.latest?.net_change_eur!==undefined){
     const start=b.trial.measurement_start_unix;
     const beginning=typeof start==='number'&&Number.isFinite(start)?' ab '+date(new Date(start*1000)):' (Beginn nicht gespeichert)';
     card.append(node('p','Veränderung im Beobachtungszeitraum'+beginning+': '+signed(b.trial.latest.net_change_eur),'bees-caption'));
     card.append(node('small','Teilzeitraum des Experiments. Das Gesamtergebnis seit Experimentstart steht oben; ältere Verluste bleiben enthalten.'));
    }
   }
   return card;
  }));
  $('beesMessages').textContent=(d.messages||[]).join('\n')||state.message||'Noch keine Meldungen dieses Dienstes.';
  const fee=d.fee?.valid?'Gebühren gültig bis '+date(d.fee.expires):'Gebühren fehlen/abgelaufen · neue Käufe gesperrt';
  $('beesTimestamp').textContent='Bewertungsstand: '+date(d.last_mark)+' · Letzte Analyse: '+date(d.last_analysis)+'. '+fee+'. Gebühren sind im Netto enthalten; persönliche Bestände und KI-Kosten sind ausgeschlossen.';
  if(d.credentials?.backend)$('beesCredentials').elements.backend.value=d.credentials.backend;
 }
 async function refresh(){if(polling)return;polling=true;try{render(await api('/api/bees/dashboard'))}catch(error){$('beesStatus').textContent='PC/Bees-Dienst nicht erreichbar · Laufstatus unbekannt.';$('beesStatus').classList.toggle('bees-warning',true);for(const id of ['beesStart','beesStop','beesRestart','beesConnect'])$(id).disabled=true;document.querySelectorAll('[data-bees-action]').forEach(b=>b.disabled=true);throw error}finally{polling=false}}
 async function action(name,body={}){
  if(busy)return;busy=true;if(latest)render(latest);
  try{await api('/api/bees/desktop/'+name,body);toast(name==='service-start'?'Bees-Dienst startet. Handel bleibt gestoppt.':'Aktion angefordert.');await refresh()}
  catch(e){toast(e.message,true)}finally{busy=false;if(latest)render(latest)}
 }
 function init(options){
  ({api,toast}=options);
  $('beesConnect').onclick=()=>action('service-start');
  $('beesStart').onclick=()=>action('start',{auto_fees:$('beesAutoFees').checked,auto_rewards:$('beesAutoRewards').checked});
  $('beesStop').onclick=()=>action('stop');
  $('beesRestart').onclick=()=>action('restart',{auto_fees:$('beesAutoFees').checked,auto_rewards:$('beesAutoRewards').checked});
  $('beesSettings').onclick=()=>{$('beesAccess').open=!$('beesAccess').open};
  document.querySelectorAll('[data-bees-action]').forEach(b=>b.onclick=()=>action(b.dataset.beesAction));
  $('beesCredentials').onsubmit=async event=>{
   event.preventDefault();if(busy)return;const form=event.currentTarget,values={};
   for(const key of ['BEES_LIVE_API_KEY','BEES_LIVE_API_SECRET','GEMINI_API_KEY','TYPESAFE_API_KEY']){const value=form.elements[key].value;if(value)values[key]=value}
   const backend=form.elements.backend.value;
   // Clear password fields even when a write fails; do not retain keys in DOM/storage.
   for(const key of Object.keys(values))form.elements[key].value='';
   await action('credentials',{values,backend});
  };
  setInterval(()=>{if(!document.hidden&&!document.querySelector('[data-view="invest"]').hidden)refresh().catch(()=>{})},5000);
 }
 return {init,refresh};
})();
