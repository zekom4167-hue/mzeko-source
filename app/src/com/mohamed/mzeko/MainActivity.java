package com.mohamed.mzeko;
import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;
import android.webkit.JavascriptInterface;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import org.json.JSONArray;
import org.json.JSONObject;
public class MainActivity extends Activity {
  static final String BASE="https://zekom4167-hue.github.io/programmer-tools/";
  static final String HOME_A="file:///android_asset/site/index.html";
  String filesPrefix; boolean syncing=false;
  String home(){ File f=new File(getFilesDir(),"site/index.html"); return f.exists()?"file://"+f.getAbsolutePath():HOME_A; }
  boolean ours(String u){ return u!=null&&(u.startsWith("file:///android_asset/site/")||u.startsWith(filesPrefix)); }
  static final String ERR="file:///android_asset/site/error.html";
  WebView w; View splash; SharedPreferences sp; int restoreY=0; boolean first=true;
  @Override protected void onCreate(Bundle b){
    super.onCreate(b);
    sp=getSharedPreferences("mz",0); filesPrefix="file://"+getFilesDir().getAbsolutePath()+"/site/";
    FrameLayout root=new FrameLayout(this); root.setBackgroundColor(Color.parseColor("#0a0f1e"));
    w=new WebView(this); w.setBackgroundColor(Color.parseColor("#0a0f1e"));
    root.addView(w,new FrameLayout.LayoutParams(-1,-1));
    FrameLayout sv=new FrameLayout(this); sv.setBackgroundColor(Color.parseColor("#0a0f1e"));
    ImageView iv=new ImageView(this); iv.setImageResource(R.mipmap.ic_launcher);
    int p=(int)(getResources().getDisplayMetrics().density*120);
    FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(p,p); lp.gravity=android.view.Gravity.CENTER;
    sv.addView(iv,lp); root.addView(sv,new FrameLayout.LayoutParams(-1,-1)); splash=sv;
    setContentView(root);
    WebSettings s=w.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
    s.setAllowFileAccess(true); s.setAllowFileAccessFromFileURLs(false); s.setAllowUniversalAccessFromFileURLs(false);
    s.setAllowContentAccess(false); s.setMediaPlaybackRequiresUserGesture(true);
    w.addJavascriptInterface(new Object(){
      @JavascriptInterface public void share(String t){
        Intent i=new Intent(Intent.ACTION_SEND); i.setType("text/plain"); i.putExtra(Intent.EXTRA_TEXT,t);
        startActivity(Intent.createChooser(i,"MZEKO"));
      }
    },"MZ");
    w.setWebViewClient(new WebViewClient(){
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r){
        Uri u=r.getUrl();
        if("mz".equals(u.getScheme())){ startSync(); return true; }
        if("file".equals(u.getScheme())&&ours(u.toString())) return false;
        try{ startActivity(new Intent(Intent.ACTION_VIEW,u)); }catch(Exception e){ Toast.makeText(MainActivity.this,"No app can open this link",Toast.LENGTH_SHORT).show(); }
        return true;
      }
      @Override public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e){
        if(r.isForMainFrame()){ sp.edit().remove("url").remove("y").apply(); v.loadUrl(ERR); }
      }
      @Override public void onPageFinished(WebView v, String url){
        if(first){ first=false; final int y=restoreY; if(y>0) v.postDelayed(new Runnable(){public void run(){ w.scrollTo(0,y);} },150); }
        v.postDelayed(new Runnable(){public void run(){ splash.setVisibility(View.GONE);} },250);
      }
    });
    String last=sp.getString("url",null); restoreY=sp.getInt("y",0);
    if(ours(last)&&!last.startsWith(ERR)) w.loadUrl(last); else { restoreY=0; w.loadUrl(home()); }
  }

  void toast(final String m){ runOnUiThread(new Runnable(){public void run(){ Toast.makeText(MainActivity.this,m,Toast.LENGTH_LONG).show(); }}); }
  void startSync(){
    if(syncing){ toast("التحديث شغال..."); return; }
    syncing=true; toast("بفحص التحديثات...");
    new Thread(new Runnable(){public void run(){ try{ doSync(); }catch(Exception e){ toast("فشل التحديث (محتاج إنترنت): "+e.getClass().getSimpleName()); } finally{ syncing=false; } }}).start();
  }
  byte[] get(String path) throws Exception{
    HttpURLConnection c=(HttpURLConnection)new URL(BASE+path).openConnection();
    c.setConnectTimeout(15000); c.setReadTimeout(30000);
    if(c.getResponseCode()!=200) throw new IOException("HTTP "+c.getResponseCode());
    InputStream in=c.getInputStream(); ByteArrayOutputStream o=new ByteArrayOutputStream(); byte[] b=new byte[16384]; int n;
    while((n=in.read(b))>0) o.write(b,0,n); in.close(); return o.toByteArray();
  }
  static String hex(byte[] d) throws Exception{ byte[] h=MessageDigest.getInstance("SHA-256").digest(d); StringBuilder sb=new StringBuilder(); for(byte x:h) sb.append(String.format("%02x",x)); return sb.toString(); }
  static void rm(File f){ if(f.isDirectory()) for(File c:f.listFiles()) rm(c); f.delete(); }
  void doSync() throws Exception{
    JSONObject m=new JSONObject(new String(get("content.json"),"UTF-8"));
    String v=m.getString("version");
    if(v.equals(sp.getString("cv","")) && new File(getFilesDir(),"site/index.html").exists()){ toast("المحتوى محدّث بالفعل ("+v+")"); return; }
    JSONArray fs=m.getJSONArray("files");
    File tmp=new File(getFilesDir(),"site_tmp"); rm(tmp); tmp.mkdirs();
    for(int i=0;i<fs.length();i++){
      JSONObject o=fs.getJSONObject(i); String p=o.getString("p");
      if(!p.matches("[A-Za-z0-9_\\-]+\\.(html|jpg|png|mp4|svg|json|txt|css|js)|videos/[A-Za-z0-9_\\-]+\\.mp4")) throw new IOException("bad path");
      byte[] d=get(p);
      if(!hex(d).equals(o.getString("h"))) throw new IOException("hash mismatch "+p);
      File out=new File(tmp,p); out.getParentFile().mkdirs();
      FileOutputStream fo=new FileOutputStream(out); fo.write(d); fo.close();
    }
    for(String a:new String[]{"owner.html","owner.jpg","error.html"}){
      InputStream in=getAssets().open("site/"+a); FileOutputStream fo=new FileOutputStream(new File(tmp,a)); byte[] b=new byte[8192]; int n; while((n=in.read(b))>0) fo.write(b,0,n); fo.close(); in.close();
    }
    File ix=new File(tmp,"index.html"); FileInputStream fi=new FileInputStream(ix); ByteArrayOutputStream bo=new ByteArrayOutputStream(); byte[] b=new byte[8192]; int n; while((n=fi.read(b))>0) bo.write(b,0,n); fi.close();
    String h=bo.toString("UTF-8"); String link="<a href=\"about.html\">";
    if(h.contains(link)&&!h.contains("mz://update")) h=h.replace(link,"<a href=\"mz://update\">\uD83D\uDD04 تحديث المحتوى</a> · "+link);
    FileOutputStream fo=new FileOutputStream(ix); fo.write(h.getBytes("UTF-8")); fo.close();
    File dst=new File(getFilesDir(),"site"); rm(dst); if(!tmp.renameTo(dst)) throw new IOException("rename");
    sp.edit().putString("cv",v).remove("url").remove("y").apply();
    toast("تم التحديث: "+fs.length()+" ملف ("+v+")");
    runOnUiThread(new Runnable(){public void run(){ w.loadUrl(home()); }});
  }
  @Override protected void onPause(){
    super.onPause();
    String u=w.getUrl();
    if(ours(u)&&!u.startsWith(ERR)) sp.edit().putString("url",u).putInt("y",w.getScrollY()).apply();
  }
  @Override public void onBackPressed(){ if(w.canGoBack()) w.goBack(); else super.onBackPressed(); }
}
