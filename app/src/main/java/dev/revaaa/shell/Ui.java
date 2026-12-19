package dev.revaaa.shell;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
final class Ui {
    static final int BG=0xff10101c, PANEL=0xff222136, ACC=0xffb7a4ff, FG=0xfff0ecff, MUTED=0xffb4afc3;
    static int dp(Context c,float n){return (int)(c.getResources().getDisplayMetrics().density*n+.5f);}
    static GradientDrawable shape(Context c,int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,radius)); if(stroke!=0)d.setStroke(dp(c,1),stroke);return d;}
    static LinearLayout col(Context c){LinearLayout l=new LinearLayout(c);l.setOrientation(1);return l;}
    static LinearLayout row(Context c){LinearLayout l=new LinearLayout(c);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    static TextView text(Context c,String s,float sp,int color){TextView t=new TextView(c);t.setText(s);t.setTextSize(sp);t.setTextColor(color);return t;}
    static TextView mono(Context c,String s,float sp,int color){TextView t=text(c,s,sp,color);t.setTypeface(Typeface.MONOSPACE);return t;}
    static void padding(View v,int n){int d=dp(v.getContext(),n);v.setPadding(d,d,d,d);}
    static void space(LinearLayout l,int n){View v=new View(l.getContext());l.addView(v,new LinearLayout.LayoutParams(1,dp(l.getContext(),n)));}
    static TextView button(Context c,String s, Runnable r){TextView t=text(c,s,14,FG); t.setGravity(Gravity.CENTER);padding(t,13);t.setBackground(shape(c,PANEL,18,0xff45405c));t.setOnClickListener(v->r.run());t.setFocusable(true);return t;}
    static EditText input(Context c,String hint){EditText e=new EditText(c);e.setTextColor(FG);e.setHintTextColor(MUTED);e.setHint(hint);e.setTextSize(15);padding(e,14);e.setBackground(shape(c,PANEL,16,0xff45405c));return e;}
}
