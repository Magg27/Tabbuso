package au.magg.tabbuso.mixin.v1_7_10;

import au.magg.tabbuso.v1_7_10.TabRenderer;
import au.magg.tabbuso.v1_7_10.LegacyGraphics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.lwjgl.opengl.GL11;

@Mixin(Gui.class)
public abstract class PlayerListProfileMixin {
    @Unique private TabRenderer tabbuso$renderer;
    @Unique private ClientPacketListener tabbuso$connection;
    @Unique private Object tabbuso$world;
    @Unique private boolean tabbuso$replacement=Boolean.parseBoolean(System.getProperty("tabbuso.renderer","true"));

    @Redirect(method="render(FZII)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/KeyMapping;isDown()Z"),require=1)
    private boolean tabbuso$renderList(KeyMapping key) {
        boolean down=key.isDown();
        Minecraft mc=Minecraft.getInstance();
        ClientPacketListener network=mc.getConnection();
        if(network!=tabbuso$connection||mc.level!=tabbuso$world){
            if(tabbuso$renderer!=null)tabbuso$renderer.invalidate();
            tabbuso$connection=network;
            tabbuso$world=mc.level;
        }
        if(!down||network==null||mc.level==null){
            if(tabbuso$renderer!=null)tabbuso$renderer.hidden();
            return down;
        }
        if(!tabbuso$replacement)return true;
        Scoreboard board=mc.level.getScoreboard();
        Objective objective=board.getDisplayObjective(0);
        if(mc.isLocalServer()&&network.field_7911.size()<=1&&objective==null){
            if(tabbuso$renderer!=null)tabbuso$renderer.hidden();
            return true;
        }
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try{
            if(tabbuso$renderer==null)tabbuso$renderer=new TabRenderer(mc,(g,w,x,y,e)->g.ping(w,x,y,e.field_1680));
            LegacyGraphics graphics=new LegacyGraphics();
            if(!tabbuso$renderer.prepare(graphics,graphics.guiWidth(),board,objective,null,null,null))return true;
            tabbuso$renderer.draw(graphics);
            return false;
        }catch(RuntimeException|LinkageError error){
            tabbuso$replacement=false;
            if(tabbuso$renderer!=null)tabbuso$renderer.invalidate();
            LogManager.getLogger("Tabbuso").error("Legacy HUD renderer failed; returning to vanilla",error);
            return true;
        }finally{GL11.glPopAttrib();}
    }
}
