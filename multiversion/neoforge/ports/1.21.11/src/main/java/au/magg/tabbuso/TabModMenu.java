package au.magg.tabbuso;


public final class TabModMenu {
    public java.util.function.Function<net.minecraft.client.gui.screens.Screen,net.minecraft.client.gui.screens.Screen> getModConfigScreenFactory() {
        return TabConfigScreen::new;
    }
}
