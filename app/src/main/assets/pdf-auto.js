'use strict';
let pdfAuto=null,pdfToken=0;
const baseNativePdf=window.nativePdf;
function pdfActive(){return pdfAuto&&background===pdfAuto.image&&planMode==='photo';}
function pdfUnit(){return Number($('pdfUnit').value)||.01;}
function pdfAutoInfo(){if(!pdfActive())return;let a=pdfAuto,unit=pdfUnit(),matched=a.cal?.matches||[],unique=[...new Map(matched.map(x=>[x.n,x])).values()];
 $('pdfAutoInfo').textContent=a.cal?unique.length+' farklı ölçü çizgiyle eşleşti. '+unique.slice(0,5).map(m=>fmt(m.n*unit,2)+' m').join(' · ')+'. Birimi kontrol et.':'Güvenilir otomatik ölçek bulunamadı; aşağıdaki ölçülerden veya iki noktadan ölçekle.';
 $('pdfApply').disabled=!a.cal;
 $('candidates').innerHTML=matched.length?unique.slice(0,30).map((m,i)=>'<button onclick="pdfPickDim('+i+')">'+esc(m.text)+' → '+fmt(m.n*unit,2)+' m</button>').join(''):a.labels.filter(x=>x.n).slice(0,50).map(x=>'<button onclick="pdfManualDim('+x.n+')">'+esc(x.text)+'</button>').join('')||'<small>Ölçü metni bulunamadı. Elle kalibre et.</small>';
 $('pdfSlopes').textContent=a.slopes.length?'Paftadaki eğim ifadeleri (çatı eğimini doğrula): '+a.slopes.join(' · '):'';
}
function pdfManualDim(n){beginCalibration();$('flowMeters').value=n*pdfUnit();}
function pdfPickDim(i){if(!pdfActive()||!pdfAuto.cal)return;let m=[...new Map(pdfAuto.cal.matches.map(x=>[x.n,x])).values()][i];if(!m)return;beginCalibration();if(flow.mode!=='cal')return;flow.points=[m.a,m.b].map(p=>[p[0]*pdfAuto.sx,p[1]*pdfAuto.sy]);$('flowMeters').value=m.n*pdfUnit();$('flowScale').hidden=false;say('PDF ölçü uçlarını otomatik seçti. Metre değerini kontrol edip onayla.');drawPlan();}
function pdfApplyAuto(){if(!pdfActive()||!pdfAuto.cal)return;if(flow.outline.length&&!confirm('Ölçek değişirse taslak sınır temizlenecek. Devam?'))return;flowClear();ppm=pdfAuto.cal.ratio*pdfAuto.sx/pdfUnit();$('scaleInfo').textContent='PDF ölçeği onaylı';say('PDF ölçüleri uygulandı. Çatı sınırını seç ve eğimi kontrol et.');drawPlan();$('flowTools').scrollIntoView({behavior:'smooth',block:'start'});}
function pdfSnap(p,tol){if(!pdfActive()||!ppm)return p;let best=p,d=Math.min(tol,.12);const a=pdfAuto;for(let l of a.segments){let x=l.a.map((v,i)=>v*(i?a.sy:a.sx)/ppm),y=l.b.map((v,i)=>v*(i?a.sy:a.sx)/ppm);for(let q of [x,y]){let z=S.dist(p,q);if(z<d){d=z;best=q}}}return best;}
window.nativePdf=async s=>{
 let p;try{p=JSON.parse(s)}catch(e){return baseNativePdf(s)};let token=++pdfToken;pdfAuto=null;$('pdfAutoPanel').hidden=true;if(!p.url)return baseNativePdf(s);
 lastFile=p.name;$('fileInfo').textContent=p.name;pdfPage=p.page;pdfCount=p.count;
 let im=new Image();im.onload=async()=>{if(token!==pdfToken)return;showImage(im);$('pdfTools').hidden=false;$('pageText').textContent=pdfPage+' / '+pdfCount;candidates(p.text);$('pdfAutoPanel').hidden=false;$('pdfAutoInfo').textContent='Ölçü çizgileri inceleniyor…';$('pdfApply').disabled=true;$('pdfSlopes').textContent='';
 let doc;
 try{const [lib,core,res]=await Promise.all([import('./pdf/pdf.min.mjs'),import('./pdf-core.mjs'),fetch(p.url,{cache:'no-store'})]);if(!res.ok)throw Error('PDF okunamadı');lib.GlobalWorkerOptions.workerSrc=new URL('./pdf/pdf.worker.min.mjs',location.href).href;doc=await lib.getDocument({data:new Uint8Array(await res.arrayBuffer()),isEvalSupported:false,useSystemFonts:true}).promise;let page=await doc.getPage(p.page),vp=page.getViewport({scale:1}),[txt,ops]=await Promise.all([page.getTextContent(),page.getOperatorList()]);let labels=core.labels(txt.items,vp),g=core.geometry(ops,lib.OPS,vp),cal=core.calibrate(labels,g.segments),slopes=[...new Set(labels.map(t=>t.text.match(/(?:^|\s)%?\s*(\d+(?:[.,]\d+)?)\s*%$/)?.[1]||t.text.match(/%\s*(\d+(?:[.,]\d+)?)/)?.[1]).filter(Boolean).map(t=>t+'%'))];
 if(token!==pdfToken||background!==im)return;pdfAuto={image:im,sx:im.width/vp.width,sy:im.height/vp.height,segments:g.segments,labels,cal,slopes};pdfAutoInfo();if(cal)say('PDF ölçüleri otomatik eşleşti. Birimi kontrol edip Otomatik ölçeği uygula düğmesine bas.');else say('Otomatik ölçek doğrulanamadı. İki nokta ile ölçekle.');
 }catch(e){if(token===pdfToken&&background===im){$('pdfAutoInfo').textContent='Vektör ölçüleri okunamadı. İki nokta ölçekleme kullanılabilir.';say('PDF görseli açık; otomatik ölçü okuma başarısız.');}}finally{if(doc)doc.destroy().catch(()=>{});}
 };im.onerror=()=>say('PDF görüntüsü açılamadı.');im.src=p.image;
};
