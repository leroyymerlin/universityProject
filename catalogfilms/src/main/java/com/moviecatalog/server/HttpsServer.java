package com.moviecatalog.server;

import javax.net.ssl.*;
import java.io.*;
import java.security.*;
import java.security.cert.CertificateException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HttpsServer {
    private final int port;
    private final RequestHandler requestHandler;
    private SSLServerSocket serverSocket;
    private ExecutorService threadPool;
    private volatile boolean isRunning;

    public interface RequestHandler {
        void handle(InputStream input, OutputStream output) throws IOException;
    }

    public HttpsServer(int port, RequestHandler requestHandler) {
        this.port = port;
        this.requestHandler = requestHandler;
        this.threadPool = Executors.newFixedThreadPool(10);
    }

    public void start() throws IOException, GeneralSecurityException {
        // Генерация самоподписанного сертификата для тестов
        generateSelfSignedCertificate();

        // Загрузка keystore
        char[] password = "password".toCharArray();
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        try (FileInputStream fis = new FileInputStream("keystore.p12")) {
            keyStore.load(fis, password);
        }

        // Настройка KeyManager
        KeyManagerFactory kmf = KeyManagerFactory.getInstance("SunX509");
        kmf.init(keyStore, password);

        // Настройка SSL контекста
        SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(kmf.getKeyManagers(), null, null);

        // Создание SSLServerSocket
        SSLServerSocketFactory ssf = sslContext.getServerSocketFactory();
        serverSocket = (SSLServerSocket) ssf.createServerSocket(port);
        serverSocket.setEnabledProtocols(new String[]{"TLSv1.2", "TLSv1.3"});

        System.out.println("HTTPS Server started on port " + port);
        isRunning = true;

        // Основной цикл сервера
        while (isRunning) {
            try {
                SSLSocket clientSocket = (SSLSocket) serverSocket.accept();
                clientSocket.setSoTimeout(30000); // Таймаут 30 секунд

                threadPool.submit(() -> {
                    try {
                        requestHandler.handle(
                                clientSocket.getInputStream(),
                                clientSocket.getOutputStream()
                        );
                        clientSocket.close();
                    } catch (IOException e) {
                        System.err.println("Error handling client: " + e.getMessage());
                    }
                });
            } catch (IOException e) {
                if (isRunning) {
                    System.err.println("Error accepting connection: " + e.getMessage());
                }
            }
        }
    }

    public void stop() {
        isRunning = false;
        threadPool.shutdown();
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing server socket: " + e.getMessage());
            }
        }
    }

    private void generateSelfSignedCertificate() throws IOException{

        // Проверяем, существует ли уже keystore
        File keystoreFile = new File("keystore.p12");
        if (!keystoreFile.exists()) {
            System.out.println("Generating self-signed certificate...");

            // Команда для генерации keystore (в реальном проекте используйте keytool)
            String[] cmd = {
                    "keytool", "-genkeypair",
                    "-alias", "moviecatalog",
                    "-keyalg", "RSA",
                    "-keysize", "2048",
                    "-validity", "365",
                    "-storetype", "PKCS12",
                    "-keystore", "keystore.p12",
                    "-storepass", "password",
                    "-dname", "CN=localhost, OU=MovieCatalog, O=MovieCatalog, L=City, ST=State, C=RU",
                    "-ext", "SAN=dns:localhost,ip:127.0.0.1"
            };

            Process process = Runtime.getRuntime().exec(cmd);
            try {
                int exitCode = process.waitFor();
                if (exitCode != 0) {
                    throw new RuntimeException("Не удалось сгенерировать сертификат");
                }
                System.out.println("Self-signed certificate generated successfully");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Certificate generation interrupted", e);
            }
        }
    }
}