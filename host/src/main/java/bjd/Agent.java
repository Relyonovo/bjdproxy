package bjd;

import java.lang.instrument.Instrumentation;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.CodeSource;

/**
 * -javaagent entry used when the proxy runs inside the Minecraft JVM (FCL's runtime cannot
 * execve the bundled java binary on Android). Loads the proxy classes in an isolated class
 * loader so Minecraft's own Netty/Jackson cannot clash with the bundled versions.
 */
public final class Agent {
    private Agent() {
    }

    public static void premain(String argument, Instrumentation instrumentation) {
        final String configPath = argument;
        try {
            CodeSource source = Agent.class.getProtectionDomain().getCodeSource();
            URL jar = source == null ? null : source.getLocation();
            ClassLoader parent = ClassLoader.getPlatformClassLoader();
            final ClassLoader loader = new URLClassLoader(jar == null ? new URL[0] : new URL[]{jar}, parent);
            Thread thread = new Thread(() -> {
                try {
                    Class<?> mainClass = loader.loadClass("bjd.Main");
                    mainClass.getMethod("main", String[].class).invoke(null, (Object) new String[]{configPath});
                } catch (Throwable t) {
                    t.printStackTrace();
                }
            }, "bjdproxy");
            thread.setDaemon(true);
            thread.start();
        } catch (Throwable t) {
            t.printStackTrace();
        }
    }
}
