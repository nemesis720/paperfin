package app.paperfin.notes;

import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.ArrayDeque;

public final class EditorActivity extends PaperActivity {
    Note note;
    private boolean persisted, dirty, replacing, exiting, readonly;
    private int lastField, words;
    private long lastKeystroke;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable pendingSave=()->save();
    private final ArrayDeque<Frame> past=new ArrayDeque<>(),future=new ArrayDeque<>();
    private TextView status,wordInfo;
    private ImageButton pin,mode,palette,undo,redo;
    private EditText title;
    private WritingArea body;
    private ScrollView scroller;
    private LinearLayout paper;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        String id=state!=null?state.getString("id"):getIntent().getStringExtra("id");
        try { note=db.load(id); }
        catch(RuntimeException ex){toast("Couldn’t open the note.");finish();return;}
        persisted=note!=null;
        if(!persisted && id!=null) {toast("This note is no longer available.");finish();return;}
        if(note==null) {
            note=new Note(); note.list=getIntent().getBooleanExtra("list",false);
            note.pinned=getIntent().getBooleanExtra("pin",false);
        }
        if(getLastNonConfigurationInstance() instanceof Note) {
            note=(Note)getLastNonConfigurationInstance(); dirty=true;
        }
        readonly=note.deleted>0;
        buildTop(); buildText(); buildBottom();
        showState();
        if(readonly) {
            title.setKeyListener(null);body.setKeyListener(null);
            title.setTextIsSelectable(true);body.setTextIsSelectable(true);
            body.setHint("");title.setHint(note.list?"Untitled checklist":"Untitled note");
        } else {
            title.addTextChangedListener(new Watch(1)); body.addTextChangedListener(new Watch(2));
            if(state==null && !persisted) {
                getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
                focus(body);
            } else if(state!=null) {
                int which=state.getInt("focus");
                if(which>0) {
                    EditText input=which==1?title:body;
                    input.requestFocus(); input.setSelection(Math.max(0,Math.min(input.length(),state.getInt("cursor"))));
                }
            }
        }
        if(state!=null) scroller.post(()->scroller.scrollTo(0,state.getInt("scroll")));
        if(dirty) changed();
    }
    private void buildTop(){
        LinearLayout top=row(); top.setPadding(dp(5),dp(6),dp(6),dp(5));
        top.addView(button(R.drawable.ic_back,"Back to notes",ink,this::leave),size(dp(48),dp(48)));
        status=label("",14,mute,false); status.setMaxLines(1);status.setEllipsize(TextUtils.TruncateAt.END);
        status.setPadding(dp(6),0,0,0);top.addView(status,stretch());
        if(!readonly) {
            pin=button(R.drawable.ic_pin,"Pin note",ink,()->{note.pinned=!note.pinned;updateTools();changed();});
            top.addView(pin,size(dp(48),dp(48)));
        }
        top.addView(button(R.drawable.ic_more,"Note options",ink,this::options),size(dp(48),dp(48)));
        page.addView(top,size(MATCH,WRAP));
    }
    private void configure(EditText v, boolean heading) {
        v.setBackground(null); v.setTypeface(heading?bold:regular);
        v.setIncludeFontPadding(false); v.setTextColor(ink); v.setHintTextColor(mute);
        v.setTextSize(heading?28:new int[]{16,18,21}[prefs.getInt("size",1)]);
        v.setGravity(Gravity.TOP|Gravity.START);
        v.setPadding(0,0,0,0);
        v.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        v.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI|
                (heading?EditorInfo.IME_ACTION_NEXT:EditorInfo.IME_ACTION_NONE));
        v.setHorizontallyScrolling(false); v.setVerticalScrollBarEnabled(false);
        v.setBreakStrategy(Layout.BREAK_STRATEGY_SIMPLE);
        v.setFilters(new InputFilter[]{(s,start,end,d,a,b)->{
            int max=heading?Note.TITLE_LIMIT:Note.BODY_LIMIT;
            if(d.length()-(b-a)+(end-start)>max) {
                toast(heading?"Title too long. Paste it into the note instead.":"This note can hold up to 250,000 characters.");
                return d.subSequence(a,b);
            }
            if(heading && end-start==1 && s.charAt(start)=='\n') { if(body!=null) focus(body); return ""; }
            if(TextUtils.indexOf(s,(char)0,start,end)>=0) return s.subSequence(start,end).toString().replace("\u0000","");
            return null;
        }});
        if(Build.VERSION.SDK_INT>=26) v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        if(Build.VERSION.SDK_INT>=30) v.setImportantForContentCapture(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO);
    }
    private void buildText(){
        scroller=new ScrollView(this);
        scroller.setFillViewport(true); scroller.setClipToPadding(false);
        scroller.setVerticalScrollBarEnabled(false);
        paper=column(); paper.setPadding(dp(22),dp(7),dp(22),dp(12));
        title=new EditText(this);configure(title,true);title.setHint("Title");
        title.setContentDescription("Note title");
        title.setLetterSpacing(-.035f);
        title.setOnEditorActionListener((v,id,event)->{
            if(id==EditorInfo.IME_ACTION_NEXT){focus(body);return true;} return false;
        });
        title.setText(note.title);paper.addView(title,size(MATCH,WRAP));
        gap(paper,10);
        body=new WritingArea(this);configure(body,false); body.setText(note.body);
        body.setMinHeight(dp(110));
        paper.addView(body,new LinearLayout.LayoutParams(MATCH,WRAP,1));
        scroller.addView(paper,new ScrollView.LayoutParams(MATCH,WRAP));
        page.addView(scroller,fill());
    }
    private void buildBottom(){
        line(page);
        LinearLayout bar=row(); bar.setPadding(dp(6),dp(5),dp(11),dp(6));
        if(readonly) {
            TextView desc=label("In the bin",15,mute,false);pad(desc,14,0);bar.addView(desc,stretch());
            bar.addView(pill("Restore",R.drawable.ic_restore,accent,onAccent,this::restore));
        } else {
            undo=button(R.drawable.ic_undo,"Undo",sub,()->travel(past,future));
            redo=button(R.drawable.ic_redo,"Redo",sub,()->travel(future,past));
            mode=button(R.drawable.ic_list,"Checklist",sub,this::toggleList);
            palette=button(R.drawable.ic_color,"Note color",sub,this::colors);
            bar.addView(undo,size(dp(46),dp(46)));bar.addView(redo,size(dp(46),dp(46)));
            gap(bar,4); View rule=new View(this);rule.setBackgroundColor(line);bar.addView(rule,size(dp(1),dp(21)));gap(bar,4);
            bar.addView(mode,size(dp(46),dp(46)));bar.addView(palette,size(dp(46),dp(46)));
            wordInfo=label("",13,mute,false);wordInfo.setGravity(Gravity.CENTER);wordInfo.setMaxLines(1);
            wordInfo.setEllipsize(TextUtils.TruncateAt.END);bar.addView(wordInfo,stretch());
            ImageButton done=button(R.drawable.ic_check,"Save and close",onAccent,this::leave);
            done.setBackground(touch(accent,24));pad(done,10,10);
            bar.addView(done,size(dp(44),dp(44)));
        }
        page.addView(bar,size(MATCH,WRAP));
    }
    private void showState(){
        body.updateMode();
        status.setText(readonly?"Deleted "+when(note.deleted):persisted?"Saved":note.list?"New checklist":"New note");
        updateTools();
    }
    private void updateTools(){
        int color=note.color==0?bg:cardColor(note.color);
        root.setBackgroundColor(color);
        getWindow().setStatusBarColor(color); getWindow().setNavigationBarColor(color);
        if(readonly) return;
        pin.setImageDrawable(glyph(note.pinned?R.drawable.ic_pinned:R.drawable.ic_pin,note.pinned?mark:ink,23));
        pin.setContentDescription(note.pinned?"Unpin note":"Pin note"); pin.setTooltipText(pin.getContentDescription());
        mode.setImageDrawable(glyph(R.drawable.ic_list,note.list?mark:sub,23));
        mode.setBackground(touch(note.list?tone(0x26FFB464,0x24BF610C):0,18));
        mode.setContentDescription(note.list?"Switch to text":"Make checklist");mode.setTooltipText(mode.getContentDescription());
        palette.setImageDrawable(glyph(R.drawable.ic_color,note.color==0?sub:light?ink:DOTS[note.color],22));
        countWords(); updateHistory();
    }
    private void countWords(){
        if(readonly) return;
        if(note.list) {wordInfo.setText(note.done()+" / "+note.total());return;}
        words=0;
        for(String s:new String[]{note.title,note.body}) {
            boolean inside=false;
            for(int i=0;i<s.length();i++){
                boolean letter=!Character.isWhitespace(s.charAt(i));
                if(letter && !inside) words++; inside=letter;
            }
        }
        wordInfo.setText(words==1?"1 word":words+" words");
    }
    private void updateHistory() {
        if(readonly) return;
        undo.setEnabled(!past.isEmpty()); undo.setAlpha(past.isEmpty()?.33f:1f);
        redo.setEnabled(!future.isEmpty()); redo.setAlpha(future.isEmpty()?.33f:1f);
    }
    private final class Watch implements TextWatcher {
        final int field;
        Watch(int f){field=f;}
        @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {
            if(replacing) return;
            long now=SystemClock.uptimeMillis();
            if(field!=lastField || now-lastKeystroke>740 || count>1 || after>1 || past.isEmpty()) remember();
            lastField=field; lastKeystroke=now; future.clear();
        }
        @Override public void onTextChanged(CharSequence s,int start,int before,int count) {
            if(replacing) return;
            if(field==1) note.title=s.toString();
            else {
                note.adjustChecks(note.body,start,before,s,count);
                note.body=s.toString();
                if(note.body.isEmpty()) note.checks="";
            }
        }
        @Override public void afterTextChanged(Editable s) {
            if(replacing)return;
            if(field==2 && note.list) body.decorate();
            countWords();updateHistory();changed();
        }
    }
    private final class Frame {
        final Note data=new Note(note);
        final boolean inTitle=title.hasFocus();
        final int caret=(inTitle?title:body).getSelectionStart();
    }
    private void remember(){
        if(past.size()>=50) past.removeFirst();
        past.addLast(new Frame());future.clear();lastField=0;
    }
    private void travel(ArrayDeque<Frame> from,ArrayDeque<Frame> to){
        if(from.isEmpty())return;
        to.addLast(new Frame());
        Frame frame=from.removeLast();
        lastField=0; replacing=true;
        note.title=frame.data.title; note.body=frame.data.body; note.checks=frame.data.checks; note.list=frame.data.list;
        title.setText(note.title);body.setText(note.body);body.updateMode();
        EditText v=frame.inTitle?title:body;v.requestFocus();
        v.setSelection(Math.max(0,Math.min(frame.caret,v.length())));
        replacing=false;updateTools();changed();
    }
    void toggleRow(int index) {
        if(index<0 || index>=note.total() || readonly)return;
        remember();note.toggle(index);body.decorate();countWords();updateHistory();changed();
    }
    private void toggleList(){
        remember();note.list=!note.list;body.updateMode();updateTools();changed();focus(body);
        if(note.list && note.body.isEmpty()) toast("Press Enter for the next item.");
    }
    private void colors(){
        Sheet sheet=new Sheet("Note color");
        LinearLayout swatches=row();swatches.setGravity(Gravity.CENTER);
        for(int i=0;i<HUES.length;i++) {
            int index=i;
            FrameLayout slot=new FrameLayout(this);
            ImageView circle=new ImageView(this);
            GradientDrawable background=shape(i==0?bg:DOTS[i],22);
            if(i==0)background.setStroke(dp(1.5f),mute);
            circle.setBackground(background);
            if(i==note.color) {
                circle.setImageDrawable(glyph(R.drawable.ic_check,i==0?ink:0xFF1F2729,21));pad(circle,8,8);
            }
            slot.addView(circle,new FrameLayout.LayoutParams(dp(37),dp(37),Gravity.CENTER));
            slot.setTooltipText(HUES[i]);slot.setContentDescription(HUES[i]); slot.setSelected(i==note.color);
            action(slot,()->{closeSheet();note.color=index;updateTools();changed();});
            swatches.addView(slot,new LinearLayout.LayoutParams(0,dp(56),1));
        }
        sheet.body.addView(swatches,size(MATCH,WRAP));sheet.show();
    }
    private void options(){
        Sheet s=new Sheet("Note options");
        if(!note.blank()) s.item(R.drawable.ic_copy,"Copy text",()->copy(note));
        if(readonly) {
            s.item(R.drawable.ic_restore,"Restore",this::restore);
            s.item(R.drawable.ic_trash,"Delete forever",null,danger,()->confirm("Delete forever?",
                "This note will be permanently removed from this phone.","Delete",true,()->{
                    try {db.erase(note.id);exiting=true;finish();}catch(RuntimeException ex){toast("Couldn’t delete this note.");}
                }));
        } else {
            s.item(R.drawable.ic_list,note.list?"Switch to text":"Make checklist",this::toggleList);
            s.item(R.drawable.ic_color,"Note color",this::colors);
            if(!note.blank() || persisted) s.item(R.drawable.ic_trash,"Move to bin",null,danger,this::bin);
        }
        if(persisted) {
            s.separator();
            TextView info=label("Created "+when(note.created)+"    ·    Edited "+when(note.edited),13,mute,false);
            pad(info,10,8);s.body.addView(info,size(MATCH,WRAP));
        }
        s.show();
    }
    private void restore(){
        try { db.bin(note.id,false); exiting=true;toast("Note restored");finish(); }
        catch(RuntimeException ex){toast("Couldn’t restore the note.");}
    }
    private void bin(){
        if(!note.blank() && !save())return;
        if(!persisted){finish();return;}
        try {
            db.bin(note.id,true);exiting=true;handler.removeCallbacks(pendingSave);
            hideKeyboard();toast("Moved to bin");finish();
        }catch(RuntimeException ex){toast("Couldn’t move the note.");}
    }
    private void changed(){
        if(readonly||exiting)return;
        dirty=true;handler.removeCallbacks(pendingSave);
        if(note.blank()) {
            status.setText(persisted?"Empty draft":note.list?"New checklist":"New note");return;
        }
        status.setText("Saving…");handler.postDelayed(pendingSave,320);
    }
    private boolean save(){
        handler.removeCallbacks(pendingSave);
        if(exiting || readonly || !dirty || note==null || note.blank()) return true;
        try {
            note.edited=System.currentTimeMillis();
            db.put(note);dirty=false;persisted=true;
            status.setText("Saved");return true;
        } catch(RuntimeException failure) {
            status.setText("Save failed");
            toast("Couldn’t save. Check free space or copy your text.");
            return false;
        }
    }
    private void leave(){
        if(!readonly && persisted && note.blank()) {
            confirm("The note is empty","Move the last saved version to the bin? Cancel to keep editing or undo your changes.",
                "Move to bin",false,this::bin);return;
        }
        if(save()){exiting=true;hideKeyboard();finish();}
    }
    @Override public void onBackPressed(){leave();}
    @Override protected void onPause(){save();super.onPause();}
    @Override protected void onSaveInstanceState(Bundle b){
        save();
        if(note!=null) {
            if(persisted)b.putString("id",note.id);
            b.putInt("focus",title.hasFocus()?1:body.hasFocus()?2:0);
            b.putInt("cursor",(title.hasFocus()?title:body).getSelectionStart());
            b.putInt("scroll",scroller.getScrollY());
        }
        super.onSaveInstanceState(b);
    }
    @Override public Object onRetainNonConfigurationInstance(){return dirty?note:null;}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy();}
}
