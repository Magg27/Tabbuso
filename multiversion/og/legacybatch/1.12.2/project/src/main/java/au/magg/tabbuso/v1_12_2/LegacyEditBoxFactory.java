package au.magg.tabbuso.v1_12_2;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.widget.TextFieldWidget;
final class LegacyEditBoxFactory { private LegacyEditBoxFactory() {} static TextFieldWidget create(int id,Font font,int x,int y,int w,int h,String label){return new TextFieldWidget(id,font,x,y,w,h);} }
