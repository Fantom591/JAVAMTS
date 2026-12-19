import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;


public class HttpFileDownloader {
    public static long download(String url, Path target) throws IOException,
        InterruptedException {
        try (HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build()) {
            HttpRequest fileReq = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(3)).build();
            HttpResponse<InputStream> streamResp = client.send(fileReq, HttpResponse.BodyHandlers.ofInputStream());
            try (InputStream bodyStream = streamResp.body()) {
                if (streamResp.statusCode() == 200) {
                    Path parent = target.getParent();
                    if (parent != null) {
                        Files.createDirectories(parent);
                    }
                    try (OutputStream file = Files.newOutputStream(target)) {
                        System.out.println("Путь файла: "
                            + target.toAbsolutePath());
                        long bytes = bodyStream.transferTo(file);
                        return bytes;
                    }
                }
            }
            return -1L;
        }
    }
    
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new
            InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/data.bin", ex -> {
            byte[] data = new byte[128 * 1024];
            ex.sendResponseHeaders(200, data.length);
            try (var os = ex.getResponseBody()) {
                os.write(data);
            }
        });
        server.createContext("/missing", ex -> {
            ex.sendResponseHeaders(404,
                -1);
            ex.close();
        });
        server.start();
        
        Path dir = Path.of("downloads");
        Files.createDirectories(dir);
        Path dst = dir.resolve("data.bin");
        
        Path missingDst = Path.of("downloads", "missing.bin");
        try {
            String base = "http://127.0.0.1:" +
                server.getAddress().getPort();
            System.out.println("200 -> скачано байт: " + download(base +
                "/data.bin", dst));
            long res404 = download(base + "/missing", missingDst);
            System.out.println("404 -> " + res404 + ", файл создан: " +
                Files.exists(missingDst));
        } finally {
            Files.deleteIfExists(dst);
            Files.deleteIfExists(missingDst);
            Files.deleteIfExists(dir);
            server.stop(0);
        }
    }
}
