import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

// Runs the local HTTP server on port 8081 to serve static frontend files and /api/search
public class Main {
    public static void main(String[] args) throws IOException {
        OpenAlexClient client = new OpenAlexClient();
        GraphBuilder graphBuilder = new GraphBuilder();

        // Port 8081 avoids collisions with local services/containers already using port 8080
        HttpServer server = HttpServer.create(new InetSocketAddress(8081), 0);

        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }

            Path file = Paths.get("web" + path);
            if (!Files.exists(file) || Files.isDirectory(file)) {
                sendResponse(exchange, 404, "text/plain", "Not found");
                return;
            }

            String type = "text/plain";
            if (path.endsWith(".html")) type = "text/html";
            else if (path.endsWith(".css")) type = "text/css";
            else if (path.endsWith(".js")) type = "application/javascript";

            byte[] data = Files.readAllBytes(file);
            exchange.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
            exchange.sendResponseHeaders(200, data.length);
            OutputStream out = exchange.getResponseBody();
            out.write(data);
            out.close();
        });

        server.createContext("/api/search", exchange -> {
            String rawQuery = exchange.getRequestURI().getRawQuery();
            String query = "";

            if (rawQuery != null && rawQuery.startsWith("q=")) {
                query = URLDecoder.decode(rawQuery.substring(2), StandardCharsets.UTF_8).trim();
            }

            if (query.isEmpty()) {
                sendResponse(exchange, 400, "application/json", "{\"error\":\"Please enter a search query.\"}");
                return;
            }

            try {
                List<Paper> papers = client.searchPapers(query);
                List<GraphBuilder.Edge> edges = graphBuilder.buildEdges(papers);
                String json = buildJson(papers, edges);
                sendResponse(exchange, 200, "application/json", json);
            } catch (Exception e) {
                sendResponse(exchange, 500, "application/json", "{\"error\":\"Search failed: " + clean(e.getMessage()) + "\"}");
            }
        });

        server.start();
        System.out.println("Running at http://localhost:8081");
    }

    // Builds the JSON payload manually so the project stays dependency-free on standard JDK classes
    private static String buildJson(List<Paper> papers, List<GraphBuilder.Edge> edges) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"papers\":[");

        for (int i = 0; i < papers.size(); i++) {
            Paper p = papers.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"id\":\"").append(clean(p.id)).append("\",")
              .append("\"title\":\"").append(clean(p.title)).append("\",")
              .append("\"year\":").append(p.year).append(",")
              .append("\"topic\":\"").append(clean(p.topic)).append("\",")
              .append("\"citations\":").append(p.citations).append(",")
              .append("\"authors\":[");

            for (int j = 0; j < p.authors.size(); j++) {
                if (j > 0) sb.append(",");
                sb.append("\"").append(clean(p.authors.get(j))).append("\"");
            }
            sb.append("]}");
        }

        sb.append("],\"edges\":[");
        for (int i = 0; i < edges.size(); i++) {
            GraphBuilder.Edge e = edges.get(i);
            if (i > 0) sb.append(",");
            sb.append("{")
              .append("\"from\":\"").append(clean(e.from)).append("\",")
              .append("\"to\":\"").append(clean(e.to)).append("\",")
              .append("\"reason\":\"").append(clean(e.reason)).append("\"")
              .append("}");
        }

        sb.append("]}");
        return sb.toString();
    }

    private static String clean(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    private static void sendResponse(HttpExchange exchange, int code, String type, String body) throws IOException {
        // Measure UTF-8 byte length rather than char count so non-ASCII characters never truncate responses
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", type + "; charset=UTF-8");
        exchange.sendResponseHeaders(code, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
    }
}
