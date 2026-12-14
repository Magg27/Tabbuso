package au.magg.tabbench;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

public final class AutoActivation implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        Path dir=FabricLoader.getInstance().getGameDir();
        Path run=dir.resolve(".tabbench-auto-run");
        if (!Files.exists(run, LinkOption.NOFOLLOW_LINKS)) return;
        Path world=dir.resolve(".tabbench-world-v1");
        try {
            if (!Files.isRegularFile(run, LinkOption.NOFOLLOW_LINKS) || !Files.isRegularFile(world, LinkOption.NOFOLLOW_LINKS) || !Files.readString(run).equals("26.1.1\n") || !Files.readString(world).equals("26.1.1\n")) throw new IllegalStateException("Invalid dedicated benchmark activation marker");
            String version=FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();
            if (!version.equals("26.1.1")) throw new IllegalStateException("Unexpected Minecraft version: "+version);
            System.setProperty("tabbench.auto","true");
            System.setProperty("tabbuso.profile","true");
            System.setProperty("tabbench.regression","true");
            System.setProperty("tabbench.auto.activation","marker");
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read benchmark activation marker",e);
        }
    }
}
