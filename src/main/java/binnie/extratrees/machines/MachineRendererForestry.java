package binnie.extratrees.machines;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraftforge.common.util.ForgeDirection;

import org.apache.logging.log4j.Level;

import cpw.mods.fml.common.FMLLog;
import forestry.core.render.TankRenderInfo;

public class MachineRendererForestry {

    static Map<String, Object> instances = new HashMap<>();
    static Set<String> failed = new HashSet<>();
    static Method renderMethod;

    private static boolean loadMethod(String file) {
        if (failed.contains(file)) {
            return false;
        }
        try {
            Class<?> cls = Class.forName("forestry.core.render.RenderMachine");
            Object instance = cls.getConstructor(String.class).newInstance(file);
            MachineRendererForestry.renderMethod = cls.getDeclaredMethod(
                    "render",
                    TankRenderInfo.class,
                    TankRenderInfo.class,
                    ForgeDirection.class,
                    Double.TYPE,
                    Double.TYPE,
                    Double.TYPE);
            MachineRendererForestry.renderMethod.setAccessible(true);
            MachineRendererForestry.instances.put(file, instance);
            return true;
        } catch (Exception ex) {
            // Remember the failure so we neither retry (and re-log) on every rendered frame nor
            // spam the log: machine rendering for this file is simply skipped from now on.
            failed.add(file);
            FMLLog.log(
                    Level.WARN,
                    ex,
                    "[Binnie] Failed to load Forestry machine renderer for '%s'; rendering for it will be skipped",
                    file);
            return false;
        }
    }

    public static void renderMachine(String name, double x, double y, double z) {
        Object instance = MachineRendererForestry.instances.get(name);
        if (instance == null) {
            if (!loadMethod(name)) {
                return;
            }
            instance = MachineRendererForestry.instances.get(name);
        }
        if (instance == null || MachineRendererForestry.renderMethod == null) {
            return;
        }

        try {
            MachineRendererForestry.renderMethod.invoke(
                    instance,
                    TankRenderInfo.EMPTY,
                    TankRenderInfo.EMPTY,
                    ForgeDirection.UP,
                    x,
                    y,
                    z);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getTargetException() != null ? ex.getTargetException() : ex;
            failed.add(name);
            MachineRendererForestry.instances.remove(name);
            FMLLog.log(Level.WARN, cause, "[Binnie] Forestry machine renderer '%s' failed while rendering", name);
        } catch (Exception ex) {
            failed.add(name);
            MachineRendererForestry.instances.remove(name);
            FMLLog.log(Level.WARN, ex, "[Binnie] Forestry machine renderer '%s' failed while rendering", name);
        }
    }
}
