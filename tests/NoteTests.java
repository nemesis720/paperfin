package app.paperfin.offline;

import java.util.Random;

/** Fast, plain-Java test for the text and checklist model. No Android runtime required. */
public final class NoteTests {
    static int assertions;
    static void check(boolean condition,String label){
        if(!condition)throw new AssertionError(label);
        assertions++;
    }
    static void replace(Note n,int start,int length,String inserted){
        String next=n.body.substring(0,start)+inserted+n.body.substring(start+length);
        n.adjustChecks(n.body,start,length,next,inserted.length());
        n.body=next;
        if(n.body.isEmpty())n.checks="";
    }
    public static void main(String[] args){
        Note n=new Note();
        check(n.blank(),"empty note");
        n.title="Weekend";
        n.body="Market\nWater plants\nRead";
        n.list=true;
        n.toggle(1);
        check(n.total()==3 && n.done()==1 && n.checked(1),"toggle");
        check(n.asText().equals("Weekend\n\n[ ] Market\n[x] Water plants\n[ ] Read"),"clipboard list layout");
        replace(n,0,0,"Write\n");
        check(n.checked(2) && !n.checked(1),"insert at start");
        replace(n,6,7,"");
        check(n.checked(1) && n.done()==1,"remove previous line");
        Note copy=new Note(n);
        check(n.sameContent(copy),"copy");
        copy.title="Next week";
        check(!n.sameContent(copy),"edit detection");
        n.title="";n.body="অসমীয়া 🐟\nSecond line";
        check(n.heading().equals("অসমীয়া 🐟"),"Unicode fallback");
        n.list=false;
        check(n.asText().equals(n.body),"plain text");
        n=new Note();n.list=true;
        Random random=new Random(306);
        String[] inputs={"","test","\n","\nLine\n","a\nb","\n\n\n"};
        for(int i=0;i<20000;i++){
            int at=random.nextInt(n.body.length()+1);
            replace(n,at,random.nextInt(n.body.length()-at+1),inputs[random.nextInt(inputs.length)]);
            if(n.total()>0) n.toggle(random.nextInt(n.total()));
            check(n.checks.length()<=n.total() && n.done()<=n.total(),"line index after edit "+i);
        }
        System.out.println(assertions+" model checks passed");
    }
}
