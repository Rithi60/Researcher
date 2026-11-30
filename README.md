# Researcher

Search academic papers and view visual connections based on shared authors and topics.

## The Problem

Academic papers connect through co-authors and shared topics, but those overlaps are hard to spot when reading search lists one by one. Researcher queries OpenAlex and displays connections between papers in an interactive graph.

## How It Works

A local Java HTTP server (`Main`) serves the web interface from `web/` and handles `/api/search?q=<query>`. `OpenAlexClient` fetches matching works from OpenAlex and parses them into `Paper` objects, `GraphBuilder` checks pairs of papers for shared authors or topics, and `app.js` renders the network with `vis-network` while letting users save papers into a collection.

## Tech Stack

- **Language:** Java (JDK 11+), HTML, CSS, JavaScript
- **Libraries:** Java built-in `HttpClient` and `com.sun.net.httpserver.HttpServer`, `vis-network` via CDN
- **External API:** OpenAlex REST API
- **Data Storage:** Browser `localStorage` for saved paper collections (and `cache/` directory in repo)

## Setup and Running

### Prerequisites
- Java 11 or higher
- Internet access to query OpenAlex and load `vis-network`

### Run Commands
1. Clone the repo:
   ```bash
   git clone [https://github.com/Rithi60/Researcher.git](https://github.com/Rithi60/Researcher.git)
   cd Researcher
   ```
2. Compile and start the server (runs on `http://localhost:8081`):
   ```bash
   javac -d . src/*.java
   java Main
   ```

## Roadmap
- [x] Search academic papers by title or keyword using the OpenAlex API
- [x] Build shared-author and shared-topic edges and visualize the paper network
- [x] Inspect paper details and save papers to a collection
- [ ] Create multiple named collections that persist across sessions
- [ ] Filter papers by publication year or minimum citation count
- [ ] Expand the graph dynamically when clicking into a paper's citations

## Demo
- Video Walkthrough: https://youtu.be/2aCtOt6T-To
