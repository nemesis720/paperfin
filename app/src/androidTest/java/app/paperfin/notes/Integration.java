package app.paperfin.notes;

import android.app.*;
import android.content.*;
import android.database.sqlite.SQLiteDatabase;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class Integration extends Instrumentation {
    StringBuilder results = new StringBuilder();
    private Notebook db;
    private void log(String s){
        results.append(s).append('\n'); Log.i("PaperfinChecks",s);
        Bundle b=new Bundle();b.putString("stream","\n"+s+"\n");sendStatus(0,b);
    }
    private void expect(boolean b,String s){ if(!b) throw new AssertionError(s);log("OK "+s); }
    @Override public void onCreate(Bundle args){ super.onCreate(args); start(); }
    @Override public void onStart(){
        Bundle b=new Bundle();int code=Activity.RESULT_OK;
        try{
            db=Notebook.get(getTargetContext());
            exerciseDatabase(); exerciseEditor();
            log("PASSED");
        } catch(Throwable e){log(Log.getStackTraceString(e));code=Activity.RESULT_CANCELED;}
        b.putString("stream",results.toString());finish(code,b);
    }
    private void exerciseDatabase() throws Exception{
        SQLiteDatabase sql=db.getWritableDatabase();
        String keyword="Test-"+UUID.randomUUID().toString();
        sql.beginTransactionNonExclusive();
        try{
            Note n=new Note();
            n.title="পানী 🐟";n.body="line 1\n"+keyword+"\nthree";
            n.pinned=true;n.color=2;n.list=true;n.toggle(1);
            db.put(n);
            expect(db.load(n.id).sameContent(n),"SQLite round trip, Unicode, list, colors and pin");
            expect(db.previews(0,keyword.toUpperCase(Locale.ROOT),0).size()==1,"case insensitive body search");
            expect(db.previews(1,keyword,1).size()==1 && db.previews(2,keyword,2).size()==1,"pinned and list filters");
            db.bin(n.id,true);
            expect(db.previews(3,keyword,0).size()==1 && db.previews(0,keyword,0).isEmpty(),"bin isolates deleted notes");
            db.bin(n.id,false);
            expect(db.load(n.id).deleted==0,"restore from bin");
            db.erase(n.id);expect(db.load(n.id)!=null,"permanent delete protects active notes");
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            Backup.write(db,out);
            byte[] payload=out.toByteArray();
            db.bin(n.id,true);db.erase(n.id);
            expect(db.load(n.id)==null,"erase from bin");
            int count=Backup.restore(db,new ByteArrayInputStream(payload));
            expect(count==1 && n.sameContent(db.load(n.id)),"backup stream restores all fields");
            expect(Backup.restore(db,new ByteArrayInputStream(payload))==0,"same backup twice skips identical rows");
            Note newer=new Note(n);newer.title="Changed";newer.edited++;
            db.put(newer);
            expect(Backup.restore(db,new ByteArrayInputStream(payload))==1 && db.load(n.id).sameContent(newer),"conflicts preserve local edits");
            expect(Backup.restore(db,new ByteArrayInputStream(payload))==0,"conflict re-import is idempotent");
        } finally{sql.endTransaction();}
        String malformed="broken-"+UUID.randomUUID().toString();
        Note n=new Note();n.body=malformed;
        String data="{\"notes\":[{\"title\":\"x\",\"id\":\""+n.id+"\",\"body\":\""+n.body+"\",\"pinned\":false,\"list\":false,\"checks\":\"\",\"created\":1,\"edited\":1,\"color\":0,\"deleted\":0},{}],\"paperfin\":1}";
        boolean rejected=false;
        try{Backup.restore(db,new ByteArrayInputStream(data.getBytes(StandardCharsets.UTF_8)));}catch(Exception ex){rejected=true;}
        expect(rejected && db.load(n.id)==null,"invalid import rolls back even after a valid first row");
    }
    private View named(View root,String desc) {
        if(desc.contentEquals(root.getContentDescription()==null?"":root.getContentDescription()))return root;
        if(root instanceof ViewGroup){ ViewGroup g=(ViewGroup)root;
            for(int i=0;i<g.getChildCount();i++){View match=named(g.getChildAt(i),desc); if(match!=null)return match;}
        }
        return null;
    }
    private void ui(Runnable r) throws Exception {
        final Throwable[] error={null};
        runOnMainSync(()->{try{r.run();}catch(Throwable t){error[0]=t;}});
        if(error[0]!=null) throw new Exception(error[0]);
    }
    private EditorActivity startEditor(String id){
        Intent intent=new Intent(getTargetContext(),EditorActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if(id!=null) intent.putExtra("id",id);
        return (EditorActivity)startActivitySync(intent);
    }
    private void exerciseEditor() throws Exception {
        EditorActivity editor=startEditor(null);
        String id=editor.note.id;
        String text="Test ammonia\nTrim pothos\nReplace water";
        try {
            ui(()->{
                EditText title=(EditText)named(editor.page,"Note title");
                EditText body=(EditText)named(editor.page,"Note text");
                title.setText("Aquarium care");
                body.setText(text);
                named(editor.page,"Pin note").performClick();
                named(editor.page,"Make checklist").performClick();
            });
            waitForIdleSync();
            ui(()->{
                WritingArea view=(WritingArea)named(editor.page,"Checklist items");
                int y=view.getTotalPaddingTop()+view.getLayout().getLineBaseline(0)-editor.dp(5);
                long t=SystemClock.uptimeMillis();
                view.onTouchEvent(MotionEvent.obtain(t,t,MotionEvent.ACTION_DOWN,editor.dp(12),y,0));
                view.onTouchEvent(MotionEvent.obtain(t,t+10,MotionEvent.ACTION_UP,editor.dp(12),y,0));
                if(!editor.note.checked(0))throw new AssertionError("tap checkbox");
                named(editor.page,"Undo").performClick();
                if(editor.note.checked(0))throw new AssertionError("Undo");
                named(editor.page,"Redo").performClick();
            });
            log("OK edit text, toggle list, tap checkbox, undo and redo");
            SystemClock.sleep(800);
            waitForIdleSync();
            Note saved=db.load(id);
            expect(saved!=null && saved.pinned && saved.checked(0) && saved.list && saved.body.equals(text),"autosave while editor open");
            ui(()->{named(editor.page,"Save and close").performClick();});
            waitForIdleSync();
            EditorActivity again=startEditor(id);
            expect(again.note.sameContent(saved),"reopen editor after save");
            ui(()->{
                WritingArea view=(WritingArea)named(again.page,"Checklist items");
                view.getText().insert(0,"Feed fish\n");
                again.onBackPressed();
            });
            Note updated=db.load(id);
            expect(updated.checked(1) && !updated.checked(0) && updated.body.startsWith("Feed fish"),"row insertion and immediate back flush");
        } finally {if(db.load(id)!=null){db.bin(id,true);db.erase(id);}}
    }
}
