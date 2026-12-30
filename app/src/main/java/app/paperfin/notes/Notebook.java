package app.paperfin.notes;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;

/** One app-private SQLite database. Only the preview is read for the library screen. */
final class Notebook extends SQLiteOpenHelper {
    static final String FIELDS = "id,title,body,checks,list,pinned,color,created,edited,deleted";
    private static Notebook shared;
    static synchronized Notebook get(Context c) {
        if(shared==null) shared=new Notebook(c.getApplicationContext());
        return shared;
    }
    private Notebook(Context c) {
        super(c,"paperfin.db",null,1);
        setWriteAheadLoggingEnabled(true);
    }
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE notes (id TEXT PRIMARY KEY NOT NULL, title TEXT NOT NULL,"+
                "body TEXT NOT NULL, checks TEXT NOT NULL, list INTEGER NOT NULL, pinned INTEGER NOT NULL,"+
                "color INTEGER NOT NULL, created INTEGER NOT NULL, edited INTEGER NOT NULL,"+
                "deleted INTEGER NOT NULL, searchtext TEXT NOT NULL)");
        db.execSQL("CREATE INDEX recent ON notes(deleted,pinned DESC,edited DESC)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int old, int next) {
        throw new IllegalStateException("No database migration available");
    }
    static Note read(Cursor c) {
        Note n=new Note();
        n.id=c.getString(0); n.title=c.getString(1); n.body=c.getString(2);
        n.checks=c.getString(3); n.list=c.getInt(4)!=0; n.pinned=c.getInt(5)!=0;
        n.color=c.getInt(6); n.created=c.getLong(7); n.edited=c.getLong(8); n.deleted=c.getLong(9);
        return n;
    }
    Note load(String id) {
        if(id==null) return null;
        try(Cursor c=getReadableDatabase().rawQuery("SELECT "+FIELDS+" FROM notes WHERE id=?",new String[]{id})) {
            return c.moveToFirst()?read(c):null;
        }
    }
    void put(Note n) {
        ContentValues v=new ContentValues();
        v.put("id",n.id); v.put("title",n.title); v.put("body",n.body); v.put("checks",n.checks);
        v.put("list",n.list); v.put("pinned",n.pinned); v.put("color",n.color); v.put("created",n.created);
        v.put("edited",n.edited); v.put("deleted",n.deleted); v.put("searchtext",n.searchKey());
        if(getWritableDatabase().insertWithOnConflict("notes",null,v,SQLiteDatabase.CONFLICT_REPLACE)==-1)
            throw new IllegalStateException("Note could not be stored");
    }
    void pin(String id, boolean pin) { change(id,"pinned",pin?1:0); }
    void bin(String id, boolean trash) { change(id,"deleted",trash?System.currentTimeMillis():0); }
    private void change(String id,String column,long value) {
        ContentValues v=new ContentValues();
        v.put(column,value);
        if(getWritableDatabase().update("notes",v,"id=?",new String[]{id})!=1)
            throw new IllegalStateException("Note not found");
    }
    void erase(String id) {
        getWritableDatabase().delete("notes","id=? AND deleted>0",new String[]{id});
    }
    ArrayList<Note> previews(int section, String term, int order) {
        String where = new String[]{"deleted=0","deleted=0 AND pinned=1","deleted=0 AND list=1","deleted>0"}[section];
        String orderBy = (section==3)?"deleted DESC":
            "pinned DESC,"+new String[]{"edited DESC","created DESC","searchtext COLLATE NOCASE ASC"}[order];
        String[] args=null;
        if(!term.trim().isEmpty()) {
            where+=" AND instr(searchtext,?)>0";
            args=new String[]{term.trim().toLowerCase(Locale.ROOT)};
        }
        String columns="id,substr(title,1,200),substr(body,1,460),substr(checks,1,460),list,pinned,color,created,edited,deleted";
        ArrayList<Note> result=new ArrayList<>();
        try(Cursor c=getReadableDatabase().rawQuery("SELECT "+columns+" FROM notes WHERE "+where+" ORDER BY "+orderBy+",id",args)){
            while(c.moveToNext()) result.add(read(c));
        }
        return result;
    }
    // An edited version on the phone always survives a restore. An identical re-import is skipped.
    boolean merge(Note n) {
        Note old=load(n.id);
        if(old!=null) {
            if(old.sameContent(n)) return false;
            try(Cursor c=getReadableDatabase().rawQuery("SELECT "+FIELDS+" FROM notes WHERE created=? AND edited=?",
                    new String[]{Long.toString(n.created), Long.toString(n.edited)})) {
                while(c.moveToNext()) if(read(c).sameContent(n)) return false;
            }
            n.id=UUID.randomUUID().toString();
        }
        put(n);
        return true;
    }
}
