package lain.mods.skinport.init.rfb;

import com.gtnewhorizons.retrofuturabootstrap.api.ClassNodeHandle;
import com.gtnewhorizons.retrofuturabootstrap.api.ExtensibleClassLoader;
import com.gtnewhorizons.retrofuturabootstrap.api.RfbClassTransformer;
import com.gtnewhorizons.retrofuturabootstrap.api.RfbPlugin;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class SkinPortRfbPlugin implements RfbPlugin
{
    @Override
    public RfbClassTransformer[] makeTransformers()
    {
        return new RfbClassTransformer[] { new ModDiscoveryTransformer() };
    }

    public static File[] selectMods(File[] candidates, boolean client)
    {
        if (!client)
            return candidates;

        List<File> remaining = new ArrayList<>(candidates.length);
        for (File candidate : candidates)
        {
            if (!skipArchive(candidate))
                remaining.add(candidate);
        }
        return remaining.size() == candidates.length ? candidates : remaining.toArray(new File[0]);
    }

    private static boolean skipArchive(File candidate)
    {
        String name = candidate.getName().toLowerCase(Locale.ROOT);
        if (!(name.endsWith(".jar") || name.endsWith(".zip")) || !candidate.isFile())
            return false;

        try (JarFile jar = new JarFile(candidate, false))
        {
            return skipJar(jar, candidate, true);
        }
        catch (IOException unreadable)
        {
            // Leave unreadable archives to Forge's normal discovery and error handling.
            return false;
        }
    }

    public static boolean skipJar(JarFile jar, File candidate, boolean client)
    {
        if (!client || jar.getJarEntry("roadhog360/simpleskinbackport/SimpleSkinBackport.class") == null
                || jar.getJarEntry("mixins.simpleskinbackport.early.json") == null)
            return false;

        LogManager.getLogger("SkinPort").info("Skipping SimpleSkinBackport on the client: {}", candidate.getName());
        return true;
    }

    private static final class ModDiscoveryTransformer implements RfbClassTransformer
    {
        private static final String FILE_LIST_HELPER = "cpw.mods.fml.relauncher.FileListHelper";
        private static final String JAR_UTIL = "com.mitchej123.jarjar.util.JarUtil";
        private static final String SIDE = "cpw/mods/fml/relauncher/Side";
        private static final String PLUGIN = "lain/mods/skinport/init/rfb/SkinPortRfbPlugin";
        private static final String JAR_CANDIDATE = "(Ljava/util/jar/JarFile;Ljava/io/File;"
                + "Lcom/mitchej123/jarjar/fml/common/discovery/ModCandidateV2;ZZZ)"
                + "Lcom/mitchej123/jarjar/fml/common/discovery/ModCandidateV2;";

        @Override
        public String id()
        {
            return "exclude-simpleskinbackport";
        }

        @Override
        public boolean shouldTransformClass(ExtensibleClassLoader loader, Context context, Manifest manifest,
                String className, ClassNodeHandle clazz)
        {
            return clazz.isPresent() && (FILE_LIST_HELPER.equals(className) || JAR_UTIL.equals(className));
        }

        // Older RFB versions also call this entry point.
        @SuppressWarnings("deprecation")
        @Override
        public void transformClass(ExtensibleClassLoader loader, Context context, Manifest manifest,
                String className, ClassNodeHandle clazz)
        {
            for (MethodNode method : clazz.getNode().methods)
            {
                if (JAR_UTIL.equals(className) && method.name.equals("examineJarCandidate") && method.desc.equals(JAR_CANDIDATE))
                {
                    filterJarJarCandidate(method);
                    clazz.computeMaxs();
                }
                if (FILE_LIST_HELPER.equals(className) && method.name.equals("sortFileList")
                        && method.desc.equals("([Ljava/io/File;)[Ljava/io/File;"))
                {
                    filterForgeCandidates(method);
                    clazz.computeMaxs();
                }
            }
        }

        private static void filterJarJarCandidate(MethodNode method)
        {
            // JarJar uses this entry point for both coremods and regular mods, and skips null candidates.
            LabelNode inspect = new LabelNode();
            InsnList filter = new InsnList();
            filter.add(new VarInsnNode(Opcodes.ALOAD, 0));
            filter.add(new VarInsnNode(Opcodes.ALOAD, 1));
            appendClientCheck(filter);
            filter.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PLUGIN, "skipJar", "(Ljava/util/jar/JarFile;Ljava/io/File;Z)Z", false));
            filter.add(new JumpInsnNode(Opcodes.IFEQ, inspect));
            filter.add(new InsnNode(Opcodes.ACONST_NULL));
            filter.add(new InsnNode(Opcodes.ARETURN));
            filter.add(inspect);
            filter.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(filter);
        }

        private static void filterForgeCandidates(MethodNode method)
        {
            // Both unmodified Forge discovery passes consume the sorted list.
            for (AbstractInsnNode instruction : method.instructions.toArray())
            {
                if (instruction.getOpcode() != Opcodes.ARETURN)
                    continue;

                InsnList filter = new InsnList();
                appendClientCheck(filter);
                filter.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PLUGIN, "selectMods", "([Ljava/io/File;Z)[Ljava/io/File;", false));
                method.instructions.insertBefore(instruction, filter);
            }
        }

        private static void appendClientCheck(InsnList instructions)
        {
            instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "cpw/mods/fml/relauncher/FMLLaunchHandler",
                    "side", "()L" + SIDE + ";", false));
            instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, SIDE, "isClient", "()Z", false));
        }
    }
}
