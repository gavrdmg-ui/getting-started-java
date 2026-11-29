import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Sends a Telegram notification with UI test results parsed from JUnit XML.
 *
 * <p>Run as a single-file Java program: {@code java ci/TelegramNotifier.java <resultsDir>}.
 *
 * <p>Environment variables:
 * <ul>
 *   <li>{@code TELEGRAM_BOT_TOKEN} / {@code TELEGRAM_CHAT_ID} — required secrets</li>
 *   <li>{@code TELEGRAM_API_BASE} — optional API base override (for mock testing)</li>
 *   <li>{@code TELEGRAM_NOTIFY_PROJECT/CI/BRANCH/COMMIT/STATUS/RUN_URL} — message fields</li>
 * </ul>
 *
 * <p>Never prints the bot token or chat id. Exits 1 on missing secrets or
 * Telegram API/HTTP/timeout errors so the CI step reflects the failure.
 */
public class TelegramNotifier {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    public static void main(String[] args) throws Exception {
        Path resultsDir = args.length > 0
                ? Path.of(args[0])
                : Path.of("build/test-results/test");

        String token = System.getenv("TELEGRAM_BOT_TOKEN");
        String chatId = System.getenv("TELEGRAM_CHAT_ID");
        if (isBlank(token) || isBlank(chatId)) {
            System.err.println("ERROR: TELEGRAM_BOT_TOKEN / TELEGRAM_CHAT_ID are not configured");
            System.exit(1);
        }

        Stats stats = collectStats(resultsDir);
        String text = buildMessage(stats);
        send(token, chatId, text);
        System.out.println("Telegram notification sent");
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String env(String name, String fallback) {
        String v = System.getenv(name);
        return isBlank(v) ? fallback : v;
    }

    static final class Stats {
        int files;
        int parseErrors;
        long tests;
        long failures;
        long errors;
        long skipped;
        boolean dirExists;
    }

    static Stats collectStats(Path dir) {
        Stats s = new Stats();
        s.dirExists = Files.isDirectory(dir);
        if (!s.dirExists) {
            return s;
        }
        List<Path> xmlFiles = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.xml")) {
            for (Path p : stream) {
                xmlFiles.add(p);
            }
        } catch (IOException e) {
            System.err.println("WARN: cannot list " + dir + ": " + e.getMessage());
            return s;
        }
        s.files = xmlFiles.size();
        for (Path f : xmlFiles) {
            try {
                addSuiteStats(f, s);
            } catch (Exception e) {
                s.parseErrors++;
                System.err.println("WARN: cannot parse " + f.getFileName() + ": " + e.getMessage());
            }
        }
        return s;
    }

    private static void addSuiteStats(Path file, Stats s) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        Document doc = factory.newDocumentBuilder().parse(new InputSource(Files.newInputStream(file)));
        NodeList suites = doc.getElementsByTagName("testsuite");
        for (int i = 0; i < suites.getLength(); i++) {
            Node node = suites.item(i);
            // skip testsuite elements nested inside another testsuite to avoid double counting
            Node parent = node.getParentNode();
            if (parent instanceof Element && "testsuite".equals(parent.getNodeName())) {
                continue;
            }
            Element el = (Element) node;
            s.tests += longAttr(el, "tests");
            s.failures += longAttr(el, "failures");
            s.errors += longAttr(el, "errors");
            s.skipped += longAttr(el, "skipped");
        }
    }

    private static long longAttr(Element el, String name) {
        String v = el.getAttribute(name);
        if (v == null || v.isEmpty()) {
            return 0;
        }
        try {
            return Long.parseLong(v.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    static String buildMessage(Stats s) {
        StringBuilder sb = new StringBuilder();
        sb.append(env("TELEGRAM_NOTIFY_PROJECT", "project")).append(" — ")
                .append(env("TELEGRAM_NOTIFY_CI", "CI")).append('\n');
        sb.append("Branch: ").append(env("TELEGRAM_NOTIFY_BRANCH", "unknown"))
                .append(" @ ").append(shortSha(env("TELEGRAM_NOTIFY_COMMIT", ""))).append('\n');
        sb.append("Status: ").append(env("TELEGRAM_NOTIFY_STATUS", "unknown")).append('\n');
        if (!s.dirExists || s.files == 0) {
            sb.append("Tests: no JUnit XML results found — build likely failed before tests ran\n");
        } else {
            long passed = s.tests - s.failures - s.errors - s.skipped;
            sb.append("Tests: total=").append(s.tests)
                    .append(" passed=").append(passed)
                    .append(" failed=").append(s.failures)
                    .append(" errors=").append(s.errors)
                    .append(" skipped=").append(s.skipped).append('\n');
        }
        if (s.parseErrors > 0) {
            sb.append("Warning: ").append(s.parseErrors)
                    .append(" result file(s) could not be parsed\n");
        }
        String runUrl = System.getenv("TELEGRAM_NOTIFY_RUN_URL");
        if (!isBlank(runUrl)) {
            sb.append("Run: ").append(runUrl);
        }
        return sb.toString();
    }

    private static String shortSha(String sha) {
        if (sha == null) {
            return "";
        }
        String clean = sha.trim();
        return clean.length() <= 12 ? clean : clean.substring(0, 12);
    }

    private static void send(String token, String chatId, String text) throws Exception {
        String base = env("TELEGRAM_API_BASE", "https://api.telegram.org").replaceAll("/+$", "");
        String url = base + "/bot" + token + "/sendMessage";
        String chatIdJson = chatId.trim().matches("-?\\d+") ? chatId.trim() : jsonQuote(chatId.trim());
        String body = "{\"chat_id\":" + chatIdJson + ",\"text\":" + jsonQuote(text) + "}";

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (java.net.http.HttpTimeoutException e) {
            System.err.println("ERROR: Telegram API request timed out after " + REQUEST_TIMEOUT);
            System.exit(1);
            return;
        } catch (IOException | InterruptedException e) {
            System.err.println("ERROR: Telegram API request failed: " + e.getClass().getSimpleName());
            System.exit(1);
            return;
        }

        String respBody = response.body() == null ? "" : response.body();
        if (response.statusCode() != 200) {
            System.err.println("ERROR: Telegram API HTTP " + response.statusCode()
                    + extractField(respBody, "error_code") + extractField(respBody, "description"));
            System.exit(1);
            return;
        }
        if (!respBody.replaceAll("\\s", "").contains("\"ok\":true")) {
            System.err.println("ERROR: Telegram API returned ok=false"
                    + extractField(respBody, "error_code") + extractField(respBody, "description"));
            System.exit(1);
            return;
        }
    }

    private static String extractField(String json, String field) {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("\"" + field + "\"\\s*:\\s*\"?([^,\"}]+)\"?")
                .matcher(json);
        return m.find() ? " (" + field + "=" + m.group(1).trim() + ")" : "";
    }

    private static String jsonQuote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
