package net.pitan76.littleoldnamedfallback.asm;

import net.neoforged.neoforgespi.transformation.ClassProcessor;
import net.neoforged.neoforgespi.transformation.ClassProcessorIds;
import net.neoforged.neoforgespi.transformation.ProcessorName;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.tree.ClassNode;

import java.util.List;
import java.util.Set;

/**
 * FMLのClassProcessorとして古い名前のフォールバック変換を行う。
 *
 * modlauncherのITransformationServiceと違い、mods/に置かれたmodのjarからでも
 * ServiceLoader経由で読み込まれるため、JVMのagent attachを一切必要としない。
 */
public class LittleOldnamedFallbackProcessor implements ClassProcessor {

    public static final ProcessorName NAME = new ProcessorName("littleoldnamedfallback", "fallback");

    private final List<String> targetPackages;

    private BytecodeSource bytecodeSource;

    public LittleOldnamedFallbackProcessor(List<String> targetPackages) {
        // "net.pitan76." のようなパッケージ名を "net/pitan76/" の内部名に揃えておく
        this.targetPackages = targetPackages.stream().map(pkg -> pkg.replace('.', '/')).toList();
    }

    @Override
    public ProcessorName name() {
        return NAME;
    }

    @Override
    public Set<ProcessorName> runsAfter() {
        // Mixin適用後のバイトコードに対して変換をかける (Fabric側のRemappingMixinTransformerと同じ挙動)
        return Set.of(ClassProcessorIds.COMPUTING_FRAMES, ClassProcessorIds.MIXIN);
    }

    @Override
    public OrderingHint orderingHint() {
        return OrderingHint.LATE;
    }

    @Override
    public void link(LinkContext context) {
        // 親クラス・インターフェイスの探索に、変換パイプライン側のバイトコードを使えるようにする
        this.bytecodeSource = className -> {
            try {
                return context.bytecodeProvider().getByteCode(className);
            } catch (Throwable t) {
                return null;
            }
        };
    }

    @Override
    public boolean handlesClass(SelectionContext context) {
        if (context.empty()) return false;

        String internalName = context.type().getInternalName();
        return targetPackages.stream().anyMatch(internalName::startsWith);
    }

    @Override
    public ComputeFlags processClass(TransformationContext context) {
        ClassNode input = context.node();

        try {
            LittleOldnamedFallbackRemapper remapper =
                    new LittleOldnamedFallbackRemapper(getClass().getClassLoader(), bytecodeSource);

            ClassNode remappedNode = new ClassNode();
            ClassVisitor remapperVisitor = new ClassRemapper(remappedNode, remapper);
            input.accept(remapperVisitor);

            // 変換が無かった場合は書き戻さない
            if (!remapper.isChanged) return ComputeFlags.NO_REWRITE;

            copyInto(remappedNode, input);
            context.audit("remapped", input.name);

            return ComputeFlags.COMPUTE_FRAMES;
        } catch (Throwable t) {
            System.err.println("[LittleOldnamedFallback] Failed to transform class: " + input.name);
            t.printStackTrace();
            return ComputeFlags.NO_REWRITE;
        }
    }

    /**
     * ClassNodeは呼び出し元が保持しているインスタンスをそのまま書き換える必要があるため、
     * 変換結果のフィールドを元のノードへ移し替える。
     */
    private static void copyInto(ClassNode from, ClassNode to) {
        to.version = from.version;
        to.access = from.access;
        to.name = from.name;
        to.signature = from.signature;
        to.superName = from.superName;
        to.interfaces = from.interfaces;
        to.sourceFile = from.sourceFile;
        to.sourceDebug = from.sourceDebug;
        to.module = from.module;
        to.outerClass = from.outerClass;
        to.outerMethod = from.outerMethod;
        to.outerMethodDesc = from.outerMethodDesc;
        to.visibleAnnotations = from.visibleAnnotations;
        to.invisibleAnnotations = from.invisibleAnnotations;
        to.visibleTypeAnnotations = from.visibleTypeAnnotations;
        to.invisibleTypeAnnotations = from.invisibleTypeAnnotations;
        to.attrs = from.attrs;
        to.innerClasses = from.innerClasses;
        to.nestHostClass = from.nestHostClass;
        to.nestMembers = from.nestMembers;
        to.permittedSubclasses = from.permittedSubclasses;
        to.recordComponents = from.recordComponents;
        to.fields = from.fields;
        to.methods = from.methods;
    }

    /**
     * クラス階層を調べるためのバイトコード取得元。
     */
    @FunctionalInterface
    public interface BytecodeSource {
        /**
         * @param className ドット区切りのクラス名
         * @return バイトコード。取得できない場合はnull
         */
        byte[] get(String className);
    }
}
