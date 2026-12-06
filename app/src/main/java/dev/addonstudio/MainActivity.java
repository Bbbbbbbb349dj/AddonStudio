package dev.addonstudio;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.graphics.Color;import android.os.*;import android.view.*;import android.widget.*;import android.text.Editable;import android.text.TextWatcher;import org.json.*;import java.util.*;import java.util.concurrent.*;

public class MainActivity extends Activity {
 private final int BG=Color.rgb(16,19,24),CARD=Color.rgb(32,40,48),TEXT=Color.rgb(235,242,247),MUTED=Color.rgb(161,179,190),ACCENT=Color.rgb(155,217,197);
 private Store store;private LinearLayout root,body;private TextView status;private String tab="Home";private final ExecutorService io=Executors.newFixedThreadPool(2);private final Handler handler=new Handler(Looper.getMainLooper());
 private List<Core.Entry> directoryEntries=Collections.emptyList();
 private boolean directoryLoaded=false,directoryBusy=false;
 private String directoryStatus="Load cached directory or sync FMHY";
 private int directoryPage=0;
 private String directoryFilter="";
 private final Runnable refresh=new Runnable(){public void run(){if(status!=null&&tab.equals("Home"))status.setText(AddonService.status+" · "+AddonService.requests+" requests");handler.postDelayed(this,750);}};
 @Override public void onCreate(Bundle b){super.onCreate(b);store=new Store(this);if(!getPreferences(0).getBoolean("seeded",false)){JSONObject demo=Engine.newProvider("Big Buck Bunny · demo",Engine.DEMO_URL);Store.put(demo,"adapter","demo");Store.put(demo,"authorized",true);Store.put(demo,"enabled",true);Store.put(demo,"tested",true);store.save(demo);getPreferences(0).edit().putBoolean("seeded",true).apply();}render();handler.post(refresh);}
 @Override protected void onDestroy(){handler.removeCallbacks(refresh);io.shutdownNow();super.onDestroy();}
 private int dp(int n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(4),0,dp(4));return t;}
 private Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setMinHeight(dp(48));b.setOnClickListener(v->r.run());return b;}
 private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);return l;}
 private void pair(LinearLayout parent,String a,Runnable ra,String b,Runnable rb){LinearLayout r=row();r.addView(button(a,ra),new LinearLayout.LayoutParams(0,-2,1));r.addView(button(b,rb),new LinearLayout.LayoutParams(0,-2,1));parent.addView(r);}
 private LinearLayout card(LinearLayout parent){LinearLayout l=vertical();android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(CARD);d.setCornerRadius(dp(18));l.setBackground(d);l.setPadding(dp(16),dp(14),dp(16),dp(14));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(12);parent.addView(l,p);return l;}
 private void render(){status=null;root=vertical();root.setBackgroundColor(BG);root.setPadding(dp(16),dp(12),dp(16),dp(8));if(Build.VERSION.SDK_INT>=35)root.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(dp(16)+bars.left,dp(12)+bars.top,dp(16)+bars.right,dp(8)+bars.bottom);return insets;});setContentView(root);root.addView(text("ADDON STUDIO",13,ACCENT));root.addView(text(tab,29,TEXT));ScrollView sc=new ScrollView(this);body=vertical();sc.addView(body);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));LinearLayout nav=row();for(String s:new String[]{"Home","Sources","Discover"}){Button b=button(s,()->{tab=s;render();});if(tab.equals(s))b.setTextColor(ACCENT);nav.addView(b,new LinearLayout.LayoutParams(0,-2,1));}root.addView(nav);switch(tab){case "Sources":sources();break;case "Discover":discover();break;default:home();}}
 private void home(){LinearLayout c=card(body);c.addView(text("LOCAL SERVER",12,ACCENT));status=text(AddonService.status,23,TEXT);c.addView(status);c.addView(text(Core.MANIFEST,15,MUTED));pair(c,"Start server",()->{if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},1);startForegroundService(new Intent(this,AddonService.class));},"Stop",()->stopService(new Intent(this,AddonService.class)));c.addView(button("Copy manifest URL",()->{ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);cm.setPrimaryClip(ClipData.newPlainText("Manifest",Core.MANIFEST));toast("Manifest copied");}));LinearLayout stats=card(body);int active=0;for(JSONObject p:store.list())if(p.optBoolean("enabled"))active++;stats.addView(text(active+" active / "+store.list().size()+" saved providers",20,TEXT));stats.addView(text("Start the server, copy the URL, then install it in Nuvio. Try Big Buck Bunny (2008), IMDb tt1254207, using the included sample provider.",15,MUTED));stats.addView(button("Test local server",()->background(()->{try(java.net.Socket sock=new java.net.Socket()){sock.connect(new java.net.InetSocketAddress("127.0.0.1",7000),1500);sock.setSoTimeout(2000);sock.getOutputStream().write("GET /health HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.InputStreamReader(sock.getInputStream()));String l=reader.readLine();if(l==null||!l.contains("200"))throw new java.io.IOException("Health check failed");return "Loopback server responded HTTP 200";}},s->message("Server test",s))));LinearLayout info=card(body);info.addView(text("Provider policy",17,TEXT));info.addView(text("Directory links are discovery records. Enable only media providers you have permission to access through third-party players. No DRM or access-control bypass.",14,MUTED));}
 private void sources(){body.addView(button("+ Add custom provider",()->edit(Engine.newProvider("",""))));for(JSONObject p:store.list()){LinearLayout c=card(body);c.addView(text(p.optString("name"),19,TEXT));c.addView(text(p.optString("adapter")+" · "+(p.optBoolean("tested")?"Tested":"Not tested"),13,ACCENT));c.addView(text(p.optString("url"),13,MUTED));if(!p.optString("analysis").isEmpty())c.addView(text(p.optString("analysis"),13,MUTED));Switch sw=new Switch(this);sw.setText("Enabled");sw.setChecked(p.optBoolean("enabled"));sw.setOnCheckedChangeListener((v,on)->{if(on&&(!p.optBoolean("authorized")||!p.optBoolean("tested"))){sw.setChecked(false);toast("Authorize and test this provider first");return;}Store.put(p,"enabled",on);store.save(p);});c.addView(sw);pair(c,"Configure",()->edit(p),"Test",()->test(p));pair(c,"Analyze",()->analyze(p),"Delete",()->new AlertDialog.Builder(this).setTitle("Delete provider?").setMessage(p.optString("name")).setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{store.remove(p.optString("key"));render();}).show());}}
 private void loadDirectory(boolean sync){
  if(directoryBusy||isFinishing()||isDestroyed())return;
  directoryBusy=true;directoryStatus=sync?"Downloading and parsing FMHY…":"Loading saved directory…";
  if(tab.equals("Discover"))render();
  try{io.execute(()->{
   try{
    String markdown=sync?Net.get(Core.DIRECTORY,4_000_000):store.cachedDirectory();
    List<Core.Entry> parsed=Core.directory(markdown);
    if(sync&&parsed.isEmpty())throw new java.io.IOException("Directory contained no recognizable provider links. Previous cache retained.");
    if(sync)store.cacheDirectory(markdown);
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed())return;
     directoryEntries=parsed;directoryLoaded=true;directoryBusy=false;directoryPage=0;
     directoryStatus=parsed.size()+" directory entries"+(sync?" · synced":" · cached");
     if(tab.equals("Discover"))render();
    });
   }catch(Exception|LinkageError e){
    android.util.Log.e("AddonStudio","FMHY directory operation failed",e);
    runOnUiThread(()->{
     if(isFinishing()||isDestroyed())return;
     directoryLoaded=true;directoryBusy=false;
     directoryStatus="Sync failed: "+e.getClass().getSimpleName()+": "+(e.getMessage()==null?"No details":e.getMessage());
     if(tab.equals("Discover"))render();
    });
   }
  });}catch(java.util.concurrent.RejectedExecutionException e){directoryBusy=false;directoryLoaded=true;directoryStatus="Worker unavailable. Reopen the app.";if(tab.equals("Discover"))render();}
 }
 private void discover(){
  body.addView(text("FMHY · video directory",17,TEXT));
  body.addView(text("Directory links are unverified until configured.",14,MUTED));
  Button sync=button(directoryBusy?"Working…":"Sync FMHY",()->loadDirectory(true));sync.setEnabled(!directoryBusy);body.addView(sync);
  body.addView(text(directoryStatus,14,ACCENT));
  if(!directoryLoaded&&!directoryBusy){handler.post(()->{if(tab.equals("Discover")&&!directoryLoaded&&!directoryBusy)loadDirectory(false);});}
  EditText filter=new EditText(this);filter.setSingleLine(true);filter.setHint("Filter by name or category");filter.setText(directoryFilter);body.addView(filter);
  LinearLayout list=vertical();body.addView(list);
  final int pageSize=20;
  Runnable populate=()->{
   list.removeAllViews();String q=directoryFilter.toLowerCase(Locale.ROOT);
   List<Core.Entry> matching=new ArrayList<>();
   for(Core.Entry e:directoryEntries)if((e.name()+" "+e.category()).toLowerCase(Locale.ROOT).contains(q))matching.add(e);
   int pages=Math.max(1,(matching.size()+pageSize-1)/pageSize);
   directoryPage=Math.min(directoryPage,pages-1);
   int from=directoryPage*pageSize,to=Math.min(from+pageSize,matching.size());
   list.addView(text(matching.size()+" matches · page "+(directoryPage+1)+" / "+pages,13,MUTED));
   for(int i=from;i<to;i++){Core.Entry e=matching.get(i);LinearLayout c=card(list);c.addView(text(e.name(),17,TEXT));c.addView(text(e.category()+" · "+e.url(),13,MUTED));c.addView(button("Import disabled",()->{boolean exists=store.list().stream().anyMatch(p->p.optString("url").equals(e.url()));if(exists){toast("Already imported");return;}JSONObject p=Engine.newProvider(e.name(),e.url());Store.put(p,"origin","FMHY");store.save(p);toast("Imported. Configure in Sources.");}));}
   if(pages>1){LinearLayout nav=row();Button prev=button("Previous",()->{directoryPage--;render();});prev.setEnabled(directoryPage>0);Button next=button("Next",()->{directoryPage++;render();});next.setEnabled(directoryPage+1<pages);nav.addView(prev,new LinearLayout.LayoutParams(0,-2,1));nav.addView(next,new LinearLayout.LayoutParams(0,-2,1));list.addView(nav);}
  };
  filter.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int c){directoryFilter=s.toString();directoryPage=0;populate.run();}public void afterTextChanged(Editable e){}});
  populate.run();
 }
 private EditText field(LinearLayout l,String label,String value){l.addView(text(label,13,MUTED));EditText e=new EditText(this);e.setText(value);e.setSingleLine(true);l.addView(e);return e;}
 private void edit(JSONObject original){JSONObject p=Store.object(original.toString());LinearLayout l=vertical();l.setPadding(dp(18),dp(8),dp(18),dp(8));EditText name=field(l,"Provider name",p.optString("name")),url=field(l,"HTTPS website / media / manifest URL",p.optString("url"));l.addView(text("Adapter",13,MUTED));Spinner adapter=new Spinner(this);String[] modes={"auto","html","search","json","jsonld","direct","stremio","unsupported","demo"};ArrayAdapter<String> aa=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,modes);adapter.setAdapter(aa);adapter.setSelection(Math.max(0,Arrays.asList(modes).indexOf(p.optString("adapter"))));l.addView(adapter);EditText id=field(l,"Exact IMDb video ID (e.g. tt1254207)",p.optString("contentId"));EditText template=field(l,"Optional endpoint template with {id} and {type}",p.optString("template"));EditText selector=field(l,"HTML media CSS selector",p.optString("selector","video[src], video source[src]"));CheckBox auth=new CheckBox(this);auth.setText("I have permission for third-party playback and provider access");auth.setChecked(p.optBoolean("authorized"));l.addView(auth);ScrollView sc=new ScrollView(this);sc.addView(l);AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Provider configuration").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{String u=url.getText().toString().trim(),t=template.getText().toString().trim(),i=id.getText().toString().trim(),mode=adapter.getSelectedItem().toString();if(name.getText().toString().trim().isEmpty()||!Core.https(u)){toast("Name and valid HTTPS URL required");return;}if(!t.isEmpty()&&(!t.contains("{id}")||!Core.https(t.replace("{id}","tt1254207").replace("{type}","movie")))){toast("Invalid endpoint template");return;}if(!i.isEmpty()&&!Core.validId(i.contains(":")?"series":"movie",i)){toast("Invalid exact video ID");return;}Store.put(p,"name",name.getText().toString().trim());Store.put(p,"url",u);Store.put(p,"adapter",mode);Store.put(p,"contentId",i);Store.put(p,"template",t);Store.put(p,"selector",selector.getText().toString());Store.put(p,"authorized",auth.isChecked());Store.put(p,"enabled",false);Store.put(p,"tested",false);store.save(p);dialog.dismiss();tab="Sources";render();}));dialog.show();}
 private void analyze(JSONObject p){if(!p.optBoolean("authorized")){message("Authorization required","Configure the provider and confirm authorized access before analysis.");return;}if(p.optString("adapter").equals("demo")){message("Demo provider","The demo adapter is built in.");return;}background(()->Engine.analyze(p),result->{Store.put(result,"tested",false);store.save(result);render();message("Analysis result",result.optString("adapter")+"\n"+result.optString("analysis"));});}
 private void test(JSONObject p){if(!p.optBoolean("authorized")){toast("Authorize provider first");return;}EditText input=new EditText(this);input.setSingleLine(true);input.setText(p.optString("contentId").isEmpty()?Engine.DEMO_ID:p.optString("contentId"));new AlertDialog.Builder(this).setTitle("Test exact movie or episode ID").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Run",(d,w)->{String id=input.getText().toString().trim(),type=id.contains(":")?"series":"movie";if(!Core.validId(type,id)){toast("Invalid ID");return;}background(()->Engine.resolve(p,new Core.Request(type,id)),results->{Store.put(p,"tested",!results.isEmpty());if(results.isEmpty())Store.put(p,"enabled",false);store.save(p);render();StringBuilder report=new StringBuilder(results.size()+" candidate media URL(s).\nA candidate is not proof of successful playback.\n");for(JSONObject s:results)report.append("\n").append(s.optString("title")).append("\n").append(s.optString("url")).append("\n");message("Provider test",report.toString());});}).show();}
 private interface Work<T>{T run()throws Exception;}private interface Done<T>{void run(T value);}
 private <T> void background(Work<T> job,Done<T> done){ProgressDialog progress=new ProgressDialog(this);progress.setMessage("Working…");progress.setCancelable(false);progress.show();io.execute(()->{try{T r=job.run();runOnUiThread(()->{if(isFinishing()||isDestroyed())return;progress.dismiss();try{done.run(r);}catch(RuntimeException|LinkageError e){android.util.Log.e("AddonStudio","UI callback failed",e);message("Operation failed",e.toString());}});}catch(Exception e){runOnUiThread(()->{if(isFinishing()||isDestroyed())return;progress.dismiss();message("Operation failed",e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());});}});}
 private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}private void message(String title,String s){new AlertDialog.Builder(this).setTitle(title).setMessage(s).setPositiveButton("OK",null).show();}
}
