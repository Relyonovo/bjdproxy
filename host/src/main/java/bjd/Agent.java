package bjd;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.instrument.Instrumentation;
import java.net.URL;
import java.net.URLClassLoader;
import java.security.CodeSource;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * -javaagent entry used when the proxy runs inside the Minecraft JVM (FCL's runtime cannot
 * execve the bundled java binary on Android). Loads the proxy classes in an isolated class
 * loader so Minecraft's own Netty/Jackson cannot clash with the bundled versions.
 */
public final class Agent {
    private Agent() {
    }

    private static File logFile;
    private static final boolean DEBUG = Boolean.getBoolean("bjd.debugLog");

    private static File resolveLog(String configPath) {
        try {
            File cfg = new File(configPath == null ? "" : configPath);
            File dir = cfg.getParentFile();
            if (dir == null) {
                dir = new File(".");
            }
            if (!dir.isDirectory()) {
                dir.mkdirs();
            }
            return new File(dir, "agent.log");
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static void crumb(String message) {
        if (!DEBUG && logFile == null) {
            return;
        }
        File target = logFile != null ? logFile : new File(".", "bjd-agent.log");
        try {
            synchronized (Agent.class) {
                try (FileWriter writer = new FileWriter(target, true)) {
                    writer.write(new SimpleDateFormat("MM-dd HH:mm:ss.SSS").format(new Date())
                            + " " + message + "\n");
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static String stack(Throwable t) {
        StringWriter writer = new StringWriter();
        t.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }

    public static void premain(String argument, Instrumentation instrumentation) {
        final String configPath = argument;
        logFile = resolveLog(configPath);
        crumb("premain start, arg=" + argument);
        try {
            if (logFile != null) {
                try {
                    FileHandler handler = new FileHandler(logFile.getAbsolutePath(), true);
                    handler.setFormatter(new SimpleFormatter());
                    Logger.getLogger("").addHandler(handler);
                } catch (Throwable ignored) {
                }
            }
            CodeSource source = Agent.class.getProtectionDomain().getCodeSource();
            URL jar = source == null ? null : source.getLocation();
            ClassLoader parent = ClassLoader.getPlatformClassLoader();
            final ClassLoader loader = new URLClassLoader(jar == null ? new URL[0] : new URL[]{jar}, parent);
            Thread thread = new Thread(() -> {
                crumb("thread start");
                try {
                    Class<?> mainClass = loader.loadClass("bjd.Main");
                    mainClass.getMethod("main", String[].class).invoke(null, (Object) new String[]{configPath});
                    crumb("main returned");
                } catch (Throwable t) {
                    crumb("thread failed: " + stack(t));
                    t.printStackTrace();
                }
            }, "bjdproxy");
            thread.setDaemon(true);
            thread.start();
            crumb("thread started");
        } catch (Throwable t) {
            crumb("premain failed: " + stack(t));
            t.printStackTrace();
        }
    }
}
