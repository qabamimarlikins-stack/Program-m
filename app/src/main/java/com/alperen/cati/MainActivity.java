package com.alperen.cati;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.*;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.webkit.*;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;
public class MainActivity extends Activity {
 WebView web; File pdfFile;String pdfName="Proje.pdf",outData; final java.util.concurrent.ExecutorService worker=Executors.newSingleThreadExecutor();
 @Override public void onCreate(Bundle b){super.onCreate(b);PDFBoxResourceLoader.init(getApplicationContext());web=new WebView(this);web.setBackgroundColor(0xff111820);setContentView(web);if(Build.VERSION.SDK_INT>=35)web.setOnApplyWindowInsetsListener((v,i)->{android.graphics.Insets a=i.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());v.setPadding(a.left,a.top,a.right,a.bottom);return i;});web.getSettings().setJavaScriptEnabled(true);web.getSettings().setDomStorageEnabled(true);web.getSettings().setAllowFileAccess(false);web.getSettings().setAllowContentAccess(false);web.getSettings().setBlockNetworkLoads(false);web.setWebChromeClient(new WebChromeClient());web.setWebViewClient(new WebViewClient(){@Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;} @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){Uri u=req.getUrl();if(!"https".equals(u.getScheme())||!"app.alperen.local".equals(u.getHost()))return new WebResourceResponse("text/plain","UTF-8",403,"Forbidden",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));String path=u.getPath();if(path==null||path.contains(".."))return null;try{if(path.equals("/project-dwg/current.dwg"))return new WebResourceResponse("application/octet-stream",null,new FileInputStream(new File(getCacheDir(),"current.dwg")));if(path.equals("/project-image/current.jpg"))return new WebResourceResponse("image/jpeg",null,new FileInputStream(new File(getCacheDir(),"current.jpg")));String type=path.endsWith(".wasm")?"application/wasm":path.endsWith(".js")||path.endsWith(".mjs")?"text/javascript":path.endsWith(".html")?"text/html":"application/octet-stream";return new WebResourceResponse(type,path.endsWith(".wasm")?null:"UTF-8",getAssets().open(path.substring(1)));}catch(Exception e){return new WebResourceResponse("text/plain","UTF-8",404,"Not Found",java.util.Collections.emptyMap(),new ByteArrayInputStream(new byte[0]));}}});web.addJavascriptInterface(new Bridge(),"Native");web.loadUrl("https://app.alperen.local/index.html");}
 void callback(String name,String data){runOnUiThread(()->web.evaluateJavascript("window."+name+"("+JSONObject.quote(data)+")",null));}
 void fail(String msg){callback("nativeError",msg);}
 class Bridge {
 @JavascriptInterface public void pick(){runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,1);});}
 @JavascriptInterface public void page(int n){worker.execute(()->renderPdf(n));}
 @JavascriptInterface public synchronized String load(){return getPreferences(0).getString("project_v3","");}
 @JavascriptInterface public synchronized boolean save(String s){return getPreferences(0).edit().putString("project_v3",s).commit();}
 @JavascriptInterface public void restore(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),3));}
 @JavascriptInterface public void exportFile(String name,String mime,String data){runOnUiThread(()->{outData=data;startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name),2);});}
 @JavascriptInterface public void print(){runOnUiThread(()->((PrintManager)getSystemService(PRINT_SERVICE)).print("ALPEREN Çatı Metrajı",web.createPrintDocumentAdapter("ALPEREN Çatı"),new PrintAttributes.Builder().build()));}
 }
 String name(Uri u){try(android.database.Cursor c=getContentResolver().query(u,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)){if(c!=null&&c.moveToFirst())return c.getString(0);}catch(Exception ignored){}return "Proje";}
 byte[] read(Uri u,long max)throws Exception{try(InputStream in=getContentResolver().openInputStream(u);ByteArrayOutputStream out=new ByteArrayOutputStream()){if(in==null)throw new IOException("Dosya okunamadı");byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){out.write(b,0,n);if(out.size()>max)throw new IOException("Dosya boyutu sınırı aşıldı");}return out.toByteArray();}}
 String image(Bitmap b)throws IOException{try(FileOutputStream o=new FileOutputStream(new File(getCacheDir(),"current.jpg"))){if(!b.compress(Bitmap.CompressFormat.JPEG,92,o))throw new IOException("Görsel kodlanamadı");}return "https://app.alperen.local/project-image/current.jpg?t="+System.nanoTime();}
 @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(result!=RESULT_OK||data==null||data.getData()==null)return;Uri u=data.getData();if(req==2){String s=outData;worker.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(u)){if(s==null||out==null)throw new IOException();out.write(s.getBytes(StandardCharsets.UTF_8));fail("Dosya kaydedildi.");}catch(Exception e){fail("Dışa aktarma başarısız.");}});return;}if(req==3){worker.execute(()->{try{callback("nativeRestore",new String(read(u,5*1024*1024),StandardCharsets.UTF_8));}catch(Exception e){fail("Yedek açılamadı.");}});return;}if(req==1)worker.execute(()->open(u));}
 void open(Uri u){try{String nm=name(u);String lower=nm.toLowerCase(java.util.Locale.ROOT);String mime=getContentResolver().getType(u);
 if(lower.endsWith(".pdf")||"application/pdf".equals(mime)){byte[] bytes=read(u,50*1024*1024);pdfFile=new File(getCacheDir(),"project.pdf");try(FileOutputStream o=new FileOutputStream(pdfFile)){o.write(bytes);}pdfName=nm;renderPdf(1);}
 else if(lower.endsWith(".dwg")||"application/acad".equals(mime)||"application/vnd.dwg".equals(mime)){byte[] b=read(u,20*1024*1024);try(FileOutputStream out=new FileOutputStream(new File(getCacheDir(),"current.dwg"))){out.write(b);}JSONObject j=new JSONObject().put("name",nm).put("url","https://app.alperen.local/project-dwg/current.dwg?t="+System.nanoTime());callback("nativeDwg",j.toString());}
 else if(lower.endsWith(".dxf")){callback("nativeDxf",new String(read(u,10*1024*1024),StandardCharsets.UTF_8));}
 else if(mime!=null&&mime.startsWith("image/")||lower.matches(".*\\.(jpg|jpeg|png|webp)$")){BitmapFactory.Options op=new BitmapFactory.Options();op.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,op);}op.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(op.outWidth,op.outHeight)/1800));op.inJustDecodeBounds=false;Bitmap b;try(InputStream in=getContentResolver().openInputStream(u)){b=BitmapFactory.decodeStream(in,null,op);}if(b==null)throw new IOException();JSONObject p=new JSONObject().put("name",nm).put("image",image(b));b.recycle();callback("nativeImage",p.toString());}
 else fail("Desteklenmeyen dosya. PDF, DWG, görsel veya ASCII DXF seçin.");
 }catch(Exception e){fail("Proje açılamadı: "+e.getClass().getSimpleName());}}
 void renderPdf(int page){if(pdfFile==null)return;try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(pdfFile,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd)){
 int n=renderer.getPageCount();if(page<1||page>n)return;String text="";try(PDDocument doc=PDDocument.load(pdfFile)){PDFTextStripper stripper=new PDFTextStripper();stripper.setStartPage(page);stripper.setEndPage(page);text=stripper.getText(doc);}catch(Exception ignored){}
 try(PdfRenderer.Page p=renderer.openPage(page-1)){float scale=Math.min(5f,3000f/Math.max(p.getWidth(),p.getHeight()));Bitmap bitmap=Bitmap.createBitmap(Math.max(1,Math.round(p.getWidth()*scale)),Math.max(1,Math.round(p.getHeight()*scale)),Bitmap.Config.ARGB_8888);bitmap.eraseColor(Color.WHITE);p.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);JSONObject json=new JSONObject().put("name",pdfName).put("count",n).put("page",page).put("text",text).put("image",image(bitmap));bitmap.recycle();callback("nativePdf",json.toString());}
 }catch(Exception e){fail("PDF sayfası açılamadı: "+e.getClass().getSimpleName());}}
 @Override protected void onDestroy(){worker.shutdown();super.onDestroy();}
}
