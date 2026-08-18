package net.pitan76.littleoldnamedfallback.asm;

import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MappingRegistry {

    public static final Map<String, String> CLASS_MAP = new ConcurrentHashMap<>();
    public static final Map<String, String> FIELD_MAP = new ConcurrentHashMap<>();
    public static final Map<String, String> METHOD_MAP = new ConcurrentHashMap<>();

    public static final Map<String, String> GLOBAL_FIELD_MAP = new ConcurrentHashMap<>();
    public static final Map<String, String> GLOBAL_METHOD_MAP = new ConcurrentHashMap<>();

    public static boolean isServerOnly = false;

    /**
     * クラスのマッピングを追加する
     * @param intermediary 元の難読化クラス名 (例: net.minecraft.class_1297 または net/minecraft/class_1297)
     * @param mojmap 変換後のクラス名 (例: net.minecraft.world.entity.Entity または net/minecraft/world/entity/Entity)
     */
    public static void addClass(String intermediary, String mojmap) {
        CLASS_MAP.put(intermediary.replace('.', '/'), mojmap.replace('.', '/'));
    }

    public static void addClass(String intermediary, Class<?> mojmap) {
        addClass(intermediary, simplifiedDesc(mojmap));
    }

    /**
     * フィールドのマッピングを追加する
     * @param ownerIntermediary フィールドを持つ元のクラス名 (例: net/minecraft/class_2246)
     * @param fieldIntermediary 元のフィールド名 (例: field_10124)
     * @param fieldMojmap 変換後のフィールド名 (例: AIR)
     */
    public static void addField(String ownerIntermediary, String fieldIntermediary, String fieldMojmap) {
        FIELD_MAP.put(ownerIntermediary.replace('.', '/') + "#" + fieldIntermediary, fieldMojmap);
        GLOBAL_FIELD_MAP.put(fieldIntermediary, fieldMojmap);
    }

    /**
     * メソッドのマッピングを追加する（シグネチャを無視して名前にマッチさせる場合）
     * @param ownerIntermediary メソッドを持つ元のクラス名 (例: net/minecraft/class_1297)
     * @param methodIntermediary 元のメソッド名 (例: method_5628)
     * @param methodMojmap 変換後のメソッド名 (例: tick)
     */
    public static void addMethod(String ownerIntermediary, String methodIntermediary, String methodMojmap) {
        METHOD_MAP.put(ownerIntermediary.replace('.', '/') + "#" + methodIntermediary, methodMojmap);
        GLOBAL_METHOD_MAP.put(methodIntermediary, methodMojmap);
    }

    /**
     * メソッドのマッピングを追加する（シグネチャによる完全一致）
     * @param ownerIntermediary メソッドを持つ元のクラス名
     * @param methodIntermediary 元のメソッド名
     * @param desc メソッドのディスクリプタ (例: (Lnet/minecraft/class_1297;)V など)
     * @param methodMojmap 変換後のメソッド名
     */
    public static void addMethodWithDesc(String ownerIntermediary, String methodIntermediary, String desc, String methodMojmap) {
        METHOD_MAP.put(ownerIntermediary.replace('.', '/') + "#" + methodIntermediary + desc, methodMojmap);
        GLOBAL_METHOD_MAP.put(methodIntermediary, methodMojmap);
    }

    /**
     * L...; 形式のクラス名を簡易的に変換
     */
    public static String simplifiedDesc(String name) {
        if (name.startsWith("L") && name.endsWith(";")) {
            return name.substring(1, name.length() - 1);
        }
        return name;
    }

    public static String simplifiedDesc(Class<?> clazz) {
        return simplifiedDesc(clazz.descriptorString());
    }

    static {
        addClass("net/minecraft/resources/ResourceLocation", Identifier.class);
        addClass("net/minecraft/world/level/block/DeadBushBlock", DryVegetationBlock.class);
//        addClass("net/minecraft/world/entity/animal/HappyGhast", HappyGhast.class);



        // Fabric API
//        addClass("net/fabricmc/fabric/api/transfer/v1/item/InventoryStorage", "net/fabricmc/fabric/api/transfer/v1/item/ContainerStorage"); // InventoryStorage

        if (!isServerOnly) {
            try {
//                addClass("net/minecraft/class_310", Minecraft.class); // MinecraftClient
            } catch (Exception _) {
                // クライアントでない場合は次から無視する
                isServerOnly = true;
            }
        }

//        addMethod("net/minecraft/class_5568", "method_5667", "getUUID");

//        addField("net/minecraft/class_3417", "field_14727", "ANVIL_FALL"); // BLOCK_ANVIL_FALL
    }
}
