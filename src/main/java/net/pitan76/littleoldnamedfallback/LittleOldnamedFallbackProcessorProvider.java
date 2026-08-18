package net.pitan76.littleoldnamedfallback;

import net.neoforged.neoforgespi.transformation.ClassProcessorProvider;
import net.pitan76.littleoldnamedfallback.asm.LittleOldnamedFallbackProcessor;

import java.util.List;

/**
 * ClassProcessorをFMLへ登録するプロバイダ。
 * META-INF/services/net.neoforged.neoforgespi.transformation.ClassProcessorProvider から読み込まれる。
 */
public class LittleOldnamedFallbackProcessorProvider implements ClassProcessorProvider {

    @Override
    public void createProcessors(Context context, Collector collector) {
        long startTime = System.currentTimeMillis();

        Config.init();
        if (!Config.isEnabled()) return;

        List<String> targetPackages = Config.getTargetPackages();
        if (targetPackages.isEmpty()) {
            System.out.println("[LittleOldnamedFallback] No target packages found. The fallback processor was not registered.");
            return;
        }

        collector.add(new LittleOldnamedFallbackProcessor(targetPackages));

        System.out.println("[LittleOldnamedFallback] Class processor registered. Setup time: "
                + (System.currentTimeMillis() - startTime) + "ms.");
    }
}
