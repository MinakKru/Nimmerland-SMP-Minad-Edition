package nimmerland.startupbooster;

import java.io.File;
import java.lang.instrument.Instrumentation;
import java.util.jar.JarFile;

/**
 * Java starts this before the game. The rest of this mod has to be on the boot class path, because Java's own
 * classes will call it and can only see classes there. Therefore nothing else may be loaded before that.
 */
public final class Agent {
    private Agent() {}

    public static void premain(String arguments, Instrumentation instrumentation) {
        try {
            var file = new File(Agent.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            instrumentation.appendToBootstrapClassLoaderSearch(new JarFile(file));
            Start.run(instrumentation, Agent.class.getPackage().getImplementationVersion());
        } catch (Throwable t) {
            System.err.println("[Nimmerland Startup Booster] Could not start. The game goes on without it: " + t);
        }
    }
}
