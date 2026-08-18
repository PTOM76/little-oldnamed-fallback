package net.pitan76.littleoldnamedfallback.asm;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.Remapper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LittleOldnamedFallbackRemapper extends Remapper {

    public boolean isChanged = false;
    private final ClassLoader loader;
    private final LittleOldnamedFallbackProcessor.BytecodeSource bytecodeSource;

    public LittleOldnamedFallbackRemapper(ClassLoader loader) {
        this(loader, null);
    }

    public LittleOldnamedFallbackRemapper(ClassLoader loader, LittleOldnamedFallbackProcessor.BytecodeSource bytecodeSource) {
        super(Opcodes.ASM9);
        this.loader = loader;
        this.bytecodeSource = bytecodeSource;
    }

    /**
     * クラスのバイトコードを取得する。
     * 変換パイプライン側のBytecodeProviderを優先し、取れなければクラスローダーのリソースから読む。
     */
    private ClassReader readClass(String internalName) {
        if (bytecodeSource != null) {
            byte[] bytes = bytecodeSource.get(internalName.replace('/', '.'));
            if (bytes != null) return new ClassReader(bytes);
        }

        ClassLoader targetLoader = (this.loader != null) ? this.loader : ClassLoader.getSystemClassLoader();
        try (InputStream is = targetLoader.getResourceAsStream(internalName + ".class")) {
            if (is == null) return null;
            return new ClassReader(is);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public String map(String internalName) {
        if (internalName == null) return null;
        String mapped = MappingRegistry.CLASS_MAP.get(internalName);
        if (mapped != null) {
            isChanged = true;
            return mapped;
        }
        return super.map(internalName);
    }

    @Override
    public String mapFieldName(String owner, String name, String descriptor) {
//        if (owner != null && name != null) {
//            String key = owner + "#" + name;
//            String mapped = MappingRegistry.FIELD_MAP.get(key);
//            if (mapped != null) {
//                isChanged = true;
//                return mapped;
//            }
//        }
        if (name != null) {
            String globalMapped = MappingRegistry.GLOBAL_FIELD_MAP.get(name);
            if (globalMapped != null) {
                isChanged = true;
                return globalMapped;
            }

            if (owner != null) {
                String key = owner + "#" + name;
                String mapped = MappingRegistry.FIELD_MAP.get(key);
                if (mapped != null) {
                    isChanged = true;
                    return mapped;
                }
            }
        }
        return super.mapFieldName(owner, name, descriptor);
    }

    @Override
    public String mapMethodName(String owner, String name, String descriptor) {
//        if (owner != null && name != null) {
//            // ディスクリプタ付きでの完全一致
//            if (descriptor != null) {
//                String descKey = owner + "#" + name + descriptor;
//                String mappedDesc = MappingRegistry.METHOD_MAP.get(descKey);
//                if (mappedDesc != null) {
//                    isChanged = true;
//                    return mappedDesc;
//                }
//            }
//
//            // メソッド名のみ
//            String key = owner + "#" + name;
//            String mapped = MappingRegistry.METHOD_MAP.get(key);
//            if (mapped != null) {
//                isChanged = true;
//                return mapped;
//            }
//        }
        if (name != null) {
            String globalMapped = MappingRegistry.GLOBAL_METHOD_MAP.get(name);
            if (globalMapped != null) {
                isChanged = true;
                return globalMapped;
            }

            if (owner != null) {
                if (descriptor != null) {
                    String descKey = owner + "#" + name + descriptor;
                    String mappedDesc = MappingRegistry.METHOD_MAP.get(descKey);
                    if (mappedDesc != null) {
                        isChanged = true;
                        return mappedDesc;
                    }
                }

                String key = owner + "#" + name;
                String mapped = MappingRegistry.METHOD_MAP.get(key);
                if (mapped != null) {
                    isChanged = true;
                    return mapped;
                }

                String superClass = getSuperClass(owner);
                if (superClass != null) {
                    String mappedFromSuper = mapMethodName(superClass, name, descriptor);
                    if (mappedFromSuper != null && !mappedFromSuper.equals(name)) {
                        return mappedFromSuper;
                    }
                }

                String[] interfaces = getInterfaces(owner);
                if (interfaces != null) {
                    for (String iface : interfaces) {
                        String mappedFromInterface = mapMethodName(iface, name, descriptor);
                        if (mappedFromInterface != null && !mappedFromInterface.equals(name)) {
                            return mappedFromInterface;
                        }
                    }
                }
            }
        }
        return super.mapMethodName(owner, name, descriptor);
    }

    private final ConcurrentHashMap<String, String> superClassCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String[]> interfaceCache = new ConcurrentHashMap<>();

    private final Map<String, byte[]> classMap = new ConcurrentHashMap<>();

    private String getSuperClass(String className) {
        return superClassCache.computeIfAbsent(className, key -> {
            try {
                ClassReader classReader = readClass(key);
                if (classReader == null) return null;

                SuperClassVisitor visitor = new SuperClassVisitor();
                classReader.accept(visitor, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                return visitor.getSuperClassName();
            } catch (Exception e) {
                return null;
            }
        });
    }

//    private String getSuperClass(String className) {
//        return superClassCache.computeIfAbsent(className, key -> {
//            try {
//                ClassReader classReader = new ClassReader(key);
//                SuperClassVisitor visitor = new SuperClassVisitor();
//                classReader.accept(visitor, 0);
//                return visitor.getSuperClassName();
//            } catch (IOException e) {
//                return null;
//            }
//        });
//    }

    private String[] getInterfaces(String className) {
        return interfaceCache.computeIfAbsent(className, key -> {
            try {
                ClassReader classReader = readClass(key);
                if (classReader == null) return null;

                InterfaceVisitor visitor = new InterfaceVisitor();
                classReader.accept(visitor, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                return visitor.getInterfaces();
            } catch (Exception e) {
                return null;
            }
        });
    }

    // 親クラスを取得するための ClassVisitor
    private static class SuperClassVisitor extends ClassVisitor {
        private String superClassName;

        public SuperClassVisitor() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            this.superClassName = superName;
        }

        public String getSuperClassName() {
            return superClassName;
        }
    }

    // インターフェースを取得するための ClassVisitor
    private static class InterfaceVisitor extends ClassVisitor {
        private final List<String> interfaces = new ArrayList<>();

        public InterfaceVisitor() {
            super(Opcodes.ASM9);
        }

        @Override
        public void visit(int version, int access, String name, String signature, String superName, String[] interfaces) {
            if (interfaces != null) {
                this.interfaces.addAll(Arrays.asList(interfaces));
            }
        }

        public String[] getInterfaces() {
            return interfaces.toArray(new String[0]);
        }
    }
}
