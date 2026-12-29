import java.nio.file.*;
import org.objectweb.asm.*;

/** Rewrites class files as Java 1.2 ones (version 46, no StackMapTable), which the unit's Java needs. The code itself is unchanged. */
public final class OldClass {
    public static void main(String[] args) throws Exception {
        for (String a : args) {
            Path p = Path.of(a);
            ClassWriter w = new ClassWriter(0);
            new ClassReader(Files.readAllBytes(p)).accept(new ClassVisitor(Opcodes.ASM9, w) {
                @Override public void visit(int v, int access, String n, String sig, String sup, String[] i) { super.visit(Opcodes.V1_2, access, n, sig, sup, i); }
            }, ClassReader.SKIP_FRAMES);
            Files.write(p, w.toByteArray());
        }
    }
}
