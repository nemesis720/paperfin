package app.paperfin.offline;

import android.app.Activity;
import android.app.Dialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

abstract class PaperActivity extends Activity {
    static final int MATCH=MATCH_PARENT, WRAP=WRAP_CONTENT;
    static final String[] HUES={"Default","Apricot","Sage","Blue","Lilac","Rose"};
    static final int[] DOTS={0xFFA5ADB3,0xFFFFB362,0xFF84D7AA,0xFF85BFFE,0xFFBEA2FF,0xFFFF91A8};
    static final int[] DARK_CARDS={0xFF1E2326,0xFF382C22,0xFF1F322D,0xFF202F40,0xFF2F2940,0xFF3A262F};
    static final int[] LIGHT_CARDS={0xFFFFFFFF,0xFFFFEACF,0xFFDEF2E6,0xFFE0EFFF,0xFFECE5FD,0xFFFCE2E8};
    static final class Accent {
        final String name;
        final int darkStyle, lightStyle, fish;
        Accent(String name, int darkStyle, int lightStyle, int fish) {
            this.fish=fish;
            this.name=name;
            this.darkStyle=darkStyle;
            this.lightStyle=lightStyle;
        }
        int style(boolean light) { return light ? lightStyle : darkStyle; }
    }
    static final Accent[] ACCENTS={
        new Accent("Orange", R.style.OrangeDark, R.style.OrangeLight, R.drawable.fish_orange),
        new Accent("Coral", R.style.CoralDark, R.style.CoralLight, R.drawable.fish_coral),
        new Accent("Rose", R.style.RoseDark, R.style.RoseLight, R.drawable.fish_rose),
        new Accent("Lavender", R.style.LavenderDark, R.style.LavenderLight, R.drawable.fish_lavender),
        new Accent("Blue", R.style.BlueDark, R.style.BlueLight, R.drawable.fish_blue),
        new Accent("Teal", R.style.TealDark, R.style.TealLight, R.drawable.fish_teal),
        new Accent("Mint", R.style.MintDark, R.style.MintLight, R.drawable.fish_mint),
        new Accent("Silver", R.style.SilverDark, R.style.SilverLight, R.drawable.fish_silver)
    };
    int selectedAccent;
    int swatch(int index) {
        android.content.res.TypedArray values = obtainStyledAttributes(
            ACCENTS[index].style(light), new int[]{R.attr.buttonFill});
        try { return values.getColor(0, Color.GRAY); }
        finally { values.recycle(); }
    }
    int bg,surface,chip,ink,sub,mute,line,accent,onAccent,mark,danger,ripple;
    boolean light;
    LinearLayout page;
    FrameLayout root;
    Typeface regular,bold;
    SharedPreferences prefs;
    Notebook db;
    Dialog currentDialog;
    @Override protected void onCreate(Bundle b) {
        prefs=getSharedPreferences("paperfin",MODE_PRIVATE);
        readAppearance();
        super.onCreate(b);
        db=Notebook.get(this);
        regular=getResources().getFont(R.font.dm_regular);
        bold=getResources().getFont(R.font.dm_bold);
        Window window=getWindow();
        protect(window);
        if(Build.VERSION.SDK_INT>=33) setRecentsScreenshotEnabled(false);
        root=new FrameLayout(this);
        page=column();
        page.setFocusableInTouchMode(true);
        page.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
        root.addView(page,new FrameLayout.LayoutParams(MATCH,MATCH,Gravity.CENTER_HORIZONTAL));
        if(Build.VERSION.SDK_INT>=30) {
            window.setDecorFitsSystemWindows(false);
            root.setOnApplyWindowInsetsListener((v,ins)->{
                Insets safe=ins.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|WindowInsets.Type.ime());
                v.setPadding(safe.left,safe.top,safe.right,safe.bottom);
                return WindowInsets.CONSUMED;
            });
        }
        applyWindowColors();
        root.addOnLayoutChangeListener((v,l,t,r,bottom,ol,ot,orr,ob)->{
            int w=Math.min(dp(760),r-l-v.getPaddingLeft()-v.getPaddingRight());
            if(w>0 && page.getLayoutParams().width!=w) {
                ViewGroup.LayoutParams p=page.getLayoutParams();
                p.width=w; page.setLayoutParams(p);
            }
        });
        setContentView(root);
        page.requestFocus();
    }
    void readAppearance() {
        int theme=prefs.getInt("theme",0);
        light=theme==1 || theme==2 && (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_NO;
        setTheme(light?R.style.DayTheme:R.style.AppTheme);
        selectedAccent=prefs.getInt("accent",0);
        if(selectedAccent<0 || selectedAccent>=ACCENTS.length) selectedAccent=0;
        getTheme().applyStyle(ACCENTS[selectedAccent].style(light),true);
        bg=tone(0xFF111416,0xFFFAF9F6);
        surface=tone(0xFF1E2326,0xFFFFFFFF);
        chip=tone(0xFF252A2D,0xFFEDECE7);
        ink=tone(0xFFF6F5F0,0xFF222523);
        sub=tone(0xFFCCD0D1,0xFF454B4D);
        mute=tone(0xFF9DA6AB,0xFF60696C);
        line=tone(0xFF303639,0xFFE1E1DA);
        accent=swatch(selectedAccent);
        onAccent=0xFF15181D;
        TypedValue activeColor=new TypedValue();
        getTheme().resolveAttribute(android.R.attr.colorAccent,activeColor,true);
        mark=activeColor.data;
        danger=tone(0xFFFF9996,0xFFB72E2A);
        ripple=tone(0x29FFFFFF,0x1F000000);
    }
    void applyWindowColors() {
        Window window=getWindow();
        root.setBackgroundColor(bg);
        window.setStatusBarColor(bg); window.setNavigationBarColor(bg);
        if(Build.VERSION.SDK_INT>=29) window.setNavigationBarContrastEnforced(false);
        if(Build.VERSION.SDK_INT>=30) {
            WindowInsetsController ctl=window.getDecorView().getWindowInsetsController();
            int flags=WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS|WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            if(ctl!=null) ctl.setSystemBarsAppearance(light?flags:0,flags);
        } else {
            window.getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
        }
    }
    @Override protected void onStart() {
        super.onStart();
        LauncherIcons.screenStarted();
    }
    @Override protected void onStop() {
        super.onStop();
        LauncherIcons.screenStopped(this);
    }
    int tone(int dark,int day){ return light?day:dark; }
    int cardColor(int i){ return (light?LIGHT_CARDS:DARK_CARDS)[i]; }
    int dp(float v){ return Math.round(v*getResources().getDisplayMetrics().density); }
    int sp(float v){ return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP,v,getResources().getDisplayMetrics())); }
    LinearLayout row(){ LinearLayout v=new LinearLayout(this); v.setOrientation(LinearLayout.HORIZONTAL); v.setGravity(Gravity.CENTER_VERTICAL); return v; }
    LinearLayout column(){ LinearLayout v=new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    LinearLayout.LayoutParams size(int w,int h){ return new LinearLayout.LayoutParams(w,h); }
    LinearLayout.LayoutParams stretch(){ return new LinearLayout.LayoutParams(0,WRAP,1); }
    LinearLayout.LayoutParams fill(){ return new LinearLayout.LayoutParams(MATCH,0,1); }
    void gap(LinearLayout l,int amount) {
        boolean h=l.getOrientation()==LinearLayout.HORIZONTAL;
        l.addView(new Space(this),size(h?dp(amount):1,h?1:dp(amount)));
    }
    void pad(View v,int h,int vert) { v.setPadding(dp(h),dp(vert),dp(h),dp(vert)); }
    TextView label(String text,int size,int color,boolean heavy) {
        TextView t=new TextView(this);
        t.setTypeface(heavy?bold:regular); t.setTextSize(size); t.setTextColor(color);
        t.setIncludeFontPadding(false); t.setText(text); t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }
    GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp(radius)); d.setColor(color);
        return d;
    }
    RippleDrawable touch(int color,int radius) {
        return new RippleDrawable(ColorStateList.valueOf(ripple),shape(color,radius),shape(Color.WHITE,radius));
    }
    Drawable glyph(int id,int color,int dim) {
        Drawable d=getDrawable(id).mutate();
        d.setTint(color); d.setBounds(0,0,dp(dim),dp(dim)); return d;
    }
    void action(View v,Runnable run) {
        v.setFocusable(true);
        v.setOnClickListener(ignored->run.run());
        v.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host,android.view.accessibility.AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host,info); info.setClassName(Button.class.getName());
            }
        });
    }
    ImageButton button(int id,String desc,int tint,Runnable run) {
        ImageButton v=new ImageButton(this);
        v.setImageDrawable(glyph(id,tint,23));
        v.setContentDescription(desc); v.setTooltipText(desc);
        v.setBackground(touch(0,30)); v.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        pad(v,12,12); v.setMinimumWidth(dp(48)); v.setMinimumHeight(dp(48));
        action(v,run);
        return v;
    }
    TextView pill(String text,int icon,int color,int textColor,Runnable run) {
        TextView v=label(text,15,textColor,true);
        v.setBackground(touch(color,32)); v.setGravity(Gravity.CENTER);
        if(icon!=0) { v.setCompoundDrawables(glyph(icon,textColor,21),null,null,null); v.setCompoundDrawablePadding(dp(8)); }
        pad(v,19,12); v.setMinHeight(dp(48));
        action(v,run); return v;
    }
    void line(LinearLayout base) {
        View l=new View(this); l.setBackgroundColor(line);
        base.addView(l,size(MATCH,Math.max(1,dp(.6f))));
    }
    void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_SHORT).show(); }
    void focus(EditText v) {
        v.requestFocus();
        v.postDelayed(()->{
            if(!isFinishing() && !isDestroyed() && v.isAttachedToWindow() && v.hasWindowFocus() && v.hasFocus()) getSystemService(InputMethodManager.class).showSoftInput(v,InputMethodManager.SHOW_IMPLICIT);
        },100);
    }
    void hideKeyboard() {
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(root.getWindowToken(),0);
    }
    String when(long ms) {
        Calendar a=Calendar.getInstance(), b=Calendar.getInstance(); b.setTimeInMillis(ms);
        boolean year=a.get(Calendar.YEAR)==b.get(Calendar.YEAR);
        if (year && a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR))
            return android.text.format.DateFormat.getTimeFormat(this).format(new Date(ms));
        a.add(Calendar.DAY_OF_YEAR,-1);
        if (a.get(Calendar.YEAR)==b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR)==b.get(Calendar.DAY_OF_YEAR)) return "Yesterday";
        return new SimpleDateFormat(year?"d MMM":"d MMM yyyy",Locale.getDefault()).format(new Date(ms));
    }
    void closeSheet(){ if(currentDialog!=null){ currentDialog.dismiss(); currentDialog=null; } }
    class Sheet {
        final Dialog dialog=new Dialog(PaperActivity.this,android.R.style.Theme_Material_Dialog_NoActionBar);
        final LinearLayout body=column();
        Sheet(String title) {
            closeSheet();
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            ScrollView scroll=new ScrollView(PaperActivity.this);
            scroll.setVerticalScrollBarEnabled(false);
            scroll.setBackground(shape(surface,26));
            body.setPadding(dp(13),dp(12),dp(13),dp(16));
            LinearLayout top=row();
            TextView heading=label(title,21,ink,true);
            pad(heading,10,8);
            top.addView(heading,stretch());
            top.addView(button(R.drawable.ic_x,"Close",sub,PaperActivity.this::closeSheet),size(dp(48),dp(48)));
            body.addView(top,size(MATCH,WRAP)); gap(body,4);
            scroll.addView(body);
            protect(dialog.getWindow());
            dialog.setContentView(scroll);
            dialog.setCanceledOnTouchOutside(true);
            Window w=dialog.getWindow();
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setGravity(Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
            w.setDimAmount(.56f);
            WindowManager.LayoutParams wlp=w.getAttributes();
            wlp.y=dp(12); w.setAttributes(wlp);
        }
        void explain(String message) {
            TextView text=label(message,15,sub,false); pad(text,10,8); text.setLineSpacing(dp(3),1f);
            body.addView(text,size(MATCH,WRAP));
        }
        void separator(){ gap(body,8); line(body); gap(body,8); }
        void item(int icon,String text,String value,int tint,Runnable run) {
            LinearLayout item=row(); pad(item,10,10); item.setMinimumHeight(dp(53));
            item.setBackground(touch(0,15));
            ImageView im=new ImageView(PaperActivity.this); im.setImageDrawable(glyph(icon,tint,23));
            item.addView(im,size(dp(22),dp(22))); gap(item,15);
            TextView lbl=label(text,16,tint,false); item.addView(lbl,stretch());
            if (value!=null) {
                gap(item,5);
                TextView val=label(value,14,mute,false); val.setMaxLines(1);
                val.setEllipsize(TextUtils.TruncateAt.END); item.addView(val);
                gap(item,7); ImageView arrow=new ImageView(PaperActivity.this); arrow.setImageDrawable(glyph(R.drawable.ic_arrow,mute,16));
                item.addView(arrow,size(dp(16),dp(16)));
            }
            action(item,()->{closeSheet();run.run();});
            body.addView(item,size(MATCH,WRAP));
        }
        void item(int icon,String text,Runnable run) { item(icon,text,null,ink,run); }
        void show() {
            if(isFinishing() || isDestroyed() || isChangingConfigurations()) return;
            dialog.setOnDismissListener(d -> { if(currentDialog==dialog) currentDialog=null; });
            try {
                dialog.show();
                currentDialog=dialog;
            } catch (WindowManager.BadTokenException detached) {
                return;
            }
            int w=Math.min(dp(490),Math.max(dp(200),root.getWidth()-dp(24)));
            dialog.getWindow().setLayout(w,WRAP);
        }
    }
    private void protect(Window window) {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        View decor=window.getDecorView();
        decor.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
        if(Build.VERSION.SDK_INT>=30)
            decor.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS);
    }
    @Override public void onProvideAssistData(Bundle data) { data.clear(); }
    @Override public void onProvideAssistContent(android.app.assist.AssistContent content) {
        content.setIntent(new Intent());
    }
    void confirm(String title,String text,String button,boolean bad,Runnable accept) {
        Sheet s=new Sheet(title);
        s.explain(text); gap(s.body,12);
        LinearLayout buttons=row(); pad(buttons,6,4); buttons.setGravity(Gravity.END);
        buttons.addView(pill("Cancel",0,chip,sub,this::closeSheet)); gap(buttons,10);
        buttons.addView(pill(button,0,bad?danger:accent,bad?(light?Color.WHITE:0xFF421915):onAccent,()->{ closeSheet();accept.run(); }));
        s.body.addView(buttons,size(MATCH,WRAP)); s.show();
    }
    @Override protected void onDestroy(){ closeSheet(); super.onDestroy(); }
}
