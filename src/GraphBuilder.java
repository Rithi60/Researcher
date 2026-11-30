import java.util.ArrayList;
import java.util.List;

public class GraphBuilder {
    public static class Edge {
        public String from;
        public String to;
        public String reason;

        public Edge(String from, String to, String reason) {
            this.from = from;
            this.to = to;
            this.reason = reason;
        }
    }

    public List<Edge> buildEdges(List<Paper> papers) {
        List<Edge> edges = new ArrayList<>();
        if (papers == null) {
            return edges;
        }

        // Start j at i + 1 so each unique pair is checked once without self-loops or duplicate edges
        for (int i = 0; i < papers.size(); i++) {
            for (int j = i + 1; j < papers.size(); j++) {
                Paper a = papers.get(i);
                Paper b = papers.get(j);

                String sharedAuthor = null;
                for (String authorA : a.authors) {
                    for (String authorB : b.authors) {
                        if (authorA.equalsIgnoreCase(authorB)) {
                            sharedAuthor = authorA;
                            break;
                        }
                    }
                }

                // Ignore the "General" fallback so papers with missing topic metadata do not all link together
                boolean sameTopic = a.topic != null && !a.topic.equals("General")
                        && a.topic.equalsIgnoreCase(b.topic);

                // Prefer shared author over topic when both match since co-authorship is a stronger link
                if (sharedAuthor != null) {
                    edges.add(new Edge(a.id, b.id, "Shared author: " + sharedAuthor));
                } else if (sameTopic) {
                    edges.add(new Edge(a.id, b.id, "Topic: " + a.topic));
                }
            }
        }
        return edges;
    }
}
