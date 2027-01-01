package com.qaba.santiye;
import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.SslErrorHandler;
import android.net.http.SslError;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import org.json.JSONObject;
import java.io.File;

public final class MainActivity extends Activity {
 private DeviceStore store;private WebView web;private ValueCallback<Uri[]> picker;private Uri cameraUri;
 private final Handler handler=new Handler(Looper.getMainLooper()); private boolean active=false,polling=false;
 private final Runnable tick=new Runnable(){public void run(){if(!active)return;if(!polling&&!store.token().isEmpty()){polling=true;new Thread(()->{AlertSync.poll(getApplicationContext());runOnUiThread(()->polling=false);},"qaba-alert-now").start();}handler.postDelayed(this,20000);}};
 private static final int PICK=301,NOTIFY_PERMISSION=302;
 @Override public void onCreate(Bundle b){super.onCreate(b);store=new DeviceStore(this);buildUi();if(store.endpoint().isEmpty())setupEndpoint();else web.loadUrl(store.endpoint()+"/");}
 private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
 private Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextSize(13);b.setMinHeight(dp(48));return b;}
 @android.annotation.SuppressLint("SetJavaScriptEnabled")
 private void buildUi(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(Color.rgb(238,240,237));
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);header.setPadding(dp(12),0,dp(5),0);header.setBackgroundColor(Color.rgb(37,38,38));
  TextView brand=new TextView(this);brand.setText("QABA");brand.setLetterSpacing(.14f);brand.setTextColor(Color.WHITE);brand.setTextSize(20);brand.setTypeface(null,android.graphics.Typeface.BOLD);
  header.addView(brand,new LinearLayout.LayoutParams(0,dp(52),1));Button refresh=button("Yenile"),menu=button("⋮");refresh.setContentDescription("Sayfayı yenile");menu.setContentDescription("Cihaz ayarları");header.addView(refresh,new LinearLayout.LayoutParams(dp(88),dp(48)));header.addView(menu,new LinearLayout.LayoutParams(dp(50),dp(48)));root.addView(header);
  web=new WebView(this);root.addView(web,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);
  WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);settings.setAllowFileAccess(false);settings.setAllowContentAccess(true);settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setCacheMode(WebSettings.LOAD_NO_CACHE);settings.setSupportMultipleWindows(false);settings.setJavaScriptCanOpenWindowsAutomatically(false);settings.setSafeBrowsingEnabled(true);
  CookieManager.getInstance().setAcceptCookie(true);CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest request){Uri u=request.getUrl();if(!"https".equals(u.getScheme()))return true;Uri correct=Uri.parse(store.endpoint());if(!java.util.Objects.equals(u.getHost(),correct.getHost()))return true;String p=u.getPath();if(p!=null&&(p.startsWith("/signin-with-chatgpt")||p.startsWith("/signout-with-chatgpt"))){openBrowser(u.toString());return true;}return false;}
   @Override public void onReceivedSslError(WebView v,SslErrorHandler h,SslError e){h.cancel();offline("Güvenli bağlantı kurulamadı.");}
   @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){if(r.isForMainFrame())offline("İnternet bağlantısını kontrol edip Yenile’ye dokun.");}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){if(picker!=null)picker.onReceiveValue(null);picker=cb;cameraUri=null;try{
    if(params.isCaptureEnabled()){File dir=new File(getCacheDir(),"camera");dir.mkdirs();File file=File.createTempFile("fis_",".jpg",dir);cameraUri=FileProvider.getUriForFile(MainActivity.this,getPackageName()+".files",file);
     Intent capture=new Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT,cameraUri);capture.setClipData(ClipData.newRawUri("Fiş",cameraUri));capture.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivityForResult(capture,PICK);
    }else{Intent chooser=params.createIntent();startActivityForResult(chooser,PICK);}return true;
   }catch(Exception e){picker.onReceiveValue(null);picker=null;cameraUri=null;Toast.makeText(MainActivity.this,"Fotoğraf seçilemedi. Galeriden tekrar dene.",Toast.LENGTH_LONG).show();return true;}}
  });
  refresh.setOnClickListener(v->{if(store.endpoint().isEmpty())setupEndpoint();else web.loadUrl(store.endpoint()+"/");});
  menu.setOnClickListener(v->menu());
 }
 private void offline(String msg){web.loadDataWithBaseURL(null,"<!doctype html><meta name='viewport' content='width=device-width,initial-scale=1'><body style='font-family:sans-serif;margin:32px;color:#252626'><h2>QABA</h2><p>"+msg+"</p></body>","text/html","UTF-8",null);}
 private void openBrowser(String url){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(Exception e){Toast.makeText(this,"Tarayıcı açılamadı.",Toast.LENGTH_SHORT).show();}}
 private void menu(){new AlertDialog.Builder(this).setTitle("QABA cihaz ayarları").setItems(new String[]{"Yönetici telefonunu bağla","Tarayıcıda yönetici ekranını aç","Bildirim iznini aç","Bağlantı adresini değiştir","Cihazı yerel olarak sıfırla"},(d,w)->{
  switch(w){case 0:pairDialog();break;case 1:if(!store.endpoint().isEmpty())openBrowser(store.endpoint()+"/");else setupEndpoint();break;case 2:notificationPermission();break;case 3:setupEndpoint();break;case 4:resetDevice();break;}
 }).show();}
 private void setupEndpoint(){
  EditText input=new EditText(this);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);input.setSingleLine(true);input.setHint("https://…chatgpt.site/");input.setText(store.endpoint());input.setPadding(dp(24),dp(12),dp(24),dp(12));
  AlertDialog dialog=new AlertDialog.Builder(this).setTitle("QABA bağlantısı").setMessage("Yöneticinin sana özel olarak ilettiği QABA şantiye adresini bir kez yapıştır.").setView(input).setPositiveButton("Bağlan",null).setNegativeButton("Vazgeç",null).create();
  dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(x->{String endpoint=DeviceStore.validEndpoint(input.getText().toString());if(endpoint.isEmpty()){input.setError("Geçerli HTTPS QABA Site bağlantısı gir.");return;}if(!endpoint.equals(store.endpoint())){store.clearPair();AlertSync.cancel(this);CookieManager.getInstance().removeAllCookies(null);}store.setEndpoint(endpoint);dialog.dismiss();web.loadUrl(endpoint+"/");}));dialog.show();
 }
 private void pairDialog(){if(store.endpoint().isEmpty()){setupEndpoint();return;}EditText input=new EditText(this);input.setSingleLine(true);input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);input.setHint("Tek kullanımlık bağlantı kodu");input.setPadding(dp(24),dp(12),dp(24),dp(12));
  new AlertDialog.Builder(this).setTitle("Yönetici cihazını bağla").setMessage("Tarayıcıda QABA yönetici hesabının Telefon ve Bildirimler bölümünden oluşturduğun kodu buraya gir.").setView(input).setNegativeButton("Vazgeç",null).setPositiveButton("Bağla",(d,w)->{String code=input.getText().toString().trim();if(code.isEmpty())return;String endpoint=store.endpoint();new Thread(()->{
    try{JSONObject data=new JSONObject().put("code",code);Api.Result result=Api.call(endpoint,"/api/device-pair",data.toString(),null);if(result.status!=200||result.cookie==null||!result.cookie.startsWith("__Host-qaba_admin="))throw new Exception(result.body.optString("error","Bağlantı kurulamadı. Yönetici kodunu ve erişim ayarlarını kontrol et."));
     store.pair(result.body.getString("notifyToken"),result.body.getLong("pairedAt"));runOnUiThread(()->{CookieManager.getInstance().setCookie(endpoint,result.cookie,ok->{CookieManager.getInstance().flush();web.loadUrl(endpoint+"/");});AlertSync.schedule(this);notificationPermission();Toast.makeText(this,"Yönetici telefonu bağlandı.",Toast.LENGTH_SHORT).show();});
    }catch(Exception e){runOnUiThread(()->Toast.makeText(this,e.getMessage()==null?"Bağlantı kurulamadı.":e.getMessage(),Toast.LENGTH_LONG).show());}
  },"qaba-pair").start();}).show();
 }
 private void notificationPermission(){if(Build.VERSION.SDK_INT>=33&&!AlertSync.permission(this))requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFY_PERMISSION);else Toast.makeText(this,"Bildirim izni açık.",Toast.LENGTH_SHORT).show();}
 private void resetDevice(){new AlertDialog.Builder(this).setTitle("Cihaz bağlantısını kaldır").setMessage("Bu telefondaki oturum ve bildirim bağlantısı silinir. Sunucudaki cihazı yönetici panelinden de iptal edebilirsin.").setNegativeButton("Vazgeç",null).setPositiveButton("Sıfırla",(d,w)->{store.clearPair();AlertSync.cancel(this);CookieManager.getInstance().removeAllCookies(ok->{CookieManager.getInstance().flush();web.loadUrl(store.endpoint()+"/");});}).show();}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK&&picker!=null){Uri[] chosen=result==RESULT_OK&&cameraUri!=null?new Uri[]{cameraUri}:WebChromeClient.FileChooserParams.parseResult(result,data);picker.onReceiveValue(chosen);picker=null;cameraUri=null;}}
 @Override protected void onResume(){super.onResume();active=true;handler.removeCallbacks(tick);handler.post(tick);if(store!=null)AlertSync.schedule(this);}
 @Override protected void onPause(){active=false;handler.removeCallbacks(tick);super.onPause();}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
}
