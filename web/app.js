const queryInput = document.getElementById("queryInput");
const searchBtn = document.getElementById("searchBtn");
const statusText = document.getElementById("statusText");
const paperInfo = document.getElementById("paperInfo");
const saveBtn = document.getElementById("saveBtn");
const savedList = document.getElementById("savedList");

let network = null;
let paperLookup = {};
let selectedPaper = null;

// Reset saved collection on every page load so reloads start clean
localStorage.removeItem("researcherSaved");
let savedPapers = [];

renderSavedList();

function renderSavedList() {
  savedList.innerHTML = "";
  for (const title of savedPapers) {
    const li = document.createElement("li");
    li.textContent = title;
    savedList.appendChild(li);
  }
}

saveBtn.addEventListener("click", () => {
  if (!selectedPaper) return;
  if (!savedPapers.includes(selectedPaper.title)) {
    savedPapers.push(selectedPaper.title);
    localStorage.setItem("researcherSaved", JSON.stringify(savedPapers));
    renderSavedList();
  }
});

async function runSearch() {
  const q = queryInput.value.trim();
  if (!q) {
    statusText.textContent = "Please enter a topic or paper title first.";
    return;
  }

  statusText.textContent = "Searching OpenAlex...";
  paperLookup = {};
  selectedPaper = null;
  saveBtn.style.display = "none";

  try {
    const res = await fetch("/api/search?q=" + encodeURIComponent(q));
    const data = await res.json();

    if (data.error) {
      statusText.textContent = "Error: " + data.error;
      return;
    }

    if (!data.papers || data.papers.length === 0) {
      statusText.textContent = "No papers found for \"" + q + "\".";
      return;
    }

    for (const p of data.papers) {
      paperLookup[p.id] = p;
    }

    drawGraph(data.papers, data.edges || []);
    statusText.textContent =
      "Loaded " + data.papers.length + " papers and " + (data.edges ? data.edges.length : 0) + " connections.";
  } catch (err) {
    statusText.textContent = "Could not connect to local server. Is Main running?";
  }
}

function drawGraph(papers, edges) {
  const nodes = new vis.DataSet(
    papers.map((p) => ({
      id: p.id,
      label: p.title.length > 32 ? p.title.slice(0, 32) + "..." : p.title,
      title: p.title
    }))
  );

  const visEdges = new vis.DataSet(
    edges.map((e, idx) => ({
      id: idx,
      from: e.from,
      to: e.to,
      label: e.reason
    }))
  );

  const container = document.getElementById("graph");
  network = new vis.Network(container, { nodes, edges: visEdges }, {
    physics: { stabilization: true }
  });

  network.on("click", (params) => {
    if (params.nodes.length > 0) {
      const p = paperLookup[params.nodes[0]];
      if (p) {
        selectedPaper = p;
        saveBtn.style.display = "inline-block";
        const authorList = p.authors.length > 0 ? p.authors.join(", ") : "Unknown";
        paperInfo.innerHTML =
          "<strong>" + p.title + "</strong><br><br>" +
          "<b>Year:</b> " + p.year + "<br>" +
          "<b>Topic:</b> " + p.topic + "<br>" +
          "<b>Citations:</b> " + p.citations + "<br>" +
          "<b>Authors:</b> " + authorList;
      }
    }
  });
}

searchBtn.addEventListener("click", runSearch);
queryInput.addEventListener("keydown", (e) => {
  if (e.key === "Enter") {
    runSearch();
  }
});
