import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Local mock of the Telegram Bot API for offline verification of
 * {@link TelegramNotifier}. NOT used in CI.
 *
 * <p>Usage: {@code java ci/MockTelegramApi.java <port> [ok|http500|okfalse|slow]}
 * Logs each request (path contains the fake token — safe locally) and the
 * JSON payload, then responds according to the mode.
 */
public class MockTelegramApi {

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(args[0]);
        String mode = args.length > 1 ? args[1] : "ok";
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/", exchange -> {
            try {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                if (mode.equals("slow")) {
                    Thread.sleep(20_000);
                }
                int code = mode.equals("http500") ? 500 : 200;
                String json = mode.equals("okfalse")
                        ? "{\"ok\":false,\"error_code\":400,\"description\":\"mock bad request\"}"
                        : "{\"ok\":true,\"result\":{\"message_id\":1}}";
                byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(code, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
                System.out.println("MOCK " + exchange.getRequestMethod() + " " + exchange.getRequestURI()
                        + " -> " + code);
                System.out.println("MOCK BODY " + body);
            } catch (Exception e) {
                System.out.println("MOCK ERROR " + e);
            } finally {
                exchange.close();
            }
        });
        server.start();
        System.out.println("Mock Telegram API listening on 127.0.0.1:" + port + " mode=" + mode);
        Thread.currentThread().join();
    }
}
