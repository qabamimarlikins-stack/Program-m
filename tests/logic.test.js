const assert=require('node:assert/strict'),R=require('../app/src/main/assets/core.js');
const config={raf:.4,pur:1.5,post:1.5,posts:false,material:'wood',members:{Mertek:{tag:'5×10',w:5,h:10,stock:6,price:0},Aşık:{tag:'10×10',w:10,h:10,stock:6,price:0},Direk:{tag:'10×10',w:10,h:10,stock:3,price:0}},kerf:.003,waste:.05,osb:true,ow:1.25,ol:2.5,ot:11,op:0,mem:true,mw:1,ml:10,mo:.1,me:.1,layers:1,mp:0,panel:true,pw:1,pp:0};
const mono=R.presets('mono',10,6,10,0),gable=R.presets('gable',10,6,10,0),hip=R.presets('hip',10,6,10,0),flat=R.presets('flat',10,6,0,0);
const approx=(a,b)=>assert.ok(Math.abs(a-b)<1e-5,a+' != '+b);
for(const p of [mono,gable,hip])approx(R.report(p,config).gross,60*Math.sqrt(1.01));assert.equal(hip.length,4);
approx(R.report(flat,config).net,60);flat[0].holes.push([[2,2],[4,2],[4,4],[2,4]]);assert.ok(R.holeValid(flat[0].p,flat[0].holes[0]));approx(R.report(flat,config).net,56);
const L={id:'l',name:'L',pitch:0,dir:0,base:0,p:[[0,0],[4,0],[4,2],[2,2],[2,4],[0,4]],holes:[]};approx(R.report([L],config).net,12);
assert.deepEqual(R.minus([[0,10]],[[2,4],[6,7]]),[[0,2],[4,6],[7,10]]);
const pack=R.pack([2,2,2,7],6,.003,.05);assert.equal(pack.bins.length,2);assert.equal(pack.long.length,1);
assert.equal(R.valid([[0,0],[3,3],[0,3],[3,0]]),false);
const a=R.report([L],config);assert.ok(a.parts.length>0);approx(a.sheets.reduce((s,x)=>s+x.used,0),12);
console.log('13 kontrol geçti: beşik, tek eğim, kırma, teras, girintili yüz, boşluk, levha yerleşimi, kesim ve geometrik kontrol.');

global.RoofCore=require('../app/src/main/assets/core.js');
const S=require('../app/src/main/assets/manual-core.js');
const foot=[[0,0],[10,0],[10,6],[0,6]];
const ridge={a:[0,3],b:[10,3],type:'ridge'};
const assert2=require('node:assert/strict');
assert2.equal(S.split(foot,[]).faces.length,1);
let g=S.split(foot,[ridge]);assert2.equal(g.faces.length,2);assert2.equal(g.area,60);assert2.deepEqual(g.faces.map(f=>S.suggest(f,10,3).dir),[90,270]);
let skHip=S.split(foot,[{a:[3,3],b:[7,3],type:'ridge'},...[[0,0],[0,6],[10,0],[10,6]].map((a,i)=>({a,b:i<2?[3,3]:[7,3],type:'hip'}))]);assert2.equal(skHip.faces.length,4);assert2.equal(skHip.faces.reduce((s,f)=>s+RoofCore.area(f.p),0),60);
let skL=[[0,0],[10,0],[10,4],[6,4],[6,8],[0,8]];assert2.equal(S.split(skL,[{a:[0,4],b:[6,4],type:'valley'}]).faces.length,2);
assert2.throws(()=>S.split(foot,[{a:[0,3],b:[5,3],type:'hip'}]));
assert2.throws(()=>S.split(skL,[{a:[10,3],b:[5,8],type:'hip'}]));
assert2.equal(S.split(foot,[ridge,{a:[5,0],b:[5,6],type:'split'}]).faces.length,4);
console.log('Elle çizim: 10 kontrol geçti (tek yüz, beşik, kırma, L çatı, kesişim, hatalı bağlantı).');

