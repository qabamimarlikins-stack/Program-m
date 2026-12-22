'use strict';
const RoofCore=(()=>{
const eps=1e-8,minPiece=.0005,rad=d=>d*Math.PI/180,dist=(a,b)=>Math.hypot(a[0]-b[0],a[1]-b[1]),dot=(p,q)=>p[0]*q[0]+p[1]*q[1],sum=(a,f)=>a.reduce((s,v,i)=>s+f(v,i),0);
const area=p=>Math.abs(sum(p,(a,i)=>a[0]*p[(i+1)%p.length][1]-a[1]*p[(i+1)%p.length][0]))/2;
function bounds(p){return{a:Math.min(...p.map(x=>x[0])),b:Math.max(...p.map(x=>x[0])),c:Math.min(...p.map(x=>x[1])),d:Math.max(...p.map(x=>x[1]))}}
function inside(p,q){let yes=false;for(let i=0,j=p.length-1;i<p.length;j=i++){let a=p[i],b=p[j];if((a[1]>q[1])!==(b[1]>q[1])&&q[0]<(b[0]-a[0])*(q[1]-a[1])/(b[1]-a[1])+a[0])yes=!yes}return yes}
function orient(a,b,c){return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0])}
function intersect(a,b,c,d){return orient(a,b,c)*orient(a,b,d)<-eps&&orient(c,d,a)*orient(c,d,b)<-eps}
function valid(p){if(p.length<3||p.length>100||area(p)<.001||p.some(x=>!x.every(Number.isFinite)))return false;for(let i=0;i<p.length;i++)for(let j=i+2;j<p.length;j++){if(i===0&&j===p.length-1)continue;if(intersect(p[i],p[(i+1)%p.length],p[j],p[(j+1)%p.length]))return false}return true}
function holeValid(outer,hole){if(!valid(hole)||!hole.every(x=>inside(outer,x)))return false;for(let i=0;i<hole.length;i++)for(let j=0;j<outer.length;j++)if(intersect(hole[i],hole[(i+1)%hole.length],outer[j],outer[(j+1)%outer.length]))return false;return true}
function clip(p,axis,value,keepLess){let out=[];for(let i=0;i<p.length;i++){let a=p[i],b=p[(i+1)%p.length],da=(a[axis]-value)*(keepLess?1:-1),db=(b[axis]-value)*(keepLess?1:-1);if(da<=eps)out.push(a);if((da< -eps&&db>eps)||(da>eps&&db< -eps)){let t=da/(da-db);out.push([a[0]+t*(b[0]-a[0]),a[1]+t*(b[1]-a[1])])}}return out}
function cell(p,x0,x1,y0,y1){return clip(clip(clip(clip(p,0,x0,false),0,x1,true),1,y0,false),1,y1,true)}
function intervals(p,axis,k){let hits=[];for(let i=0;i<p.length;i++){let a=p[i],b=p[(i+1)%p.length];if((a[axis]<=k&&b[axis]>k)||(b[axis]<=k&&a[axis]>k)){let t=(k-a[axis])/(b[axis]-a[axis]);hits.push(a[1-axis]+t*(b[1-axis]-a[1-axis]))}}hits.sort((a,b)=>a-b);let out=[];for(let i=0;i+1<hits.length;i+=2)if(hits[i+1]-hits[i]>eps)out.push([hits[i],hits[i+1]]);return out}
function minus(a,b){let out=a.slice();for(let [c,d] of b){let n=[];for(let [x,y] of out){if(d<=x||c>=y)n.push([x,y]);else{if(c>x)n.push([x,c]);if(d<y)n.push([d,y])}}out=n}return out}
function stations(a,b,g){let n=Math.max(1,Math.ceil((b-a)/g-1e-8));if(n>1000)throw Error('Çizim ölçeği veya aralık çok küçük.');return Array.from({length:n+1},(_,i)=>a+(b-a)*i/n)}
function faceLocal(f){let d=rad(f.dir||0),S=Math.sqrt(1+(f.pitch/100)**2),U=[Math.cos(d),Math.sin(d)],V=[-U[1],U[0]],toUV=p=>[dot(p,U)*S,dot(p,V)],world=p=>[p[0]/S*U[0]+p[1]*V[0],p[0]/S*U[1]+p[1]*V[1]];let p=f.p.map(toUV),holes=f.holes.map(h=>h.map(toUV)),bb=bounds(p),z=p=>Number(f.base||0)+(p[0]-bb.a)/S*f.pitch/100;return{p,holes,bb,S,world,z,net:area(p)-sum(holes,area),gross:area(p)}}
function faceGeometry(f,c){let l=faceLocal(f),{p,holes,bb,S,world,z}=l;let segs=[],posts=[],sheets=[],membranes=[],panels=[];function add(role,a,b){let len=dist(a,b);if(len<minPiece)return;let p1=world(a),p2=world(b);segs.push({role,a:[...p1,z(a)],b:[...p2,z(b)],len,face:f.id})}
function scan(axis,k){let v=minus(intervals(p,axis,k),holes.flatMap(h=>intervals(h,axis,k)));return v}
let rg=stations(bb.c,bb.d,c.raf),pg=stations(bb.a,bb.b,c.pur*S);
for(let v of rg){let safe=Math.min(bb.d-eps,Math.max(bb.c+eps,v));for(let [a,b] of scan(1,safe))add('Mertek',[a,v],[b,v])}
for(let u of pg){let safe=Math.min(bb.b-eps,Math.max(bb.a+eps,u));for(let [a,b] of scan(0,safe)){add('Aşık',[u,a],[u,b]);if(c.posts&&b-a>=minPiece){for(let v of stations(a,b,c.post)){let h=z([u,v]);if(h>=minPiece){let xy=world([u,v]);posts.push({role:'Direk',a:[...xy,0],b:[...xy,h],len:h,face:f.id})}}}}}
function layout(w,h,dest){let nx=Math.ceil((bb.b-bb.a)/w),ny=Math.ceil((bb.d-bb.c)/h);if(nx*ny>15000)throw Error('Kaplama yerleşimi çok büyük. Ölçeği/levha ölçüsünü kontrol edin.');for(let i=0;i<nx;i++)for(let j=0;j<ny;j++){let x=bb.a+i*w,y=bb.c+j*h,poly=cell(p,x,x+w,y,y+h),a=poly.length>2?area(poly)-sum(holes,hole=>area(cell(hole,x,x+w,y,y+h))):0;if(a>1e-5)dest.push({x,y,w,h,used:a,p:[[x,y],[x+w,y],[x+w,y+h],[x,y+h]].map(world),face:f.id})}}
if(c.osb)layout(c.ow,c.ol,sheets);
if(c.mem)layout(c.ml-c.me,c.mw-c.mo,membranes);
if(c.panel){let ny=Math.ceil((bb.d-bb.c)/c.pw);if(ny>1000)throw Error('Panel aralığı çok küçük.');for(let j=0;j<ny;j++){let y=bb.c+j*c.pw,q=clip(clip(p,1,y,false),1,y+c.pw,true);if(q.length<3)continue;let b=bounds(q);if(area(q)>eps)panels.push({len:b.b-b.a,width:c.pw,face:f.id})}}
return{...l,segs:[...segs,...posts],sheets,membranes,panels,worldPoly:f.p,face:f}}
// Long members are budgeted separately: no unapproved structural splice is implied.
function pack(parts,stock,kerf=.003,waste=0){
 if(!(stock>0)||!Number.isFinite(stock)||kerf<0||waste<0)throw Error('Geçersiz stok/kesim/fire değeri.');
 let p=parts.filter(x=>Number.isFinite(x)&&x>=minPiece).sort((a,b)=>b-a),bins=[],long=[];
 for(let len of p){
  if(len>stock+eps){long.push(len);continue}
  // A stock-length piece is used uncut. All other pieces consume a saw kerf.
  let b=bins.find(x=>x.left+eps>=len&&(Math.abs(x.left-len)<=eps||x.left+eps>=len+kerf));
  if(!b){b={left:stock,parts:[]};bins.push(b)}
  // Near-full single pieces can be trimmed at the stock end without a full-width offcut.
  let consume=Math.min(b.left,len+(Math.abs(b.left-len)<=eps?0:kerf));
  b.parts.push(len);b.left=Math.max(0,b.left-consume);
 }
 let longStock=sum(long,len=>Math.ceil(len/stock-1e-9));
 let base=bins.length+longStock,reserve=Math.ceil(base*waste-1e-9),buy=base+reserve;
 return {bins,long,longStock,reserve,buy,left:sum(bins,x=>x.left)};
}
function coverageOrder(net,unitArea,waste,layers=1){
 if(!(unitArea>0)||net<0||!Number.isFinite(net))throw Error('Geçersiz kaplama alanı.');
 return Math.ceil(net*layers*(1+waste)/unitArea-1e-9);
}
function presets(kind,w,l,pitch,base=0,x=0,y=0){let P=(a,b)=>[a+x,b+y],out=[],id=()=>Math.random().toString(36).slice(2,10),make=(n,p,dir,sl=pitch)=>({id:id(),name:n,p:p.map(a=>P(...a)),holes:[],dir,pitch:sl,base});if(kind==='mono'||kind==='flat')return[make(kind==='flat'?'Teras':'Tek eğim',[[0,0],[w,0],[w,l],[0,l]],0,kind==='flat'?0:pitch)];if(kind==='gable')return[make('Sol yüz',[[0,0],[w/2,0],[w/2,l],[0,l]],0),make('Sağ yüz',[[w/2,0],[w,0],[w,l],[w/2,l]],180)];if(kind==='hip'){if(l>=w){let a=w/2;return[make('Sol yüz',[[0,0],[a,a],[a,l-a],[0,l]],0),make('Sağ yüz',[[w,0],[w,l],[a,l-a],[a,a]],180),make('Ön yüz',[[0,0],[w,0],[a,a]],90),make('Arka yüz',[[0,l],[a,l-a],[w,l]],270)]}let a=l/2;return[make('Ön yüz',[[0,0],[w,0],[w-a,a],[a,a]],90),make('Arka yüz',[[0,l],[a,a],[w-a,a],[w,l]],270),make('Sol yüz',[[0,0],[a,a],[0,l]],0),make('Sağ yüz',[[w,0],[w,l],[w-a,a]],180)]}return out}
function report(faces,c){if(faces.length>60)throw Error('Bir projede en fazla 60 yüz.');let data=faces.map(f=>faceGeometry(f,c)),gross=sum(data,x=>x.gross),net=sum(data,x=>x.net),parts=data.flatMap(x=>x.segs),warnings=[],rows=[],cut=[];
let planGross=sum(faces,f=>area(f.p)),planNet=sum(faces,f=>area(f.p)-sum(f.holes,area));
// Shared face borders can generate identical columns. Deduplicate only matching XY and height (1 mm).
let postSeen=new Map();parts=parts.filter(p=>{if(p.role!=='Direk')return true;let [x,y,z]=p.b,k=[x,y,z].map(v=>Math.round(v*1000)).join(',');if(postSeen.has(k))return false;postSeen.set(k,true);return true});
if(faces.length&&!c.posts)warnings.push('Direk hesabı kapalı: teklif direkleri içermez. Taşıyıcı ayarlarından dahil edin.');
if(faces.length&&c.posts&&!parts.some(x=>x.role==='Direk'))warnings.push('Direk çıkmadı: yüz alt kotlarını ve eğimleri kontrol edin.');
for(let role of ['Mertek','Aşık','Direk']){let spec=c.members[role],p=parts.filter(x=>x.role===role).map(s=>s.len).filter(x=>x>=minPiece);let b=pack(p,spec.stock,c.kerf,c.waste),actual=sum(p,x=>x),amount=c.material==='wood'?b.buy*spec.stock*spec.w*spec.h/10000:b.buy*spec.stock;let netAmount=c.material==='wood'?actual*spec.w*spec.h/10000:actual;let count=b.buy;rows.push({name:role,size:spec.tag||'Profil seçilmedi',net:actual,pieceCount:p.length,quantity:netAmount,unit:c.material==='wood'?'m³':'m',order:count,orderUnit:'boy',orderQuantity:amount,cost:amount*spec.price,note:(c.material==='steel'?p.length+' parça · ':'')+(b.long.length?'Kesim + '+b.longStock+' boy uzun parça bütçesi + fire':'Kesim + fire')});cut.push({role,spec,b,parts:p});if(b.long.length)warnings.push(role+': '+b.long.length+' parça stok boyundan uzun. Bunlar için '+b.longStock+' stok boyu ve fire maliyete dahil. Bu bir bütçe tahminidir; ek veya uygun uzun stok statik projede doğrulanmalı.');if(c.material==='steel'&&!String(spec.tag||'').trim()&&actual>0)warnings.push(role+': profil ebatı girilmedi. Boylar geometrik tahmindir.')}
let sheets=data.flatMap(x=>x.sheets),mem=data.flatMap(x=>x.membranes),panels=data.flatMap(x=>x.panels),round=x=>Math.ceil(x-1e-9);
if(c.osb){let n=coverageOrder(net,c.ow*c.ol,c.waste);rows.push({name:'OSB',size:c.ow+' × '+c.ol+' m · '+c.ot+' mm',net,quantity:net,unit:'m²',order:n,orderUnit:'levha',orderQuantity:n*c.ow*c.ol,cost:n*c.op,note:'Alan + fire tahmini; artıkların kullanılabildiği varsayılır (yerleşim hücresi: '+sheets.length+')'})}
if(c.mem){let n=coverageOrder(net,(c.ml-c.me)*(c.mw-c.mo),c.waste,c.layers);rows.push({name:'Membran',size:c.mw+' × '+c.ml+' m',net:net*c.layers,quantity:net*c.layers,unit:'m²',order:n,orderUnit:'rulo',orderQuantity:n*c.mw*c.ml,cost:n*c.mp,note:c.layers+' kat; bindirme düşülmüş etkin alan + fire; şerit kesim planı değildir'})}
if(c.panel){let a=sum(panels,x=>x.len*x.width),n=round(panels.length*(1+c.waste));rows.push({name:'Panel / sac',size:'Net en '+c.pw+' m',net,quantity:net,unit:'m²',order:n,orderUnit:'parça',orderQuantity:a*(1+c.waste),cost:a*(1+c.waste)*c.pp,note:'Her şeridin en uzun boyu; delik kesimi ayrı'})}
if(faces.length&&(c.osb||c.mem))warnings.push('OSB/membran siparişi alan bazlı ön tahmindir. Yerleşim görseli kesim optimizasyonu değildir; uygulanabilir levha/şerit kesimleri ve fire sahada doğrulanmalı.');
return{data,gross,net,planGross,planNet,parts,rows,cut,sheets,mem,panels,warnings,total:sum(rows,x=>x.cost??0)}}
return{area,bounds,inside,valid,holeValid,clip,cell,intervals,minus,stations,faceLocal,faceGeometry,presets,pack,coverageOrder,report};
})();if(typeof module!=='undefined')module.exports=RoofCore;
