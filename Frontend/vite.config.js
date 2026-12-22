import {defineConfig,loadEnv} from 'vite'
import {readFileSync,writeFileSync,renameSync,mkdirSync,existsSync} from 'node:fs'
import QR from 'qrcode'
import PDF from 'pdfkit'
import nodemailer from 'nodemailer'
import Stripe from 'stripe'
import {initial,view,change,quote,remind,rates} from './ledger.js'

async function invoice(r,link){
 const qr=await QR.toBuffer(link,{width:350})
 const doc=new PDF({size:'A4',margin:48})
 const data=[]
 const result=new Promise((resolve,reject)=>{
  doc.on('data',x=>data.push(x)).on('end',()=>resolve(Buffer.concat(data))).on('error',reject)
 })
 doc.rect(0,0,596,166).fill('#112f46').fillColor('white').font('Helvetica-Bold')
 doc.fontSize(16).text('MARGARITA   /   TRAVELS',48,42).fontSize(30).text('Facture DEMO-'+r.number,48,94)
 doc.fillColor('#112f46').fontSize(18).text('Istanbul   /   7 jours pour 2 voyageurs',48,205)
 const lines=[['Réservation','#'+r.booking],['Départ',r.departure],['Paiement',r.date+'   /   '+r.method],['Échéance',r.index+' sur '+r.count],['Montant payé',(r.amount/100).toFixed(2)+' TND'],['Équivalent simulé',(r.converted/100).toFixed(2)+' '+r.currency]]
 lines.forEach(([key,value],i)=>doc.fontSize(13).font('Helvetica').text(key,48,270+42*i).font('Helvetica-Bold').text(value,245,270+42*i))
 doc.image(qr,38,535,{width:160}).fontSize(15).text('Vérifier la transaction',215,575).font('Helvetica').fontSize(12).text('Ouvrez le lien sur le poste de démonstration pour consulter le registre local.',215,607,{width:300})
 doc.fillColor('#00796f').text('Vérifier la facture',215,655,{link,underline:true})
 doc.fillColor('#526878').fontSize(10).text('Simulation pédagogique sans valeur fiscale. Aucun débit réel.',48,752)
 doc.end()
 return result
}
export default defineConfig(({mode})=>({
 server:{fs:{deny:['.env','.env.*','*.{crt,pem}','**/.git/**','**/.demo/**']}},
 plugins:[{name:'margarita-demo',configureServer(server){
 const env=mode==='e2e'?{}:loadEnv(mode,process.cwd(),'DEMO_')
 const stripe=env.DEMO_STRIPE_KEY?.startsWith('sk_test_')?new Stripe(env.DEMO_STRIPE_KEY):null
 const smtp=env.DEMO_SMTP_HOST&&env.DEMO_TO&&env.DEMO_FROM
 const mailer=nodemailer.createTransport(smtp?{host:env.DEMO_SMTP_HOST,port:Number(env.DEMO_SMTP_PORT||587),secure:env.DEMO_SMTP_PORT==='465',requireTLS:env.DEMO_SMTP_PORT!=='465',auth:env.DEMO_SMTP_USER?{user:env.DEMO_SMTP_USER,pass:env.DEMO_SMTP_PASS}:undefined}:{streamTransport:true,buffer:true})
 const dir=mode==='e2e'?'.demo/tests-'+process.pid:'.demo'
 mkdirSync(dir,{recursive:true})
 const file=dir+'/ledger.json'
 let s=existsSync(file)?JSON.parse(readFileSync(file,'utf8')):initial()
 function store(next=s){
  writeFileSync(file+'.tmp',JSON.stringify(next));renameSync(file+'.tmp',file);s=next
 }
 const base=()=> 'http://localhost:'+server.httpServer.address().port
 const link=r=>base()+'/?invoice='+r.id
 const status=()=>{const {pending,...data}=view(s);return {...data,stripe:!!stripe,smtp:!!smtp}}
 async function mail(item){
  try{
   const bill=item.type==='Payé'
   const msg=await mailer.sendMail({from:env.DEMO_FROM||'agence@example.invalid',to:env.DEMO_TO||'sarra@example.invalid',
    subject:bill?'Facture Margarita DEMO-'+item.number:'Rappel Margarita Travels',
    text:bill?'Votre facture de simulation est jointe. '+link(item):item.text,
    attachments:bill?[{filename:'facture.pdf',content:await invoice(item,link(item))}]:[]})
   if(!smtp)writeFileSync(dir+'/'+(item.id||item.key)+'.eml',msg.message)
   item.delivery=smtp?'Envoyé':'Brouillon local'
  }catch{item.delivery='Échec de préparation ou d’envoi'}
  store()
 }
 let queue=Promise.resolve()
 function enqueue(fn){const result=queue.then(fn);queue=result.catch(()=>{});return result}
 async function tick(){
  const notes=remind(s)
  if(notes.length)store()
  for(const note of notes)await mail(note)
 }
 const timer=setInterval(()=>enqueue(tick),60000)
 server.httpServer.once('close',()=>clearInterval(timer))
 server.middlewares.use('/demo',async(req,res)=>{
  res.setHeader('Cache-Control','no-store')
  const json=(data,code=200)=>{res.writeHead(code,{'Content-Type':'application/json'});res.end(JSON.stringify(data))}
  try{
   if(req.headers.host!==new URL(base()).host||req.headers.origin&&req.headers.origin!==base())return json({error:'Origine refusée'},403)
   const url=new URL(req.url,base())
   if(req.method==='GET'&&url.pathname==='/state'){await enqueue(tick);return json(status())}
   if(req.method==='GET'&&url.pathname==='/bill'){
    const r=s.rows.find(x=>x.id===url.searchParams.get('id')&&x.type==='Payé')
    if(!r)return json({error:'Facture inconnue'},404)
    const bytes=await invoice(r,link(r))
    res.writeHead(200,{'Content-Type':'application/pdf','Content-Disposition':'attachment; filename="facture-'+r.number+'.pdf"'})
    return res.end(bytes)
   }
   if(req.method!=='POST'||req.headers.origin!==base()||req.headers['content-type']!=='application/json')return json({},403)
   let raw=''
   for await(const chunk of req){raw+=chunk;if(raw.length>4096)throw Error('Requête trop longue')}
   let b=JSON.parse(raw)
   await enqueue(async()=>{
    if(b.action==='return'){
     if(!stripe||!s.pending||s.pending.id!==b.id)throw Error('Session inconnue.')
     const checkout=await stripe.checkout.sessions.retrieve(b.id)
     if(checkout.livemode||checkout.payment_status!=='paid'||checkout.amount_total!==s.pending.amount||checkout.currency!==s.pending.currency)throw Error('Paiement de test non confirmé.')
     b=s.pending.body
    }else if(b.method==='Stripe test'){
     if(!stripe||b.version!==s.version||b.action!=='pay')throw Error('Stripe test indisponible.')
     const p=quote(s,b)
     const currency=p.currency==='USD'?'usd':'eur'
     const amount=Math.round(p.amount*rates[currency.toUpperCase()])
     const checkout=await stripe.checkout.sessions.create({mode:'payment',line_items:[{quantity:1,price_data:{currency,unit_amount:amount,product_data:{name:'Istanbul • Démo'}}}],success_url:base()+'/?session={CHECKOUT_SESSION_ID}',cancel_url:base()})
     s.pending={body:b,id:checkout.id,amount,currency};store();return json({redirect:checkout.url})
    }
    const next=structuredClone(s)
    const row=change(next,b)
    delete next.pending
    store(next)
    if(row?.type==='Payé')await mail(row)
    await tick()
    json(status())
   })
  }catch(e){json({error:e.type?.startsWith('Stripe')?'Erreur Stripe test':e.message},400)}
 })
 }}]
}))
