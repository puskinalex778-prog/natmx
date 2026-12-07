/* Смена! 2.1 — чистая логика календаря. O = выходной (совместимость с 1.x), R = отсыпной. */
(function(root,factory){const api=factory();if(typeof module==='object'&&module.exports)module.exports=api;else root.SmenaCore=api;})(typeof globalThis!=='undefined'?globalThis:this,function(){
'use strict';
const TYPES={D:{name:'Дневная',short:'Д',icon:'☀️'},N:{name:'Ночная',short:'Н',icon:'🌙'},R:{name:'Отсыпной',short:'О',icon:'💤'},O:{name:'Выходной',short:'В',icon:'🛋️'},V:{name:'Отпуск',short:'ОТП',icon:'🏖️'},S:{name:'Больничный',short:'Б',icon:'🩺'}};
const pad=n=>String(n).padStart(2,'0');
const key=d=>`${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}`;
const parse=s=>{const [y,m,d]=s.split('-').map(Number);return new Date(y,m-1,d,12);};
const validDate=s=>typeof s==='string'&&/^\d{4}-\d{2}-\d{2}$/.test(s)&&key(parse(s))===s&&+s.slice(0,4)>=1900&&+s.slice(0,4)<=2199;
const addDays=(d,n)=>new Date(d.getFullYear(),d.getMonth(),d.getDate()+n,12);
const utcDay=s=>{const [y,m,d]=s.split('-').map(Number);return Date.UTC(y,m-1,d)/86400000;};
const defaults=()=>({schema:3,animations:true,secondLead:15,personalReminders:{},checklist:[],cycle:['D','N','R','O'],startDate:key(new Date()),dayStart:'08:00',dayEnd:'20:00',nightStart:'20:00',nightEnd:'08:00',lead:60,eveEnabled:true,eveTime:'20:00',overrides:{},notes:{},payments:{},swaps:{},salaryDay:10,advanceDay:25,payEnabled:false,payWeekend:'none',payReminder:true,hourRate:0,nightBonus:0,breakMinutes:0,monthlyNorm:160,theme:'auto',compact:false,showIcons:true});
const object=x=>x!==null&&typeof x==='object'&&!Array.isArray(x);
function normalize(raw){
 if(!object(raw))throw Error('Неверный формат данных.');
 const s={...defaults(),...raw,schema:3};
 if(!Array.isArray(s.cycle)||!s.cycle.length||s.cycle.length>62||s.cycle.some(c=>!['D','N','R','O'].includes(c)))throw Error('Цикл должен содержать от 1 до 62 дней.');
 if(!validDate(s.startDate))throw Error('Некорректная дата начала цикла.');
 for(const id of ['dayStart','dayEnd','nightStart','nightEnd','eveTime'])if(typeof s[id]!=='string'||!/^([01]\d|2[0-3]):[0-5]\d$/.test(s[id]))throw Error('Проверь время смен и напоминаний.');
 for(const [id,min,max] of [['lead',0,1440],['secondLead',0,1440],['salaryDay',1,31],['advanceDay',1,31],['hourRate',0,1000000],['nightBonus',0,1000],['breakMinutes',0,1440],['monthlyNorm',0,1000]]){s[id]=Number(s[id]);if(!Number.isFinite(s[id])||s[id]<min||s[id]>max)throw Error('Проверь числовые настройки: '+id);}
 for(const id of ['lead','secondLead','salaryDay','advanceDay','breakMinutes'])if(!Number.isInteger(s[id]))throw Error('Нужны целые числа: '+id);
 for(const id of ['animations','eveEnabled','payEnabled','payReminder','compact','showIcons'])if(typeof s[id]!=='boolean')throw Error('Некорректный переключатель: '+id);
 if(!['auto','light','dark'].includes(s.theme)||!['none','previous','next'].includes(s.payWeekend))throw Error('Некорректные настройки оформления или выплат.');
 for(const id of ['overrides','notes','payments','swaps','personalReminders'])if(!object(s[id]))throw Error('Повреждён раздел: '+id);
 for(const [date,c] of Object.entries(s.overrides))if(!validDate(date)||!Object.hasOwn(TYPES,c))throw Error('Некорректная отметка смены.');
 for(const [date,text] of Object.entries(s.notes))if(!validDate(date)||typeof text!=='string'||text.length>500)throw Error('Некорректная заметка (не более 500 символов).');
 for(const [date,items] of Object.entries(s.payments))if(!validDate(date)||!Array.isArray(items)||items.some(x=>!['salary','advance'].includes(x)))throw Error('Некорректные отметки выплат.');
 for(const [date,to] of Object.entries(s.swaps))if(!validDate(date)||!validDate(to)||s.swaps[to]!==date||to===date)throw Error('Некорректная пара обмена.');
 for(const [date,r] of Object.entries(s.personalReminders))if(!validDate(date)||!object(r)||typeof r.text!=='string'||!r.text.trim()||r.text.length>150||typeof r.time!=='string'||!/^([01]\d|2[0-3]):[0-5]\d$/.test(r.time))throw Error('Проверь личное напоминание: время и текст до 150 символов.');
 if(!Array.isArray(s.checklist)||s.checklist.length>20||s.checklist.some(t=>!object(t)||typeof t.text!=='string'||!t.text.trim()||t.text.length>100||typeof t.done!=='boolean'))throw Error('В списке сборов — до 20 пунктов, каждый до 100 символов.');
 return s;
}
function parseCycle(text){
 const map={'Д':'D','ДЕНЬ':'D',D:'D','Н':'N','НОЧЬ':'N',N:'N','О':'R','ОТСЫПНОЙ':'R',R:'R','В':'O','ВЫХОДНОЙ':'O',O:'O'};
 const upper=text.trim().toUpperCase();
 const tokens=/^[ДНОВ]+$/.test(upper)?upper.split(''):upper.split(/[,\s;→/–—-]+/).filter(Boolean);
 const cycle=tokens.map(c=>map[c]);if(!cycle.length||cycle.length>62||cycle.some(c=>!c))throw Error('Введи до 62 дней: Д — день, Н — ночь, О — отсыпной, В — выходной.');return cycle;
}
const shift=(s,date)=>s.overrides[date]||s.cycle[((utcDay(date)-utcDay(s.startDate))%s.cycle.length+s.cycle.length)%s.cycle.length];
const minutes=t=>{const [h,m]=t.split(':').map(Number);return h*60+m;};
function hours(s,c){if(c!=='D'&&c!=='N')return 0;const a=minutes(c==='N'?s.nightStart:s.dayStart),b=minutes(c==='N'?s.nightEnd:s.dayEnd);return Math.max(0,(((b-a+1440)%1440)||1440)-s.breakMinutes)/60;}
function estimate(s,c){return hours(s,c)*s.hourRate*(c==='N'?1+s.nightBonus/100:1);}
function stats(s,y,m){const out={D:0,N:0,R:0,O:0,V:0,S:0,work:0,hours:0,estimate:0};for(let d=1;d<=new Date(y,m+1,0).getDate();d++){const c=shift(s,key(new Date(y,m,d)));out[c]++;out.hours+=hours(s,c);out.estimate+=estimate(s,c);}out.work=out.D+out.N;return out;}
function payDate(s,y,m,day){let d=new Date(y,m,Math.min(day,new Date(y,m+1,0).getDate()),12);if(s.payWeekend!=='none'){const direction=s.payWeekend==='previous'?-1:1;while([0,6].includes(d.getDay()))d=addDays(d,direction);}return key(d);}
function payments(s,date){const result=new Set(s.payments[date]||[]);if(s.payEnabled){const d=parse(date);for(let delta=-1;delta<=1;delta++){const m=new Date(d.getFullYear(),d.getMonth()+delta,1);if(payDate(s,m.getFullYear(),m.getMonth(),s.salaryDay)===date)result.add('salary');if(payDate(s,m.getFullYear(),m.getMonth(),s.advanceDay)===date)result.add('advance');}}return [...result];}
function clearSwap(s,date){const other=s.swaps[date];if(other)delete s.swaps[other];delete s.swaps[date];}
function swap(s,a,b){if(a===b)throw Error('Выбери другой день.');const ca=shift(s,a),cb=shift(s,b);if(ca===cb)throw Error('У этих дней одинаковый статус — обмен не нужен.');clearSwap(s,a);clearSwap(s,b);s.overrides[a]=cb;s.overrides[b]=ca;s.swaps[a]=b;s.swaps[b]=a;}
function range(s,from,to,c){if(!validDate(from)||!validDate(to)||utcDay(to)<utcDay(from)||utcDay(to)-utcDay(from)>730)throw Error('Выбери период до 731 дня, конец не раньше начала.');if(c!=='cycle'&&!Object.hasOwn(TYPES,c))throw Error('Неизвестный статус.');for(let d=parse(from);key(d)<=to;d=addDays(d,1)){const date=key(d);clearSwap(s,date);if(c==='cycle')delete s.overrides[date];else s.overrides[date]=c;}}
function start(s,date,c){const d=parse(date);const [h,m]=(c==='N'?s.nightStart:s.dayStart).split(':').map(Number);d.setHours(h,m,0,0);return d;}
function end(s,date,c){const begins=start(s,date,c),a=minutes(c==='N'?s.nightStart:s.dayStart),b=minutes(c==='N'?s.nightEnd:s.dayEnd);const result=parse(date);result.setHours(Math.floor(b/60),b%60,0,0);if(b<=a)result.setDate(result.getDate()+1);return result;}
function nextShift(s,now=new Date()){
 // Вчерашняя ночная может продолжаться сегодня.
 for(let i=-1;i<367;i++){const date=key(addDays(now,i)),c=shift(s,date);if(!['D','N'].includes(c))continue;const begins=start(s,date,c),ends=end(s,date,c);if(ends>now)return {date,code:c,start:begins.getTime(),end:ends.getTime(),active:begins<=now};}return null;
}
function reminderEvents(s,now=new Date(),days=180){
 const out=[],push=(at,text,kind,date)=>{if(at>now.getTime())out.push({at,text,kind,date});};
 // +1 день нужен для вечернего/суточного напоминания о смене за границей горизонта.
 const boundary=addDays(parse(key(now)),days);boundary.setHours(0,0,0,0);const horizon=boundary.getTime();
 for(let i=0;i<=days;i++){
  const d=addDays(now,i),date=key(d),c=shift(s,date);
  if(['D','N'].includes(c)){
   const begins=start(s,date,c),label=TYPES[c].name.toLowerCase();
   for(const lead of new Set([s.lead,s.secondLead]))if(lead>0)push(begins.getTime()-lead*60000,`${TYPES[c].icon} ${label} смена ${date.slice(8)}.${date.slice(5,7)} в ${c==='N'?s.nightStart:s.dayStart}. До начала ${lead} мин.`,'shift',date);
   if(s.eveEnabled){const eve=addDays(d,-1),[h,m]=s.eveTime.split(':').map(Number);eve.setHours(h,m,0,0);push(eve.getTime(),`Завтра ${label} смена в ${c==='N'?s.nightStart:s.dayStart}. Проверь будильник.`,'eve',date);}
  }
  const pay=payments(s,date);if(s.payReminder&&pay.length){const at=parse(date);at.setHours(9,0,0,0);push(at.getTime(),'Сегодня по плану: '+pay.map(x=>x==='salary'?'зарплата':'аванс').join(' и ')+'.','payment',date);}
  const r=s.personalReminders[date];if(r){const at=parse(date),[h,m]=r.time.split(':').map(Number);at.setHours(h,m,0,0);push(at.getTime(),'Личное напоминание: '+r.text,'personal',date);}
 }
 return out.filter(e=>e.at<horizon).sort((a,b)=>a.at-b.at);
}
return {nextShift,end,reminderEvents,TYPES,pad,key,parse,validDate,addDays,utcDay,defaults,normalize,parseCycle,shift,hours,estimate,stats,payDate,payments,clearSwap,swap,range,start};
});
