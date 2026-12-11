package au.magg.tabbuso;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class TabConfigScreen extends Screen {
    private record Label(String text, int x, int y) {}
    private final Screen parent;
    private final Path path = FabricLoader.getInstance().getConfigDir().resolve("tabbuso.properties");
    private final ArrayList<Label> labels = new ArrayList<>();
    private Properties draft;
    private String error = "";
    private int page;

    public TabConfigScreen(Screen parent) {
        super(Text.literal("Tabbuso Settings"));
        this.parent = parent;
        draft = TabConfigFile.values(new TabSettings.Store(path).current(System.nanoTime()));
    }

    private void field(String key, String label, int x, int y, int w, int length) {
        labels.add(new Label(label, x, y));
        var field = new TextFieldWidget(textRenderer, x, y + 11, w, 20, Text.literal(label));
        field.setMaxLength(length);
        field.setText(draft.getProperty(key));
        field.setChangedListener(value -> { draft.setProperty(key, value); error = ""; });
        addDrawableChild(field);
    }

    private void button(String label, int x, int y, int w, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, 20).build());
    }

    private String modeLabel() { return "Layout: " + draft.getProperty("layoutMode"); }
    private String fitLabel() { return "Auto fit: " + draft.getProperty("autoFit"); }

    @Override
    protected void init() {
        labels.clear();
        int w = Math.min(380, width - 20);
        int x = (width - w) / 2;
        int half = (w - 8) / 2;
        int right = x + half + 8;
        int y = 28;
        if (page == 0) {
            field("tabGuiScale", "GUI scale (0 = game)", x, y, half, 12);
            field("maxCount", "Max players (0 = all)", right, y, half, 5);
            field("maxRows", "Max rows", x, y + 33, half, 4);
            field("columns", "Target columns", right, y + 33, half, 3);
            field("adaptiveDivisor", "Adaptive divisor", x, y + 66, half, 3);
            button(modeLabel(), right, y + 77, half, b -> {
                var modes = TabSettings.Mode.values();
                var current = TabSettings.Mode.valueOf(draft.getProperty("layoutMode"));
                draft.setProperty("layoutMode", modes[(current.ordinal() + 1) % modes.length].name());
                b.setMessage(Text.literal(modeLabel()));
                error = "";
            });
            button(fitLabel(), x, y + 111, half, b -> {
                draft.setProperty("autoFit", Boolean.toString(!Boolean.parseBoolean(draft.getProperty("autoFit"))));
                b.setMessage(Text.literal(fitLabel()));
                error = "";
            });
            button("Header / footer >", right, y + 111, half, b -> switchPage(1));
        } else {
            field("customHeader", "Header (blank = server, null = hide)", x, y, w, 32767);
            field("customFooter", "Footer (blank = server, null = hide)", x, y + 36, w, 32767);
            button("< Layout settings", x, y + 76, w, b -> switchPage(0));
        }
        int bw = (w - 8) / 3;
        int bottom = height - 28;
        button("Save", x, bottom, bw, b -> save());
        button("Cancel", x + bw + 4, bottom, bw, b -> close());
        button("Reset", x + 2 * (bw + 4), bottom, bw, b -> {
            draft = TabConfigFile.values(TabSettings.DEFAULT);
            error = "";
            switchPage(0);
        });
    }

    private void switchPage(int next) {
        page = next;
        clearChildren();
        init();
    }

    private void save() {
        try {
            TabConfigFile.save(path, draft);
            close();
        } catch (Exception e) {
            error = e.getMessage() == null ? "Unable to save settings" : e.getMessage();
        }
    }

    @Override
    public void close() { client.setScreen(parent); }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xe0181818);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xffffffff);
        for (var label : labels) context.drawTextWithShadow(textRenderer, label.text(), label.x(), label.y(), 0xffdddddd);
        if (!error.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(error, Math.max(1, width - 16)), width / 2, height - 42, 0xffff7777);
        }
        super.render(context, mouseX, mouseY, delta);
    }
}
