const assert=require('node:assert/strict'),C=require('../app/src/main/assets/cad-core.js');
let p=C.extract({header:{INSUNITS:4},entities:[{type:'LWPOLYLINE',flag:512,vertices:[{x:1000,y:1000},{x:11000,y:1000},{x:11000,y:7000},{x:1000,y:7000}]}]});
assert.equal(p.unit,.001);assert.equal(p.lines.length,4);assert.equal(p.polys.length,1);
assert.deepEqual(p.polys[0].p,[[0,6000],[10000,6000],[10000,0],[0,0]]);
let block={name:'block',basePoint:{x:0,y:0},entities:[{type:'LINE',startPoint:{x:0,y:0},endPoint:{x:5,y:0}}]};
let b=C.extract({entities:[{type:'INSERT',name:'block',insertionPoint:{x:10,y:20},rotation:Math.PI/2,xScale:2,yScale:1}],tables:{BLOCK_RECORD:{entries:[block]}}});
assert.ok(Math.abs(b.lines[0].a[1]-10)<1e-6);assert.equal(b.unit,0);
console.log('DWG: closed polygon, units, block transformation verified');