let steel=JSON.parse(JSON.stringify(config));steel.material='steel';for(let k of Object.keys(steel.members))steel.members[k].kg=0;let sr=R.report(gable,steel);approx(sr.rows[0].quantity,sr.rows[0].net);assert.equal(sr.rows[0].unit,'m');assert(sr.rows[0].pieceCount>0);approx(sr.rows[0].orderQuantity,sr.rows[0].order*steel.members.Mertek.stock);for(let k of Object.keys(steel.members))steel.members[k].kg=2;let sr2=R.report(gable,steel);approx(sr2.rows[0].quantity,sr.rows[0].quantity);console.log('Çelik net metre, stok metre ve parça adedi doğrulandı.');

// Regression: rounded lengths from the reported 178.691 m², two-face roof.
const pdfLengths=[[12.061, 12.055, 12.049, 12.043, 12.037, 12.031, 11.741, 11.735, 11.728, 11.722, 10.789, 10.771, 10.752, 10.734, 10.679, 10.63, 10.383, 9.738, 9.653, 9.58, 9.035, 8.965, 8.894, 7.585, 7.338, 6.83, 4.641, 4.626, 4.619, 4.598, 4.596, 4.584, 4.573, 4.571, 4.553, 4.55, 4.548, 4.543, 4.542, 4.516, 4.499, 4.492, 4.488, 4.461, 4.457, 4.436, 4.434, 4.415, 4.406, 4.379, 4.373, 4.33, 4.288, 4.246, 4.209, 4.18, 4.15, 4.121, 4.092, 4.063, 4.033, 4.004, 3.975, 3.669, 3.355, 3.255, 3.081, 2.277, 0.0, 0.0, 0.0, 0.0, 1.937, 0.751, 1.627], [9.523, 9.458, 9.382, 9.374, 9.034, 8.984, 8.858, 8.683, 8.311, 8.204, 8.176, 7.83, 5.569, 5.356, 4.431, 3.16, 0.222, 0.0, 0.0, 0.0, 0.0]];
const pdfR=pdfLengths.map(p=>R.pack(p,3,.003,.05));
assert.equal(pdfR[0].long.length,67);assert.equal(pdfR[1].long.length,16);
for(let i=0;i<2;i++){const b=pdfR[i];assert(b.buy*3>=pdfLengths[i].reduce((a,x)=>a+x,0));assert(b.bins.every(x=>x.parts.every(p=>p>=.0005)&&x.left>=0));assert.equal(b.buy,b.bins.length+b.longStock+b.reserve);}
assert.equal(R.coverageOrder(178.691,1.22*2.44,.05),64);
assert.equal(R.coverageOrder(178.691,(1-.1)*(10-.1),.05),22);
assert.equal(R.coverageOrder(178.691,(1-.1)*(10-.1),.05,2),43);
assert.equal(R.pack([3,3,0,1e-9],3,.003,0).buy,2);
let costs=structuredClone(config);costs.posts=true;costs.members.Mertek.stock=3;costs.members.Aşık.stock=3;costs.members.Mertek.price=15000;costs.members.Aşık.price=15000;costs.members.Direk.price=15000;costs.op=950;costs.mp=1800;
const f43=R.presets('gable',10,6,10,.2),r43=R.report(f43,costs);
approx(r43.planNet,60);approx(r43.net,60*Math.sqrt(1.01));
assert(r43.rows.find(x=>x.name==='Direk').order>0);
for(let x of r43.rows.filter(x=>x.orderUnit==='boy')){assert(x.orderQuantity+1e-8>=x.quantity);approx(x.cost,x.orderQuantity*15000);}
approx(r43.total,r43.rows.reduce((s,x)=>s+x.cost,0));
assert(r43.parts.every(x=>x.len>=.0005));
assert(R.report(f43,{...costs,posts:false}).warnings.some(x=>x.includes('Direk hesabı kapalı')));
const postKeys=r43.parts.filter(x=>x.role==='Direk').map(p=>p.b.map(v=>Math.round(v*1000)).join(','));assert.equal(new Set(postKeys).size,postKeys.length);
console.log('4.3 regression: PDF lengths / no zero cut / long stock / fire / covering / posts / area / cost passed.');
console.log('PDF 5% budget:',pdfR.map(b=>({buy:b.buy,longStock:b.longStock,reserve:b.reserve})), '64 OSB / 22 membrane');
