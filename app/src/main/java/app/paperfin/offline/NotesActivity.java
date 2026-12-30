package app.paperfin.offline;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.text.*;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;

public final class NotesActivity extends PaperActivity {
    private static final String[] TABS={"All notes","Pinned","Lists","Bin"};
    private static final int[] ICONS={0,R.drawable.ic_pin,R.drawable.ic_list,R.drawable.ic_trash};
    private static final String[] THEMES={"Dark","Light","System"};
    private static final String[] SORTS={"Last edited","Date created","Title"};
    private static final String[] SIZES={"Small","Medium","Large"};
    private static final ExecutorService worker=Executors.newSingleThreadExecutor();
    private int section;
    private volatile int revision;
    private boolean searching;
    private final TextView[] tabs=new TextView[4];
    private final Handler handler=new Handler(Looper.getMainLooper());
    private LinearLayout heading,searchBar,fab,empty;
    private TextView emptyTitle,emptySub,create,itemCount;
    private HorizontalScrollView filters;
    private ImageView smallArt;
    private Pond pond;
    private EditText query;
    private ListView list;
    private NoteAdapter adapter;
    private FrameLayout content;
    private ImageButton newList;
    private int restoreY,restoreRow;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        section=state==null?0:state.getInt("tab",0);
        searching=state!=null && state.getBoolean("search");
        if(state!=null) {restoreRow=state.getInt("row"); restoreY=state.getInt("y");}
        header("");
        buildFilters();
        buildContent();
        applySection();
        syncLauncher();
    }
    // Keep the original launcher component name for the default orange icon.
    private ComponentName launcher(int index) {
        String suffix=index==0 ? "MainActivity" : "Launcher"+ACCENTS[index].name;
        return new ComponentName(this, NotesActivity.class.getPackage().getName()+"."+suffix);
    }
    private void syncLauncher() {
        android.content.pm.PackageManager pm=getPackageManager();
        try {
            // Enable the new entry first so there is always a launchable icon.
            for(int step=0;step<ACCENTS.length;step++) {
                int i=(selectedAccent+step)%ACCENTS.length;
                ComponentName component=launcher(i);
                int state=pm.getComponentEnabledSetting(component);
                boolean enabled=state==android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                    ? i==0 : state==android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
                if(enabled!=(step==0)) {
                    pm.setComponentEnabledSetting(component,step==0
                        ? android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        android.content.pm.PackageManager.DONT_KILL_APP);
                }
            }
        } catch(IllegalArgumentException | SecurityException e) {
            toast("The launcher icon could not be updated.");
        }
    }
    private void header(String oldQuery) {
        heading=row();
        heading.setPadding(dp(18),dp(9),dp(8),dp(8));
        ImageView fish=new ImageView(this);
        fish.setImageResource(ACCENTS[selectedAccent].fish);
        heading.addView(fish,size(dp(39),dp(38))); gap(heading,9);
        TextView brand=label(getString(R.string.notes_title),24,ink,true);
        brand.setAutoSizeTextTypeUniformWithConfiguration(12,24,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        brand.setLetterSpacing(-.045f); brand.setMaxLines(1);
        brand.setEllipsize(TextUtils.TruncateAt.END);
        heading.addView(brand,stretch());
        heading.addView(button(R.drawable.ic_search,"Search notes",ink,()->search(true)),size(dp(48),dp(48)));
        heading.addView(button(R.drawable.ic_settings,"Settings",ink,this::settings),size(dp(48),dp(48)));
        page.addView(heading,size(MATCH,WRAP));
        searchBar=row(); searchBar.setPadding(dp(6),dp(9),dp(8),dp(8));
        searchBar.addView(button(R.drawable.ic_back,"Close search",ink,()->search(false)),size(dp(48),dp(48)));
        query=new PrivateInput(this); query.setTypeface(regular); query.setSingleLine(true);
        query.setHint("Search notes"); query.setTextSize(19); query.setHintTextColor(mute); query.setTextColor(ink);
        query.setBackground(null); pad(query,7,4); query.setText(oldQuery); query.setSelection(query.length());
        query.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        query.setOnEditorActionListener((v,id,event)->{hideKeyboard();return true;});
        query.addTextChangedListener(new TextWatcher() {
            public void afterTextChanged(Editable e) { if(adapter!=null) refresh(true); }
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
        });
        searchBar.addView(query,stretch());
        searchBar.addView(button(R.drawable.ic_x,"Clear search",mute,()->{query.setText("");focus(query);}),size(dp(48),dp(48)));
        page.addView(searchBar,size(MATCH,WRAP));
        heading.setVisibility(searching?View.GONE:View.VISIBLE);
        searchBar.setVisibility(searching?View.VISIBLE:View.GONE);
    }
    private void search(boolean show) {
        searching=show;
        heading.setVisibility(show?View.GONE:View.VISIBLE);
        searchBar.setVisibility(show?View.VISIBLE:View.GONE);
        if(show) focus(query);
        else { hideKeyboard();page.requestFocus();query.setText(""); }
        applySection();
        refresh(true);
    }
    private void buildFilters() {
        filters=new HorizontalScrollView(this); filters.setHorizontalScrollBarEnabled(false);
        filters.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout columns=row(); columns.setPadding(dp(18),dp(1),dp(16),dp(10));
        for(int i=0;i<TABS.length;i++) {
            int at=i;
            TextView v=label(TABS[i],14,ink,true);
            v.setGravity(Gravity.CENTER); v.setCompoundDrawablePadding(dp(5)); v.setSingleLine(true);
            pad(v,getResources().getConfiguration().screenWidthDp<380?10:13,10); v.setMinHeight(dp(39));
            action(v,()->{section=at;applySection();refresh(true);});
            if(i>0) gap(columns,7);
            columns.addView(v,size(WRAP,WRAP)); tabs[i]=v;
        }
        filters.addView(columns);
        page.addView(filters,size(MATCH,WRAP));
    }
    private void buildContent() {
        content=new FrameLayout(this);
        page.addView(content,fill());
        list=new ListView(this); list.setDivider(null); list.setDividerHeight(0);
        list.setClipToPadding(false); list.setItemsCanFocus(true);
        list.setSelector(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
        list.setVerticalScrollBarEnabled(false); list.setCacheColorHint(Color.TRANSPARENT);
        adapter=new NoteAdapter(this); list.setAdapter(adapter);
        content.addView(list,new FrameLayout.LayoutParams(MATCH,MATCH));
        empty=column(); empty.setGravity(Gravity.CENTER);
        pond=new Pond(this); empty.addView(pond,size(dp(243),dp(163)));
        smallArt=new ImageView(this); empty.addView(smallArt,size(dp(44),dp(44)));
        gap(empty,15);
        emptyTitle=label("",23,ink,true);emptyTitle.setGravity(Gravity.CENTER);emptyTitle.setLetterSpacing(-.025f);
        empty.addView(emptyTitle,size(MATCH,WRAP)); gap(empty,7);
        emptySub=label("",15,mute,false);emptySub.setGravity(Gravity.CENTER);emptySub.setLineSpacing(dp(3),1f);
        empty.addView(emptySub,size(MATCH,WRAP));
        content.addView(empty,new FrameLayout.LayoutParams(MATCH,MATCH));
        empty.setVisibility(View.GONE);
        content.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,orr,ob)->{if(b-t!=ob-ot) emptyState();});
        fab=row(); fab.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
        fab.setPadding(dp(22),dp(11),dp(20),dp(15)); fab.setClipToPadding(false);
        itemCount=label("",14,mute,false); itemCount.setSingleLine(true);
        itemCount.setEllipsize(TextUtils.TruncateAt.END);
        fab.addView(itemCount,stretch());
        newList=button(R.drawable.ic_list,"New checklist",ink,()->startEditor(null,true));
        newList.setBackground(touch(chip,28)); newList.setElevation(dp(3));
        pad(newList,14,14);
        fab.addView(newList,size(dp(54),dp(54))); gap(fab,11);
        create=pill("New note",R.drawable.ic_plus,accent,onAccent,()->startEditor(null,section==2));
        create.setTextSize(16); create.setMinHeight(dp(54));create.setElevation(dp(3));
        fab.addView(create,size(WRAP,WRAP));
        page.addView(fab,size(MATCH,WRAP));
    }
    private void applySection() {
        for(int i=0;i<4;i++) {
            boolean active=(i==section);
            TextView tab=tabs[i]; tab.setSelected(active);
            tab.setBackground(touch(active?accent:chip,24));tab.setTextColor(active?onAccent:sub);
            if(ICONS[i]!=0) tab.setCompoundDrawables(glyph(ICONS[i],active?onAccent:sub,16),null,null,null);
        }
        tabs[section].post(()->{
            TextView tab=tabs[section];
            int l=tab.getLeft()-dp(16), r=tab.getRight()+dp(16)-filters.getWidth();
            if(l<filters.getScrollX()) filters.scrollTo(l,0);
            else if(r>filters.getScrollX()) filters.scrollTo(r,0);
        });
        fab.setVisibility(section==3||searching?View.GONE:View.VISIBLE);
        newList.setVisibility(section==2?View.GONE:View.VISIBLE);
        create.setText(section==2?"New checklist":"New note");
        list.setPadding(0,dp(5),0,dp(6));
        query.setHint(new String[]{"Search all notes","Search pinned notes","Search lists","Search bin"}[section]);
    }
    private void emptyState() {
        int total=adapter.getCount();
        boolean none=total==0;
        itemCount.setText(none?"":total+(section==2?(total==1?" list":" lists"):(total==1?" note":" notes")));
        empty.setVisibility(none?View.VISIBLE:View.GONE);
        if(!none) return;
        boolean noResults=searching && !query.getText().toString().trim().isEmpty();
        boolean full=content.getHeight()>=dp(385);
        boolean hero=!noResults && section==0 && full && !searching;
        pond.setVisibility(hero?View.VISIBLE:View.GONE);
        smallArt.setVisibility(!hero && full?View.VISIBLE:View.GONE);
        int icon=noResults?R.drawable.ic_search:section==0?R.drawable.ic_notes:ICONS[section];
        smallArt.setImageDrawable(glyph(icon,mark,44));
        empty.setPadding(dp(20),0,dp(20),dp(searching||section==3?10:full?30:0));
        emptyTitle.setText(noResults?"No matching notes":new String[]{"A fresh page","No pinned notes","No checklists yet","Bin is empty"}[section]);
        String[] subtitles={"Your notes stay on this device.","Tap the pin on any note to keep it here.",
            "Add a checklist and tick things off as you go.","Deleted notes stay here until you remove them."};
        emptySub.setText(noResults?"Try another word or a different tab.":subtitles[section]);
    }
    private void refresh(boolean reset) {
        final int seq=++revision, selected=section, order=prefs.getInt("order",0);
        final String text=query.getText().toString();
        worker.execute(()->{
            if(seq!=revision) return;
            try {
                ArrayList<Note> notes=db.previews(selected,text,order);
                handler.post(()->{
                    if(seq!=revision || isDestroyed()) return;
                    adapter.rows=notes; adapter.notifyDataSetChanged();
                    emptyState();
                    if(reset) list.setSelection(0);
                    else if(restoreRow>0 || restoreY!=0){list.setSelectionFromTop(restoreRow,restoreY); restoreRow=restoreY=0;}
                });
            } catch(RuntimeException failure) {
                handler.post(()->{ if(!isDestroyed()) toast("Couldn’t load your notes. Try reopening the app."); });
            }
        });
    }
    private void startEditor(String id,boolean checklist) {
        hideKeyboard();
        Intent i=new Intent(this,EditorActivity.class);
        if(id!=null) i.putExtra("id",id);
        i.putExtra("list",checklist);i.putExtra("pin",section==1);
        startActivity(i);
    }
    void open(Note n) { startEditor(n.id,n.list); }
    void togglePin(Note n) {
        try { db.pin(n.id,!n.pinned);refresh(false); }
        catch(RuntimeException ex){ toast("Couldn’t update the note."); }
    }
    void menu(Note n){
        Sheet s=new Sheet(n.deleted>0?"In the bin":"Note options");
        if(n.deleted==0) {
            s.item(n.pinned?R.drawable.ic_pinned:R.drawable.ic_pin,n.pinned?"Unpin":"Pin to top",()->togglePin(n));
            s.item(R.drawable.ic_trash,"Move to bin",null,danger,()->changeBin(n,true));
        } else {
            s.item(R.drawable.ic_restore,"Restore",()->changeBin(n,false));
            s.item(R.drawable.ic_trash,"Delete forever",null,danger,()->confirm("Delete forever?",
                "This note will be permanently removed from this phone.","Delete",true,()->{
                    try { db.erase(n.id); refresh(false); } catch(RuntimeException ex){toast("Couldn’t delete note.");}
                }));
        }
        s.show();
    }
    private void changeBin(Note n,boolean trash) {
        try { db.bin(n.id,trash);refresh(false); toast(trash?"Moved to bin":"Note restored"); }
        catch(RuntimeException ex) { toast("Couldn’t move the note."); }
    }
    @Override protected void onResume(){ super.onResume(); refresh(false); }
    @Override protected void onSaveInstanceState(Bundle b){
        super.onSaveInstanceState(b);
        b.putInt("tab",section); b.putBoolean("search",searching);
        b.putInt("row",list.getFirstVisiblePosition());
        if(list.getChildCount()!=0) b.putInt("y",list.getChildAt(0).getTop()-list.getPaddingTop());
    }
    @Override public void onBackPressed(){
        if(searching) search(false);
        else if(section!=0){section=0;applySection();refresh(true);}
        else super.onBackPressed();
    }
    private void settings() {
        Sheet s=new Sheet("Settings");
        s.item(R.drawable.ic_sun,"Theme",THEMES[prefs.getInt("theme",0)],ink,()->choices("Theme","theme",THEMES,0));
        s.item(R.drawable.ic_color,"Accent color",ACCENTS[selectedAccent].name,mark,this::chooseAccent);
        s.item(R.drawable.ic_font,"Editor text",SIZES[prefs.getInt("size",1)],ink,()->choices("Editor text","size",SIZES,1));
        s.item(R.drawable.ic_sort,"Sort notes",SORTS[prefs.getInt("order",0)],ink,()->choices("Sort notes","order",SORTS,0));
        s.separator();
        s.explain("Version 1.2.1 · No permissions or network access. Notes stay in private app storage. No export or backup. Clearing app data or uninstalling permanently deletes your notes.");
        s.show();
    }
    private void chooseAccent() {
        Sheet sheet=new Sheet("Accent color");
        for(int i=0;i<ACCENTS.length;i++) {
            final int index=i;
            boolean selected=index==selectedAccent;
            TextView option=label(ACCENTS[i].name,16,selected?mark:ink,selected);
            android.graphics.drawable.GradientDrawable dot=shape(swatch(i),12);
            dot.setStroke(dp(1),0x24000000);
            dot.setBounds(0,0,dp(22),dp(22));
            option.setCompoundDrawablePadding(dp(14));
            option.setCompoundDrawables(dot,null,selected?glyph(R.drawable.ic_check,mark,22):null,null);
            option.setSelected(selected);
            pad(option,13,12);
            option.setMinHeight(dp(50));
            option.setBackground(touch(selected?(mark & 0x00FFFFFF)|0x17000000:0,16));
            action(option,()->{
                closeSheet();
                if(index==selectedAccent) return;
                prefs.edit().putInt("accent",index).apply();
                recreate();
            });
            sheet.body.addView(option,size(MATCH,WRAP));
        }
        sheet.show();
    }
    private void choices(String title,String key,String[] options,int fallback) {
        Sheet s=new Sheet(title);
        int selected=prefs.getInt(key,fallback);
        for(int i=0;i<options.length;i++){
            final int index=i;
            TextView option=label(options[i],16,selected==i?mark:ink,selected==i);
            if(selected==i) option.setCompoundDrawables(null,null,glyph(R.drawable.ic_check,mark,22),null);
            pad(option,13,13); option.setMinHeight(dp(50)); option.setBackground(touch(0,16));
            action(option,()->{
                closeSheet(); prefs.edit().putInt(key,index).apply();
                if(key.equals("theme") && selected!=index) recreate();
                else { if(key.equals("order")) refresh(true); settings(); }
            });
            s.body.addView(option,size(MATCH,WRAP));
        }
        s.show();
    }
    @Override protected void onDestroy(){
        revision++; handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
