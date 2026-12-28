package com.alperen.santiye;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.provider.MediaStore;
import android.util.AtomicFile;
import android.util.Base64;
import android.webkit.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import androidx.biometric.BiometricPrompt;
import androidx.biometric.BiometricManager;
import androidx.fragment.app.FragmentActivity;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

public class MainActivity extends FragmentActivity {
 WebView web; Uri pendingPhoto; String exportData; String exportMime;
 final java.util.concurrent.Executor executor = Executors.newSingleThreadExecutor();
 AtomicFile store;
 boolean unlocked=false;
 @Override public void onCreate(Bundle b) {
  super.onCreate(b);
  store=new AtomicFile(new File(getFilesDir(),"records.json"));
  getWindow().setFlags(8192,8192);
  web=new WebView(this);
  web.setBackgroundColor(0xff10151d);
  setContentView(web);
  if(android.os.Build.VERSION.SDK_INT>=35) web.setOnApplyWindowInsetsListener((v,insets)->{
   android.graphics.Insets i=insets.getInsets(android.view.WindowInsets.Type.systemBars() | android.view.WindowInsets.Type.displayCutout());
   v.setPadding(i.left,i.top,i.right,i.bottom);
   return insets;
  });
  web.getSettings().setJavaScriptEnabled(true);
  web.getSettings().setDomStorageEnabled(true);
  web.getSettings().setAllowFileAccess(false);
  web.getSettings().setAllowContentAccess(false);
  web.getSettings().setBlockNetworkLoads(true);
  web.addJavascriptInterface(new Bridge(),"Native");
  web.setWebChromeClient(new WebChromeClient());
  web.setWebViewClient(new WebViewClient(){
    @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return true;}
  });
  if(b!=null && b.containsKey("photo"))pendingPhoto=Uri.parse(b.getString("photo"));
  if(getPreferences(0).getBoolean("locked",false)) authenticate(false); else open();
  if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},9);
 }
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b); if(pendingPhoto!=null)b.putString("photo",pendingPhoto.toString());}
 void open(){unlocked=true;web.loadUrl("file:///android_asset/index.html");}
 void js(String code){runOnUiThread(()->web.evaluateJavascript(code,null));}
 void callback(String fn,String value){js(fn+"("+JSONObject.quote(value)+")");}
 void authenticate(boolean enable){
  int flags=BiometricManager.Authenticators.BIOMETRIC_WEAK|BiometricManager.Authenticators.DEVICE_CREDENTIAL;
  if(BiometricManager.from(this).canAuthenticate(flags)!=BiometricManager.BIOMETRIC_SUCCESS){
   if(enable){toast("Önce telefonunuzda ekran kilidi veya biyometri ayarlayın.");return;}
   new AlertDialog.Builder(this).setMessage("Telefon güvenlik kilidini ayarlayın ve uygulamayı yeniden açın.").setPositiveButton("Kapat",(d,w)->finish()).show();return;
  }
  BiometricPrompt prompt=new BiometricPrompt(this, androidx.core.content.ContextCompat.getMainExecutor(this),new BiometricPrompt.AuthenticationCallback(){
   @Override public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult result){
    if(enable){getPreferences(0).edit().putBoolean("locked",true).apply();toast("Telefon kilidi koruması etkin.");}else open();
   }
   @Override public void onAuthenticationError(int c,CharSequence msg){if(!enable)finish();}
  });
  prompt.authenticate(new BiometricPrompt.PromptInfo.Builder().setTitle("İZOTER KASA güvenli giriş").setSubtitle("Parmak izi veya telefon ekran kilidi").setAllowedAuthenticators(flags).build());
 }
 void toast(String s){runOnUiThread(()->Toast.makeText(this,s,Toast.LENGTH_LONG).show());}
 String read(InputStream in)throws IOException{try(InputStream source=in; ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=source.read(b))!=-1){out.write(b,0,n);if(out.size()>100*1024*1024)throw new IOException("Dosya çok büyük");}return out.toString("UTF-8");}}
 class Bridge {
  @JavascriptInterface public synchronized String load(){if(!unlocked)return "";try{return read(store.openRead());}catch(FileNotFoundException e){return "";}catch(Exception e){toast("Kayıt okunamadı.");return "";}}
  @JavascriptInterface public synchronized boolean save(String data){if(!unlocked)return false;FileOutputStream f=null;try{new JSONObject(data);f=store.startWrite();f.write(data.getBytes(StandardCharsets.UTF_8));store.finishWrite(f);return true;}catch(Exception e){if(f!=null)store.failWrite(f);toast("Kayıt başarısız. Depolamayı kontrol edin.");return false;}}
  @JavascriptInterface public void photo(boolean camera){if(!unlocked)return;runOnUiThread(()->{try{
   Intent i;if(camera){File dir=new File(getCacheDir(),"photos");dir.mkdirs();File file=File.createTempFile("fis",".jpg",dir);pendingPhoto=FileProvider.getUriForFile(MainActivity.this,getPackageName()+".files",file);
   i=new Intent(MediaStore.ACTION_IMAGE_CAPTURE);i.putExtra(MediaStore.EXTRA_OUTPUT,pendingPhoto);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
   }else{i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);}
   startActivityForResult(i,camera?11:12);
  }catch(Exception e){toast("Kamera veya galeri açılamadı.");}});}
  @JavascriptInterface public void backup(String data){create("IZOTER-KASA-yedek.json","application/json",data,21);}
  @JavascriptInterface public void restore(){runOnUiThread(()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("application/json").addCategory(Intent.CATEGORY_OPENABLE),22));}
  @JavascriptInterface public void excel(String data){create("IZOTER-KASA-rapor.csv","text/csv",data,23);}
  @JavascriptInterface public void pdf(){runOnUiThread(()->((PrintManager)getSystemService(PRINT_SERVICE)).print("İZOTER KASA Rapor",web.createPrintDocumentAdapter("İZOTER KASA Rapor"),new PrintAttributes.Builder().build()));}
  @JavascriptInterface public void secure(){runOnUiThread(()->authenticate(true));}
  @JavascriptInterface public void reminders(String records){try{ReminderReceiver.sync(MainActivity.this,records);}catch(Exception e){toast("Hatırlatıcılar ayarlanamadı.");}}
 }
 void create(String name,String mime,String data,int req){runOnUiThread(()->{exportData=data;exportMime=mime;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime).addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,req);});}
 @Override protected void onActivityResult(int req,int result,Intent data){
  super.onActivityResult(req,result,data);if(result!=RESULT_OK)return;
  Uri uri=(req==11)?pendingPhoto:(data==null?null:data.getData());if(uri==null)return;
  if(req==11||req==12){executor.execute(()->process(uri));}
  else if(req==22){executor.execute(()->{try{callback("window.restoreResult",read(getContentResolver().openInputStream(uri)));}catch(Exception e){toast("Yedek açılamadı.");}});}
  else if(req==21||req==23){String content=exportData;executor.execute(()->{try(OutputStream out=getContentResolver().openOutputStream(uri)){if(content==null)throw new IOException();out.write(content.getBytes(StandardCharsets.UTF_8));toast("Dosya kaydedildi.");}catch(Exception e){toast("Dışa aktarma başarısız.");}});}
 }
 void process(Uri uri){
  try{
   Bitmap bmp;
   if(Build.VERSION.SDK_INT>=28){bmp=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(d,info,s)->{int w=info.getSize().getWidth(),h=info.getSize().getHeight();float k=Math.min(1f,1800f/Math.max(w,h));d.setTargetSize(Math.max(1,(int)(w*k)),Math.max(1,(int)(h*k)));d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);});}
   else{BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}opt.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(opt.outWidth,opt.outHeight)/1800));opt.inJustDecodeBounds=false;try(InputStream in=getContentResolver().openInputStream(uri)){bmp=BitmapFactory.decodeStream(in,null,opt);}}
   if(bmp==null)throw new IOException(); ByteArrayOutputStream out=new ByteArrayOutputStream();bmp.compress(Bitmap.CompressFormat.JPEG,80,out);
   String image="data:image/jpeg;base64,"+Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP);
   callback("window.photoResult",image);
   com.google.mlkit.vision.text.TextRecognizer recognizer=TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
   recognizer.process(InputImage.fromBitmap(bmp,0)).addOnSuccessListener(t->callback("window.ocrResult",t.getText())).addOnFailureListener(e->toast("Fiş okunamadı; bilgileri elle girin.")).addOnCompleteListener(t->{recognizer.close();bmp.recycle();});
  }catch(Exception e){toast("Fotoğraf alınamadı.");}
 }
 @Override public void onBackPressed(){js("window.goHome()");}
}
