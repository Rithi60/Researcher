import java.util.ArrayList;
import java.util.List;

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
        this.authors = authors != null ? authors : new ArrayList<>();
    }
}
