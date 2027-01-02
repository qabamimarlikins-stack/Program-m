package tr.qaba.socialai;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceError;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class OnlineActivity extends Activity {
 private static final String HOST="qaba-social-ai.tetherev-0100.chatgpt.site";
 private static final String URL="https://"+HOST+"/";
 private static final int PICK=121;
 private WebView web;
 private ValueCallback<Uri[]> files;
 @Override public void onCreate(Bundle state){
  super.onCreate(state);
  final int dark=Color.rgb(23,33,28);
  getWindow().setStatusBarColor(dark); getWindow().setNavigationBarColor(dark);
  LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);content.setBackgroundColor(dark);
  LinearLayout bar=new LinearLayout(this);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(14),dp(4),dp(8),dp(4));
  TextView title=new TextView(this);title.setText("QABA  •  SOCIAL AI");title.setTextColor(Color.WHITE);title.setTextSize(14);title.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);bar.addView(title,new LinearLayout.LayoutParams(0,dp(44),1f));
  Button refresh=new Button(this);refresh.setText("Yenile");refresh.setTextSize(12);refresh.setTextColor(Color.WHITE);refresh.setBackgroundColor(dark);refresh.setOnClickListener(v->web.reload());bar.addView(refresh,new LinearLayout.LayoutParams(dp(70),dp(44)));
  Button local=new Button(this);local.setText("Cihazda");local.setTextSize(12);local.setTextColor(Color.WHITE);local.setBackgroundColor(dark);local.setOnClickListener(v->finish());bar.addView(local,new LinearLayout.LayoutParams(dp(78),dp(44)));
  content.addView(bar,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,dp(52)));
  web=new WebView(this);content.addView(web,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,0,1));setContentView(content);
  WebSettings s=web.getSettings();s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setAllowFileAccess(false);s.setAllowContentAccess(true);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);s.setJavaScriptCanOpenWindowsAutomatically(false);s.setSupportMultipleWindows(false);
  // Respect the provider's session lifetime. Never store passwords or copy
  // credentials from another app. Retain provider-issued persistent cookies.
  CookieManager cookies=CookieManager.getInstance();
  cookies.setAcceptCookie(true);
  cookies.flush();
  // This WebView contains no native JavaScript bridge. Provider sign-in pages cannot access native file or clipboard interfaces.
  web.setWebViewClient(new WebViewClient(){
   @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest req){Uri u=req.getUrl();if(!req.isForMainFrame())return false;String h=u.getHost();if("https".equals(u.getScheme())&&(HOST.equals(h)||"auth.openai.com".equals(h)||"chatgpt.com".equals(h)||"accounts.google.com".equals(h)||"login.microsoftonline.com".equals(h)||"appleid.apple.com".equals(h)))return false;if("https".equals(u.getScheme())){try{startActivity(new Intent(Intent.ACTION_VIEW,u));}catch(ActivityNotFoundException e){Toast.makeText(OnlineActivity.this,"Bağlantı açılamadı.",Toast.LENGTH_SHORT).show();}}return true;}
   @Override public void onPageFinished(WebView v,String url){CookieManager.getInstance().flush();}
   @Override public void onReceivedError(WebView v,WebResourceRequest req,WebResourceError err){if(req.isForMainFrame())Toast.makeText(OnlineActivity.this,"Bağlantı kurulamadı. Cihazda sekmesini kullanabilirsin.",Toast.LENGTH_LONG).show();}
  });
  web.setWebChromeClient(new WebChromeClient(){
   @Override public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> cb,FileChooserParams params){if(files!=null)files.onReceiveValue(null);files=cb;try{Intent i=params.createIntent();i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,PICK);return true;}catch(ActivityNotFoundException e){files=null;cb.onReceiveValue(null);return true;}}
   @Override public boolean onJsConfirm(WebView v,String url,String msg,JsResult result){new AlertDialog.Builder(OnlineActivity.this).setMessage(msg).setPositiveButton("Onayla",(d,w)->result.confirm()).setNegativeButton("Vazgeç",(d,w)->result.cancel()).setOnCancelListener(d->result.cancel()).show();return true;}
   @Override public boolean onJsAlert(WebView v,String url,String msg,JsResult result){new AlertDialog.Builder(OnlineActivity.this).setMessage(msg).setPositiveButton("Tamam",(d,w)->result.confirm()).setOnCancelListener(d->result.confirm()).show();return true;}
  });
  web.setDownloadListener((url,ua,cd,mime,length)->{if(url.startsWith("blob:"))Toast.makeText(this,"Cihaza dosya dışa aktarımı için Cihazda stüdyosunu kullan. Bulut medya kayıtları çevrimiçi panelde kalır.",Toast.LENGTH_LONG).show();else if(url.startsWith("https://"))try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}catch(ActivityNotFoundException e){Toast.makeText(this,"Dosya açılamadı.",Toast.LENGTH_SHORT).show();}});
  if(state==null)web.loadUrl(URL);else if(web.restoreState(state)==null)web.loadUrl(URL);
 }
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
 @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==PICK&&files!=null){ValueCallback<Uri[]> f=files;files=null;f.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data));}}
 @Override protected void onPause(){CookieManager.getInstance().flush();super.onPause();}
 @Override protected void onStop(){CookieManager.getInstance().flush();super.onStop();}
 @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);web.saveState(state);}
 @Override public void onBackPressed(){if(web.canGoBack())web.goBack();else super.onBackPressed();}
 @Override protected void onDestroy(){if(files!=null)files.onReceiveValue(null);web.destroy();super.onDestroy();}
}
