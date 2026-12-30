package app.paperfin.offline;

import android.text.*;
import android.text.style.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import static app.paperfin.offline.PaperActivity.*;

final class NoteAdapter extends BaseAdapter {
    final NotesActivity host;
    ArrayList<Note> rows=new ArrayList<>();
    NoteAdapter(NotesActivity owner) { host=owner; }
    public int getCount(){ return rows.size(); }
    public Note getItem(int at){ return rows.get(at); }
    public long getItemId(int at){ return at; }
    public View getView(int at,View reuse,ViewGroup parent) {
        Holder h = reuse==null?new Holder():(Holder)reuse.getTag();
        h.bind(getItem(at)); return h.outer;
    }
    private class Holder {
        final LinearLayout outer=host.column(), card=host.column(), top=host.row(), footer=host.row();
        final TextView title=host.label("",18,host.ink,true), body=host.label("",15,host.sub,false);
        final TextView date=host.label("",12,host.mute,false);
        final ImageButton pin;
        final ImageView type=new ImageView(host);
        Note current;
        Holder() {
            outer.setTag(this);
            outer.setPadding(host.dp(18),host.dp(3),host.dp(18),host.dp(8));
            outer.addView(card,host.size(MATCH,WRAP));
            card.setPadding(host.dp(17),host.dp(11),host.dp(7),host.dp(15));
            title.setMaxLines(2); title.setEllipsize(TextUtils.TruncateAt.END);
            title.setPadding(0,host.dp(5),0,host.dp(5));
            top.addView(title,host.stretch());
            pin=host.button(R.drawable.ic_pin,"Pin",host.mute,()->{
                if(current.deleted>0) host.menu(current);
                else host.togglePin(current);
            });
            host.pad(pin,12,10);
            top.addView(pin,host.size(host.dp(45),host.dp(42)));
            card.addView(top,host.size(MATCH,WRAP));
            body.setMaxLines(3); body.setEllipsize(TextUtils.TruncateAt.END);
            body.setPadding(0,0,host.dp(15),host.dp(10)); body.setLineSpacing(host.dp(3),1);
            card.addView(body,host.size(MATCH,WRAP));
            footer.addView(type,host.size(host.dp(15),host.dp(15)));
            host.gap(footer,6);
            footer.addView(date,host.stretch());
            card.addView(footer,host.size(MATCH,WRAP));
            host.action(card,()->host.open(current));
            card.setOnLongClickListener(v->{host.menu(current);return true;});
        }
        void bind(Note n) {
            current=n;
            boolean bin=n.deleted!=0;
            card.setBackground(host.touch(host.cardColor(n.color),20));
            title.setText(n.list && n.title.trim().isEmpty()?"Checklist":n.heading());
            String desc=bin?"Note options":n.pinned?"Unpin note":"Pin note";
            pin.setImageDrawable(host.glyph(bin?R.drawable.ic_more:n.pinned?R.drawable.ic_pinned:R.drawable.ic_pin,
                n.pinned && !bin?host.mark:host.mute,20));
            pin.setTooltipText(desc); pin.setContentDescription(desc);
            if(n.list) {
                SpannableStringBuilder preview=new SpannableStringBuilder();
                int i=0;
                for(String row:n.body.split("\n",-1)) {
                    if (!row.trim().isEmpty()) {
                        if(preview.length()!=0) preview.append('\n');
                        int start=preview.length();
                        preview.append(n.checked(i)?"✓   ":"□   ").append(row.trim());
                        if(n.checked(i)){
                            preview.setSpan(new StrikethroughSpan(),start+4,preview.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                            preview.setSpan(new ForegroundColorSpan(host.mute),start,preview.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        }
                    }
                    i++;
                }
                body.setText(preview);
            } else {
                String preview=n.body.trim();
                if(n.title.trim().isEmpty()) {
                    int first=preview.indexOf('\n');
                    preview=first<0?"":preview.substring(first+1).trim();
                }
                body.setText(preview);
            }
            body.setVisibility(body.length()>0?View.VISIBLE:View.GONE);
            type.setImageDrawable(host.glyph(bin?R.drawable.ic_trash:n.list?R.drawable.ic_list:R.drawable.ic_notes,host.mute,15));
            date.setText(bin?"Deleted  ·  "+host.when(n.deleted):host.when(n.edited));
        }
    }
}
