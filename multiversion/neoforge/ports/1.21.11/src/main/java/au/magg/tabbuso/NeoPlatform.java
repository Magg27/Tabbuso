package au.magg.tabbuso;

import java.nio.file.Path;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

public final class NeoPlatform {
    private NeoPlatform() {}
    public static Path getConfigDir() { return FMLPaths.CONFIGDIR.get(); }
    public static Path getGameDir() { return FMLPaths.GAMEDIR.get(); }
    public static boolean isModLoaded(String id) { return ModList.get().isLoaded(id); }
    public static String modVersion(String id) { return ModList.get().getModContainerById(id).orElseThrow(() -> new IllegalStateException("Missing mod " + id)).getModInfo().getVersion().toString(); }
}
