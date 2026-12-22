/* SPDX-License-Identifier: GPL-3.0-only
 * Isolated LibreDWG parsing worker. Source and build instructions: see README. */
import {LibreDwg,Dwg_File_Type} from './cad/dist/libredwg-web.js';
import './cad-core.js';
self.onmessage=async({data})=>{
 let lib,p;
 try{
  lib=await LibreDwg.create(new URL('./cad/wasm',self.location.href).href);
  p=lib.dwg_read_data(data,Dwg_File_Type.DWG);
  if(!p)throw Error('DWG okunamadı.');
  const db=lib.convert(p),result=CadCore.extract(db);
  self.postMessage({ok:true,result});
 }catch(e){self.postMessage({ok:false,error:String(e.message||e)});}
 finally{if(lib&&p)try{lib.dwg_free(p)}catch(e){}}
};
