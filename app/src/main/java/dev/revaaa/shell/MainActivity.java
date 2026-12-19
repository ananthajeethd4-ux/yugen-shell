package dev.revaaa.shell;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
    private final Handler tick=new Handler(Looper.getMainLooper());
    private final ArrayList<ResolveInfo> apps=new ArrayList<>();
    private final ArrayList<String> terminalLines=new ArrayList<>();
    private android.content.SharedPreferences prefs;
    private TextView clock,date,battery,focus,terminalOutput;
    private EditText command;
    private String screen="home";
    private float touchX,touchY;
    private VoiceSession voiceSession;
    private TextView voiceStatus;
    private EditText voiceInput;
    private final static int MIC_REQUEST=802, HOME_REQUEST=803, WALL_REQUEST=804;
    private boolean wallpaperBusy;
    private boolean wallpaperImporting;
    private final String[] wallNames={"Graphite","Obsidian","Slate","Warm sand","Custom photo"};
    private final String[] iconNames={"Pearl","Sage","Ice blue","Sand","Lavender","Rose"};
    private final int[] iconColors={0xfff1f3ef,0xffc1d4bd,0xffa2d4ef,0xffe0c6a2,0xffc9bcf1,0xffefaebc};
    private TextView panelBattery,panelRam;
    private final Runnable refresh=new Runnable(){public void run(){updateInfo();tick.postDelayed(this,1000);}};
    @Override public void onCreate(Bundle b){
        super.onCreate(b); prefs=getSharedPreferences("launcher",MODE_PRIVATE);
        getWindow().setStatusBarColor(Ui.BG);getWindow().setNavigationBarColor(Ui.BG);
        if(!Settings.System.canWrite(this)&&prefs.contains("brightness")){WindowManager.LayoutParams w=getWindow().getAttributes();w.screenBrightness=Math.max(.05f,prefs.getInt("brightness",80)/100f);getWindow().setAttributes(w);}
        reload();home();tick.post(refresh);
        if(!isDefaultHome()&&!prefs.getBoolean("homeRoleExplained",false)){getWindow().getDecorView().post(()->{if(!isFinishing()&&!isDefaultHome()&&screen.equals("home"))offerHomeRole();});}
    }
    @Override public void onResume(){super.onResume();reload();applyBarMode();if(Settings.System.canWrite(this)){WindowManager.LayoutParams w=getWindow().getAttributes();w.screenBrightness=-1f;getWindow().setAttributes(w);}if(screen.equals("quick")){control();}else if(screen.equals("home")){home();}else if(screen.equals("os")){osSettings();}else updateInfo();}
    @Override protected void onPause(){if(voiceSession!=null){voiceSession.pause();if(voiceStatus!=null)voiceStatus.setText("Microphone stopped");}super.onPause();}
    @Override public void onDestroy(){tick.removeCallbacks(refresh);if(voiceSession!=null)voiceSession.close();if(torchManager!=null&&torchCallback!=null){try{torchManager.unregisterTorchCallback(torchCallback);}catch(Exception ignored){}}super.onDestroy();}
    @Override public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);home();}
    @Override public void onBackPressed(){if(!screen.equals("home"))home();}
    @Override public void onWindowFocusChanged(boolean hasFocus){super.onWindowFocusChanged(hasFocus);if(hasFocus)applyBarMode();}
    private void applyBarMode(){
        if(prefs==null)return;
        WindowInsetsController c=getWindow().getInsetsController();if(c==null)return;
        // Only hide the status bar in our own window. Keep navigation and emergency/system gestures available.
        c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        if(prefs.getBoolean("immersiveHome",true)&&(screen.equals("home")||screen.equals("quick")))c.hide(WindowInsets.Type.statusBars());
        else c.show(WindowInsets.Type.statusBars());
    }
    private boolean isDefaultHome(){try{RoleManager roles=getSystemService(RoleManager.class);return roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_HOME)&&roles.isRoleHeld(RoleManager.ROLE_HOME);}catch(Exception e){return false;}}
    private void offerHomeRole(){
        prefs.edit().putBoolean("homeRoleExplained",true).apply();
        new AlertDialog.Builder(this).setTitle("Make YŪGEN your home?")
          .setMessage("Android lets you choose one default Home app. Set YŪGEN as default to return here with the Home gesture. Nothing OS stays available for recovery.")
          .setNegativeButton("Later",null).setPositiveButton("Choose YŪGEN",(d,w)->requestHomeRole()).show();
    }
    private void requestHomeRole(){
        if(isDefaultHome()){toast("YŪGEN is already your default home.");return;}
        try{RoleManager roles=getSystemService(RoleManager.class);if(roles!=null&&roles.isRoleAvailable(RoleManager.ROLE_HOME)){startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_HOME),HOME_REQUEST);return;}}catch(Exception ignored){}
        settings(Settings.ACTION_HOME_SETTINGS);
    }
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==HOME_REQUEST){reload();if(isDefaultHome()){toast("YŪGEN is your default Home.");home();}else toast("Default Home was not changed.");}else if(request==WALL_REQUEST&&result==RESULT_OK&&data!=null&&data.getData()!=null){importWallpaper(data.getData());}}

    private void reload(){
        Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list=getPackageManager().queryIntentActivities(q,0);
        HashSet<String> otherHomes=new HashSet<>();
        if(isDefaultHome()&&prefs!=null&&prefs.getBoolean("hideOtherHomes",true)){
            Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
            for(ResolveInfo h:getPackageManager().queryIntentActivities(home,0))otherHomes.add(h.activityInfo.packageName);
        }
        apps.clear();for(ResolveInfo a:list)if(!a.activityInfo.packageName.equals(getPackageName())&&!otherHomes.contains(a.activityInfo.packageName))apps.add(a);
        apps.sort(Comparator.comparing(a->a.loadLabel(getPackageManager()).toString().toLowerCase(Locale.ROOT)));
    }
    private String label(ResolveInfo a){return a.loadLabel(getPackageManager()).toString();}
    private void launch(ResolveInfo a){
        Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(new ComponentName(a.activityInfo.packageName,a.activityInfo.name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        String name=label(a).toLowerCase(Locale.ROOT), pkg=a.activityInfo.packageName.toLowerCase(Locale.ROOT);
        if(name.contains("camera")||pkg.contains("camera")){confirmCamera(()->safeIntent(i));return;}
        safeIntent(i);
    }
    private boolean openNamed(String query){
        String q=query.trim().toLowerCase(Locale.ROOT);
        if(q.isEmpty())return false;
        for(ResolveInfo a:apps)if(label(a).equalsIgnoreCase(q)||a.activityInfo.packageName.equalsIgnoreCase(q)){launch(a);return true;}
        List<ResolveInfo> found=matches(q);if(found.size()==1){launch(found.get(0));return true;}
        drawer(query);return false;
    }
    private List<ResolveInfo> matches(String q){
        ArrayList<ResolveInfo> found=new ArrayList<>();q=q.trim().toLowerCase(Locale.ROOT);
        for(ResolveInfo a:apps)if(label(a).toLowerCase(Locale.ROOT).contains(q)||a.activityInfo.packageName.toLowerCase(Locale.ROOT).contains(q))found.add(a);return found;
    }
    private void safeIntent(Intent intent){try{startActivity(intent);}catch(Exception e){toast("This action is unavailable on your phone.");}}
    private void settings(String action){safeIntent(new Intent(action));}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    private void hideKeyboard(){View v=getCurrentFocus();if(v!=null){((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(v.getWindowToken(),0);v.clearFocus();}}
    private void clearRefs(){clock=null;date=null;battery=null;focus=null;terminalOutput=null;command=null;panelBattery=null;panelRam=null;
        if(voiceSession!=null){voiceSession.close();voiceSession=null;}voiceStatus=null;voiceInput=null;}
    private void confirmCamera(Runnable action){new AlertDialog.Builder(this).setTitle("Open camera?").setMessage("YŪGEN never opens the camera or captures photos itself. Continue to the external camera app? Its own Android permissions apply.").setNegativeButton("Cancel",null).setPositiveButton("Open",(d,w)->action.run()).show();}
    private void openCamera(){confirmCamera(()->safeIntent(new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));}

    private LinearLayout page(String title,String sub){
        hideKeyboard();clearRefs();ScrollView s=new ScrollView(this);s.setFillViewport(true);s.setBackgroundColor(Ui.BG);
        LinearLayout l=Ui.col(this);Ui.padding(l,22);s.addView(l);setContentView(s);applyBarMode();
        l.addView(Ui.button(this,"‹  Home",this::home));Ui.space(l,22);l.addView(Ui.text(this,title,29,Ui.FG));if(!sub.isEmpty()){Ui.space(l,5);l.addView(Ui.text(this,sub,14,Ui.MUTED));}
        Ui.space(l,20);return l;
    }
    private void home(){
        hideKeyboard();clearRefs();screen="home";
        FrameLayout frame=new FrameLayout(this);
        ImageView wall=new ImageView(this);wall.setScaleType(ImageView.ScaleType.CENTER_CROP);setWallpaperImage(wall);frame.addView(wall,new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(this);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x200b100e,0x000b100e,0x500b100e,0xc90b100e}));frame.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);
        LinearLayout l=Ui.col(this);Ui.padding(l,20);scroll.addView(l,new ScrollView.LayoutParams(-1,-2));frame.addView(scroll,new FrameLayout.LayoutParams(-1,-1));setContentView(frame);applyBarMode();
        LinearLayout top=Ui.row(this);TextView brand=Ui.mono(this,"YŪGEN",12,Ui.FG);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));TextView modeLabel=Ui.mono(this,prefs.getString("mode","BUILD"),12,Ui.ACC);modeLabel.setOnClickListener(v->osSettings());modeLabel.setContentDescription("Open YŪGEN system preferences");top.addView(modeLabel);l.addView(top);Ui.space(l,30);
        date=Ui.text(this,"",15,Ui.FG);l.addView(date);
        clock=Ui.text(this,"",80,Ui.FG);clock.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));clock.setIncludeFontPadding(false);l.addView(clock);
        battery=Ui.mono(this,"",12,Ui.ACC);l.addView(battery);
        View empty=new View(this);empty.setMinimumHeight(Ui.dp(this,75));l.addView(empty,new LinearLayout.LayoutParams(1,0,1));
        focus=Ui.mono(this,"",13,Ui.FG);focus.setPadding(Ui.dp(this,12),Ui.dp(this,10),Ui.dp(this,12),Ui.dp(this,10));focus.setBackground(Ui.shape(this,0xee171b19,16,0xff303a34));l.addView(focus);Ui.space(l,12);
        LinearLayout r1=Ui.row(this);
        shortcut(r1,"SORA","ai",this::assistant);shortcut(r1,"GitHub","git",()->openNamed("GitHub"));shortcut(r1,"Shell","shell",this::terminal);l.addView(r1);Ui.space(l,13);
        LinearLayout r2=Ui.row(this);
        shortcut(r2,"Camera","camera",this::openCamera);
        shortcut(r2,"Files","files",()->openNamed("files"));shortcut(r2,"Phone","phone",()->safeIntent(new Intent(Intent.ACTION_DIAL)));l.addView(r2);Ui.space(l,17);
        TextView prompt=Ui.mono(this,"›  user@yugen:~$",15,Ui.FG);Ui.padding(prompt,15);prompt.setBackground(Ui.shape(this,0xd31c2320,28,0x9053695a));prompt.setOnClickListener(v->terminal());l.addView(prompt);Ui.space(l,12);
        LinearLayout nav=Ui.row(this);TextView a=Ui.button(this,"Apps",()->drawer(""));TextView b=Ui.button(this,"Control deck ↓",this::control);nav.addView(a,new LinearLayout.LayoutParams(0,-2,1));View gap=new View(this);nav.addView(gap,new LinearLayout.LayoutParams(Ui.dp(this,10),1));nav.addView(b,new LinearLayout.LayoutParams(0,-2,1));l.addView(nav);if(!isDefaultHome()){Ui.space(l,8);l.addView(Ui.button(this,"Activate as default home",this::requestHomeRole));}updateInfo();
    }
    private void shortcut(LinearLayout r,String title,String type,Runnable run){
        LinearLayout cell=Ui.col(this);cell.setGravity(Gravity.CENTER);Ui.padding(cell,8);Glyph g=new Glyph(this,type,iconColor());g.setBackground(Ui.shape(this,0xe61c2320,17,0xff343d37));Ui.padding(g,11);cell.addView(g,new LinearLayout.LayoutParams(Ui.dp(this,53),Ui.dp(this,53)));Ui.space(cell,5);cell.addView(Ui.text(this,title,12,Ui.FG));cell.setOnClickListener(v->run.run());cell.setFocusable(true);cell.setContentDescription(title);r.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
    }
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent event){
        if(screen.equals("home")){
            if(event.getActionMasked()==MotionEvent.ACTION_DOWN){touchX=event.getX();touchY=event.getY();}
            else if(event.getActionMasked()==MotionEvent.ACTION_UP){
                float dx=event.getX()-touchX,dy=event.getY()-touchY;
                int threshold=Ui.dp(this,100);
                if(Math.abs(dy)>threshold&&Math.abs(dy)>Math.abs(dx)*1.5){
                    MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();if(dy>0)control();else drawer("");return true;
                }
                if(Math.abs(dx)>threshold&&Math.abs(dx)>Math.abs(dy)*1.7){
                    MotionEvent cancel=MotionEvent.obtain(event);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();if(dx>0)terminal();else control();return true;
                }
            }
        }return super.dispatchTouchEvent(event);
    }
    private int batteryLevel(){BatteryManager b=(BatteryManager)getSystemService(BATTERY_SERVICE);int n=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);return n>=0&&n<=100?n:-1;}
    private long focusRemaining(){return Math.max(0,prefs.getLong("focusEnd",0)-System.currentTimeMillis());}
    private String focusText(){long ms=focusRemaining();if(ms==0)return "Focus  ·  Ready";long sec=(ms+999)/1000;return String.format(Locale.US,"Focus session  %02d:%02d",sec/60,sec%60);}
    private void updateInfo(){
        Date now=new Date();if(clock!=null)clock.setText(new SimpleDateFormat("HH:mm",Locale.getDefault()).format(now));
        if(date!=null)date.setText(new SimpleDateFormat("EEE, d MMM",Locale.getDefault()).format(now));
        if(battery!=null){int n=batteryLevel();battery.setText(n<0?"Battery unavailable":""+n+"% battery");}
        if(focus!=null)focus.setText(focusText());
        if(panelBattery!=null){int n=batteryLevel();panelBattery.setText(n<0?"—":n+"%");}
        if(panelRam!=null){ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();((ActivityManager)getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(info);panelRam.setText(String.format(Locale.US,"%.1f GB available / %.1f GB",info.availMem/1073741824d,info.totalMem/1073741824d));}
    }
    private void drawer(String initial){
        screen="apps";LinearLayout l=page("Applications","Search your installed apps.");
        EditText search=Ui.input(this,"Find an application");search.setSingleLine(true);l.addView(search);Ui.space(l,12);
        LinearLayout results=Ui.col(this);l.addView(results);
        Runnable render=()->{
            results.removeAllViews();List<ResolveInfo> list=matches(search.getText().toString());
            if(list.isEmpty())results.addView(Ui.text(this,"No matching apps.",15,Ui.MUTED));
            for(ResolveInfo a:list){
                LinearLayout row=Ui.row(this);Ui.padding(row,10);ImageView icon=new ImageView(this);icon.setImageDrawable(a.loadIcon(getPackageManager()));row.addView(icon,new LinearLayout.LayoutParams(Ui.dp(this,36),Ui.dp(this,36)));TextView t=Ui.text(this,label(a),16,Ui.FG);t.setPadding(Ui.dp(this,14),0,0,0);row.addView(t,new LinearLayout.LayoutParams(0,-2,1));row.setOnClickListener(v->{hideKeyboard();launch(a);});results.addView(row);Ui.space(results,4);
            }
        };
        search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int a,int b,int c){render.run();}public void afterTextChanged(Editable e){}});
        search.setText(initial);render.run();l.setFocusableInTouchMode(true);l.requestFocus();
    }
    private void terminal(){
        screen="terminal";LinearLayout l=page("Local shell","A launcher command interpreter — no root or arbitrary shell execution.");
        terminalOutput=Ui.mono(this,"",13,Ui.ACC);Ui.padding(terminalOutput,14);terminalOutput.setBackground(Ui.shape(this,0xff151c18,16,0xff343d37));terminalOutput.setTextIsSelectable(true);l.addView(terminalOutput);Ui.space(l,12);
        if(terminalLines.isEmpty())terminalLines.add("YŪGEN Shell 0.5\nType help to explore.");
        command=Ui.input(this,"user@yugen:~$");command.setSingleLine(true);command.setTypeface(Typeface.MONOSPACE);command.setImeOptions(EditorInfo.IME_ACTION_GO);command.setSaveEnabled(false);l.addView(command);Ui.space(l,10);
        command.setOnEditorActionListener((v,id,event)->{if(id==EditorInfo.IME_ACTION_GO || (event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_DOWN)){String s=command.getText().toString();command.setText("");execute(s);return true;}return false;});
        l.addView(Ui.button(this,"Execute command",()->{String s=command.getText().toString();command.setText("");execute(s);}));
        Ui.space(l,12);LinearLayout row=Ui.row(this);for(String s:new String[]{"help","status","recall"}){TextView b=Ui.button(this,s,()->execute(s));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.rightMargin=Ui.dp(this,5);row.addView(b,p);}l.addView(row);renderTerminal();
    }
    private void renderTerminal(){if(terminalOutput!=null)terminalOutput.setText(android.text.TextUtils.join("\n\n",terminalLines));}
    private void log(String command,String output){terminalLines.add("user@yugen:~$ "+command+"\n"+output);while(terminalLines.size()>12)terminalLines.remove(0);renderTerminal();}
    private void execute(String raw){
        String s=raw.trim();if(s.isEmpty())return;String c=s.toLowerCase(Locale.ROOT);
        if(c.equals("recall")){hideKeyboard();startActivity(new Intent(this,VaultActivity.class));return;}
        if(c.equals("clear")){terminalLines.clear();renderTerminal();return;}
        if(c.equals("help")){log(c,"help          Commands\nstatus        Device info\napps          App drawer\nopen NAME     Launch app\nfind NAME     Search apps\nfocus MIN     Start timer\nfocus stop    Stop timer\nmode NAME     study/build/founder\nquick         Quick settings\nvoice / sora  SORA assistant\nos            System preferences\nappearance    Wallpaper and icons\nlockscreen    Lock wallpaper\nrecall        Private memories\nhome          Home screen\nclear         Clear output");return;}
        if(c.equals("status")){int n=batteryLevel();log(c,"Battery   "+(n<0?"unknown":n+"%")+"\nMode      "+prefs.getString("mode","BUILD")+"\n"+focusText());return;}
        if(c.equals("apps")){drawer("");return;}
        if(c.equals("home")){home();return;}
        if(c.equals("quick")){control();return;}
        if(c.equals("assistant")||c.equals("voice")||c.equals("sora")){assistant();return;}
        if(c.equals("os")||c.equals("system")){osSettings();return;}
        if(c.equals("appearance")||c.equals("wallpaper")||c.equals("icons")){appearance();return;}
        if(c.equals("lockscreen")){lockscreen();return;}
        if(c.equals("open camera")){openCamera();return;}
        if(c.startsWith("open ")){hideKeyboard();openNamed(s.substring(5));return;}
        if(c.startsWith("find ")){drawer(s.substring(5));return;}
        if(c.equals("focus stop")){prefs.edit().remove("focusEnd").apply();log(c,"Focus canceled.");return;}
        if(c.startsWith("focus ")){try{int min=Integer.parseInt(c.substring(6).trim());if(min<1||min>180)throw new NumberFormatException();prefs.edit().putLong("focusEnd",System.currentTimeMillis()+min*60000L).apply();log(c,"Focus started for "+min+" minutes.");}catch(NumberFormatException ex){log(c,"Choose 1–180 minutes.");}return;}
        if(c.matches("mode (study|build|founder)")){String m=c.substring(5).toUpperCase(Locale.ROOT);prefs.edit().putString("mode",m).apply();log(c,"Mode label changed to "+m+".");return;}
        log(s,"Unknown command. Type help.");
    }
    private void control(){
        screen="quick";hideKeyboard();clearRefs();
        FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Ui.BG);
        ImageView wallpaper=new ImageView(this);wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);setWallpaperImage(wallpaper);
        if(prefs.getBoolean("deckBlur",false))wallpaper.setRenderEffect(RenderEffect.createBlurEffect(38,38,Shader.TileMode.CLAMP));
        frame.addView(wallpaper,new FrameLayout.LayoutParams(-1,-1));
        View overlay=new View(this);overlay.setBackgroundColor(prefs.getBoolean("deckGlass",false)?0xce0d1110:0xf60d1110);frame.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);LinearLayout l=Ui.col(this);Ui.padding(l,16);scroll.addView(l);frame.addView(scroll,new FrameLayout.LayoutParams(-1,-1));setContentView(frame);applyBarMode();
        LinearLayout header=Ui.row(this);TextView close=Ui.button(this,"‹ Home",this::home);header.addView(close);TextView tag=Ui.mono(this,"Control deck",11,deckAccent());tag.setGravity(Gravity.CENTER);header.addView(tag,new LinearLayout.LayoutParams(0,-2,1));header.addView(Ui.button(this,"Edit",this::deckOptions));l.addView(header);Ui.space(l,14);
        LinearLayout timeRow=Ui.row(this);LinearLayout timeCol=Ui.col(this);clock=Ui.text(this,"",44,Ui.FG);clock.setTypeface(Typeface.create("sans-serif-light",0));timeCol.addView(clock);date=Ui.text(this,"",13,Ui.MUTED);timeCol.addView(date);timeRow.addView(timeCol,new LinearLayout.LayoutParams(0,-2,1));panelBattery=Ui.text(this,"—",21,deckAccent());timeRow.addView(panelBattery);l.addView(timeRow);Ui.space(l,14);
        LinearLayout connections=Ui.row(this);
        bigTile(connections,"Wi-Fi","wifi",wifiConnected()?"Connected":"Network settings",wifiConnected(),()->settings(Settings.Panel.ACTION_INTERNET_CONNECTIVITY));
        bigTile(connections,"Bluetooth","bluetooth","Manage devices",false,()->settings(Settings.ACTION_BLUETOOTH_SETTINGS));l.addView(connections);Ui.space(l,12);

        LinearLayout grid=Ui.col(this);Ui.padding(grid,8);grid.setBackground(Ui.shape(this,0xd719201d,26,0xff343d37));
        LinearLayout r1=Ui.row(this);
        miniTile(r1,"Mobile data","signal",mobileConnected(),()->settings(Settings.ACTION_DATA_ROAMING_SETTINGS));
        miniTile(r1,"Airplane","plane",settingGlobal("airplane_mode_on"),()->settings(Settings.ACTION_AIRPLANE_MODE_SETTINGS));
        miniTile(r1,"Flashlight","torch",torchOn,this::toggleTorch);
        miniTile(r1,"Auto rotate","rotate",settingSystem(Settings.System.ACCELEROMETER_ROTATION),this::toggleRotation);
        grid.addView(r1);
        LinearLayout r2=Ui.row(this);
        miniTile(r2,"Sound","sound",ringerAudible(),this::cycleSound);
        miniTile(r2,"DND","moon",dndActive(),this::toggleDnd);
        miniTile(r2,"Hotspot","radio",false,()->settings("android.settings.TETHER_SETTINGS"));
        miniTile(r2,"Location","pin",locationOn(),()->settings(Settings.ACTION_LOCATION_SOURCE_SETTINGS));grid.addView(r2);
        LinearLayout r3=Ui.row(this);
        miniTile(r3,"Power save","battery",((PowerManager)getSystemService(POWER_SERVICE)).isPowerSaveMode(),()->settings(Settings.ACTION_BATTERY_SAVER_SETTINGS));
        miniTile(r3,"Eye comfort","eye",false,()->settings(Settings.ACTION_NIGHT_DISPLAY_SETTINGS));
        miniTile(r3,"Dark mode","contrast",(getResources().getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_YES,()->settings(Settings.ACTION_DISPLAY_SETTINGS));
        miniTile(r3,"NFC","nfc",false,()->settings(Settings.ACTION_NFC_SETTINGS));grid.addView(r3);
        LinearLayout r4=Ui.row(this);
        miniTile(r4,"Cast","cast",false,()->settings(Settings.ACTION_CAST_SETTINGS));
        miniTile(r4,"Quick Share","share",false,()->nativeGuide("Quick Share","Use the Quick Share tile in the native Android shade, if installed on your device."));
        miniTile(r4,"Screenshot","capture",false,()->nativeGuide("Screenshot","Use your phone's Power + Volume Down buttons. YŪGEN does not capture your screen."));
        miniTile(r4,"Screen record","record",false,()->nativeGuide("Screen recording","Open the real Android status shade and select Screen record. YŪGEN does not capture or record your screen."));grid.addView(r4);
        LinearLayout r5=Ui.row(this);
        miniTile(r5,"Focus","focus",focusRemaining()>0,this::focusDialog);
        miniTile(r5,"Privacy","lock",false,this::privacy);
        miniTile(r5,"SORA","ai",false,this::assistant);
        miniTile(r5,"Settings","gear",false,()->settings(Settings.ACTION_SETTINGS));grid.addView(r5);l.addView(grid);Ui.space(l,12);

        LinearLayout sliders=Ui.col(this);Ui.padding(sliders,14);sliders.setBackground(Ui.shape(this,0xe71c2320,23,0xff343d37));
        boolean systemWrite=Settings.System.canWrite(this);
        LinearLayout brightnessTitle=Ui.row(this);brightnessTitle.addView(Ui.text(this,systemWrite?"System brightness":"Launcher brightness",14,Ui.FG),new LinearLayout.LayoutParams(0,-2,1));
        TextView brightnessValue=Ui.mono(this,"",12,deckAccent());brightnessTitle.addView(brightnessValue);sliders.addView(brightnessTitle);
        SeekBar brightness=new SeekBar(this);brightness.setMax(100);
        int b=systemWrite?Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,128)*100/255:prefs.getInt("brightness",80);brightness.setProgress(b);brightnessValue.setText(b+"%");styleSeek(brightness);sliders.addView(brightness);
        brightness.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int p,boolean user){brightnessValue.setText(p+"%");if(user){try{if(Settings.System.canWrite(MainActivity.this)){
            Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
            Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,Math.max(10,p*255/100));
            WindowManager.LayoutParams w=getWindow().getAttributes();w.screenBrightness=-1f;getWindow().setAttributes(w);
        }else{WindowManager.LayoutParams w=getWindow().getAttributes();w.screenBrightness=Math.max(.05f,p/100f);getWindow().setAttributes(w);prefs.edit().putInt("brightness",p).apply();}}catch(Exception e){toast("Brightness unavailable.");}}}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}});
        Ui.space(sliders,4);LinearLayout volumeTitle=Ui.row(this);volumeTitle.addView(Ui.text(this,"Media volume",14,Ui.FG),new LinearLayout.LayoutParams(0,-2,1));TextView volumeValue=Ui.mono(this,"",12,deckAccent());volumeTitle.addView(volumeValue);sliders.addView(volumeTitle);
        AudioManager audio=(AudioManager)getSystemService(AUDIO_SERVICE);SeekBar vol=new SeekBar(this);int max=Math.max(1,audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC));vol.setMax(max);vol.setProgress(audio.getStreamVolume(AudioManager.STREAM_MUSIC));volumeValue.setText(vol.getProgress()*100/max+"%");styleSeek(vol);sliders.addView(vol);
        vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar bar,int p,boolean user){volumeValue.setText(p*100/max+"%");if(user)try{audio.setStreamVolume(AudioManager.STREAM_MUSIC,p,0);}catch(Exception ex){toast("Volume unavailable.");}}public void onStartTrackingTouch(SeekBar bar){}public void onStopTrackingTouch(SeekBar bar){}});
        if(!systemWrite){Ui.space(sliders,6);sliders.addView(Ui.button(this,"Enable system brightness / rotation",this::requestWriteSettings));}l.addView(sliders);Ui.space(l,12);
        LinearLayout media=Ui.col(this);Ui.padding(media,14);media.setBackground(Ui.shape(this,0xe71c2320,23,0xff343d37));
        LinearLayout mediaHead=Ui.row(this);LinearLayout mediaInfo=Ui.col(this);mediaInfo.addView(Ui.text(this,"Media controls",17,Ui.FG));mediaInfo.addView(Ui.text(this,"Control the active Android player",12,Ui.MUTED));mediaHead.addView(mediaInfo,new LinearLayout.LayoutParams(0,-2,1));mediaHead.addView(Ui.button(this,"Music",()->openNamed("Spotify")));media.addView(mediaHead);Ui.space(media,8);
        LinearLayout mediaButtons=Ui.row(this);mediaKey(mediaButtons,"previous","Previous",KeyEvent.KEYCODE_MEDIA_PREVIOUS);mediaKey(mediaButtons,"play","Play / pause",KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);mediaKey(mediaButtons,"next","Next",KeyEvent.KEYCODE_MEDIA_NEXT);media.addView(mediaButtons);l.addView(media);Ui.space(l,12);
        LinearLayout tools=Ui.row(this);bigTile(tools,"Terminal","shell","Custom commands",false,this::terminal);bigTile(tools,"Power menu","power","System controls",false,()->nativeGuide("Power menu","Use your Nothing phone's system power menu. YŪGEN cannot restart or turn off the phone."));l.addView(tools);Ui.space(l,12);
        panelRam=Ui.text(this,"",12,Ui.MUTED);l.addView(panelRam);
        l.addView(Ui.button(this,"YŪGEN system preferences",this::osSettings));Ui.space(l,8);updateInfo();
        l.setTranslationY(-Ui.dp(this,25));l.setAlpha(.65f);l.animate().translationY(0).alpha(1).setDuration(210).start();
    }
    private int deckAccent(){int color=prefs.getInt("deckAccent",0xffc1d4bd);return color==0xffb7a4ff?0xffc1d4bd:color;}
    private void styleSeek(SeekBar s){android.content.res.ColorStateList tint=android.content.res.ColorStateList.valueOf(deckAccent());s.setProgressTintList(tint);s.setThumbTintList(tint);}
    private boolean settingGlobal(String key){try{return Settings.Global.getInt(getContentResolver(),key,0)==1;}catch(Exception e){return false;}}
    private boolean settingSystem(String key){try{return Settings.System.getInt(getContentResolver(),key,0)==1;}catch(Exception e){return false;}}
    private boolean networkTransport(int transport){try{android.net.ConnectivityManager m=(android.net.ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);android.net.NetworkCapabilities caps=m.getNetworkCapabilities(m.getActiveNetwork());return caps!=null&&caps.hasTransport(transport);}catch(Exception e){return false;}}
    private boolean wifiConnected(){return networkTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI);}
    private boolean mobileConnected(){return networkTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR);}
    private boolean locationOn(){try{return ((android.location.LocationManager)getSystemService(LOCATION_SERVICE)).isLocationEnabled();}catch(Exception e){return false;}}
    private boolean ringerAudible(){return ((AudioManager)getSystemService(AUDIO_SERVICE)).getRingerMode()==AudioManager.RINGER_MODE_NORMAL;}
    private boolean dndActive(){try{int f=((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).getCurrentInterruptionFilter();return f!=NotificationManager.INTERRUPTION_FILTER_ALL&&f!=NotificationManager.INTERRUPTION_FILTER_UNKNOWN;}catch(Exception e){return false;}}
    private void bigTile(LinearLayout row,String title,String glyph,String sub,boolean active,Runnable run){
        LinearLayout tile=Ui.row(this);Ui.padding(tile,12);tile.setBackground(Ui.shape(this,active?deckAccent():0xe9202823,22,0xff343d37));
        Glyph g=new Glyph(this,glyph,active?Ui.BG:iconColor());tile.addView(g,new LinearLayout.LayoutParams(Ui.dp(this,27),Ui.dp(this,27)));
        LinearLayout words=Ui.col(this);words.setPadding(Ui.dp(this,10),0,0,0);words.addView(Ui.text(this,title,15,active?Ui.BG:Ui.FG));words.addView(Ui.text(this,sub,10,active?0xff243027:Ui.MUTED));tile.addView(words,new LinearLayout.LayoutParams(0,-2,1));tile.setOnClickListener(v->run.run());tile.setFocusable(true);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,70),1);p.setMargins(Ui.dp(this,3),0,Ui.dp(this,3),0);row.addView(tile,p);
    }
    private void miniTile(LinearLayout row,String title,String glyph,boolean active,Runnable run){
        LinearLayout tile=Ui.col(this);tile.setGravity(Gravity.CENTER_HORIZONTAL);tile.setPadding(0,Ui.dp(this,7),0,Ui.dp(this,5));
        Glyph g=new Glyph(this,glyph,active?Ui.BG:iconColor());g.setBackground(Ui.shape(this,active?deckAccent():0xff2d3630,24,0));Ui.padding(g,13);tile.addView(g,new LinearLayout.LayoutParams(Ui.dp(this,48),Ui.dp(this,48)));Ui.space(tile,4);
        TextView t=Ui.text(this,title,11,Ui.FG);t.setGravity(Gravity.CENTER);t.setMaxLines(2);tile.addView(t,new LinearLayout.LayoutParams(-1,Ui.dp(this,30)));
        tile.setOnClickListener(v->run.run());tile.setFocusable(true);tile.setContentDescription(title+(active?", active":""));row.addView(tile,new LinearLayout.LayoutParams(0,-2,1));
    }
    private void mediaKey(LinearLayout row,String glyph,String label,int key){miniTile(row,label,glyph,false,()->{try{AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,key));a.dispatchMediaKeyEvent(new KeyEvent(KeyEvent.ACTION_UP,key));}catch(Exception e){toast("No media control available.");}});}
    private void nativeGuide(String title,String msg){new AlertDialog.Builder(this).setTitle(title).setMessage(msg).setPositiveButton("OK",null).show();}
    private void requestWriteSettings(){new AlertDialog.Builder(this).setTitle("Allow system settings?").setMessage("Optional Android special access lets YŪGEN change system brightness and auto-rotate when you use those controls. It is not needed for the rest of the launcher.").setNegativeButton("Cancel",null).setPositiveButton("Open permission",(d,w)->safeIntent(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,android.net.Uri.parse("package:"+getPackageName())))).show();}
    private void toggleRotation(){if(!Settings.System.canWrite(this)){requestWriteSettings();return;}try{Settings.System.putInt(getContentResolver(),Settings.System.ACCELEROMETER_ROTATION,settingSystem(Settings.System.ACCELEROMETER_ROTATION)?0:1);control();}catch(Exception e){settings(Settings.ACTION_DISPLAY_SETTINGS);}}
    private void cycleSound(){AudioManager a=(AudioManager)getSystemService(AUDIO_SERVICE);try{
        int current=a.getRingerMode();a.setRingerMode(current==AudioManager.RINGER_MODE_NORMAL?AudioManager.RINGER_MODE_VIBRATE:AudioManager.RINGER_MODE_NORMAL);control();
    }catch(Exception e){settings(Settings.ACTION_SOUND_SETTINGS);}}
    private void toggleDnd(){NotificationManager n=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(!n.isNotificationPolicyAccessGranted()){
        new AlertDialog.Builder(this).setTitle("Allow Do Not Disturb control?").setMessage("Optional policy access is needed to toggle DND. YŪGEN does not request notification-reading access.").setNegativeButton("Cancel",null).setPositiveButton("Open permission",(d,w)->settings(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)).show();return;
    }try{n.setInterruptionFilter(dndActive()?NotificationManager.INTERRUPTION_FILTER_ALL:NotificationManager.INTERRUPTION_FILTER_PRIORITY);control();}catch(Exception e){settings(Settings.ACTION_ZEN_MODE_PRIORITY_SETTINGS);}}
    private void deckOptions(){
        String[] choices={"Sage","Slate blue","Sand","Pearl","Toggle wallpaper blur","Toggle glass opacity"};
        new AlertDialog.Builder(this).setTitle("Control deck appearance").setItems(choices,(d,i)->{int[] colors={0xffc1d4bd,0xffa2b9c9,0xffd9c2a2,0xffedede9};if(i<4)prefs.edit().putInt("deckAccent",colors[i]).apply();else if(i==4)prefs.edit().putBoolean("deckBlur",!prefs.getBoolean("deckBlur",false)).apply();else prefs.edit().putBoolean("deckGlass",!prefs.getBoolean("deckGlass",false)).apply();control();}).show();
    }
    private android.hardware.camera2.CameraManager torchManager;
    private String torchId;
    private boolean torchOn=false;
    private android.hardware.camera2.CameraManager.TorchCallback torchCallback;
    private void toggleTorch(){
        if(torchOn){setTorch(false);return;}
        new AlertDialog.Builder(this).setTitle("Turn on flashlight?").setMessage("YŪGEN will use only the camera's flash unit, never open the camera or capture images.").setNegativeButton("Cancel",null).setPositiveButton("Turn on",(d,w)->setTorch(true)).show();
    }
    private void setTorch(boolean on){
        try{
            if(torchManager==null)torchManager=(android.hardware.camera2.CameraManager)getSystemService(CAMERA_SERVICE);
            if(torchId==null){for(String id:torchManager.getCameraIdList()){
                android.hardware.camera2.CameraCharacteristics c=torchManager.getCameraCharacteristics(id);Boolean flash=c.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);Integer facing=c.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);
                if(Boolean.TRUE.equals(flash)&&facing!=null&&facing==android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK){torchId=id;break;}
            }}
            if(torchId==null){nativeGuide("Flashlight","No supported rear flash found. Use the system flashlight tile.");return;}
            if(torchCallback==null){torchCallback=new android.hardware.camera2.CameraManager.TorchCallback(){
                @Override public void onTorchModeChanged(String id,boolean value){if(id.equals(torchId)&&torchOn!=value){torchOn=value;if(screen.equals("quick"))control();}}
                @Override public void onTorchModeUnavailable(String id){if(id.equals(torchId)&&torchOn){torchOn=false;if(screen.equals("quick"))control();}}
            };torchManager.registerTorchCallback(torchCallback,tick);}
            torchManager.setTorchMode(torchId,on);torchOn=on;control();
        }catch(Exception e){nativeGuide("Flashlight","Android did not allow this launcher to operate the flash. Use the native flashlight tile.");}
    }
    private void focusDialog(){
        new AlertDialog.Builder(this).setTitle("Focus timer").setItems(new String[]{"25 minutes","50 minutes","Stop timer"},(d,i)->{if(i==2)prefs.edit().remove("focusEnd").apply();else prefs.edit().putLong("focusEnd",System.currentTimeMillis()+(i==0?25:50)*60000L).apply();control();}).show();
    }
    private int iconColor(){return prefs.getInt("iconColor",Ui.FG);}
    private String wallChoice(){return prefs.getString("wallpaperChoice","Graphite");}
    private java.io.File customWall(){return new java.io.File(getFilesDir(),"custom-wallpaper.jpg");}
    private int[] wallGradient(String choice){
        if(choice.equals("Obsidian"))return new int[]{0xff070909,0xff252c29};
        if(choice.equals("Slate"))return new int[]{0xff101b29,0xff263b50};
        if(choice.equals("Warm sand"))return new int[]{0xff261b15,0xff584535};
        return null;
    }
    private void setWallpaperImage(ImageView image){
        String choice=wallChoice();int[] gradient=wallGradient(choice);
        image.setImageDrawable(null);
        if(gradient!=null){image.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,gradient));return;}
        if(choice.equals("Custom photo")){
            Bitmap b=BitmapFactory.decodeFile(customWall().getAbsolutePath());
            if(b!=null){image.setImageBitmap(b);return;}
        }
        image.setImageResource(R.drawable.yugen_wallpaper);
    }
    private Bitmap selectedWallpaper(){
        String choice=wallChoice();int[] gradient=wallGradient(choice);
        if(gradient!=null){
            Bitmap bitmap=Bitmap.createBitmap(1080,2400,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(bitmap);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setShader(new LinearGradient(0,0,1080,2400,gradient,null,Shader.TileMode.CLAMP));
            canvas.drawRect(0,0,1080,2400,paint);return bitmap;
        }
        if(choice.equals("Custom photo")){Bitmap b=BitmapFactory.decodeFile(customWall().getAbsolutePath());if(b!=null)return b;}
        return BitmapFactory.decodeResource(getResources(),R.drawable.yugen_wallpaper);
    }
    private void pickWallpaper(){
        if(wallpaperImporting){toast("Photo is being imported.");return;}
        Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try{startActivityForResult(intent,WALL_REQUEST);}catch(ActivityNotFoundException e){toast("No image picker available.");}
    }
    private void importWallpaper(android.net.Uri uri){
        if(wallpaperImporting)return;wallpaperImporting=true;
        toast("Preparing wallpaper…");
        new Thread(()->{
            Bitmap bitmap=null;java.io.FileOutputStream output=null;
            android.util.AtomicFile file=new android.util.AtomicFile(customWall());boolean ok=false;
            try{
                bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),uri),(decoder,info,source)->{
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();
                    double scale=Math.min(1.0,2048.0/Math.max(w,h));
                    decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                output=file.startWrite();
                if(!bitmap.compress(Bitmap.CompressFormat.JPEG,90,output))throw new java.io.IOException("Image compression failed");
                file.finishWrite(output);output=null;ok=true;
            }catch(Exception e){if(output!=null)file.failWrite(output);}
            finally{if(bitmap!=null)bitmap.recycle();}
            final boolean success=ok;
            runOnUiThread(()->{wallpaperImporting=false;if(success)prefs.edit().putString("wallpaperChoice","Custom photo").apply();
                if(!isFinishing()&&!isDestroyed()){toast(success?"Wallpaper ready":"Could not import this image");if(screen.equals("appearance"))appearance();}});
        },"yugen-photo-import").start();
    }
    private void appearance(){
        screen="appearance";LinearLayout l=page("Appearance","Personalize the launcher, without changing your device security.");
        FrameLayout preview=new FrameLayout(this);
        ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);setWallpaperImage(image);preview.addView(image,new FrameLayout.LayoutParams(-1,-1));
        View shade=new View(this);shade.setBackgroundColor(0x55000000);preview.addView(shade,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout sample=Ui.col(this);Ui.padding(sample,18);
        TextView time=Ui.text(this,new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),46,Ui.FG);sample.addView(time);
        Ui.space(sample,12);LinearLayout glyphs=Ui.row(this);for(String type:new String[]{"shell","files","ai","camera"}){
            Glyph g=new Glyph(this,type,iconColor());g.setBackground(Ui.shape(this,0xe61c2320,14,0xff343d37));Ui.padding(g,9);
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(Ui.dp(this,44),Ui.dp(this,44));p.rightMargin=Ui.dp(this,8);glyphs.addView(g,p);
        }sample.addView(glyphs);preview.addView(sample,new FrameLayout.LayoutParams(-1,-1));l.addView(preview,new LinearLayout.LayoutParams(-1,Ui.dp(this,165)));Ui.space(l,18);
        l.addView(Ui.text(this,"Wallpaper",20,Ui.FG));Ui.space(l,8);
        for(int i=0;i<4;i++){final String name=wallNames[i];l.addView(Ui.button(this,(wallChoice().equals(name)?"✓  ":"")+name,()->{prefs.edit().putString("wallpaperChoice",name).apply();appearance();}));Ui.space(l,6);}
        l.addView(Ui.button(this,(wallChoice().equals("Custom photo")?"✓  ":"")+"Choose your own photo",this::pickWallpaper));Ui.space(l,6);
        if(customWall().exists()&&!wallChoice().equals("Custom photo")){l.addView(Ui.button(this,"Use saved custom photo",()->{prefs.edit().putString("wallpaperChoice","Custom photo").apply();appearance();}));Ui.space(l,6);}
        l.addView(Ui.text(this,"Only the selected photo is copied into the app. The system wallpaper changes only when you choose Apply in the lock-screen section.",12,Ui.MUTED));Ui.space(l,18);
        l.addView(Ui.text(this,"Icon color",20,Ui.FG));Ui.space(l,6);
        for(int i=0;i<iconColors.length;i+=2){
            LinearLayout row=Ui.row(this);
            for(int j=i;j<i+2;j++){final int color=iconColors[j];final String name=iconNames[j];
                TextView button=Ui.button(this,(iconColor()==color?"✓  ":"")+name,()->{prefs.edit().putInt("iconColor",color).apply();appearance();});button.setTextColor(color);
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.rightMargin=Ui.dp(this,5);row.addView(button,p);
            }l.addView(row);Ui.space(l,6);
        }
        l.addView(Ui.text(this,"Changes launcher shortcuts and inactive Control Deck icons. Installed app logos retain their original colors.",12,Ui.MUTED));Ui.space(l,12);
        l.addView(Ui.button(this,"Apply wallpaper to Android lock screen",this::lockscreen));Ui.space(l,8);
        l.addView(Ui.button(this,"Reset appearance",()->{prefs.edit().remove("wallpaperChoice").remove("iconColor").apply();appearance();}));
    }
    private void osSettings(){
        screen="os";LinearLayout l=page("YŪGEN system","Home, appearance and privacy");
        LinearLayout status=Ui.col(this);Ui.padding(status,18);status.setBackground(Ui.shape(this,Ui.PANEL,24,0xff343d37));
        status.addView(Ui.mono(this,"HOME ROLE",12,Ui.ACC));Ui.space(status,7);
        status.addView(Ui.text(this,isDefaultHome()?"YŪGEN is your default home":"Not the default home yet",20,Ui.FG));
        Ui.space(status,8);status.addView(Ui.text(this,"Android permits only one default home. Other launchers are not uninstalled or disabled.",13,Ui.MUTED));Ui.space(status,12);
        status.addView(Ui.button(this,isDefaultHome()?"Change default Home":"Activate YŪGEN",isDefaultHome()?()->settings(Settings.ACTION_HOME_SETTINGS):this::requestHomeRole));l.addView(status);Ui.space(l,18);
        Switch full=new Switch(this);full.setText("Immersive home and control deck");full.setTextColor(Ui.FG);full.setChecked(prefs.getBoolean("immersiveHome",true));l.addView(full);full.setOnCheckedChangeListener((v,value)->prefs.edit().putBoolean("immersiveHome",value).apply());Ui.space(l,8);
        l.addView(Ui.text(this,"Hide the Android status bar in YŪGEN. Edge swipes can still reveal Android's system controls.",13,Ui.MUTED));Ui.space(l,14);
        Switch hide=new Switch(this);hide.setText("Hide other launcher icons");hide.setTextColor(Ui.FG);hide.setChecked(prefs.getBoolean("hideOtherHomes",true));l.addView(hide);hide.setOnCheckedChangeListener((v,value)->{prefs.edit().putBoolean("hideOtherHomes",value).apply();reload();});Ui.space(l,8);
        l.addView(Ui.text(this,"Only filters Home-capable app entries in YŪGEN when it is default. Other launchers remain available in Android Settings.",13,Ui.MUTED));Ui.space(l,18);
        l.addView(Ui.button(this,"Appearance · wallpaper & icons",this::appearance));Ui.space(l,8);
        l.addView(Ui.button(this,"Customize lock screen wallpaper",this::lockscreen));Ui.space(l,8);
        l.addView(Ui.button(this,"Lock screen security settings",()->settings(Settings.ACTION_SECURITY_SETTINGS)));Ui.space(l,8);
        l.addView(Ui.button(this,"Control deck appearance",()->{control();deckOptions();}));Ui.space(l,8);
        l.addView(Ui.button(this,"Privacy permissions",this::privacy));
    }
    private void lockscreen(){
        screen="lockscreen";LinearLayout l=page("Lock screen appearance","Matching artwork, with your real Android lock screen security");
        FrameLayout preview=new FrameLayout(this);ImageView img=new ImageView(this);setWallpaperImage(img);img.setScaleType(ImageView.ScaleType.CENTER_CROP);preview.addView(img,new FrameLayout.LayoutParams(-1,-1));
        View tint=new View(this);tint.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x800d1110,0x000d1110,0x800d1110}));preview.addView(tint,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout overlay=Ui.col(this);overlay.setGravity(Gravity.CENTER_HORIZONTAL);Ui.padding(overlay,18);
        overlay.addView(Ui.mono(this,"WALLPAPER PREVIEW",11,Ui.ACC));Ui.space(overlay,20);
        TextView sample=Ui.text(this,new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date()),54,Ui.FG);sample.setTypeface(Typeface.create("sans-serif-light",0));overlay.addView(sample);
        overlay.addView(Ui.text(this,new SimpleDateFormat("EEEE, d MMM",Locale.getDefault()).format(new Date()),14,Ui.FG));preview.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        l.addView(preview,new LinearLayout.LayoutParams(-1,Ui.dp(this,330)));Ui.space(l,14);
        l.addView(Ui.button(this,"Apply to lock screen",()->confirmWallpaper(WallpaperManager.FLAG_LOCK)));Ui.space(l,10);
        l.addView(Ui.button(this,"Apply to home & lock screen",()->confirmWallpaper(WallpaperManager.FLAG_SYSTEM|WallpaperManager.FLAG_LOCK)));Ui.space(l,10);
        l.addView(Ui.text(this,"This replaces the chosen system wallpaper after confirmation. Your lock screen clock, PIN, biometrics and notifications remain controlled by Nothing OS.",13,Ui.MUTED));Ui.space(l,10);
        l.addView(Ui.button(this,"Open Android display settings",()->settings(Settings.ACTION_DISPLAY_SETTINGS)));
    }
    private void confirmWallpaper(int flags){
        if(wallpaperBusy){toast("Wallpaper is being applied.");return;}
        new AlertDialog.Builder(this).setTitle("Change wallpaper?")
          .setMessage((flags==WallpaperManager.FLAG_LOCK?"Replace your current lock-screen wallpaper":"Replace your home and lock-screen wallpapers")+" with your selected YŪGEN wallpaper? Android will keep your existing security settings.")
          .setNegativeButton("Cancel",null).setPositiveButton("Apply",(d,w)->applyWallpaper(flags)).show();
    }
    private void applyWallpaper(int flags){
        if(wallpaperBusy)return;wallpaperBusy=true;toast("Applying wallpaper…");
        new Thread(()->{
            String message;Bitmap bitmap=null;
            try {WallpaperManager manager=WallpaperManager.getInstance(getApplicationContext());
                if(!manager.isWallpaperSupported()||!manager.isSetWallpaperAllowed())throw new IllegalStateException("Wallpaper changes not allowed");
                bitmap=selectedWallpaper();if(bitmap==null)throw new IllegalStateException("Artwork unavailable");
                int id=manager.setBitmap(bitmap,null,false,flags);message=id!=0?"Wallpaper applied. Lock your phone to see it.":"Android could not apply wallpaper.";
            }catch(Exception ex){message="Wallpaper change unavailable on this device.";}finally{if(bitmap!=null)bitmap.recycle();}
            final String result=message;runOnUiThread(()->{wallpaperBusy=false;if(!isFinishing()&&!isDestroyed())toast(result);});
        },"yugen-wallpaper").start();
    }
    private void privacy(){
        screen="privacy";LinearLayout l=page("Privacy","YŪGEN requests microphone permission only when you choose to speak.");
        l.addView(Ui.text(this,"Camera · not requested",20,Ui.ACC));Ui.space(l,8);l.addView(Ui.text(this,"The launcher cannot take photos or record video. It asks before opening the camera app or using the flash unit.",14,Ui.MUTED));Ui.space(l,20);
        l.addView(Ui.text(this,"Microphone · "+(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED?"allowed by Android":"not granted"),20,Ui.ACC));Ui.space(l,8);l.addView(Ui.text(this,"Push-to-talk only. No wake-word, continuous capture, or background recording.",14,Ui.MUTED));Ui.space(l,20);
        l.addView(Ui.text(this,"Memories · encrypted locally",20,Ui.ACC));Ui.space(l,8);l.addView(Ui.text(this,"The voice assistant cannot read or unlock Recall notes. Your password is entered only in Recall.",14,Ui.MUTED));Ui.space(l,20);
        l.addView(Ui.button(this,"Manage YŪGEN permissions",()->safeIntent(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())))));
        Ui.space(l,10);l.addView(Ui.button(this,"Back to control deck",this::control));
    }
    private void assistant(){
        screen="assistant";LinearLayout l=page("SORA","On-device voice commands");
        LinearLayout hero=Ui.col(this);hero.setGravity(Gravity.CENTER);Ui.padding(hero,22);hero.setBackground(Ui.shape(this,0xff1c2320,28,0xff343d37));
        Glyph mic=new Glyph(this,"mic");mic.setBackground(Ui.shape(this,0xff2d3630,80,0xff53695a));Ui.padding(mic,22);hero.addView(mic,new LinearLayout.LayoutParams(Ui.dp(this,96),Ui.dp(this,96)));Ui.space(hero,14);
        voiceStatus=Ui.text(this,"Ready · microphone off",15,Ui.ACC);voiceStatus.setGravity(Gravity.CENTER);hero.addView(voiceStatus);Ui.space(hero,12);
        hero.addView(Ui.button(this,"Tap to speak",this::requestVoice));Ui.space(hero,7);
        hero.addView(Ui.button(this,"Stop listening",()->{if(voiceSession!=null)voiceSession.pause();voiceStatus.setText("Microphone off");}));l.addView(hero);Ui.space(l,16);
        voiceInput=Ui.input(this,"Say or type a command");voiceInput.setSingleLine(true);voiceInput.setSaveEnabled(false);l.addView(voiceInput);Ui.space(l,8);
        l.addView(Ui.button(this,"Run confirmed command",this::runVoice));Ui.space(l,16);
        l.addView(Ui.text(this,"Try saying…",15,Ui.MUTED));Ui.space(l,6);
        for(String ex:new String[]{"Hey SORA, what is my battery level?","Start a focus session for 25 minutes","Open WhatsApp","Open memories"}){TextView t=Ui.button(this,ex,()->{voiceInput.setText(ex);voiceStatus.setText("Review and run the command.");});l.addView(t);Ui.space(l,6);}
        voiceSession=new VoiceSession(this,new VoiceSession.Callback(){public void state(String state){if(voiceStatus!=null)voiceStatus.setText(state);}public void result(String transcript){if(voiceInput!=null){voiceInput.setText(transcript);voiceStatus.setText("Microphone off · review and run");}}});
    }
    private void requestVoice(){
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
            new AlertDialog.Builder(this).setTitle("Allow microphone?").setMessage("Microphone is used only for a short, on-device voice command after you tap to speak. No audio is saved by YŪGEN.").setNegativeButton("Not now",null).setPositiveButton("Ask Android",(d,w)->requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},MIC_REQUEST)).show();return;
        }
        if(voiceSession!=null)voiceSession.listen();
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==MIC_REQUEST&&voiceStatus!=null)voiceStatus.setText(results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED?"Permission granted. Tap to speak.":"Microphone denied. Type instead.");}
    private void reply(String response){if(voiceStatus!=null)voiceStatus.setText(response);if(voiceSession!=null)voiceSession.speak(response);}
    private void runVoice(){
        if(voiceSession==null||voiceInput==null)return;voiceSession.pause();
        String cmd=VoiceAgent.command(voiceInput.getText().toString());hideKeyboard();
        if(cmd.isEmpty()){reply("I can help with launcher commands, not general AI questions yet. Try battery, time, focus or open an app.");return;}
        if(cmd.equals("help")){reply("Ask me to open an app, check battery, start a focus timer, switch modes, or open the private workspace.");return;}
        if(cmd.equals("status")){int n=batteryLevel();reply("Battery "+(n<0?"unavailable":n+" percent")+". "+focusText());return;}
        if(cmd.equals("time")||cmd.equals("date")){reply(new SimpleDateFormat(cmd.equals("time")?"h:mm a":"EEEE, d MMMM",Locale.getDefault()).format(new Date()));return;}
        if(cmd.equals("focus stop")){prefs.edit().remove("focusEnd").apply();reply("Focus timer stopped.");return;}
        if(cmd.startsWith("focus ")){int min=Integer.parseInt(cmd.substring(6));if(min<1||min>180){reply("Choose between 1 and 180 minutes.");return;}prefs.edit().putLong("focusEnd",System.currentTimeMillis()+min*60000L).apply();reply("Focus timer started for "+min+" minutes.");return;}
        if(cmd.startsWith("mode ")){prefs.edit().putString("mode",cmd.substring(5).toUpperCase(Locale.ROOT)).apply();reply("Mode changed to "+cmd.substring(5)+".");return;}
        // All navigation remains user-confirmed by the Run button. Recall itself still demands the password.
        execute(cmd);
    }
}
