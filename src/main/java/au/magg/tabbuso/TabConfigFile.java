package au.magg.tabbuso;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

public final class TabConfigFile {
    private TabConfigFile() {}

    public static Properties values(TabSettings s) {
        var p = new Properties();
        p.setProperty("tabGuiScale", Float.toString(s.tabGuiScale()));
        p.setProperty("maxCount", Integer.toString(s.maxCount()));
        p.setProperty("layoutMode", s.layoutMode().name());
        p.setProperty("maxRows", Integer.toString(s.maxRows()));
        p.setProperty("columns", Integer.toString(s.columns()));
        p.setProperty("adaptiveDivisor", Integer.toString(s.adaptiveDivisor()));
        p.setProperty("customHeader", s.customHeader());
        p.setProperty("customFooter", s.customFooter());
        p.setProperty("autoFit", Boolean.toString(s.autoFit()));
        p.setProperty("horizontal", s.horizontal().name());
        p.setProperty("vertical", s.vertical().name());
        p.setProperty("positionX", Float.toString(s.positionX()));
        p.setProperty("positionY", Float.toString(s.positionY()));
        return p;
    }

    public static void save(Path file, Properties draft) throws IOException {
        var settings = TabSettings.parse(draft);
        var path = file.toAbsolutePath().normalize();
        Files.createDirectories(path.getParent());
        var temporary = Files.createTempFile(path.getParent(), "tabbuso-", ".tmp");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                values(settings).store(writer, null);
            }
            try {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
