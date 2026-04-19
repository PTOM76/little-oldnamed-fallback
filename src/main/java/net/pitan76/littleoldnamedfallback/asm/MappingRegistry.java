package net.pitan76.littleoldnamedfallback.asm;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.nbt.*;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.StatType;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.AgeableWaterCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.SpectralArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrowableItemProjectile;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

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
