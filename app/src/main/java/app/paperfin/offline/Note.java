package app.paperfin.offline;

import java.util.Locale;
import java.util.UUID;

/** Plain text is kept independent from row check marks. Toggling list mode is lossless. */
final class Note {
    static final int TITLE_LIMIT = 1024, BODY_LIMIT = 250000;
    String id = UUID.randomUUID().toString(), title = "", body = "", checks = "";
    boolean list, pinned;
    int color;
    long created = System.currentTimeMillis(), edited = created, deleted;

    Note() {}
    Note(Note n) {
        id = n.id; created = n.created; edited = n.edited; deleted = n.deleted;
        title = n.title; body = n.body; checks = n.checks; list = n.list;
        pinned = n.pinned; color = n.color;
    }
    boolean blank() { return title.trim().isEmpty() && body.trim().isEmpty(); }
    String heading() {
        String t = title.trim();
        if (!t.isEmpty()) return t.replace('\n', ' ');
        String b = body.trim();
        if (b.isEmpty()) return list ? "Untitled checklist" : "Untitled note";
        int end = b.indexOf('\n');
        return end < 0 ? b : b.substring(0, end);
    }
    String searchKey() { return (title + "\n" + body).toLowerCase(Locale.ROOT); }
    boolean checked(int i) { return i >= 0 && i < checks.length() && checks.charAt(i)=='1'; }
    int total() { return body.isEmpty() ? 0 : 1 + count(body,0,body.length(),'\n'); }
    int done() { return count(checks,0,checks.length(),'1'); }
    static int count(CharSequence s, int start, int end, char c) {
        int result = 0;
        for (int i=start; i<end; i++) if (s.charAt(i)==c) result++;
        return result;
    }
    static String zeros(int n) { return new String(new char[n]).replace('\0','0'); }
    static String trimBits(String bits) {
        int end=bits.length();
        while(end>0 && bits.charAt(end-1)=='0') end--;
        return bits.substring(0,end);
    }
    void toggle(int row) {
        if (row<0 || row>=total()) return;
        StringBuilder b = new StringBuilder(checks);
        if (b.length()<=row) b.append(zeros(row+1-b.length()));
        b.setCharAt(row,checked(row)?'0':'1');
        checks = trimBits(b.toString());
    }
    // Keep check marks on their original lines when inserting or removing line breaks.
    void adjustChecks(CharSequence old, int start, int removed, CharSequence now, int added) {
        if (checks.isEmpty()) return;
        int gone = count(old,start,start+removed,'\n'), fresh = count(now,start,start+added,'\n');
        if (gone == fresh) return;
        int at = count(old,0,start,'\n');
        if (start>0 && old.charAt(start-1)!='\n') at++;
        if (at>=checks.length()) return;
        String end = checks.substring(Math.min(checks.length(), at+gone));
        checks = trimBits(checks.substring(0,at)+zeros(fresh)+end);
    }
    String asText() {
        StringBuilder s = new StringBuilder(title);
        if (!title.isEmpty() && !body.isEmpty()) s.append("\n\n");
        if (!list || body.isEmpty()) return s.append(body).toString();
        int i=0;
        for(String row:body.split("\n",-1)) {
            if(i>0) s.append('\n');
            s.append(checked(i++) ? "[x] " : "[ ] ").append(row);
        }
        return s.toString();
    }
    boolean sameContent(Note n) {
        return n!=null && title.equals(n.title) && body.equals(n.body) && list==n.list &&
            checks.equals(n.checks) && pinned==n.pinned && color==n.color && deleted==n.deleted;
    }
}
