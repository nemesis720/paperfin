package app.paperfin.offline;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import java.time.Duration;
import org.junit.*;
import static org.junit.Assert.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import static org.robolectric.Shadows.shadowOf;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="w412dp-h860dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class PaperFinTest {

    private void idle(int ms){shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));}
    private View find(View v,String text) {
        if(text.equals(v.getContentDescription()) || v instanceof TextView && text.contentEquals(((TextView)v).getText()))return v;
        if(v instanceof ViewGroup) {
            ViewGroup g=(ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++){View x=find(g.getChildAt(i),text); if(x!=null)return x;}
        }
        return null;
    }
    private void tap(PaperActivity a,String name) {
        View parent=a.currentDialog!=null&&a.currentDialog.isShowing()?a.currentDialog.getWindow().getDecorView():a.page;
        View v=find(parent,name); assertNotNull("Missing button "+name,v);
        while(!v.isClickable())v=(View)v.getParent();
        assertTrue(v.performClick());idle(100);
    }
    private void render(NotesActivity a,int factor) throws Exception {
        View pond=new Pond(a);
        int w=243*Math.min(3,factor),h=163*Math.min(3,factor);
        pond.layout(0,0,w,h);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(b);
        canvas.drawColor(a.bg);
        pond.draw(canvas);
        assertEquals("Blank canvas corner",a.bg,b.getPixel(0,0));
        assertNotEquals("Expected drawn fish",a.bg,b.getPixel(w/2,h/2));
    }
    @Test public void testAppearance() throws Exception {
        try(ActivityController<NotesActivity> home=Robolectric.buildActivity(NotesActivity.class).setup()){
            NotesActivity a=home.get();
            idle(500);
            assertNotNull(find(a.page,"Notes"));
            for(int i:new int[]{1,2,3,4,5,6,7,0,5}){
                tap(a,"Settings");tap(a,"Accent color");tap(a,PaperActivity.ACCENTS[i].name);
                idle(750);
                assertFalse(a.isFinishing());assertFalse(a.isDestroyed());assertSame(a,home.get());
                assertEquals(i,a.selectedAccent);
                assertEquals(i,a.prefs.getInt("accent",-1));
                assertEquals(0,a.getPackageManager().getComponentEnabledSetting(LauncherIcons.alias(a,0)));
            }
            render(a,1);render(a,3);
            tap(a,"Settings");tap(a,"Theme");tap(a,"Light");assertTrue(a.light);
            tap(a,"Settings");tap(a,"Theme");tap(a,"Dark");assertFalse(a.light);
            tap(a,"Settings");tap(a,"Last app exit");tap(a,"Close");
            assertFalse(a.isFinishing());
            home.pause().stop();idle(180);home.restart().resume().visible();idle(900);
            assertEquals(0,a.getPackageManager().getComponentEnabledSetting(LauncherIcons.alias(a,0)));
            home.pause().stop();idle(900);
            assertEquals("Enable Teal",1,a.getPackageManager().getComponentEnabledSetting(LauncherIcons.alias(a,5)));
            assertEquals("Disable Orange",2,a.getPackageManager().getComponentEnabledSetting(LauncherIcons.alias(a,0)));
            home.restart().resume().visible();
        }
    }

    @Test public void testSaveAndReturn() throws Exception {
        String id;
        try(ActivityController<EditorActivity> editor=Robolectric.buildActivity(EditorActivity.class).setup()) {
            EditorActivity e=editor.get();
            id=e.note.id;
            EditText title=(EditText)find(e.page,"Note title"),body=(EditText)find(e.page,"Note text");
            title.setText("Groceries");
            body.setText("Rice\nVegetables\nTea");
            tap(e,"Make checklist");
            e.toggleRow(0);tap(e,"Undo");tap(e,"Redo");
            idle(600);
            assertTrue(e.db.load(id).checked(0));
            body.getText().insert(0,"Apples\n");
            editor.pause().stop();idle(900);
            assertTrue(e.db.load(id).checked(1));
            editor.restart().resume().visible();idle(150);
            assertFalse(e.isFinishing());
            body.append("\nMangoes");
            e.onBackPressed();
            assertTrue(e.isFinishing());
        }
        Intent intent=new Intent(RuntimeEnvironment.getApplication(),EditorActivity.class).putExtra("id",id);
        try(ActivityController<EditorActivity> opened=Robolectric.buildActivity(EditorActivity.class,intent).setup()) {
            Note n=opened.get().note;
            assertEquals("Apples\nRice\nVegetables\nTea\nMangoes",n.body);
            assertTrue(n.list && n.checked(1));
            opened.get().db.bin(n.id,true);
            opened.get().db.erase(n.id);
        }
    }
    @Test public void testReturnToNotes() throws Exception {
        try(ActivityController<NotesActivity> home=Robolectric.buildActivity(NotesActivity.class).setup()) {
            NotesActivity a=home.get();
            for(int i=0;i<4;i++) {
                tap(a,"Search notes"); tap(a,"Close search");
                tap(a,"Lists");tap(a,"All notes");
                home.pause().stop();idle(800);home.restart().resume().visible();idle(400);
                assertFalse(a.isFinishing()); assertFalse(a.isDestroyed());
            }
        }
    }

    @Test public void checkRotationAndSavedDraft() throws Exception {
        try(ActivityController<EditorActivity> editor=Robolectric.buildActivity(EditorActivity.class).setup()) {
            EditorActivity e=editor.get();
            String id=e.note.id;
            String msg="ভাল লাগে 🐟\nA longer second line.\nTea";
            EditText body=(EditText)find(e.page,"Note text");
            body.setText(msg); body.setSelection(6);
            editor.recreate();
            idle(500);
            EditorActivity next=editor.get();
            assertEquals(id,next.note.id);
            assertEquals(msg,next.note.body);
            assertEquals(msg,next.db.load(id).body);
            assertFalse(next.isFinishing());
            next.db.bin(id,true);next.db.erase(id);
        }
    }
    @Test public void rapidEditsAndListToggles() throws Exception {
        try(ActivityController<EditorActivity> editor=Robolectric.buildActivity(EditorActivity.class).setup()){
            EditorActivity e=editor.get();
            String id=e.note.id;
            EditText body=(EditText)find(e.page,"Note text");
            body.setText("A\nB\nC");
            tap(e,"Make checklist");
            e.toggleRow(0);e.toggleRow(2);
            for(int i=0;i<70;i++){
                body.getText().insert(0,"Item "+i+"\n");
                if(i%3==0)e.toggleRow(0);
                if(i%5==0){tap(e,"Undo");tap(e,"Redo");}
                if(i%8==0){tap(e,"Switch to text");tap(e,"Make checklist");}
            }
            idle(500);
            assertEquals(e.note.body,e.db.load(id).body);
            assertEquals(e.note.checks,e.db.load(id).checks);
            assertFalse(e.isFinishing());
            e.db.bin(id,true);e.db.erase(id);
        }
    }
}
