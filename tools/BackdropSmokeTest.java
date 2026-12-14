import au.magg.tabbuso.TabBackdrop;
import java.util.ArrayList;
import java.util.List;

public class BackdropSmokeTest {
    record Rect(int x1, int y1, int x2, int y2) {}

    public static void main(String[] args) {
        int cases = 0;
        for (int rows : new int[]{0, 1, 4, 40, 72, 110}) {
            for (int headers : new int[]{0, 1, 6}) {
                for (int footers : new int[]{0, 1, 3}) {
                    for (int extra : new int[]{0, 1, 2, 31, 120}) {
                        int gw = rows == 0 ? 0 : 200;
                        int w = gw + 2 + extra;
                        int gy = headers == 0 ? 0 : headers * 9 + 1;
                        int fy = gy + rows * 9 + (rows == 0 ? 0 : 1);
                        int left = (w - gw) / 2;
                        List<Rect> expected = new ArrayList<>();
                        if (headers > 0) expected.add(new Rect(0, -1, w, headers * 9));
                        if (rows > 0) expected.add(new Rect(left - 1, gy - 1, left + gw + 1, gy + rows * 9));
                        if (footers > 0) expected.add(new Rect(0, fy - 1, w, fy + footers * 9));
                        List<Rect> actual = new ArrayList<>();
                        TabBackdrop.draw(w, gw, gy, rows, fy, headers, footers, 9, (x1,y1,x2,y2,color) -> {
                            if (color != 0x80000000 || x1 >= x2 || y1 >= y2) throw new AssertionError("invalid backdrop");
                            actual.add(new Rect(x1,y1,x2,y2));
                        });
                        for (double scale : new double[]{0.4980237, 0.5, 0.65, 1, 1.3, 2}) {
                            for (double offset : new double[]{0, 0.25, 0.5, 0.75}) {
                                var xs = new java.util.TreeSet<Integer>();
                                var ys = new java.util.TreeSet<Integer>();
                                for (Rect r : expected) {
                                    xs.add(edge(r.x1,scale,offset)); xs.add(edge(r.x2,scale,offset));
                                    ys.add(edge(r.y1,scale,offset)); ys.add(edge(r.y2,scale,offset));
                                }
                                for (Rect r : actual) {
                                    xs.add(edge(r.x1,scale,offset)); xs.add(edge(r.x2,scale,offset));
                                    ys.add(edge(r.y1,scale,offset)); ys.add(edge(r.y2,scale,offset));
                                }
                                for (int x : xs) for (int y : ys) {
                                    int before = covered(expected,x,y,scale,offset);
                                    int after = covered(actual,x,y,scale,offset);
                                    if (before != after || after > 1) throw new AssertionError("backdrop coverage or overlap");
                                }
                                cases++;
                            }
                        }
                    }
                }
            }
        }
        System.out.println("Backdrop geometry: " + cases + " scaled coverage and non-overlap cases passed");
    }

    private static int edge(int v, double scale, double offset) { return (int)Math.ceil(v*scale+offset-0.5); }

    private static int covered(List<Rect> rects, int x, int y, double scale, double offset) {
        int n = 0;
        for (Rect r : rects) if (x >= edge(r.x1,scale,offset) && x < edge(r.x2,scale,offset) && y >= edge(r.y1,scale,offset) && y < edge(r.y2,scale,offset)) n++;
        return n;
    }
}
