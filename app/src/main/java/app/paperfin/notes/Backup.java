package app.paperfin.notes;

import android.content.ContentResolver;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.util.JsonReader;
import android.util.JsonToken;
import android.util.JsonWriter;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** Local user-chosen documents only. The import is a single SQLite transaction. */
final class Backup {
    static int exportTo(Notebook db, ContentResolver resolver, Uri target) throws IOException {
        OutputStream out=resolver.openOutputStream(target,"wt");
        if(out==null) throw new IOException();
        try(OutputStream dest=out) { return write(db,dest); }
    }
    static int readFrom(Notebook db, ContentResolver resolver, Uri source) throws IOException {
        InputStream in=resolver.openInputStream(source);
        if(in==null) throw new IOException();
        try(InputStream src=in) { return restore(db,src); }
    }
    static int write(Notebook db,OutputStream dest) throws IOException {
        int count=0;
        try(JsonWriter w=new JsonWriter(new BufferedWriter(new OutputStreamWriter(dest,StandardCharsets.UTF_8)));
            Cursor c=db.getReadableDatabase().rawQuery("SELECT "+Notebook.FIELDS+" FROM notes ORDER BY created,id",null)) {
            w.setIndent("  ");
            w.beginObject().name("paperfin").value(1).name("notes").beginArray();
            while(c.moveToNext()) {
                Note n=Notebook.read(c);
                w.beginObject().name("id").value(n.id).name("title").value(n.title)
                 .name("body").value(n.body).name("checks").value(n.checks)
                 .name("list").value(n.list).name("pinned").value(n.pinned)
                 .name("color").value(n.color).name("created").value(n.created)
                 .name("edited").value(n.edited).name("deleted").value(n.deleted).endObject();
                count++;
            }
            w.endArray().endObject();
        }
        return count;
    }
    static int restore(Notebook db,InputStream source) throws IOException {
        SQLiteDatabase sql=db.getWritableDatabase();
        int count=0;
        sql.beginTransactionNonExclusive();
        try(JsonReader r=new JsonReader(new BufferedReader(new InputStreamReader(source,StandardCharsets.UTF_8)))) {
            boolean valid=false, found=false;
            r.beginObject();
            while(r.hasNext()) {
                switch(r.nextName()) {
                    case "paperfin":
                        if(valid || r.nextInt()!=1) throw new IOException();
                        valid=true; break;
                    case "notes":
                        if(found) throw new IOException();
                        found=true;
                        r.beginArray();
                        while(r.hasNext()) if(db.merge(readNote(r))) count++;
                        r.endArray(); break;
                    default: r.skipValue();
                }
            }
            r.endObject();
            if(!valid || !found || r.peek()!=JsonToken.END_DOCUMENT) throw new IOException();
            sql.setTransactionSuccessful();
            return count;
        } finally { sql.endTransaction(); }
    }
    private static Note readNote(JsonReader r) throws IOException {
        Note n=new Note();
        int mask=0;
        r.beginObject();
        while(r.hasNext()) {
            switch(r.nextName()) {
                case "id": n.id=string(r,36); mask|=1; break;
                case "title": n.title=string(r,Note.TITLE_LIMIT); mask|=2; break;
                case "body": n.body=string(r,Note.BODY_LIMIT); mask|=4; break;
                case "checks": n.checks=string(r,Note.BODY_LIMIT+1); mask|=8; break;
                case "list": n.list=r.nextBoolean(); mask|=16; break;
                case "pinned": n.pinned=r.nextBoolean(); mask|=32; break;
                case "color": n.color=r.nextInt(); mask|=64; break;
                case "created": n.created=r.nextLong(); mask|=128; break;
                case "edited": n.edited=r.nextLong(); mask|=256; break;
                case "deleted": n.deleted=r.nextLong(); mask|=512; break;
                default: r.skipValue();
            }
        }
        r.endObject();
        if(mask!=1023 || !UUID.fromString(n.id).toString().equals(n.id) ||
            n.color<0 || n.color>5 || !n.checks.matches("[01]*") || n.checks.length()>n.total() ||
            n.created<0 || n.edited<0 || n.deleted<0) throw new IOException("Invalid backup");
        return n;
    }
    private static String string(JsonReader r,int limit) throws IOException {
        if(r.peek()!=JsonToken.STRING) throw new IOException();
        String s=r.nextString();
        if(s.length()>limit || s.indexOf(0)>=0) throw new IOException();
        return s;
    }
}
