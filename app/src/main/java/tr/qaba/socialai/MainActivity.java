package tr.qaba.socialai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.*;
import android.widget.Toast;
import java.io.*;
import java.util.HashMap;
import java.util.Map;

public final class MainActivity extends Activity {
    private static final String ORIGIN="https://app.qaba.local";
    private static final int PICK_MEDIA=101, SAVE_FILE=102;
    private WebView web;
    private ValueCallback<Uri[]> picker;
    private File pendingFile;
    private FileOutputStream output;
    private String pendingName, pendingMime;
    private long pendingSize;
    private static final long LIMIT=100L*1024*1024;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(23,33,28));getWindow().setNavigationBarColor(Color.rgb(23,33,28));
        web=new WebView(this);web.setBackgroundColor(Color.rgb(244,245,241));setContentView(web);
        WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setAllowFileAccessFromFileURLs(false);s.setAllowUniversalAccessFromFileURLs(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setSupportMultipleWindows(false);s.setJavaScriptCanOpenWindowsAutomatically(false);
        web.addJavascriptInterface(new Bridge(),"AndroidBridge");
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){Uri u=req.getUrl();if(allowedLocal(u))return false;if(req.isForMainFrame()&&"https".equalsIgnoreCase(u.getScheme()))openExternal(u);return true;}
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest req){Uri u=req.getUrl();if(!allowedLocal(u))return deny();String p=u.getPath();if(p==null||p.equals("/"))p="/index.html";String file=p.substring(1);if(!file.equals("index.html")&&!file.equals("style.css")&&!file.equals("app.js"))return deny();try{String type=file.endsWith(".html")?"text/html":file.endsWith(".css")?"text/css":"application/javascript";Map<String,String> h=new HashMap<>();h.put("Cache-Control","no-store");h.put("X-Content-Type-Options","nosniff");return new WebResourceResponse(type,"utf-8",200,"OK",h,getAssets().open(file));}catch(IOException e){return deny();}}
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){
                if(picker!=null)picker.onReceiveValue(null);picker=cb;
                try {Intent pick=params.createIntent();pick.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(pick,PICK_MEDIA);return true;}
                catch(ActivityNotFoundException e){picker=null;cb.onReceiveValue(null);Toast.makeText(MainActivity.this,"Dosya seçici bulunamadı.",Toast.LENGTH_SHORT).show();return true;}
            }
            @Override public boolean onJsConfirm(WebView v,String url,String msg,JsResult result){new AlertDialog.Builder(MainActivity.this).setMessage(msg).setPositiveButton("Onayla",(d,w)->result.confirm()).setNegativeButton("Vazgeç",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}
            @Override public boolean onJsAlert(WebView v,String url,String msg,JsResult result){new AlertDialog.Builder(MainActivity.this).setMessage(msg).setPositiveButton("Tamam",(d,w)->result.confirm()).setOnCancelListener(d->result.confirm()).show();return true;}
        });
        if(state==null)web.loadUrl(ORIGIN+"/");else if(web.restoreState(state)==null) web.loadUrl(ORIGIN+"/");
    }
    private boolean allowedLocal(Uri u){return "https".equals(u.getScheme())&&"app.qaba.local".equals(u.getHost())&&(u.getPort()==-1||u.getPort()==443);}
    private WebResourceResponse deny(){return new WebResourceResponse("text/plain","utf-8",403,"Forbidden",new HashMap<>(),new ByteArrayInputStream(new byte[0]));}
    private void openExternal(Uri uri){try{startActivity(new Intent(Intent.ACTION_VIEW,uri));}catch(ActivityNotFoundException e){Toast.makeText(this,"Bu bağlantıyı açacak uygulama bulunamadı.",Toast.LENGTH_SHORT).show();}}
    private final class Bridge{
        @JavascriptInterface public void copyText(String value){if(value==null)return;runOnUiThread(()->{ClipboardManager cb=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cb.setPrimaryClip(ClipData.newPlainText("QABA",value));});}
        @JavascriptInterface public synchronized boolean beginExport(String name,String mime){
            synchronized(MainActivity.this){if(pendingFile!=null)return false;try{
                pendingName=(name==null?"QABA-dosya":name).replaceAll("[/\\\\:*?\"<>|\\p{Cntrl}]","_");
                if(pendingName.length()>120)pendingName=pendingName.substring(0,120);
                pendingMime=(mime!=null&&mime.matches("[a-zA-Z0-9.+-]+/[a-zA-Z0-9.+-]+"))?mime:"application/octet-stream";
                pendingFile=File.createTempFile("qaba-export-",".tmp",getCacheDir());output=new FileOutputStream(pendingFile);pendingSize=0;return true;
            }catch(Exception e){clean();return false;}}
        }
        @JavascriptInterface public boolean writeExportChunk(String data){synchronized(MainActivity.this){if(output==null||data==null||data.length()>300000)return false;try{byte[] bytes=Base64.decode(data,Base64.DEFAULT);if(pendingSize+bytes.length>LIMIT)return false;output.write(bytes);pendingSize+=bytes.length;return true;}catch(Exception e){return false;}}}
        @JavascriptInterface public void finishExport(){synchronized(MainActivity.this){if(output==null||pendingFile==null)return;try{output.close();output=null;}catch(IOException e){clean();return;}runOnUiThread(()->{Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType(pendingMime);i.putExtra(Intent.EXTRA_TITLE,pendingName);try{startActivityForResult(i,SAVE_FILE);}catch(ActivityNotFoundException ex){clean();Toast.makeText(MainActivity.this,"Dosya kaydetme aracı bulunamadı.",Toast.LENGTH_SHORT).show();}});}}
        @JavascriptInterface public void cancelExport(){synchronized(MainActivity.this){clean();}}
    }
    private synchronized void clean(){if(output!=null){try{output.close();}catch(IOException ignored){}output=null;}if(pendingFile!=null){pendingFile.delete();pendingFile=null;}pendingSize=0;}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);
        if(request==PICK_MEDIA){if(picker!=null){ValueCallback<Uri[]> cb=picker;picker=null;cb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));}return;}
        if(request==SAVE_FILE){final Uri dest=result==RESULT_OK&&data!=null?data.getData():null;final File file; synchronized(this){file=pendingFile;}if(dest==null||file==null){clean();return;}new Thread(()->{boolean ok=false;try(InputStream in=new FileInputStream(file);OutputStream out=getContentResolver().openOutputStream(dest,"w")){if(out==null)throw new IOException("Dosya açılamadı");byte[] buf=new byte[32768];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);ok=true;}catch(IOException ignored){}finally{clean();final boolean success=ok;runOnUiThread(()->Toast.makeText(this,success?"Dosya kaydedildi.":"Dosya kaydedilemedi.",Toast.LENGTH_SHORT).show());}}).start();}
    }
    @Override protected void onSaveInstanceState(Bundle outState){super.onSaveInstanceState(outState);web.saveState(outState);}
    @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){if(isFinishing()){clean();if(picker!=null)picker.onReceiveValue(null);web.removeJavascriptInterface("AndroidBridge");web.destroy();}super.onDestroy();}
}
