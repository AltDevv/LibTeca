package com.libteca.desktop;

import com.libteca.BackendApplication;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/** Processo sem interface. O painel mantém a entrada padrão aberta durante a sessão. */
public final class DesktopApp {
    private static final Path HOME = Path.of(System.getenv("LOCALAPPDATA"), "LibTeca");
    private static FileChannel lockFile;

    public static void main(String[] args) throws Exception {
        Thread shutdown = new Thread(() -> {
            try {
                System.in.read(); // EOF também encerra o servidor se o painel fechar inesperadamente.
            } catch (IOException ignored) {
                // O canal do painel foi fechado.
            }
            System.exit(0);
        }, "libteca-desktop-stop");
        shutdown.setDaemon(true);
        shutdown.start();

        int port = Integer.parseInt(System.getenv().getOrDefault("LIBTECA_DESKTOP_PORT", "8080"));
        Files.createDirectories(HOME.resolve("data"));
        Files.createDirectories(HOME.resolve("api"));
        Files.createDirectories(HOME.resolve("logs"));
        lockFile = FileChannel.open(HOME.resolve("desktop.lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        if (lockFile.tryLock() == null) {
            System.exit(20);
        }
        try (ServerSocket socket = new ServerSocket()) {
            socket.setReuseAddress(false);
            socket.bind(new InetSocketAddress("127.0.0.1", port));
        } catch (IOException e) {
            System.exit(21);
        }
        config("LIBTECA_CONFIG_DIR", "data");
        config("LIBTECA_ARQUIVOS", "data/arquivos");
        config("LIBTECA_LOG_DIR", "logs");
        config("LIBTECA_EMAIL_CONFIG", "api/email.properties");
        System.setProperty("spring.config.location", "classpath:/");
        System.setProperty("spring.web.resources.static-locations", "classpath:/static/");
        BackendApplication.main(new String[]{"--server.address=127.0.0.1", "--server.port=" + port});
        System.out.println("LIBTECA_DESKTOP_READY");
    }

    private static void config(String key, String relative) {
        System.setProperty(key, HOME.resolve(relative).toString().replace('\\', '/'));
    }
}
