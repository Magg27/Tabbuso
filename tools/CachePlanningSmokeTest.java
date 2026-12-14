import au.magg.tabbuso.TabCacheBounds;
import au.magg.tabbuso.TabDirtyPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class CachePlanningSmokeTest {
    private static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    public static void main(String[] args) {
        var crop = TabCacheBounds.choose(1920, 1023, 960, 512, 2, 200, 50, 700, 300, .65f, true);
        check(crop.cropped() && crop.attachmentBytes() < 1920L * 1023 * 8);
        check(crop.x() <= 200 && crop.y() <= 50 && crop.x() + crop.guiWidth() >= 700 && crop.y() + crop.guiHeight() >= 300);
        check(!TabCacheBounds.choose(1920, 1023, 960, 512, 2, -1, 1, 700, 300, .65f, true).cropped());
        check(!TabCacheBounds.choose(1920, 1023, 960, 512, 2, 1, 1, 959, 511, .65f, true).cropped());
        check(!TabCacheBounds.choose(1920, 1023, 960, 512, 2, 200, 50, 700, 300, .65f, false).cropped());
        var random = new Random(27);
        int crops = 0;
        for (int i = 0; i < 10000; i++) {
            int w = 320 + random.nextInt(3520), h = 240 + random.nextInt(1920), s = 1 + random.nextInt(4);
            int gw = (w+s-1)/s, gh = (h+s-1)/s;
            float x = random.nextFloat()*gw*.5f, y = random.nextFloat()*gh*.5f;
            float r = x + random.nextFloat()*(gw-x), b = y + random.nextFloat()*(gh-y);
            var v = TabCacheBounds.choose(w,h,gw,gh,s,x,y,r,b,.1f+random.nextFloat()*4,true);
            check(v.attachmentBytes() <= (long)w*h*8);
            if (v.cropped()) {
                crops++;
                check(v.pixelWidth()==v.guiWidth()*s && v.pixelHeight()==v.guiHeight()*s);
                check(v.x()>=0 && v.y()>=0 && (v.x()+v.guiWidth())*s<=w && (v.y()+v.guiHeight())*s<=h);
                check(v.x()<=x && v.y()<=y && v.x()+v.guiWidth()>=r && v.y()+v.guiHeight()>=b);
            }
        }
        var previous = new ArrayList<Integer>();
        for (int i=0;i<372;i++) previous.add(i);
        var next = new ArrayList<>(previous);
        next.set(51,-1);
        var p = TabDirtyPlan.compare("geometry",previous,"geometry",next,40,false);
        check(!p.full() && p.changed()==1 && p.ranges().equals(List.of(new TabDirtyPlan.Range(51,52))));
        next = new ArrayList<>(previous);
        next.remove(0);
        check(TabDirtyPlan.compare("geometry",previous,"geometry",next,40,false).full());
        next = new ArrayList<>(previous);
        next.removeLast();
        p=TabDirtyPlan.compare("geometry",previous,"geometry",next,40,false);
        check(!p.full() && p.changed()==1 && p.ranges().equals(List.of(new TabDirtyPlan.Range(371,372))));
        check(TabDirtyPlan.compare("geometry",previous,"different",previous,40,false).full());
        check(TabDirtyPlan.compare("geometry",previous,"geometry",previous,40,false).changed()==0);
        for (int i=0;i<5000;i++) {
            int size=1+random.nextInt(800), rows=1+random.nextInt(100);
            var a=new ArrayList<Integer>();
            for(int j=0;j<size;j++) a.add(j);
            var n=new ArrayList<>(a);
            for(int j=0;j<random.nextInt(50);j++) n.set(random.nextInt(size),-1);
            p=TabDirtyPlan.compare(1,a,1,n,rows,false);
            int changed=0;
            for(int j=0;j<size;j++) if(!a.get(j).equals(n.get(j))) changed++;
            check(p.changed()==changed);
            if(!p.full()) {
                int count=0;
                for(var range:p.ranges()) {
                    check(range.first()/rows==(range.end()-1)/rows);
                    for(int j=range.first();j<range.end();j++) { check(!a.get(j).equals(n.get(j))); count++; }
                }
                check(count==changed);
            }
        }
        System.out.println("Cache planning: 10000 crop cases ("+crops+" cropped), 5000 dirty-range cases, fixed cases passed");
    }
}
