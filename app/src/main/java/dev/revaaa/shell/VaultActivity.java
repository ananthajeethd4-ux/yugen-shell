package dev.revaaa.shell;
import android.app.*;
import android.os.Bundle;
import android.text.InputType;
import android.util.AtomicFile;
import android.view.WindowManager;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.*;

public class VaultActivity extends Activity {
    private AtomicFile file;
    private static final Object IO_LOCK=new Object();
    private boolean hasVault(){synchronized(IO_LOCK){File base=file.getBaseFile();return base.exists()||new File(base.getPath()+".bak").exists();}}
    private byte[] key,salt;
    private EditText editor,pass,confirm;
    private TextView message,action;
    private boolean active,busy;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        file=new AtomicFile(new File(getFilesDir(),"recall.vault"));
        active=true; lockedScreen();
    }
    private LinearLayout page(String title,String subtitle){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Ui.BG);
        LinearLayout l=Ui.col(this);Ui.padding(l,24);scroll.addView(l);setContentView(scroll);
        l.addView(Ui.mono(this,"REVAAA / RECALL",13,Ui.ACC));Ui.space(l,26);
        l.addView(Ui.text(this,title,32,Ui.FG));Ui.space(l,8);l.addView(Ui.text(this,subtitle,15,Ui.MUTED));Ui.space(l,24);return l;
    }
    private EditText password(String hint){
        EditText e=Ui.input(this,hint);e.setSingleLine(true);e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        e.setSaveEnabled(false);e.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);return e;
    }
    private void lockedScreen(){
        boolean create=!hasVault();
        LinearLayout l=page(create?"Create your recall key":"Memories locked",create?"Choose a unique password of at least 12 characters. There is no password recovery.":"Enter your password to decrypt your private workspace.");
        pass=password("Password");l.addView(pass);Ui.space(l,10);
        if(create){confirm=password("Confirm password");l.addView(confirm);Ui.space(l,10);}
        message=Ui.text(this,"",14,Ui.MUTED);l.addView(message);Ui.space(l,10);
        action=Ui.button(this,create?"Create encrypted workspace":"Unlock memories",()->unlock(create));l.addView(action);
        Ui.space(l,12);l.addView(Ui.button(this,"Return to launcher",this::finish));
    }
    private char[] chars(EditText e){char[] a=new char[e.length()];e.getText().getChars(0,e.length(),a,0);return a;}
    private void unlock(boolean create){
        if(busy)return;
        char[] p=chars(pass);
        if(p.length<12){Arrays.fill(p,'\0');message.setText("Use at least 12 characters.");return;}
        if(create){char[] q=chars(confirm);boolean matches=Arrays.equals(p,q);Arrays.fill(q,'\0');if(!matches){Arrays.fill(p,'\0');message.setText("Passwords do not match.");return;}confirm.setText("");}
        pass.setText("");busy=true;action.setEnabled(false);message.setText("Deriving encryption key…");
        worker.execute(()->{
            byte[] localKey=null,localSalt=null,plain=null;
            try{
                if(create){localSalt=VaultCrypto.salt();localKey=VaultCrypto.key(p,localSalt);plain=new byte[0];synchronized(IO_LOCK){if(hasVault())throw new IOException("Vault already exists");write(VaultCrypto.seal(plain,localKey,localSalt));}}
                else{byte[] enc; synchronized(IO_LOCK){enc=file.readFully();}localSalt=VaultCrypto.readSalt(enc);localKey=VaultCrypto.key(p,localSalt);plain=VaultCrypto.open(enc,localKey);}
                final byte[] k=localKey,s=localSalt,data=plain;localKey=null;plain=null;
                runOnUiThread(()->{if(!active||isFinishing()){VaultCrypto.wipe(k);VaultCrypto.wipe(data);return;}key=k;salt=s;busy=false;memoryScreen(new String(data,StandardCharsets.UTF_8));VaultCrypto.wipe(data);});
            }catch(Exception ex){runOnUiThread(()->{if(active&&!isFinishing()){busy=false;action.setEnabled(true);message.setText("Unlock failed. Check your password or vault file.");}});}
            finally{Arrays.fill(p,'\0');VaultCrypto.wipe(localKey);VaultCrypto.wipe(plain);}
        });
    }
    private void write(byte[] data)throws IOException{
        synchronized(IO_LOCK){FileOutputStream f=null;try{f=file.startWrite();f.write(data);file.finishWrite(f);}catch(IOException e){if(f!=null)file.failWrite(f);throw e;}}
    }
    private void memoryScreen(String contents){
        LinearLayout l=page("Your memories","Private notes, ideas and reflections. Stored only on this device.");
        editor=Ui.input(this,"Write your memories here…");editor.setText(contents);editor.setMinLines(10);editor.setGravity(android.view.Gravity.TOP);editor.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        editor.setSaveEnabled(false);editor.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);l.addView(editor);Ui.space(l,12);
        message=Ui.text(this,"Changes are saved only when you tap Save.",13,Ui.MUTED);l.addView(message);Ui.space(l,12);
        l.addView(Ui.button(this,"Save encrypted memories",this::save));Ui.space(l,10);l.addView(Ui.button(this,"Lock & return (discard unsaved changes)",this::finish));
    }
    private void save(){
        if(key==null||editor==null)return;
        byte[] data=editor.getText().toString().getBytes(StandardCharsets.UTF_8);
        try{if(data.length>1_000_000){message.setText("Limit: 1 MB of text.");return;}write(VaultCrypto.seal(data,key,salt));message.setText("Saved and encrypted.");}
        catch(Exception e){message.setText("Save failed. Your last saved version is preserved.");}finally{VaultCrypto.wipe(data);}
    }
    private void lock(){active=false;VaultCrypto.wipe(key);key=null;salt=null;if(editor!=null)editor.setText("");if(pass!=null)pass.setText("");if(confirm!=null)confirm.setText("");}
    @Override protected void onPause(){super.onPause();lock();finish();}
    @Override protected void onDestroy(){lock();worker.shutdown();super.onDestroy();}
}
