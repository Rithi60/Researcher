import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OpenAlexClient {
    private static final int MAX_RESULTS = 10;
    private final HttpClient httpClient;

    public OpenAlexClient() {
        // Short timeout so a dead network fails fast instead of hanging the server
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public List<Paper> searchPapers(String query) throws IOException, InterruptedException {
        if (query == null || query.trim().isEmpty()) {
            return new ArrayList<>();
        }

        String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        String url = "https://api.openalex.org/works?search=" + encoded + "&per-page=" + MAX_RESULTS;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", "ResearcherStudentApp/1.0")
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("OpenAlex API returned HTTP " + response.statusCode());
        }

        return parseWorks(response.body());
    }

    private List<Paper> parseWorks(String json) {
        List<Paper> papers = new ArrayList<>();
        int resultsIdx = json.indexOf("\"results\"");
        if (resultsIdx == -1) {
            return papers;
        }

        int arrayStart = json.indexOf('[', resultsIdx);
        if (arrayStart == -1) {
            return papers;
        }

        // Split top-level objects inside "results": [...] using brace depth
        List<String> workObjects = splitTopLevelObjects(json.substring(arrayStart));
        for (int i = 0; i < workObjects.size() && i < MAX_RESULTS; i++) {
            Paper p = parseSingleWork(workObjects.get(i), i);
            if (p != null) {
                papers.add(p);
            }
        }
        return papers;
    }

    private List<String> splitTopLevelObjects(String arraySlice) {
        List<String> objects = new ArrayList<>();
        int depth = 0;
        int start = -1;
        boolean inString = false;
        boolean escaped = false;

        for (int i = 0; i < arraySlice.length(); i++) {
            char c = arraySlice.charAt(i);
            if (escaped) {
                escaped = false;
                continue;
            }
            if (c == '\\') {
                escaped = true;
                continue;
            }
            if (c == '"') {
                inString = !inString;
                continue;
            }
            if (inString) {
                continue;
            }

            if (c == '{') {
                if (depth == 0) {
                    start = i;
                }
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start != -1) {
                    objects.add(arraySlice.substring(start, i + 1));
                    start = -1;
                }
            } else if (c == ']' && depth == 0) {
                break;
            }
        }
        return objects;
    }

    private Paper parseSingleWork(String obj, int index) {
        String id = extractStringField(obj, "id");
        if (id == null || id.isEmpty()) {
            id = "paper_" + index;
        }

        String title = extractStringField(obj, "title");
        if (title == null || title.isEmpty()) {
            title = "Untitled Paper";
        }

        int year = extractIntField(obj, "publication_year", 0);
        int citations = extractIntField(obj, "cited_by_count", 0);

        String topic = "General";
        String primaryTopic = extractStringField(obj, "display_name");
        if (primaryTopic != null && !primaryTopic.isEmpty()) {
            topic = primaryTopic;
        }

        List<String> authors = extractAuthorNames(obj);
        return new Paper(id, cleanText(title), year, cleanText(topic), citations, authors);
    }

    private List<String> extractAuthorNames(String workJson) {
        List<String> names = new ArrayList<>();
        int authorsIdx = workJson.indexOf("\"authorships\"");
        if (authorsIdx == -1) {
            return names;
        }

        String slice = workJson.substring(authorsIdx);
        int endLimit = Math.min(slice.length(), 4000);
        slice = slice.substring(0, endLimit);

        Matcher m = Pattern.compile("\"author\"\\s*:\\s*\\{[^}]*?\"display_name\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").matcher(slice);
        while (m.find() && names.size() < 6) {
            String rawName = unescapeJson(m.group(1)).trim();
            if (!rawName.isEmpty() && !names.contains(rawName)) {
                names.add(rawName);
            }
        }
        return names;
    }

    private String extractStringField(String obj, String fieldName) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"").matcher(obj);
        if (m.find()) {
            return unescapeJson(m.group(1));
        }
        return null;
    }

    private int extractIntField(String obj, String fieldName, int fallback) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(fieldName) + "\"\\s*:\\s*(-?\\d+)").matcher(obj);
        if (m.find()) {
            try {
                return Integer.parseInt(m.group(1));
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private String unescapeJson(String s) {
        String unescaped = s.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", " ")
                .replace("\\r", " ")
                .replace("\\t", " ");

        // Decode 4-digit hex unicode escapes from OpenAlex so author and title characters render cleanly
        Matcher m = Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(unescaped);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            char ch = (char) Integer.parseInt(m.group(1), 16);
            m.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(ch)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private String cleanText(String s) {
        return s.replaceAll("\\s+", " ").trim();
    }
}
