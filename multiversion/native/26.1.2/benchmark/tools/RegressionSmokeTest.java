import au.magg.tabbench.RegressionCases;
import au.magg.tabbench.RegressionMath;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public final class RegressionSmokeTest {
    public static void main(String[] args) {
        var cases=RegressionCases.cases();
        var names=new HashSet<String>(); var changes=new HashMap<String,HashSet<String>>();
        for(var c:cases) {
            if(!names.add(c.name()))throw new AssertionError("duplicate case");
            if(c.restore())continue;
            if(!c.values().keySet().equals(RegressionCases.BASE.keySet()) || c.population()<1 || c.population()>1200)throw new AssertionError(c);
            c.values().forEach((k,v)->changes.computeIfAbsent(k,x->new HashSet<>()).add(v));
        }
        if(changes.size()!=12 || changes.values().stream().anyMatch(s->s.size()<2) || !cases.getLast().restore())throw new AssertionError(changes);
        var p=new HashMap<>(RegressionCases.BASE);p.put("layoutMode","ROWS");
        var good=new RegressionMath.Geometry(372,10,38,800,390,960,512,.8f,160,5,2);
        if(!RegressionMath.check(p,372,good).isEmpty())throw new AssertionError(RegressionMath.check(p,372,good));
        var bad=new RegressionMath.Geometry(371,10,38,800,390,960,512,.8f,0,5,2);
        if(RegressionMath.check(p,372,bad).size()<2)throw new AssertionError("missed incorrect count/origin");
        p.put("autoFit","false");p.put("tabGuiScale","8");
        var clipped=new RegressionMath.Geometry(372,10,38,800,390,960,512,4,-1120,5,2);
        if(!RegressionMath.check(p,372,clipped).isEmpty())throw new AssertionError("intentional clip flagged");
        System.out.println("Regression matrix: "+cases.size()+" cases, "+changes.size()+" settings, "+(cases.size()*4)+" seconds; geometry positive/negative checks passed");
    }
}
