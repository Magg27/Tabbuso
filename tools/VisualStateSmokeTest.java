import au.magg.tabbuso.TabVisualState;
import java.util.List;

public final class VisualStateSmokeTest {
    private record Row(TabVisualState.Text name, int ping, String skin, int score, int color) {}
    private record Frame(List<Row> rows, int columns, float scale, TabVisualState.Text header) {
        Frame { rows = List.copyOf(rows); }
    }
    private static TabVisualState.Text text(String value, String style) {
        var b = new TabVisualState.TextBuilder();
        value.codePoints().forEach(cp -> b.append(cp, style));
        return b.finish();
    }
    private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
    public static void main(String[] args) {
        var t = new TabVisualState();
        var a = new Row(text("Player😀", "white"), 50, "skin1", 0, -1);
        var b = new Row(text("Other", "red"), 100, "skin2", 1, -1);
        var f = new Frame(List.of(a,b), 2, 1.3f, text("Header", "white"));
        check(t.changed(f, false));
        for (int i=0;i<1000;i++) check(!t.changed(new Frame(List.of(new Row(text("Player😀", "white"),50,"skin1",0,-1),b),2,1.3f,text("Header","white")),false));
        for (var changed : List.of(
                new Frame(List.of(new Row(text("Player😀", "red"),50,"skin1",0,-1),b),2,1.3f,f.header()),
                new Frame(List.of(new Row(text("Player😀", "white"),51,"skin1",0,-1),b),2,1.3f,f.header()),
                new Frame(List.of(new Row(a.name(),50,"skin3",0,-1),b),2,1.3f,f.header()),
                new Frame(List.of(new Row(a.name(),50,"skin1",1,-1),b),2,1.3f,f.header()),
                new Frame(List.of(new Row(a.name(),50,"skin1",0,0),b),2,1.3f,f.header()),
                new Frame(List.of(b,a),2,1.3f,f.header()), new Frame(List.of(a),1,1.3f,f.header()),
                new Frame(List.of(a,b),1,1.3f,f.header()), new Frame(List.of(a,b),2,1f,f.header()),
                new Frame(List.of(a,b),2,1.3f,text("Other header","white")))) {
            check(t.changed(changed,false)); check(!t.changed(changed,false)); check(t.changed(f,false));
        }
        check(t.changed(f,true)); check(!t.changed(f,false)); t.clear(); check(t.changed(f,false));
        var x = new TabVisualState.TextBuilder(); x.append('a', "red"); x.append('b', "blue");
        var y = new TabVisualState.TextBuilder(); y.append('a', "blue"); y.append('b', "red");
        check(!x.finish().equals(y.finish()));
        System.out.println("Visual state: 1000 unchanged refreshes, visual mutations, forced refresh and reset passed");
    }
}
