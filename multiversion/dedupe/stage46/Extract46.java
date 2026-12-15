import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

public final class Extract46 implements Opcodes {
    static final String CORE="au/magg/tabbuso/core/", PREVIEW=CORE+"TabSamplePreview", ADAPTER=PREVIEW+"$Adapter", SETTINGS=CORE+"TabSettings", RESULT=CORE+"AdaptiveLayout$Result";
    static void need(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    static AbstractInsnNode next(AbstractInsnNode n){do{n=n.getNext();}while(n!=null&&n.getOpcode()<0);return n;}
    static AbstractInsnNode prev(AbstractInsnNode n){do{n=n.getPrevious();}while(n!=null&&n.getOpcode()<0);return n;}
    static AbstractInsnNode back(AbstractInsnNode n,int count){while(count-->0)n=prev(n);return n;}
    static AbstractInsnNode forward(AbstractInsnNode n,int count){while(count-->0)n=next(n);return n;}
    static MethodNode method(ClassNode c,String name){List<MethodNode> m=c.methods.stream().filter(x->x.name.equals(name)).toList();need(m.size()==1,c.name+" "+name);return m.get(0);}
    static List<MethodInsnNode> calls(MethodNode m,String owner,String name){return Arrays.stream(m.instructions.toArray()).filter(n->n instanceof MethodInsnNode x&&x.owner.equals(owner)&&x.name.equals(name)).map(n->(MethodInsnNode)n).toList();}
    static MethodInsnNode one(MethodNode m,String owner,String name){List<MethodInsnNode> x=calls(m,owner,name);need(x.size()==1,"Expected one call: "+owner+"."+name);return x.get(0);}
    static MethodNode add(ClassNode c,String n,String d){need(c.methods.stream().noneMatch(x->x.name.equals(n)&&x.desc.equals(d)),c.name+" duplicate "+n);MethodNode m=new MethodNode(ACC_PUBLIC|ACC_FINAL,n,d,null,null);c.methods.add(m);return m;}
    static FieldInsnNode field(AbstractInsnNode n,int opcode,String desc){need(n instanceof FieldInsnNode f&&f.getOpcode()==opcode&&f.desc.equals(desc),"Expected field "+desc);return (FieldInsnNode)n;}
    static void copyField(MethodVisitor out,FieldInsnNode f){out.visitFieldInsn(f.getOpcode(),f.owner,f.name,f.desc);}
    static void copyCall(MethodVisitor out,MethodInsnNode m){out.visitMethodInsn(m.getOpcode(),m.owner,m.name,m.desc,m.itf);}
    static void finish(MethodVisitor m,int opcode){m.visitInsn(opcode);m.visitMaxs(0,0);m.visitEnd();}
    static void var(AbstractInsnNode n,int opcode,int index){need(n instanceof VarInsnNode v&&v.getOpcode()==opcode&&v.var==index,"Expected local "+opcode+" "+index);}
    static void replace(MethodNode m,AbstractInsnNode start,AbstractInsnNode end,InsnList code){need(start!=null&&end!=null,"Missing range");Set<AbstractInsnNode> removed=Collections.newSetFromMap(new IdentityHashMap<>());for(AbstractInsnNode n=start;n!=end;n=n.getNext()){need(n!=null,"Invalid range");removed.add(n);}for(AbstractInsnNode n:m.instructions){if(removed.contains(n))continue;if(n instanceof JumpInsnNode j)need(!removed.contains(j.label),"External jump into range");if(n instanceof TableSwitchInsnNode t)need(!removed.contains(t.dflt)&&t.labels.stream().noneMatch(removed::contains),"External switch");if(n instanceof LookupSwitchInsnNode t)need(!removed.contains(t.dflt)&&t.labels.stream().noneMatch(removed::contains),"External switch");}for(TryCatchBlockNode t:m.tryCatchBlocks)need(!removed.contains(t.start)&&!removed.contains(t.end)&&!removed.contains(t.handler),"Exception boundary inside range");m.instructions.insertBefore(start,code);for(AbstractInsnNode n:removed)m.instructions.remove(n);m.localVariables=null;m.visibleLocalVariableAnnotations=null;m.invisibleLocalVariableAnnotations=null;}
    static void adapter(ClassNode c,String name,MethodInsnNode call,FieldInsnNode font,String graphics,String d){
        MethodNode b=add(c,name,d);b.visitVarInsn(ALOAD,1);b.visitTypeInsn(CHECKCAST,graphics);if(font!=null){b.visitVarInsn(ALOAD,0);copyField(b,font);}int i=2;Type[] args=Type.getArgumentTypes(d);for(int j=1;j<args.length;j++){Type t=args[j];b.visitVarInsn(t.getOpcode(ILOAD),i);i+=t.getSize();}copyCall(b,call);Type r=Type.getReturnType(call.desc);if(r.getSize()>0)b.visitInsn(r.getSize()==2?POP2:POP);finish(b,RETURN);
    }
    static void screen(ClassNode c){
        MethodNode m=method(c,"sample");Type[] args=Type.getArgumentTypes(m.desc);need(args.length==2&&args[1].getInternalName().equals(SETTINGS),"Sample descriptor");String graphics=args[0].getInternalName();
        MethodInsnNode factor=one(m,SETTINGS,"factor"),origin=one(m,SETTINGS,"originX"),originY=one(m,SETTINGS,"originY");AbstractInsnNode scaleStore=next(factor);var(scaleStore,FSTORE,9);
        FieldInsnNode width=field(back(origin,5),GETFIELD,"I"),height=field(back(originY,5),GETFIELD,"I");AbstractInsnNode originStart=back(origin,7);var(originStart,ALOAD,2);
        AbstractInsnNode branchStart=scaleStore.getNext(),branchEnd=originStart;while(branchEnd.getPrevious()!=null&&branchEnd.getPrevious().getOpcode()<0)branchEnd=branchEnd.getPrevious();
        List<LdcInsnNode> header=new ArrayList<>(),footer=new ArrayList<>();for(AbstractInsnNode n:m.instructions){if(n instanceof LdcInsnNode l){if(l.cst.equals("Sample player list"))header.add(l);if(l.cst.equals("Offline preview"))footer.add(l);}}need(header.size()==2&&footer.size()==2,c.name+" text literals");
        FieldInsnNode font=field(prev(header.get(0)),GETFIELD,((FieldInsnNode)prev(header.get(0))).desc);MethodInsnNode fontWidth=(MethodInsnNode)next(header.get(0));need(fontWidth.desc.equals("(Ljava/lang/String;)I")&&next(footer.get(0)) instanceof MethodInsnNode f&&f.owner.equals(fontWidth.owner)&&f.name.equals(fontWidth.name)&&f.desc.equals(fontWidth.desc),"Font width calls");
        c.interfaces.add(ADAPTER);MethodNode measure=add(c,"tabbusoSampleTextWidth","()I");for(String s:List.of("Sample player list","Offline preview")){measure.visitVarInsn(ALOAD,0);copyField(measure,font);measure.visitLdcInsn(s);copyCall(measure,fontWidth);}measure.visitMethodInsn(INVOKESTATIC,"java/lang/Math","max","(II)I",false);finish(measure,IRETURN);
        MethodNode set=add(c,"tabbusoSampleTextWidth","(I)V");set.visitVarInsn(ALOAD,0);set.visitVarInsn(ILOAD,1);set.visitFieldInsn(PUTFIELD,c.name,"sampleTextWidth","I");finish(set,RETURN);
        InsnList select=new InsnList();select.add(new VarInsnNode(ALOAD,0));select.add(new VarInsnNode(ALOAD,2));select.add(new VarInsnNode(ALOAD,0));select.add(new FieldInsnNode(GETFIELD,c.name,"sampleAdaptive","L"+CORE+"AdaptiveLayout;"));select.add(new VarInsnNode(ALOAD,0));select.add(new FieldInsnNode(GETFIELD,c.name,"sampleTextWidth","I"));for(FieldInsnNode f:List.of(width,height)){select.add(new VarInsnNode(ALOAD,0));select.add(new FieldInsnNode(GETFIELD,f.owner,f.name,f.desc));}select.add(new VarInsnNode(ILOAD,3));select.add(new VarInsnNode(ILOAD,4));select.add(new VarInsnNode(FLOAD,9));select.add(new MethodInsnNode(INVOKESTATIC,PREVIEW,"select","(L"+ADAPTER+";L"+SETTINGS+";L"+CORE+"AdaptiveLayout;IIIIIF)L"+RESULT+";",false));select.add(new VarInsnNode(ASTORE,10));String[] names={"columns","rows","width","height","scale"};for(int i=0;i<5;i++){select.add(new VarInsnNode(ALOAD,10));select.add(new MethodInsnNode(INVOKEVIRTUAL,RESULT,names[i],i==4?"()F":"()I",false));select.add(new VarInsnNode(i==4?FSTORE:ISTORE,5+i));}
        replace(m,branchStart,branchEnd,select);
        for(AbstractInsnNode n=branchEnd;n!=originStart;){AbstractInsnNode following=n.getNext();if(n instanceof FrameNode)m.instructions.remove(n);n=following;}
        List<MethodInsnNode> fills=new ArrayList<>(),centers=new ArrayList<>(),texts=new ArrayList<>();for(AbstractInsnNode n:m.instructions){if(n instanceof MethodInsnNode f&&f.owner.equals(graphics)){if(f.desc.equals("(IIIII)V"))fills.add(f);else if(f.desc.equals("("+font.desc+"Ljava/lang/String;III)V"))centers.add(f);else if(f.desc.startsWith("("+font.desc+"Ljava/lang/String;IIIZ)"))texts.add(f);}}
        need(fills.size()==2&&centers.size()==2&&texts.size()==2,c.name+" draw calls "+fills.size()+"/"+centers.size()+"/"+texts.size());for(List<MethodInsnNode> g:List.of(fills,centers,texts))need(g.get(0).name.equals(g.get(1).name)&&g.get(0).desc.equals(g.get(1).desc),"Different draw calls");
        AbstractInsnNode start=back(fills.get(0),6);var(start,ALOAD,1);AbstractInsnNode end=centers.get(1).getNext();if(centers.get(1).getOpcode()!=INVOKEVIRTUAL)need(false,"Unexpected invocation");
        adapter(c,"tabbusoSampleFill",fills.get(0),null,graphics,"(Ljava/lang/Object;IIIII)V");adapter(c,"tabbusoSampleCenter",centers.get(0),font,graphics,"(Ljava/lang/Object;Ljava/lang/String;III)V");adapter(c,"tabbusoSampleText",texts.get(0),font,graphics,"(Ljava/lang/Object;Ljava/lang/String;IIIZ)V");
        InsnList draw=new InsnList();draw.add(new VarInsnNode(ALOAD,0));draw.add(new VarInsnNode(ALOAD,1));draw.add(new VarInsnNode(ALOAD,2));for(int i=3;i<=8;i++)draw.add(new VarInsnNode(ILOAD,i));draw.add(new MethodInsnNode(INVOKESTATIC,PREVIEW,"draw","(L"+ADAPTER+";Ljava/lang/Object;L"+SETTINGS+";IIIIII)V",false));replace(m,start,end,draw);
        List<MethodNode> obsolete=c.methods.stream().filter(x->x.name.startsWith("lambda$sample$")&&x.desc.equals("(II)L"+CORE+"AdaptiveLayout$Text;")).toList();need(obsolete.size()==1,c.name+" sample lambda "+obsolete.size());c.methods.removeAll(obsolete);
    }
    public static void main(String[] a)throws Exception{
        int count=0;try(ZipFile z=new ZipFile(a[0]);ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(Path.of(a[1])))){
            for(var e:Collections.list(z.entries())){String n=e.getName();byte[] b=z.getInputStream(e).readAllBytes();if(n.endsWith("/TabConfigScreen.class")){ClassNode c=new ClassNode();new ClassReader(b).accept(c,ClassReader.EXPAND_FRAMES);screen(c);ClassWriter w=new ClassWriter(ClassWriter.COMPUTE_MAXS);c.accept(w);b=w.toByteArray();count++;System.out.println(n);}out.putNextEntry(new ZipEntry(n));out.write(b);out.closeEntry();}
        }need(count==26,"Unexpected screen count "+count);System.out.println("SCREENS="+count);
    }
}
