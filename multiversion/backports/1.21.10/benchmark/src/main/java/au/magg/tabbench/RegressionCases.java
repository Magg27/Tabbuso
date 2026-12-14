package au.magg.tabbench;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public final class RegressionCases {
    public record Case(String name, int population, Map<String,String> values, boolean serverChange, boolean restore) {
        public Properties properties() {
            Properties p=new Properties();
            p.putAll(values);
            return p;
        }
    }
    public static final long DURATION=2_000_000_000L;
    public static final long SETTLE=1_000_000_000L;
    public static final Map<String,String> BASE=Map.ofEntries(
        Map.entry("tabGuiScale","1.6"),Map.entry("maxCount","0"),Map.entry("layoutMode","ADAPTIVE"),
        Map.entry("maxRows","40"),Map.entry("columns","5"),Map.entry("customHeader",""),Map.entry("customFooter",""),
        Map.entry("autoFit","true"),Map.entry("horizontal","CENTER"),Map.entry("vertical","TOP"),Map.entry("positionX","-1"),Map.entry("positionY","-1"));
    private static Case c(String name,int population,String... pairs) {
        Properties p=new Properties(); p.putAll(BASE);
        for(int i=0;i<pairs.length;i+=2) p.setProperty(pairs[i],pairs[i+1]);
        var map=new java.util.HashMap<String,String>();
        for(String key:p.stringPropertyNames()) map.put(key,p.getProperty(key));
        return new Case(name,population,Map.copyOf(map),false,false);
    }
    public static List<Case> cases() {
        var a=new ArrayList<Case>();
        a.add(c("baseline",372));
        for(String v:List.of("0","0.1","1.7","8")) a.add(c("scale_"+v,372,"tabGuiScale",v));
        for(String v:List.of("1","80","800","0")) a.add(c("limit_"+v,1200,"maxCount",v));
        for(String v:List.of("1","39","40","80","1000")) a.add(c("rows_"+v,372,"layoutMode","ROWS","maxRows",v));
        for(String v:List.of("1","4","5","100")) a.add(c("columns_"+v,372,"layoutMode","COLUMNS","columns",v));
        a.add(c("adaptive_large",1200));
        a.add(c("autofit_off",80,"layoutMode","ROWS","autoFit","false","tabGuiScale","2"));
        a.add(c("autofit_on",80,"layoutMode","ROWS","autoFit","true","tabGuiScale","2"));
        for(String v:List.of("LEFT","CENTER","RIGHT")) a.add(c("horizontal_"+v,372,"horizontal",v));
        for(String v:List.of("TOP","CENTER","BOTTOM")) a.add(c("vertical_"+v,372,"vertical",v));
        for(String v:List.of("0","0.5","1","-1")) a.add(c("drag_x_"+v,372,"positionX",v,"horizontal","RIGHT"));
        for(String v:List.of("0","0.5","1","-1")) a.add(c("drag_y_"+v,372,"positionY",v,"vertical","BOTTOM"));
        for(String key:List.of("customHeader","customFooter")) {
            a.add(c(key+"_short",372,key,"Test text"));
            a.add(c(key+"_long",372,key,"Wide regression text ".repeat(20)+"世界"));
            a.add(c(key+"_multiline",372,key,"First line\nSecond line\n世界"));
            a.add(c(key+"_hidden",372,key,"null"));
            a.add(c(key+"_server",372,key,""));
        }
        a.add(new Case("server_decorations_update",372,BASE,true,false));
        a.add(c("combined",800,"tabGuiScale","2.5","maxCount","600","layoutMode","COLUMNS","columns","7","customHeader","Regression header","customFooter","null","positionX","0.25","positionY","0.75"));
        a.add(new Case("restore_original",372,Map.of(),false,true));
        return List.copyOf(a);
    }
    private RegressionCases() {}
}
