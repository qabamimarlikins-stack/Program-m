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
