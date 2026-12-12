import au.magg.tabbuso.*;
import java.util.Properties;
public final class TabDragSmokeTest {
    public static void main(String[] args) {
        var p=TabConfigFile.values(TabSettings.DEFAULT);
        p.setProperty("positionX","0.75"); p.setProperty("positionY","0.25");
        var s=TabSettings.parse(p);
        if(s.originX(1000,400)!=449 || s.originY(500,100)!=103) throw new AssertionError(s);
        if(Math.abs(TabSettings.dragCoordinate(449,596,2)-0.75)>0.00001) throw new AssertionError();
        if(!TabSettings.parse(TabConfigFile.values(s)).equals(s)) throw new AssertionError();
        p.setProperty("positionX","NaN");
        try { TabSettings.parse(p); throw new AssertionError(); } catch(IllegalArgumentException expected) {}
        System.out.println("Tab drag smoke test passed");
    }
}
