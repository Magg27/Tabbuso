import au.magg.tabbuso.TabOpenState;
import au.magg.tabbuso.TabPreparedText;
import au.magg.tabbuso.TabVisualState;
import java.util.Random;
import java.util.HashMap;
import java.util.List;

public class OpeningSmokeTest {
    static void check(boolean value) { if (!value) throw new AssertionError(); }
    static TabVisualState.Text key(String value, String style) { return new TabVisualState.Text(value,List.of(new TabVisualState.Run(0,style))); }
    public static void main(String[] args) {
        var state=new TabOpenState();
        for (int i=0;i<10000;i++) {
            check(state.open()); check(!state.open()); check(state.hide()); check(!state.hide());
        }
        state.open(); state.reset(); check(state.open());
        var random=new Random(123);
        var previous=new HashMap<Integer,TabPreparedText<String>>();
        int reused=0,built=0;
        for(int i=0;i<20000;i++) {
            int id=random.nextInt(400);
            var old=previous.get(id);
            boolean valid=random.nextInt(20)!=0;
            var key=old!=null && random.nextInt(4)!=0 ? old.key() : key("player"+id+"-"+i,"style"+(i%5));
            var next=TabPreparedText.select(old,key,valid,key::value,String::length);
            check(next.key().equals(key) && next.value().equals(key.value()) && next.width()==key.value().length());
            boolean reuse=valid && old!=null && old.key().equals(key);
            check((next==old)==reuse);
            if(reuse) reused++; else built++;
            previous.put(id,next);
        }
        var a=TabPreparedText.select(null,key("same","red"),true,()->"same",String::length);
        check(TabPreparedText.select(a,key("same","blue"),true,()->"same",String::length)!=a);
        System.out.println("Opening lifecycle: 10000 cycles; text reuse: 20000 cases, reused="+reused+" built="+built);
    }
}
