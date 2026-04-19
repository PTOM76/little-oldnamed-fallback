package net.pitan76.littleoldnamedfallback;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.moddiscovery.ModInfo;
import net.neoforged.neoforgespi.locating.IModFile;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

public class Config {
    private static final File configDir = new File(FMLLoader.getCurrent().getGameDir().toFile(), "config");
    private static final File oldFile = new File(configDir, "littleobffallback.json");
    private static final File file = new File(configDir, "littleoldnamedfallback.json");

    private static Map<String, Object> map = new HashMap<>();

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public static void init() {
        if (oldFile.exists()) {
            if (oldFile.renameTo(file)) {
                System.out.println("[LittleOldnamedFallback] Renamed old config file to new one.");
            } else {
                System.out.println("[LittleOldnamedFallback] Failed to rename old config file. Please check your config directory.");
            }
        }

        if (!file.exists()) {
            // Default values
            map.put("enabled", true);
            map.put("targetPackages", createTargetPackages());
            map.put("modsHash", calcModsHash()); // modが追加されたときとかの対応のため
            save();
            return;
        }
        load();

        String currentHash = calcModsHash();
        String savedHash = (String) map.get("modsHash");

        if (!Objects.equals(currentHash, savedHash)) {
            List<String> current = getStringList("targetPackages");
            List<String> auto = createTargetPackages();

            Set<String> merged = new LinkedHashSet<>(current);
            merged.addAll(auto);

            map.put("targetPackages", new ArrayList<>(merged));
            map.put("modsHash", currentHash);

            save();
        }
    }

    public static boolean isEnabled() {
        return getBoolean("enabled");
    }

    private static String calcModsHash() {
        List<String> mods = FMLLoader.getCurrent().getLoadingModList().getMods().stream()
                .map(mod ->
                        mod.getModId() + ":"
                                + mod.getVersion().getQualifier())
                .sorted().toList();

        String state = String.join(",", mods);
        return Integer.toHexString(state.hashCode());
    }

    public static List<String> createTargetPackages() {
        List<String> targetPackages = new ArrayList<>();

        List<ModInfo> targetMods = FMLLoader.getCurrent().getLoadingModList().getMods().stream()
                .filter(mod -> mod.getDependencies().stream().anyMatch(
                        depend -> depend.getModId().equals("mcpitanlib"))).toList();

        targetMods.forEach(container -> System.out.println("[LittleOldnamedFallback] Detected mod: " + container.getModId()));

        for (ModInfo mod : targetMods) {
            IModFile modFile = mod.getOwningFile().getFile();
            String basePackage = extractBasePackage(modFile);
            if (basePackage != null) {
//                System.out.println("[LittleOldnamedFallback] Detected root package for " + mod.getModId() + ": " + basePackage);
                targetPackages.add(basePackage);
            }
        }
        return targetPackages;
    }

    private static String extractBasePackage(IModFile modFile) {

        try {
            Set<String> commonExclusions = Set.of("java", "net/minecraft", "com/google", "org/apache", "org/spongepowered");

            Path root = modFile.getFilePath();

            try (Stream<Path> stream = Files.walk(root, 2)) {
                return stream
                        .filter(p -> p.toString().endsWith(".class"))
                        .map(p -> root.relativize(p).toString().replace("\\", "/"))
                        .filter(s -> !s.startsWith("META-INF/"))
                        .filter(s -> commonExclusions.stream().noneMatch(s::startsWith))
                        .map(s -> s.contains("/") ? s.substring(0, s.indexOf('/') + 1) : null)
                        .filter(Objects::nonNull)
                        .findFirst()
                        .orElse(null);
            }
        } catch (Exception e) {
            return null;
        }
    }

    public static List<String> getTargetPackages() {
        if (!isEnabled()) return Collections.emptyList();
        return getStringList("targetPackages");
    }

    public static void load() {
        // Load littleoldnamedfallback.json
        if (!file.exists()) return;

        try (var reader = new FileReader(file)) {
            map = gson.fromJson(reader, new TypeToken<Map<String, Object>>(){}.getType());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        // Save littleoldnamedfallback.json
        try {
            String json = gson.toJson(map);
            if (configDir.exists() || configDir.mkdirs())
                file.createNewFile();

            try (var writer = new FileWriter(file)) {
                writer.write(json);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static boolean getBoolean(String key) {
        if (!map.containsKey(key)) return true;
        Object v = map.get(key);
        return v instanceof Boolean b ? b : true;
    }

    public static List<String> getStringList(String key) {
        Object v = map.get(key);
        if (v instanceof List<?> list) {
            return list.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        return Collections.emptyList();
    }
}
