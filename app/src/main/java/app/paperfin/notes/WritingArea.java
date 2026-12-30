package app.paperfin.notes;

import android.graphics.*;
import android.os.Bundle;
import android.text.*;
import android.text.style.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.EditText;

/** A single editable field preserves selection, multiline paste and IME composition.
 * Boxes occupy a gutter, so the text itself never gains unwanted bullet characters. */
final class WritingArea extends EditText {
    private final EditorActivity host;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private int target=-1;
    private float downY;
    private final int slop;
    private static final int TOGGLE=0x01020001;

    WritingArea(EditorActivity activity){
        super(activity);
        host=activity;
        slop=ViewConfiguration.get(activity).getScaledTouchSlop();
        paint.setStrokeCap(Paint.Cap.ROUND); paint.setStrokeJoin(Paint.Join.ROUND);
    }
    void updateMode() {
        boolean list=host.note.list;
        setPadding(list?host.dp(36):0,host.dp(5),0,host.dp(30));
        setLineSpacing(host.dp(list?13:7),1.0f);
        setHint(list?"List item":"Start writing…");
        setContentDescription(list?"Checklist items":"Note text");
        decorate();
    }
    private static final class Dimmed extends ForegroundColorSpan {
        Dimmed(int color){super(color);}
    }
    private static final class Crossed extends StrikethroughSpan {}
    void decorate() {
        Editable e=getText();
        for(Dimmed a:e.getSpans(0,e.length(),Dimmed.class)) e.removeSpan(a);
        for(Crossed a:e.getSpans(0,e.length(),Crossed.class)) e.removeSpan(a);
        Note n=host.note;
        if(n.list && !n.checks.isEmpty()){
            int start=0;
            for(int i=0;i<n.checks.length() && start<=n.body.length();i++) {
                int end=n.body.indexOf('\n',start);
                if(end<0) end=n.body.length();
                if(n.checked(i) && end>start && end<=e.length()) {
                    e.setSpan(new Dimmed(host.mute),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    e.setSpan(new Crossed(),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                start=end+1;
            }
        }
        invalidate();
    }
    private int rowAt(float y) {
        Layout l=getLayout();
        if(l==null || length()==0) return -1;
        int local=Math.round(y)+getScrollY()-getTotalPaddingTop();
        if(local<0 || local>=l.getHeight()+host.dp(6)) return -1;
        int line=l.getLineForVertical(local);
        return Note.count(getText(),0,Math.min(l.getLineStart(line),length()),'\n');
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if(host.note.list && host.note.deleted==0) {
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN) {
                target=e.getX()<getPaddingLeft()?rowAt(e.getY()):-1;
                downY=e.getY();
            }
            if(target>=0) {
                if(e.getActionMasked()==MotionEvent.ACTION_UP) {
                    if(Math.abs(downY-e.getY())<=slop && target==rowAt(e.getY())) {
                        host.toggleRow(target);
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
                    }
                    target=-1;
                } else if(e.getActionMasked()==MotionEvent.ACTION_CANCEL) target=-1;
                return true;
            }
        }
        return super.onTouchEvent(e);
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if(host!=null && host.note!=null && host.note.list && host.note.deleted==0)
            info.addAction(new AccessibilityNodeInfo.AccessibilityAction(TOGGLE,"Toggle current list item"));
    }
    @Override public boolean performAccessibilityAction(int action, Bundle args) {
        if(action==TOGGLE && host.note.list && host.note.deleted==0) {
            host.toggleRow(Note.count(getText(),0,Math.max(0,getSelectionStart()),'\n'));return true;
        }
        return super.performAccessibilityAction(action,args);
    }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        Note n=host.note;
        Layout l=getLayout();
        if(!n.list || l==null) return;
        int offset=getTotalPaddingTop();
        Rect area=canvas.getClipBounds();
        int first=l.getLineForVertical(Math.max(0,area.top-offset));
        int last=l.getLineForVertical(Math.max(0,area.bottom-offset));
        int index=Note.count(getText(),0,Math.min(length(),l.getLineStart(first)),'\n');
        for(int line=first;line<=last;line++) {
            int start=l.getLineStart(line);
            if(start>0 && (start>length() || getText().charAt(start-1)!='\n')) continue;
            float y=offset+l.getLineBaseline(line)+(getPaint().ascent()+getPaint().descent())/2;
            float x=host.dp(12), half=host.dp(9.5f);
            boolean done=n.checked(index++);
            paint.setColor(done?host.accent:host.mute);
            paint.setStrokeWidth(host.dp(1.6f)); paint.setStyle(done?Paint.Style.FILL:Paint.Style.STROKE);
            canvas.drawRoundRect(x-half,y-half,x+half,y+half,host.dp(5),host.dp(5),paint);
            if(done) {
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(host.dp(2));paint.setColor(host.onAccent);
                Path check=new Path();check.moveTo(x-half*.5f,y);check.lineTo(x-half*.12f,y+half*.36f);
                check.lineTo(x+half*.55f,y-half*.40f);canvas.drawPath(check,paint);
            }
        }
    }
}
