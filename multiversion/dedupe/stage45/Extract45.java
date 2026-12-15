import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class Extract45 implements Opcodes {
    static final String CORE="au/magg/tabbuso/core/", CONTROL=CORE+"TabConfigController", WIDGETS=CONTROL+"$Widgets", MODE="L"+CORE+"TabSettings$Mode;", PROPS="Ljava/util/Properties;", SLIDER="(Ljava/lang/String;Ljava/lang/String;IIIIIIZ)V", FIELD="(Ljava/lang/String;Ljava/lang/String;IIIII)V", BUTTON="(ILjava/lang/String;IIII"+MODE+")V", LABEL="(Ljava/lang/String;II)V", PANEL="(IIII)V", DISPATCH="Lcom/mojang/brigadier/CommandDispatcher;", LITERAL="(Ljava/lang/String;)Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;";
    static void need(boolean b,String s){if(!b)throw new IllegalStateException(s);}
    static MethodNode method(ClassNode c,String n,String d){return c.methods.stream().filter(m->m.name.equals(n)&&m.desc.equals(d)).findFirst().orElseThrow();}
    static MethodNode add(ClassNode c,String n,String d){need(c.methods.stream().noneMatch(m->m.name.equals(n)),c.name+" duplicate "+n);MethodNode m=new MethodNode(ACC_PUBLIC|ACC_FINAL,n,d,null,null);c.methods.add(m);return m;}
    static void load(MethodVisitor m,String d){m.visitVarInsn(ALOAD,0);int i=1;for(Type t:Type.getArgumentTypes(d)){m.visitVarInsn(t.getOpcode(ILOAD),i);i+=t.getSize();}}
    static void finish(MethodVisitor m){m.visitInsn(RETURN);m.visitMaxs(0,0);m.visitEnd();}
    static void clear(MethodNode m){m.instructions.clear();m.tryCatchBlocks.clear();m.localVariables=null;m.visibleLocalVariableAnnotations=null;m.invisibleLocalVariableAnnotations=null;}
    static void bridge(ClassNode c,String original,String alias,String d){MethodNode old=method(c,original,d);MethodNode m=add(c,alias,d);load(m,d);m.visitMethodInsn((old.access&ACC_PRIVATE)!=0?INVOKESPECIAL:INVOKEVIRTUAL,c.name,original,d,false);finish(m);}
    static void screen(ClassNode c){
        List<MethodNode> inits=c.methods.stream().filter(m->m.desc.equals("()V")&&List.of("init","method_25426").contains(m.name)).toList();need(inits.size()==1,c.name+" init");MethodNode init=inits.get(0);
        ArrayList<InvokeDynamicInsnNode> actions=new ArrayList<>();ArrayList<MethodInsnNode> buttons=new ArrayList<>();ArrayList<FieldInsnNode> dimensions=new ArrayList<>();
        for(AbstractInsnNode n:init.instructions){
            if(n instanceof InvokeDynamicInsnNode d && d.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory"))actions.add(d);
            if(n instanceof MethodInsnNode m&&m.owner.equals(c.name)&&m.name.equals("button"))buttons.add(m);
            if(n instanceof FieldInsnNode f&&f.getOpcode()==GETFIELD&&f.desc.equals("I")&&!f.name.startsWith("panel"))dimensions.add(f);
        }
        need(actions.size()==6&&buttons.size()==6&&dimensions.size()>=2,c.name+" unexpected init shape");
        FieldInsnNode width=dimensions.get(0),height=dimensions.get(1);need(!width.name.equals(height.name),"dimensions");
        for(int i=0;i<6;i++){InvokeDynamicInsnNode d=actions.get(i);need(d.desc.equals("(L"+c.name+";"+(i==0?MODE:"")+")"+Type.getArgumentTypes(buttons.get(i).desc)[5].getDescriptor()),c.name+" action descriptor "+i);need(buttons.get(i).desc.equals(buttons.get(0).desc),"button mismatch");}
        c.interfaces.add(WIDGETS);bridge(c,"slider","tabbusoSlider",SLIDER);bridge(c,"field","tabbusoField",FIELD);
        MethodNode label=add(c,"tabbusoLabel",LABEL);label.visitVarInsn(ALOAD,0);label.visitFieldInsn(GETFIELD,c.name,"labels","Ljava/util/ArrayList;");label.visitTypeInsn(NEW,c.name+"$Label");label.visitInsn(DUP);label.visitVarInsn(ALOAD,1);label.visitVarInsn(ILOAD,2);label.visitVarInsn(ILOAD,3);label.visitMethodInsn(INVOKESPECIAL,c.name+"$Label","<init>",LABEL,false);label.visitMethodInsn(INVOKEVIRTUAL,"java/util/ArrayList","add","(Ljava/lang/Object;)Z",false);label.visitInsn(POP);finish(label);
        MethodNode panel=add(c,"tabbusoPanel",PANEL);String[] fields={"panelX","panelY","panelW","panelH"};for(int i=0;i<4;i++){panel.visitVarInsn(ALOAD,0);panel.visitVarInsn(ILOAD,i+1);panel.visitFieldInsn(PUTFIELD,c.name,fields[i],"I");}finish(panel);
        MethodNode button=add(c,"tabbusoButton",BUTTON);Label[] cases=new Label[6];Arrays.setAll(cases,i->new Label());Label bad=new Label();button.visitVarInsn(ILOAD,1);button.visitTableSwitchInsn(0,5,bad,cases);
        for(int i=0;i<6;i++){button.visitLabel(cases[i]);button.visitFrame(F_SAME,0,null,0,null);button.visitVarInsn(ALOAD,0);button.visitVarInsn(ALOAD,2);for(int j=3;j<=6;j++)button.visitVarInsn(ILOAD,j);button.visitVarInsn(ALOAD,0);if(i==0)button.visitVarInsn(ALOAD,7);InvokeDynamicInsnNode d=actions.get(i);button.visitInvokeDynamicInsn(d.name,d.desc,d.bsm,d.bsmArgs);MethodInsnNode b=buttons.get(i);button.visitMethodInsn(b.getOpcode(),b.owner,b.name,b.desc,b.itf);button.visitInsn(POP);button.visitInsn(RETURN);}
        button.visitLabel(bad);button.visitFrame(F_SAME,0,null,0,null);button.visitTypeInsn(NEW,"java/lang/IllegalArgumentException");button.visitInsn(DUP);button.visitMethodInsn(INVOKESPECIAL,"java/lang/IllegalArgumentException","<init>","()V",false);button.visitInsn(ATHROW);button.visitMaxs(0,0);button.visitEnd();
        clear(init);init.visitVarInsn(ALOAD,0);init.visitInsn(ICONST_0);init.visitFieldInsn(PUTFIELD,c.name,"dragging","Z");init.visitVarInsn(ALOAD,0);init.visitFieldInsn(GETFIELD,c.name,"labels","Ljava/util/ArrayList;");init.visitMethodInsn(INVOKEVIRTUAL,"java/util/ArrayList","clear","()V",false);init.visitVarInsn(ALOAD,0);init.visitVarInsn(ALOAD,0);init.visitFieldInsn(GETFIELD,width.owner,width.name,"I");init.visitVarInsn(ALOAD,0);init.visitFieldInsn(GETFIELD,height.owner,height.name,"I");init.visitVarInsn(ALOAD,0);init.visitFieldInsn(GETFIELD,c.name,"draft",PROPS);init.visitMethodInsn(INVOKESTATIC,CONTROL,"init","(L"+WIDGETS+";II"+PROPS+")V",false);finish(init);
    }
    static void commands(ClassNode c){
        MethodNode m=method(c,"register","("+DISPATCH+")V");method(c,"literal",LITERAL);long calls=Arrays.stream(m.instructions.toArray()).filter(n->n instanceof MethodInsnNode x&&x.owner.equals(c.name)&&x.name.equals("literal")&&x.desc.equals(LITERAL)).count();need(calls==2,c.name+" register shape");
        clear(m);m.visitVarInsn(ALOAD,0);m.visitInvokeDynamicInsn("apply","()Ljava/util/function/Function;",new Handle(H_INVOKESTATIC,"java/lang/invoke/LambdaMetafactory","metafactory","(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;",false),Type.getMethodType("(Ljava/lang/Object;)Ljava/lang/Object;"),new Handle(H_INVOKESTATIC,c.name,"literal",LITERAL,false),Type.getMethodType(LITERAL));m.visitMethodInsn(INVOKESTATIC,CORE+"TabCommandRegistration","register","("+DISPATCH+"Ljava/util/function/Function;)V",false);finish(m);
    }
    public static void main(String[] a)throws Exception{
        int screens=0,commands=0;try(ZipFile z=new ZipFile(a[0]);ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(Path.of(a[1])))){
            for(var e:Collections.list(z.entries())){String n=e.getName();byte[] b=z.getInputStream(e).readAllBytes();if(n.endsWith("/TabConfigScreen.class")||n.endsWith("/TabClientCommands.class")){
                ClassNode c=new ClassNode();new ClassReader(b).accept(c,0);if(n.endsWith("/TabConfigScreen.class")){screen(c);screens++;}else if(!c.name.endsWith("/v26_4/TabClientCommands")){commands(c);commands++;}ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS);c.accept(w);b=w.toByteArray();System.out.println(n);
            }ZipEntry entry=new ZipEntry(n);out.putNextEntry(entry);out.write(b);out.closeEntry();}
        }need(screens==26&&commands==25,"unexpected class count "+screens+" "+commands);System.out.println("SCREENS="+screens+" COMMANDS="+commands);
    }
}
