import java.util.ArrayList;
import java.util.List;

// Holds the parsed OpenAlex metadata needed for graph nodes and the details sidebar
public class Paper {
    public String id;
    public String title;
    public int year;
    public String topic;
    public int citations;
    public List<String> authors;

    public Paper(String id, String title, int year, String topic, int citations, List<String> authors) {
        this.id = id;
        this.title = title;
        this.year = year;
        this.topic = topic;
        this.citations = citations;
        // Default to an empty list so callers never hit a NullPointerException when iterating authors
        this.authors = authors != null ? authors : new ArrayList<>();
    }
}
