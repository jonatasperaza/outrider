package io.github.jonatasperaza.outrider.neoforge;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Method;
import java.util.Collection;
import net.neoforged.fml.ModList;
import org.slf4j.Logger;

/** Tells whether Chunky is generating. Uses reflection so that Outrider works without it. */
final class ChunkyWatch {
    private static final Logger LOGGER = LogUtils.getLogger();

    private boolean available = ModList.get().isLoaded("chunky");

    boolean isGenerating(Collection<String> dimensions) {
        if (!available) {
            return false;
        }
        try {
            Object chunky = Class.forName("org.popcraft.chunky.ChunkyProvider").getMethod("get").invoke(null);
            Object api = chunky.getClass().getMethod("getApi").invoke(chunky);
            Method isRunning = Class.forName("org.popcraft.chunky.api.ChunkyAPI").getMethod("isRunning", String.class);
            for (String dimension : dimensions) {
                if ((boolean) isRunning.invoke(api, dimension)) {
                    return true;
                }
            }
        } catch (ReflectiveOperationException e) {
            available = false;
            LOGGER.warn("Could not ask Chunky whether it is running. Pause Outrider yourself while it is.", e);
        }
        return false;
    }
}
