package net.pitan76.littleoldnamedfallback;

import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformer;
import net.pitan76.littleoldnamedfallback.asm.LittleOldnamedFallbackTransformer;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Set;

public class LittleOldnamedFallbackService implements ITransformationService {
    @Override
    public String name() {
        return "LittleOldnamedFallbackService";
    }

    @Override
    public void initialize(IEnvironment environment) {

    }

    @Override
    public void onLoad(IEnvironment environment, Set<String> allServices) {
        Config.init();
    }

    @Override
    public @NotNull List<? extends ITransformer<?>> transformers() {
        if (!Config.isEnabled()) return Collections.emptyList();
        return List.of(new LittleOldnamedFallbackTransformer(Config.getTargetPackages()));
    }
}