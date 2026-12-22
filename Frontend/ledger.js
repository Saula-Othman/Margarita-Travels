import {randomUUID} from 'node:crypto'
export const rates={TND:1,EUR:0.30,USD:0.32}
export const day=(date,n)=>new Date(Date.parse(date)+86400000*n).toISOString().slice(0,10)
export const today=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Africa/Tunis'}).format(new Date())
export const methods=['Carte bancaire','Virement','Espèces','Portefeuille','Stripe test']
export const policy=n=>n>30?100:n>=15?75:n>=7?50:0
export function initial(){
 return {rows:[],plan:null,balance:0,offset:0,version:0,number:42,notices:[]}
}
export function view(s){
 const date=day(today(),s.offset),p=s.plan
 const days=p?Math.round((Date.parse(p.departure)-Date.parse(date))/86400000):0
 const percent=policy(days)
 const collected=p?p.paid*p.amount:0
 return {...s,date,days,percent,collected,credit:Math.round(collected*percent/100),rates,methods}
}
export function quote(s,b){
 const {date}=view(s)
 if(s.plan){
  if(s.plan.paid>=s.plan.count||s.plan.departure<=date)throw Error('Réservation clôturée.')
  return s.plan
 }
 if(![1,2,3,4].includes(b.count)||!Object.hasOwn(rates,b.currency))throw Error('Choix invalide.')
 const dates=Array.from({length:b.count},(_,i)=>day(date,30*i))
 if(!/^\d{4}-\d{2}-\d{2}$/.test(b.departure)||day(b.departure,0)!==b.departure||b.departure<=dates.at(-1))throw Error('Le départ doit suivre la dernière échéance.')
 return {count:b.count,departure:b.departure,currency:b.currency,dates,amount:270000/b.count,paid:0}
}
export function change(s,b){
 const {date,credit,percent}=view(s)
 if(b.version!==s.version)throw Error('Données modifiées. Actualisez la page.')
 let row
 if(b.action==='advance'){
  if(!s.plan||b.days>=view(s).days||!Number.isInteger(b.days)||b.days<1||b.days>365)throw Error('Durée invalide.')
  s.offset+=b.days
 }else if(b.action==='cancel'){
  if(!s.plan||s.plan.departure<=date)throw Error('Annulation impossible.')
  row={type:'Annulation',method:'Portefeuille',amount:credit,percent,currency:'TND'}
  s.balance+=credit
  s.plan=null
 }else if(b.action==='pay'){
  const p=quote(s,b)
  if(!methods.includes(b.method))throw Error('Moyen inconnu.')
  if(b.method==='Portefeuille'){
   if(s.balance<p.amount)throw Error('Solde insuffisant pour cette échéance.')
   s.balance-=p.amount
  }
  const failed=b.method==='Carte bancaire'&&b.decline
  row={type:failed?'Refusé':'Payé',method:b.method,amount:p.amount,currency:p.currency,index:p.paid+1,count:p.count,departure:p.departure}
  if(!failed){p.paid++;s.plan=p}
 }else throw Error('Action inconnue.')
 if(row){
  Object.assign(row,{id:randomUUID(),number:s.rows.length+1,date,booking:s.number,converted:Math.round(row.amount*rates[row.currency])})
  s.rows.unshift(row)
  if(b.action==='cancel')s.number++
 }
 s.version++
 return row
}
export function remind(s){
 const {date,plan:p}=view(s)
 if(!p)return []
 const messages=[]
 for(let i=p.paid;i<p.count;i++){
  const due=p.dates[i]
  if(day(date,3)<due)continue
  const status=date>due?'En retard':date===due?'À régler aujourd’hui':'À venir'
  const key=[s.number,i,status].join('-')
  if(s.notices.some(n=>n.key===key))continue
  const n={key,date,text:status+' · Réservation '+s.number+' · Échéance '+(i+1)+' du '+due+' · '+(p.amount/100)+' TND'}
  s.notices.unshift(n);messages.push(n)
 }
 return messages
}
