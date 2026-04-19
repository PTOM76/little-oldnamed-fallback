package net.pitan76.littleoldnamedfallback.asm;

import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TargetType;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import org.jetbrains.annotations.NotNull;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.tree.ClassNode;

import java.util.List;
import java.util.Set;

public class LittleOldnamedFallbackTransformer implements ITransformer<ClassNode> {

    private final List<String> targetPackages;

    public LittleOldnamedFallbackTransformer(List<String> targetPackages) {
        this.targetPackages = targetPackages;
    }

    @Override
    public @NotNull ClassNode transform(ClassNode input, ITransformerVotingContext context) {
        if (input.name == null || targetPackages.stream().noneMatch(pkg -> input.name.startsWith(pkg.replace('.', '/')))) {
            return input; // 対象パッケージに含まれないクラスは変換しない
        }

        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        LittleOldnamedFallbackRemapper remapper = new LittleOldnamedFallbackRemapper(loader);

        ClassNode remappedNode = new ClassNode();
        ClassVisitor remapperVisitor = new ClassRemapper(remappedNode, remapper);

        input.accept(remapperVisitor);

        // 変換があった場合のみ、新しいバイトコードを返す
        if (remapper.isChanged) {
            return remappedNode;
        }

        return input;
    }

    @Override
    public @NotNull TransformerVoteResult castVote(ITransformerVotingContext context) {
        return TransformerVoteResult.YES;
    }

    @Override
    public @NotNull Set<Target<ClassNode>> targets() {
        return Set.of(Target.targetClass(".*"));
    }

    @Override
    public @NotNull TargetType<ClassNode> getTargetType() {
        return TargetType.CLASS;
    }
}