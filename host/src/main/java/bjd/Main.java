package bjd;

import codexus.base12111.plugin.Base12111;
import codexus.cipher.connection.NetEaseConnection;
import codexus.cipher.protocol.InterConn;
import codexus.development.sdk.entities.EntitySocks5;
import codexus.development.sdk.entities.InterceptorConfig;
import codexus.development.sdk.manager.PacketManager;
import codexus.heypixel.plugin.HeypixelProtocolPlugin;
import codexus.interceptors.Interceptor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.util.concurrent.CountDownLatch;

/**
 * Local NetEase join proxy for Minecraft 1.21.11 (Bujidao).
 *
 * Runs the Codexus interceptor plus the 1.21.11 base and Heypixel protocol plugins in a plain
 * JVM. The listener is bound to 127.0.0.1 only. Configuration is a JSON file passed as argv[0].
 */
public final class Main {
    private static final System.Logger LOG = System.getLogger("bjd");

    private static final String[] BOOTSTRAP_MD5 = {
            "A27720583FD92E032346BBE07DDDE58C",
            "1C752FEE9812E10096BCFEBD1DFE0A06"
    };
    private static final String[] CRC_SALTS = {
            "974AF03F5C8F8F97D5E56FD90314076D",
            "2AFA3B6116260DE4300577E013EAC757"
    };

    public static void main(String[] args) throws Exception {
        if (args.length < 1) {
            System.err.println("usage: Main <config.json> | --check");
            System.exit(2);
        }
        if ("--check".equals(args[0])) {
            PacketManager.Instance.ensureRegistered();
            new Base12111().onInitialize();
            new HeypixelProtocolPlugin().initializeEmbedded();
            System.out.println("BJD_PROXY_CHECK_OK");
            return;
        }
        JsonNode cfg = new ObjectMapper().readTree(new File(args[0]));
        String userId = cfg.path("userId").asText();
        String token = cfg.path("token").asText();
        String gameId = cfg.path("gameId").asText("4661334467366178884");
        String gameVersion = cfg.path("gameVersion").asText("1.21.11");
        String mods = cfg.path("mods").asText("{\"mods\":[]}");
        String roleName = cfg.path("roleName").asText("");
        String serverName = cfg.path("serverName").asText("布吉岛");
        String host = cfg.path("host").asText("pc.bjdmc.net");
        int port = cfg.path("port").asInt(25565);
        int listenPort = cfg.path("listenPort").asInt(35565);
        String crcSalt = cfg.path("crcSalt").asText("");
        String launcherVersion = cfg.path("launcherVersion").asText("");
        if (userId.isEmpty() || token.isEmpty() || roleName.isEmpty()) {
            throw new IllegalArgumentException("missing userId / token / roleName");
        }
        if (!launcherVersion.isEmpty()) {
            System.setProperty("codexus.launcherVersion", launcherVersion);
        }

        String[] salts = crcSalt.isEmpty() ? CRC_SALTS : new String[]{crcSalt, CRC_SALTS[0], CRC_SALTS[1]};
        System.setProperty("codexus.crcSalt", salts[0]);

        PacketManager.Instance.ensureRegistered();
        new Base12111().onInitialize();
        new HeypixelProtocolPlugin().initializeEmbedded();

        LOG.log(System.Logger.Level.INFO, "starting game session: gameId=" + gameId
                + " version=" + gameVersion + " role=" + roleName);
        try {
            InterConn.loginStart(userId, token).join();
        } catch (Exception e) {
            LOG.log(System.Logger.Level.WARNING, "interconn login-start failed: " + e);
        }
        InterConn.gameStart(userId, token, gameId).join();

        EntitySocks5 socks = new EntitySocks5();
        Interceptor interceptor = Interceptor.createInterceptor(false, socks, mods, gameId, serverName,
                gameVersion, host, port, roleName, userId, token,
                (InterceptorConfig config, String certificate) ->
                        authenticate(config, certificate, userId, token, salts),
                "127.0.0.1", listenPort);

        System.out.println("BJD_PROXY_PORT=" + interceptor.getLocalPort());
        System.out.flush();
        LOG.log(System.Logger.Level.INFO, "proxy listening on 127.0.0.1:" + interceptor.getLocalPort());

        // Keep the process alive until it is killed by the app.
        CountDownLatch stop = new CountDownLatch(1);
        Runtime.getRuntime().addShutdownHook(new Thread(interceptor::shutdownAsync));
        stop.await();
    }

    private static void authenticate(InterceptorConfig config, String certificate,
                                     String userId, String token, String[] salts) {
        RuntimeException last = null;
        for (String salt : salts) {
            System.setProperty("codexus.crcSalt", salt);
            for (String bootstrap : BOOTSTRAP_MD5) {
                System.setProperty("codexus.bootstrapMd5", bootstrap);
                try {
                    NetEaseConnection.createAuthenticatorAsync(certificate, config.GameId, config.ServerVersion,
                            config.ModInfo, "", Integer.parseInt(userId), token, () -> {
                            }).join();
                    LOG.log(System.Logger.Level.INFO, "NetEase join accepted (salt " + salt.substring(0, 6)
                            + "…, bootstrap " + bootstrap.substring(0, 8) + "…)");
                    return;
                } catch (Exception e) {
                    last = e instanceof RuntimeException re ? re : new RuntimeException(e);
                    LOG.log(System.Logger.Level.WARNING, "NetEase join rejected (salt " + salt.substring(0, 6)
                            + "…, bootstrap " + bootstrap.substring(0, 8) + "…): " + e);
                }
            }
        }
        throw last == null ? new IllegalStateException("NetEase join failed") : last;
    }
}
