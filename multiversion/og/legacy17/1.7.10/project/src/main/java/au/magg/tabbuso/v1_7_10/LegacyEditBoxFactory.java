package au.magg.tabbuso.v1_7_10;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.widget.TextFieldWidget;
final class LegacyEditBoxFactory { private LegacyEditBoxFactory() {} static TextFieldWidget create(int id,Font font,int x,int y,int w,int h,String label){return new TextFieldWidget(font,x,y,w,h);} }
