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

    public TabConfigScreen(Screen parent) {
        super(Text.literal("Tabbuso Settings"));
        this.parent = parent;
        draft = TabConfigFile.values(new TabSettings.Store(path).current(System.nanoTime()));
    }

    private void field(String key, String label, int x, int y, int w, int h, int labelWidth, int length) {
        labels.add(new Label(textRenderer.trimToWidth(label, labelWidth - 4), x, y + (h - 9) / 2));
        var field = new TextFieldWidget(textRenderer, x + labelWidth, y, w - labelWidth, h, Text.literal(label));
        field.setMaxLength(length);
        field.setText(draft.getProperty(key));
        field.setChangedListener(value -> { draft.setProperty(key, value); error = ""; });
        addDrawableChild(field);
    }

    private void button(String label, int x, int y, int w, int h, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), action).dimensions(x, y, w, h).build());
    }

    private String modeLabel() { return "Layout: " + draft.getProperty("layoutMode"); }
    private String fitLabel() { return "Auto fit: " + (Boolean.parseBoolean(draft.getProperty("autoFit")) ? "ON" : "OFF"); }

    @Override
    protected void init() {
        labels.clear();
        int w = Math.min(550, width - 16);
        int x = (width - w) / 2;
        int left = (w - 10) * 2 / 3;
        int right = x + left + 10;
        int rightWidth = w - left - 10;
        int labelWidth = Math.min(104, left / 2);
        int step = Math.max(12, Math.min(27, (height - 58) / 7));
        int h = Math.min(20, step - 2);
        int y = 28;
        field("tabGuiScale", "GUI scale", x, y, left, h, labelWidth, 12);
        field("maxCount", "Max players", x, y + step, left, h, labelWidth, 5);
        field("maxRows", "Max rows", x, y + step * 2, left, h, labelWidth, 4);
        field("columns", "Columns", x, y + step * 3, left, h, labelWidth, 3);
        field("adaptiveDivisor", "Adaptive divisor", x, y + step * 4, left, h, labelWidth, 3);
        field("customHeader", "Header", x, y + step * 5, left, h, labelWidth, 32767);
        field("customFooter", "Footer", x, y + step * 6, left, h, labelWidth, 32767);
        button(modeLabel(), right, y, rightWidth, h, b -> {
            var modes = TabSettings.Mode.values();
            var current = TabSettings.Mode.valueOf(draft.getProperty("layoutMode"));
            draft.setProperty("layoutMode", modes[(current.ordinal() + 1) % modes.length].name());
            b.setMessage(Text.literal(modeLabel()));
            error = "";
        });
        button(fitLabel(), right, y + step, rightWidth, h, b -> {
            draft.setProperty("autoFit", Boolean.toString(!Boolean.parseBoolean(draft.getProperty("autoFit"))));
            b.setMessage(Text.literal(fitLabel()));
            error = "";
        });
        button("Reset", right, y + step * 4, rightWidth, h, b -> {
            draft = TabConfigFile.values(TabSettings.DEFAULT);
            error = "";
            clearChildren();
            init();
        });
        button("Cancel", right, y + step * 5, rightWidth, h, b -> close());
        button("Save", right, y + step * 6, rightWidth, h, b -> save());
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
        String hint = error.isEmpty() ? "Scale/players: 0 = default/all. Header/footer: blank = server, null = hide." : error;
        context.drawCenteredTextWithShadow(textRenderer, textRenderer.trimToWidth(hint, Math.max(1, width - 12)), width / 2, height - 18, error.isEmpty() ? 0xffbbbbbb : 0xffff7777);
        super.render(context, mouseX, mouseY, delta);
    }
}
