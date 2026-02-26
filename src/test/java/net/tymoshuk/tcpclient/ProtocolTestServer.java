package net.tymoshuk.tcpclient;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * In-process TCP server that implements the same protocol as the real server (NAME, QUIT, echo).
 * Used for request-scenario tests. Does not implement WEATHER.
 */
final class ProtocolTestServer implements AutoCloseable {

    private final ServerSocket serverSocket;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    ProtocolTestServer() throws IOException {
        this.serverSocket = new ServerSocket(0);
    }

    int getPort() {
        return serverSocket.getLocalPort();
    }

    void start() {
        executor.submit(() -> {
            try {
                while (!serverSocket.isClosed()) {
                    Socket client = serverSocket.accept();
                    executor.submit(() -> handleClient(client));
                }
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    e.printStackTrace();
                }
            }
        });
    }

    private void handleClient(Socket client) {
        try (BufferedReader in = new BufferedReader(
                new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8)) {
            out.println("# Welcome to the TCP server!");
            out.println("# Commands: NAME <your name> | WEATHER <location> | QUIT");
            String line;
            while ((line = in.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.toUpperCase().startsWith("NAME ")) {
                    String name = line.substring(5).trim();
                    out.println("Hello, " + name + "!");
                } else if ("QUIT".equalsIgnoreCase(line)) {
                    out.println("BYE");
                    break;
                } else {
                    out.println("ECHO: " + line);
                }
            }
        } catch (IOException e) {
            // ignore
        } finally {
            try {
                client.close();
            } catch (IOException ignored) {
            }
        }
    }

    @Override
    public void close() {
        try {
            serverSocket.close();
        } catch (IOException ignored) {
        }
        executor.shutdownNow();
    }
}
