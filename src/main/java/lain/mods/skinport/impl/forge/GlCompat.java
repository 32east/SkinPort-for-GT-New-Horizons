package lain.mods.skinport.impl.forge;

import java.lang.reflect.Method;
import org.lwjgl.opengl.GL11;
import lain.mods.skins.impl.SkinLog;

/** Routes render-state changes through Angelica when it owns the OpenGL state. */
public class GlCompat
{
    private static final class AngelicaState
    {
        final Method enable;
        final Method disable;

        AngelicaState(Class<?> manager) throws NoSuchMethodException
        {
            enable = manager.getMethod("glEnable", int.class);
            disable = manager.getMethod("glDisable", int.class);
        }
    }

    private static final AngelicaState ANGELICA_STATE = findAngelicaState();

    private static AngelicaState findAngelicaState()
    {
        String[] classes = {
                "com.gtnewhorizons.angelica.glsm.GLSMEnable", // Angelica 2.2
                "com.gtnewhorizons.angelica.glsm.GLStateManager" // older Angelica
        };
        for (String name : classes)
        {
            try
            {
                Class<?> manager = Class.forName(name, false, GlCompat.class.getClassLoader());
                AngelicaState state = new AngelicaState(manager);
                SkinLog.debug("render state adapter: %s", name);
                return state;
            }
            catch (ClassNotFoundException | NoSuchMethodException unavailable)
            {
                // Try the older API, or use OpenGL on clients without Angelica.
            }
        }
        return null;
    }

    public static void disable(int cap)
    {
        if (ANGELICA_STATE == null)
            GL11.glDisable(cap);
        else
            invoke(ANGELICA_STATE.disable, cap);
    }

    public static void enable(int cap)
    {
        if (ANGELICA_STATE == null)
            GL11.glEnable(cap);
        else
            invoke(ANGELICA_STATE.enable, cap);
    }

    private static void invoke(Method method, int cap)
    {
        try
        {
            method.invoke(null, cap);
        }
        catch (ReflectiveOperationException failure)
        {
            throw new IllegalStateException("Angelica render state update failed: " + method.getName(), failure);
        }
    }

    public static boolean managed()
    {
        return ANGELICA_STATE != null;
    }
}
