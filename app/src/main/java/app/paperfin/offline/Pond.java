package app.paperfin.offline;

import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;

/** Decorative only. The folded fish is also the launcher icon. */
final class Pond extends View {
    private final Drawable fish;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean day;
    private final int starColor;
    Pond(PaperActivity context) {
        super(context); day=context.light; starColor=context.mark;
        fish=context.getDrawable(PaperActivity.ACCENTS[context.selectedAccent].fish).mutate();
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private void star(Canvas c,float x,float y,float s,int color) {
        Path a=new Path(); a.moveTo(x,y-s);
        a.quadTo(x+.14f*s,y-.12f*s,x+.8f*s,y);
        a.quadTo(x+.14f*s,y+.12f*s,x,y+s);
        a.quadTo(x-.14f*s,y+.12f*s,x-.8f*s,y);
        a.quadTo(x-.14f*s,y-.12f*s,x,y-s);
        p.setStyle(Paint.Style.FILL); p.setColor(color);
        c.drawPath(a,p);
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
        super.onSizeChanged(w,h,oldW,oldH);
        // Use a private vector at the actual pixel dimensions. A small cached
        // drawable on a rotated, enlarged canvas lost detail on dense displays.
        float scale=Math.min(w/256f,h/172f);
        int width=Math.round(132*scale), height=Math.round(width*89f/101f);
        int left=(w-width)/2, top=Math.round(h*.5f-12*scale-height*.5f);
        fish.setBounds(left,top,left+width,top+height);
    }
    @Override protected void onDraw(Canvas c) {
        c.save();
        float scale=Math.min(getWidth()/256f,getHeight()/172f);
        c.translate((getWidth()-256*scale)/2,(getHeight()-172*scale)/2); c.scale(scale,scale);
        p.setStyle(Paint.Style.FILL);
        p.setColor(day?0xFFF0EBE2:0xFF1B2124);
        c.drawCircle(128,84,75,p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.2f);
        p.setColor(day?0xFFE0D4C3:0xFF384649);
        c.drawArc(23,117,235,155,-22,222,false,p);
        c.drawArc(49,122,207,148,124,235,false,p);
        c.drawArc(72,126,184,143,-14,210,false,p);
        p.setStrokeWidth(1.55f);
        p.setColor(day?0xFF78A6A5:0xFF7FB8BD);
        c.drawCircle(204,58,4.6f,p); c.drawCircle(214,36,7.5f,p); c.drawCircle(193,18,2.5f,p);
        p.setColor(day?0xFF97B5B3:0xFF668A90);
        c.drawCircle(50,89,3.2f,p);
        star(c,41,53,7,starColor);
        star(c,62,20,4,day?0xFF5E938F:0xFF95C2BD);
        star(c,211,98,6,starColor);
        p.setStyle(Paint.Style.FILL);
        p.setColor(day?0x230D1A1C:0x6605090A);
        c.drawOval(93,131,164,138,p);
        c.restore();
        // No resampling or fractional translation for the fish itself.
        fish.draw(c);
    }
}
