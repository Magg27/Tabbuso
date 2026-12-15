import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.commons.*;

public final class Extract47 implements Opcodes {
    static final String CORE="au/magg/tabbuso/core/", LAYOUT=CORE+"TabRendererLayout", ADAPTER=LAYOUT+"$Adapter", STATE=CORE+"TabRendererState$", SETTINGS=CORE+"TabSettings";
    static final List<String> TYPES=List.of("GridGeometry","VisualRow","VisualFrame");
    static void need(boolean b,String m){if(!b)throw new IllegalStateException(m);}
    static MethodNode method(ClassNode c,String n){var a=c.methods.stream().filter(m->m.name.equals(n)).toList();need(a.size()==1,c.name+" method "+n);return a.get(0);}
    static MethodNode add(ClassNode c,String n,String d){need(c.methods.stream().noneMatch(m->m.name.equals(n)),c.name+" duplicate "+n);var m=new MethodNode(ACC_PUBLIC|ACC_FINAL,n,d,null,null);c.methods.add(m);return m;}
    static void field(MethodVisitor m,ClassNode c,String n,String d){need(c.fields.stream().anyMatch(f->f.name.equals(n)&&f.desc.equals(d)),c.name+" missing field "+n);m.visitVarInsn(ALOAD,0);m.visitFieldInsn(GETFIELD,c.name,n,d);}
    static void set(MethodVisitor m,ClassNode c,String n,String d,int i){need(c.fields.stream().anyMatch(f->f.name.equals(n)&&f.desc.equals(d)),c.name+" missing field "+n);m.visitVarInsn(ALOAD,0);m.visitVarInsn(d.equals("F")?FLOAD:ILOAD,i);m.visitFieldInsn(PUTFIELD,c.name,n,d);}
    static void finish(MethodVisitor m,int op){m.visitInsn(op);m.visitMaxs(0,0);m.visitEnd();}
    static void call(MethodVisitor m,ClassNode c,MethodNode target){m.visitMethodInsn(INVOKESPECIAL,c.name,target.name,target.desc,false);}
    static void layout(ClassNode c){
        MethodNode old=method(c,"updateLayout"),measure=method(c,"measureText"),lines=method(c,"makeLines");
        Type[] a=Type.getArgumentTypes(old.desc);need(a.length==8&&a[0].getInternalName().equals(SETTINGS)&&a[4].equals(a[5])&&a[4].getSort()==Type.OBJECT,c.name+" bad update descriptor");
        String t=a[4].getInternalName(),d=a[4].getDescriptor();
        need(measure.desc.equals("("+d+d+"I)L"+CORE+"AdaptiveLayout$Text;")&&lines.desc.equals("(Ljava/util/ArrayList;"+d+"I)I"),c.name+" unexpected text methods");
        var meaningful=Arrays.stream(old.instructions.toArray()).filter(n->n.getOpcode()>=0).toList();need(meaningful.size()>170&&meaningful.get(0).getOpcode()==ALOAD,c.name+" unexpected layout body");
        var writes=meaningful.stream().filter(n->n instanceof FieldInsnNode f&&f.getOpcode()==PUTFIELD).map(n->((FieldInsnNode)n).name).toList();need(writes.equals(List.of("gridWidth","contentWidth","gridY","footerY","totalHeight","scale","originX","originY")),c.name+" unexpected layout writes "+writes);
        var overrides=meaningful.stream().filter(n->n instanceof MethodInsnNode m&&m.owner.equals(c.name)&&m.name.equals("overrideText")).map(n->(MethodInsnNode)n).toList();need(overrides.size()==2&&overrides.get(0).desc.equals("("+d+"Ljava/lang/String;)"+d)&&overrides.get(1).desc.equals(overrides.get(0).desc),c.name+" override text");
        need(old.tryCatchBlocks.isEmpty(),c.name+" unexpected layout exception handlers");
        c.interfaces.add(ADAPTER);
        var m=add(c,"tabbusoMeasure","(Ljava/lang/Object;Ljava/lang/Object;I)L"+CORE+"AdaptiveLayout$Text;");m.visitVarInsn(ALOAD,0);for(int i=1;i<=2;i++){m.visitVarInsn(ALOAD,i);m.visitTypeInsn(CHECKCAST,t);}m.visitVarInsn(ILOAD,3);call(m,c,measure);finish(m,ARETURN);
        m=add(c,"tabbusoLines","(Ljava/util/ArrayList;Ljava/lang/Object;I)I");m.visitVarInsn(ALOAD,0);m.visitVarInsn(ALOAD,1);m.visitVarInsn(ALOAD,2);m.visitTypeInsn(CHECKCAST,t);m.visitVarInsn(ILOAD,3);call(m,c,lines);finish(m,IRETURN);
        m=add(c,"tabbusoGridWidth","(I)V");set(m,c,"gridWidth","I",1);finish(m,RETURN);
        m=add(c,"tabbusoGeometry","(IIIIFFF)V");String[] names={"contentWidth","gridY","footerY","totalHeight","scale","originX","originY"};for(int i=0;i<names.length;i++)set(m,c,names[i],i<4?"I":"F",i+1);finish(m,RETURN);
        old.instructions.clear();old.localVariables=null;old.visibleLocalVariableAnnotations=null;old.invisibleLocalVariableAnnotations=null;
        old.visitVarInsn(ALOAD,0);old.visitVarInsn(ALOAD,1);old.visitVarInsn(ILOAD,2);old.visitVarInsn(ILOAD,3);old.visitVarInsn(FLOAD,4);
        for(int i=5;i<=6;i++){old.visitVarInsn(ALOAD,i);old.visitVarInsn(ALOAD,1);old.visitMethodInsn(INVOKEVIRTUAL,SETTINGS,i==5?"customHeader":"customFooter","()Ljava/lang/String;",false);old.visitMethodInsn(INVOKESTATIC,c.name,"overrideText",overrides.get(0).desc,false);}
        old.visitVarInsn(ILOAD,7);old.visitVarInsn(LLOAD,8);
        field(old,c,"screenWidth","I");field(old,c,"screenHeight","I");field(old,c,"cellWidth","I");field(old,c,"layout","L"+CORE+"TabLayout;");field(old,c,"adaptive","L"+CORE+"AdaptiveLayout;");field(old,c,"headerLines","Ljava/util/ArrayList;");field(old,c,"footerLines","Ljava/util/ArrayList;");
        old.visitMethodInsn(INVOKESTATIC,LAYOUT,"update","(L"+ADAPTER+";L"+SETTINGS+";IIFLjava/lang/Object;Ljava/lang/Object;ZJIIIL"+CORE+"TabLayout;L"+CORE+"AdaptiveLayout;Ljava/util/ArrayList;Ljava/util/ArrayList;)V",false);finish(old,RETURN);
        var obsolete=c.methods.stream().filter(x->x.name.startsWith("lambda$updateLayout$")).toList();need(obsolete.size()==1,c.name+" missing layout lambda");c.methods.removeAll(obsolete);
    }
    static byte[] transform(byte[] b){
        var c=new ClassNode();new ClassReader(b).accept(c,0);layout(c);
        String owner=c.name,prefix=STATE+(c.version==V1_8?"Legacy":"");Map<String,String> map=new HashMap<>();for(String t:TYPES)map.put(owner+"$"+t,prefix+t);
        c.innerClasses.removeIf(x->map.containsKey(x.name));if(c.nestMembers!=null)c.nestMembers.removeIf(map::containsKey);
        int constructors=0;
        for(var m:c.methods)for(var n:m.instructions){
            if(n instanceof MethodInsnNode x&&x.owner.equals(owner+"$VisualRow")){
                need(x.name.equals("<init>"),"Unexpected external VisualRow member");Type[] args=Type.getArgumentTypes(x.desc);need(args.length==8&&args[0].getSort()==Type.OBJECT&&args[5].getSort()==Type.OBJECT,"VisualRow constructor");args[0]=args[5]=Type.getType(Object.class);x.desc=Type.getMethodDescriptor(Type.VOID_TYPE,args);constructors++;
            }
        }
        need(constructors==1,owner+" constructor count "+constructors);
        var w=new ClassWriter(ClassWriter.COMPUTE_MAXS);c.accept(new ClassRemapper(w,new Remapper(){public String map(String s){return map.getOrDefault(s,s);}}));return w.toByteArray();
    }
    public static void main(String[] a)throws Exception{
        int count=0,removed=0;try(var z=new ZipFile(a[0]);var out=new ZipOutputStream(Files.newOutputStream(Path.of(a[1])))){
            for(var e:Collections.list(z.entries())){String n=e.getName();if(TYPES.stream().anyMatch(t->n.endsWith("/TabRenderer$"+t+".class"))){removed++;continue;}byte[] b=z.getInputStream(e).readAllBytes();if(n.endsWith("/TabRenderer.class")){b=transform(b);count++;System.out.println(n);}out.putNextEntry(new ZipEntry(n));out.write(b);out.closeEntry();}
        }need(count==26&&removed==78,"Unexpected renderer inventory");System.out.println("RENDERERS="+count+" REMOVED="+removed);
    }
}
