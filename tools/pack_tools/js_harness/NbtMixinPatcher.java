import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Writes copies of the Minecraft NBT tags and ItemStack with the interfaces that the mixins of
 * KubeJS 2101 add to them (CompoundTagMixin, CollectionTagMixin, NumericTagMixin, StringTagMixin,
 * ItemStackMixin), so scripts run outside the game see the same objects as in the game.
 * Args: output dir, which goes first in the classpath of the harness.
 */
public class NbtMixinPatcher {
    static final String CX = "dev/latvian/mods/rhino/Context";
    static final String SCOPE = "dev/latvian/mods/rhino/Scriptable";
    static final String TYPE = "dev/latvian/mods/rhino/type/TypeInfo";
    static final String WRAP = "dev/latvian/mods/rhino/util/CustomJavaToJsWrapper";
    static final String EQ = "dev/latvian/mods/rhino/util/SpecialEquality";

    public static void main(String[] args) throws Exception {
        Path out = Path.of(args[0]);
        patch(out, "net/minecraft/nbt/CompoundTag", WRAP, true);
        patch(out, "net/minecraft/nbt/CollectionTag", WRAP, true);
        patch(out, "net/minecraft/nbt/NumericTag", EQ, false);
        patch(out, "net/minecraft/nbt/StringTag", EQ, false);
        patch(out, "net/minecraft/world/item/ItemStack", "ItemDataHarness$StackKJS", null);
    }

    static void patch(Path out, String name, String itf, Boolean wrapper) throws Exception {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        try (InputStream in = NbtMixinPatcher.class.getResourceAsStream("/" + name + ".class")) {
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public void visit(int v, int access, String n, String sig, String sup, String[] itfs) {
                    String[] all = java.util.Arrays.copyOf(itfs, itfs.length + 1);
                    all[itfs.length] = itf;
                    super.visit(v, access, n, sig == null ? null : sig + "L" + itf + ";", sup, all);
                }

                @Override
                public FieldVisitor visitField(int access, String n, String desc, String sig, Object value) {
                    boolean open = name.endsWith("CompoundTag") && n.equals("tags");
                    int flags = open ? Opcodes.ACC_PUBLIC : access;
                    return super.visitField(flags, n, desc, sig, value);
                }

                @Override
                public void visitEnd() {
                    if (wrapper != null) bridge(this, wrapper);
                    super.visitEnd();
                }
            }, 0);
        }
        Path file = out.resolve(name + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, writer.toByteArray());
    }

    static void bridge(ClassVisitor cv, boolean wrapper) {
        String method = wrapper ? "convertJavaToJs" : "specialEquals";
        String args = wrapper ? "L" + CX + ";L" + SCOPE + ";L" + TYPE + ";" : "L" + CX + ";Ljava/lang/Object;Z";
        String ret = wrapper ? "L" + SCOPE + ";" : "Z";
        MethodVisitor mv = cv.visitMethod(Opcodes.ACC_PUBLIC, method, "(" + args + ")" + ret, null, null);
        mv.visitCode();
        mv.visitVarInsn(Opcodes.ALOAD, 0);
        mv.visitVarInsn(Opcodes.ALOAD, 1);
        mv.visitVarInsn(Opcodes.ALOAD, 2);
        String bridgeArgs = wrapper ? "L" + CX + ";L" + SCOPE + ";" : "L" + CX + ";Ljava/lang/Object;";
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, "ItemDataHarness", method, "(Ljava/lang/Object;" + bridgeArgs + ")" + ret, false);
        mv.visitInsn(wrapper ? Opcodes.ARETURN : Opcodes.IRETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
    }
}
