/* SPDX-License-Identifier: GPL-3.0-only */
/* DWG geometry adapter: 2D straight geometry only, no automatic roof classification. */
(function(root){
const units={1:.0254,2:.3048,4:.001,5:.01,6:1,7:1000,8:2.54e-8,9:2.54e-5,10:.9144,13:1e-6,14:.1};
function extract(db){
 const lines=[],polys=[],unsupported={},blocks=new Map((db.tables?.BLOCK_RECORD?.entries||[]).map(b=>[b.name,b]));
 const skip=k=>unsupported[k]=(unsupported[k]||0)+1, point=p=>[Number(p?.x),Number(p?.y)];
 const add=(p,layer,closed)=>{if(p.length<2||p.some(q=>!q.every(Number.isFinite)))return;if(lines.length+p.length>40000)throw Error('Çizim çok büyük; yalnızca çatı katmanlarını dışa aktar.');for(let i=1;i<p.length;i++)lines.push({a:p[i-1],b:p[i],layer});if(closed){lines.push({a:p.at(-1),b:p[0],layer});if(p.length>=3&&p.length<=100)polys.push({p,layer});}};
 function visit(es,trans,inherit='',depth=0){
  if(depth>12){skip('BLOCK recursion');return;}
  for(const e of es||[]){
   if(e.isVisible===false)continue;const layer=e.layer==='0'&&inherit?inherit:e.layer||inherit||'0';
   if(e.type==='LINE')add([trans(point(e.startPoint)),trans(point(e.endPoint))],layer,false);
   else if(e.type==='LWPOLYLINE'||e.type==='POLYLINE2D'){
    let v=e.vertices||[];if(v.some(q=>Math.abs(q.bulge||0)>1e-9)){skip('Eğri poligon');continue;}
    let p=v.map(q=>trans(point(q.position||q.point||q))),flag=Number(e.flag)||0,closed=!!(flag&1)||(e.type==='LWPOLYLINE'&&!!(flag&512));
    if(p.length>2&&Math.hypot(p[0][0]-p.at(-1)[0],p[0][1]-p.at(-1)[1])<1e-8){p.pop();closed=true;}add(p,layer,closed);
   }else if(e.type==='INSERT'){
    let b=blocks.get(e.name),ip=point(e.insertionPoint),bp=point(b?.basePoint||{x:0,y:0}),sx=Number(e.xScale??1),sy=Number(e.yScale??1),a=Number(e.rotation||0);
    if(!b||!ip.every(Number.isFinite)||![sx,sy,a].every(Number.isFinite)||e.rowCount>1||e.columnCount>1){skip('INSERT');continue;}
    if(e.extrusionDirection&&Math.abs(e.extrusionDirection.z-1)>1e-6){skip('3D INSERT');continue;}
    let c=Math.cos(a),s=Math.sin(a);visit(b.entities,q=>{let x=(q[0]-bp[0])*sx,y=(q[1]-bp[1])*sy;return trans([ip[0]+c*x-s*y,ip[1]+s*x+c*y]);},layer,depth+1);
   }else skip(e.type||'Bilinmeyen');
  }
 }
 visit(db.entities,p=>p);
 if(!lines.length)throw Error('Ölçülebilir düz çizgi bulunamadı; çizimi PDF veya düz çizgili DXF olarak aktar.');
 const minX=Math.min(...lines.map(x=>Math.min(x.a[0],x.b[0]))),maxY=Math.max(...lines.map(x=>Math.max(x.a[1],x.b[1]))),unit=units[db.header?.INSUNITS]||0;
 const norm=q=>[q[0]-minX,maxY-q[1]];
 return {lines:lines.map(l=>({...l,a:norm(l.a),b:norm(l.b)})),polys:polys.map(l=>({...l,p:l.p.map(norm)})),unit,unsupported};
}
 const api={extract};if(typeof module!=='undefined')module.exports=api;else root.CadCore=api;
})(globalThis);
