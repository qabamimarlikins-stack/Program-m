const fs=require('node:fs'),path=require('node:path');
const source='node_modules/@mlightcad/libredwg-web',dest='app/src/main/assets/cad';
for(const f of ['dist/libredwg-web.js','wasm/libredwg-web.js','wasm/libredwg-web.wasm','README.md','package.json']){
 let p=path.join(dest,f);fs.mkdirSync(path.dirname(p),{recursive:true});fs.copyFileSync(path.join(source,f),p);
}
fs.copyFileSync('COPYING',path.join(dest,'COPYING'));
