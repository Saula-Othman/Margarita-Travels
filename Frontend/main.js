import '@angular/compiler'
import {Component,ChangeDetectorRef,inject} from '@angular/core'
import {FormsModule} from '@angular/forms'
import {bootstrapApplication} from '@angular/platform-browser'
import template from './payment.html?raw'

class App {
 cd=inject(ChangeDetectorRef)
 tabs=['Paiement','Historique','Administration']
 page='Paiement'
 method='Carte bancaire'
 count=1
 currency='TND'
 decline=false
 busy=false
 from=''
 to=''
 search=''
 filter=''
 days=27
 error=''
 money(n,c='TND'){return (n/100).toLocaleString('fr-FR',{maximumFractionDigits:2})+' '+c}
 convert(n){return this.money(Math.round(n*this.s.rates[this.currency]),this.currency)}
 add(n){return new Date(Date.parse(this.s.date)+n*86400000).toISOString().slice(0,10)}
 get dates(){return this.s.plan?.dates||Array.from({length:this.count},(_,i)=>this.add(i*30))}
 get amount(){return 270000/this.count}
 get paid(){return this.s.plan?.paid||0}
 get done(){return this.paid===this.count}
 get late(){return this.dates.filter((d,i)=>i>=this.paid&&d<this.s.date).length}
 get history(){return this.s.rows.filter(r=>(!this.filter||r.type===this.filter)&&[r.method,r.booking,r.number,r.date].join(' ').toLowerCase().includes(this.search.toLowerCase()))}
 get report(){return this.s.rows.filter(r=>(!this.from||r.date>=this.from)&&(!this.to||r.date<=this.to))}
 total(type,list=this.report){return list.filter(r=>r.type===type).reduce((a,r)=>a+r.amount,0)}
 get months(){return [...new Set(this.report.map(r=>r.date.slice(0,7)))].map(key=>{
  const rows=this.report.filter(r=>r.date.startsWith(key))
  return {key,value:this.total('Payé',rows)-this.total('Annulation',rows)}
 })}
 get max(){return Math.max(1,...this.months.map(x=>Math.abs(x.value)))}
 get groups(){return this.s.methods.map(key=>({key,value:this.total('Payé',this.report.filter(r=>r.method===key))})).filter(x=>x.value)}
 get successes(){return this.report.filter(x=>x.type==='Payé').length}
 get failures(){return this.report.filter(x=>x.type==='Refusé').length}
 async ngOnInit(){
  const query=new URLSearchParams(location.search)
  await this.sync()
  if(!this.s)return
  if(query.has('session'))await this.sync({action:'return',id:query.get('session')})
  if(query.has('invoice')){
   this.invoice=this.s.rows.find(x=>x.id===query.get('invoice')&&x.type==='Payé')
   if(!this.invoice)this.error='Facture introuvable dans ce registre.'
   this.cd.detectChanges()
  }
  this.timer=setInterval(()=>{if(!this.busy)this.sync(null,true)},60000)
 }
 ngOnDestroy(){clearInterval(this.timer)}
 async sync(body,quiet=false){
  if(this.busy)return
  this.busy=true
  if(!quiet)this.error=''
  try{
   const res=await fetch('/demo/state',body?{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({...body,version:this.s.version})}:{})
   const data=await res.json()
   if(!res.ok)throw Error(data.error)
   if(data.redirect){location.assign(data.redirect);return}
   this.s=data
   if(data.plan){this.count=data.plan.count;this.departure=data.plan.departure;this.currency=data.plan.currency}
   else if(!this.departure||body?.action==='cancel')this.departure=this.add(120)
   if(body?.action==='cancel'){this.confirm=false;this.page='Paiement';this.notice='Réservation annulée. Crédit du portefeuille : '+this.money(data.rows[0].amount)}
   if(['pay','return'].includes(body?.action)){
    const r=data.rows[0]
    this.notice=''
    if(r.type==='Refusé')this.error='Carte refusée. Essayez la carte 4242.'
    else this.notice='Échéance '+r.index+' sur '+r.count+' réglée. '+r.delivery+'.'
    if(body.action==='return')history.replaceState(null,'','/')
   }
  }catch(e){this.error=e instanceof SyntaxError?'Serveur démo indisponible. Relancez npm start.':e.message}
  finally{this.busy=false;this.cd.detectChanges()}
 }
 pay(){this.sync({action:'pay',method:this.method,count:this.count,currency:this.currency,departure:this.departure,decline:this.decline})}
 go(tab){this.page=tab;this.notice='';this.error='';this.confirm=false;window.scrollTo(0,0)}
 close(){this.invoice=null;history.replaceState(null,'','/')}
 async excel(){
  const {default:Excel}=await import('exceljs')
  const wb=new Excel.Workbook()
  const ws=wb.addWorksheet('Transactions')
  ws.addRow(['Date','Réservation','Opération','Mode','Montant TND','Net TND'])
  for(const r of this.report)ws.addRow([r.date,r.booking,r.type,r.method,r.amount/100,r.type==='Refusé'?0:(r.type==='Payé'?1:-1)*r.amount/100])
  ws.addRow(['Total net','','','','',(this.total('Payé')-this.total('Annulation'))/100])
  ws.columns.forEach(c=>c.width=22)
  ws.getRow(1).font={bold:true}
  const a=document.createElement('a')
  a.href=URL.createObjectURL(new Blob([await wb.xlsx.writeBuffer()]))
  a.download='Margarita-finances.xlsx';a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000)
 }
 print(){window.print()}
}
Component({selector:'app-root',standalone:true,imports:[FormsModule],template})(App)
bootstrapApplication(App).catch(console.error)
