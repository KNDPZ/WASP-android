import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import online.playy.wasp.ServerProbe;

public class ServerProbeTest {
    private static int count = 0;
    private static void check(boolean ok, String description) { count++; if (!ok) throw new AssertionError(description); }
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", req -> {
            byte[] bytes = "<!doctype html><title>WASP</title>".getBytes(StandardCharsets.UTF_8);
            req.getResponseHeaders().set("Content-Type", "text/html");
            req.sendResponseHeaders(200, bytes.length);
            try (java.io.OutputStream out = req.getResponseBody()) { out.write(bytes); }
        });
        server.createContext("/other", req -> {
            byte[] bytes = "<!doctype html><title>Something Else</title>".getBytes(StandardCharsets.UTF_8);
            req.sendResponseHeaders(200, bytes.length);
            try (java.io.OutputStream out = req.getResponseBody()) { out.write(bytes); }
        });
        server.createContext("/external-redirect", req -> {
            req.getResponseHeaders().set("Location", "https://another-host.example/");
            req.sendResponseHeaders(302, -1);
            req.close();
        });
        server.start();
        int port = server.getAddress().getPort();
        String base = "http://127.0.0.1:" + port;
        try {
            ServerProbe.Result wasp = ServerProbe.check(base + "/");
            check(wasp.reachable && wasp.waspDetected, "Real local WASP marker detected");
            ServerProbe.Result other = ServerProbe.check(base + "/other");
            check(other.reachable && !other.waspDetected, "Reachable non-WASP site is flagged");
            ServerProbe.Result redirect = ServerProbe.check(base + "/external-redirect");
            check(!redirect.reachable && redirect.message.contains("different origin"), "Reject external redirect");
        } finally { server.stop(0); }
        System.out.println("PASS: " + count + " HTTP probe tests");
    }
}
