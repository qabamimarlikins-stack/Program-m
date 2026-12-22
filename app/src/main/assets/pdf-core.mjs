// Pure geometry helpers. All PDF coordinates are viewport points (not physical metres).
const dist=(a,b)=>Math.hypot(a[0]-b[0],a[1]-b[1]);
const mul=(a,b)=>[a[0]*b[0]+a[2]*b[1],a[1]*b[0]+a[3]*b[1],a[0]*b[2]+a[2]*b[3],a[1]*b[2]+a[3]*b[3],a[0]*b[4]+a[2]*b[5]+a[4],a[1]*b[4]+a[3]*b[5]+a[5]];
export function number(s){s=s.trim();if(!/^\d{1,6}(?:[.,]\d{1,3})*$/.test(s))return null;let n=Number(/^\d{1,3}(\.\d{3})+$/.test(s)?s.replace(/\./g,''):s.replace(',','.'));return n>=5&&n<=100000?n:null;}
export function geometry(list,OPS,viewport){
 let mat=[1,0,0,1,0,0],stack=[],segments=[],polys=[],path=[],sub=[],at=null,start=null;
 const pt=(x,y)=>{let q=[mat[0]*x+mat[2]*y+mat[4],mat[1]*x+mat[3]*y+mat[5]];return viewport.convertToViewportPoint(...q)};
 const line=q=>{if(at&&dist(at,q)>.1&&segments.length<100000)path.push({a:at,b:q});at=q;sub.push(q)};
 const close=()=>{if(start&&at){line(start);if(sub.length>=4&&sub.length<=101)polys.push(sub.slice(0,-1));}sub=[];at=start=null;};
 const move=q=>{if(sub.length>=4&&dist(sub[0],sub[sub.length-1])<.15)polys.push(sub.slice(0,-1));at=start=q;sub=[q]};
 const clear=(stroke)=>{if(stroke)segments.push(...path.slice(0,Math.max(0,100000-segments.length)));path=[];sub=[];at=start=null};
 for(let i=0;i<list.fnArray.length;i++){
  const f=list.fnArray[i],a=list.argsArray[i]||[];
  if(f===OPS.save)stack.push(mat.slice());else if(f===OPS.restore)mat=stack.pop()||mat;else if(f===OPS.transform)mat=mul(mat,a);
  else if(f===OPS.paintFormXObjectBegin){stack.push(mat.slice());if(a[0])mat=mul(mat,a[0]);}else if(f===OPS.paintFormXObjectEnd)mat=stack.pop()||mat;
  else if(f===OPS.constructPath){let k=0;for(let op of a[0]){
   let c=a[1];if(op===OPS.moveTo){move(pt(c[k],c[k+1]));k+=2;}
   else if(op===OPS.lineTo){line(pt(c[k],c[k+1]));k+=2;}
   else if(op===OPS.rectangle){let [x,y,w,h]=c.slice(k,k+4);move(pt(x,y));line(pt(x+w,y));line(pt(x+w,y+h));line(pt(x,y+h));close();k+=4;}
   else if(op===OPS.closePath)close();
   else if(op===OPS.curveTo){at=pt(c[k+4],c[k+5]);sub=[];start=null;k+=6;}
   else if(op===OPS.curveTo2||op===OPS.curveTo3){at=pt(c[k+2],c[k+3]);sub=[];start=null;k+=4;}
  }}
  else if([OPS.stroke,OPS.closeStroke,OPS.fillStroke,OPS.eoFillStroke,OPS.closeFillStroke,OPS.closeEOFillStroke].includes(f)){if([OPS.closeStroke,OPS.closeFillStroke,OPS.closeEOFillStroke].includes(f))close();clear(true);}
  else if([OPS.fill,OPS.eoFill,OPS.endPath].includes(f))clear(false);
 }
 return {segments,polys:polys.slice(0,30000)};
}
export function labels(items,viewport){
 return items.filter(t=>t.str?.trim()).map(t=>{let [a,b,c,d,x,y]=t.transform,l=Math.hypot(a,b)||1,h=t.height||Math.hypot(c,d)||1,p=viewport.convertToViewportPoint(x,y),q=viewport.convertToViewportPoint(x+a/l*t.width,y+b/l*t.width),v=dist(p,q),vertical=Math.abs(p[1]-q[1])>Math.abs(p[0]-q[0]);return {text:t.str.trim(),n:number(t.str),x:(p[0]+q[0])/2,y:(p[1]+q[1])/2,h,vertical,v};});
}
export function calibrate(ls,segments){
 const bins=[[],[]];for(let s of segments){let dx=Math.abs(s.a[0]-s.b[0]),dy=Math.abs(s.a[1]-s.b[1]);if(dx>2&&dy<.12)bins[0].push(s);else if(dy>2&&dx<.12)bins[1].push(s);}
 let matches=[];for(let [i,t] of ls.entries()){
  if(!t.n||!t.v)continue;let k=t.vertical?1:0,axis=k?'y':'x',cross=k?'x':'y',best=[];
  for(let s of bins[k]){let a=s.a,b=s.b,len=Math.abs(a[k]-b[k]),center=(a[k]+b[k])/2,offset=Math.abs(t[cross]-(a[1-k]+b[1-k])/2),delta=Math.abs(t[axis]-center);
   if(offset>Math.max(2.5,t.h*1.6)||delta>Math.max(t.h*.8,len*.025)||len<t.v*.6)continue;
   best.push({i,text:t.text,n:t.n,a,b,len,ratio:len/t.n,score:offset/(t.h||1)+delta/Math.max(1,t.h)});
  }best.sort((a,b)=>a.score-b.score);matches.push(...best.slice(0,4));
 }
 // Consensus must contain at least three distinct written dimensions, with long and short checks.
 let buckets=new Map();for(let m of matches){let key=Math.round(Math.log(m.ratio)*100);for(let k=key-1;k<=key+1;k++){let a=buckets.get(k)||[];a.push(m);buckets.set(k,a);}}
 let best=null;for(let ms of buckets.values()){let by=new Map();for(let m of ms.sort((a,b)=>a.score-b.score))if(!by.has(m.i))by.set(m.i,m);let list=[...by.values()],unique=new Set(list.map(m=>m.n));if(unique.size<3||list.length<4)continue;let ratios=list.map(m=>m.ratio).sort((a,b)=>a-b),r=ratios[Math.floor(ratios.length/2)],valid=list.filter(m=>Math.abs(m.ratio/r-1)<.012);let score=new Set(valid.map(m=>m.n)).size*4+valid.length;if(!best||score>best.score)best={ratio:r,matches:valid,score};}
 if(!best||new Set(best.matches.map(m=>m.n)).size<3)return null;
 best.matches.sort((a,b)=>b.n-a.n);return best;
}
