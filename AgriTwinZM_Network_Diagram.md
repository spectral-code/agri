# AgriTwin-ZM Network Diagram

```mermaid
flowchart LR
    U[Student / Analyst] --> D[AgriTwin-ZM Desktop App]
    D --> F[Local Save File]
    D --> DB[(SQLite Database)]
    D --> R[Text and CSV Reports]
    D --> P[Policy Decision Support Layer]

    P --> FRA[Food Reserve Agency]
    P --> MOA[Ministry of Agriculture]
    R --> INC[Agritech Incubators / Demonstration Audience]
```

## Planning Explanation
- The prototype is a standalone desktop application.
- The app stores lightweight simulation state in a local text file.
- The app also stores snapshots in SQLite for structured retrieval.
- Reports are exported as `.txt` and `.csv` for presentation and review.
- Policy outputs are designed for decision makers such as FRA and the Ministry of Agriculture.
