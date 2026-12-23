import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Writes a copy of Ingredient as scripts see it in the game: the KubeJS 2101 mixin hides getItems()
 * and adds stackArray. Args: output dir, which goes first in the classpath of the harness.
 */
public class IngredientMixinPatcher {
    @dev.latvian.mods.rhino.util.RemapPrefixForJS("kjs$")
    public interface IngredientKJS {
        default ItemStack[] kjs$getStackArray() { return ((Ingredient) (Object) this).getItems(); }
    }

    public static void main(String[] args) throws Exception {
        String name = "net/minecraft/world/item/crafting/Ingredient";
        String itf = "IngredientMixinPatcher$IngredientKJS";
        ClassWriter writer = new ClassWriter(0);
        try (InputStream in = IngredientMixinPatcher.class.getResourceAsStream("/" + name + ".class")) {
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9, writer) {
                @Override
                public void visit(int v, int access, String n, String sig, String sup, String[] itfs) {
                    String[] all = java.util.Arrays.copyOf(itfs, itfs.length + 1);
                    all[itfs.length] = itf;
                    super.visit(v, access, n, sig == null ? null : sig + "L" + itf + ";", sup, all);
                }

                @Override
                public MethodVisitor visitMethod(int access, String n, String desc, String sig, String[] ex) {
                    MethodVisitor m = super.visitMethod(access, n, desc, sig, ex);
                    if (n.equals("getItems")) m.visitAnnotation("Ldev/latvian/mods/rhino/util/HideFromJS;", true).visitEnd();
                    return m;
                }
            }, 0);
        }
        Path file = Path.of(args[0]).resolve(name + ".class");
        Files.createDirectories(file.getParent());
        Files.write(file, writer.toByteArray());
    }
}
