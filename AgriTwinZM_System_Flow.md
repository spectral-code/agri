# AgriTwin-ZM System Flow

## Overview
AgriTwin-ZM is a JavaFX desktop application that simulates parts of a Zambian agricultural supply chain for maize and tomatoes.

The system has five main layers:

1. UI layer in `AgriTwinZM.java`
2. Crop domain models in `Maize.java` and `Tomato.java`
3. Simulation and market logic in `SupplyDemandEngine.java`
4. Persistence layer in `SimulationDataManager.java`
5. Database layer in `DatabaseManager.java`

## High-Level Flowchart
```mermaid
flowchart TD
    A[User opens app] --> B[AgriTwinZM.start]
    B --> C[Load default crop state]
    C --> D[Build JavaFX shell]
    D --> E[Show dashboard]

    E --> F[User selects module]
    F --> G[Dashboard / Simulation / Maize / Tomato / Storage / Policy / Charts / Reports / Scenarios]

    G --> H[User edits inputs]
    H --> I{Simulation run?}
    I -- No --> J[Render screen only]
    I -- Yes --> K[Validate inputs]
    K --> L[Create scenario crop copies]
    L --> M[SupplyDemandEngine.calculateMaize]
    L --> N[SupplyDemandEngine.calculateTomato]
    M --> O[Price, surplus, shortage, waste]
    N --> O
    O --> P[Compute food security score]
    P --> Q[Update UI cards, KPIs, recommendations]
    Q --> R[Advance month and year]
    R --> S[Append simulation log]

    F --> T{Save or Load?}
    T -- Save file --> U[SimulationDataManager.saveSimulation]
    T -- Load file --> V[SimulationDataManager.loadSimulation]
    T -- Save DB --> W[SimulationDataManager.saveSimulationToDatabase]
    T -- Load DB --> X[SimulationDataManager.loadSimulationFromDatabase]
    X --> Y[DatabaseManager.loadLatestState]
    W --> Z[DatabaseManager.saveState]
```

## Detailed Runtime Flow

### 1. Application Startup
- `AgriTwinZM.start(...)` runs when the app launches.
- Default maize and tomato objects are created.
- The main layout is assembled:
  - top bar
  - sidebar
  - content area
  - status bar
- The dashboard is shown first.

### 2. Navigation
- The sidebar calls screen methods such as:
  - `showDashboard()`
  - `showSimulation()`
  - `showMaize()`
  - `showTomato()`
  - `showStorage()`
  - `showPolicy()`
  - `showCharts()`
  - `showReports()`
  - `showScenariosRefined()`

### 3. Simulation Flow
- The user enters demand and time-to-market inputs.
- The UI validates values before running.
- Temporary scenario copies of crops are created.
- `SupplyDemandEngine` calculates:
  - available supply
  - surplus or shortage
  - waste
  - adjusted price
  - revenue
- Food security is recalculated from:
  - maize coverage
  - tomato coverage
  - reserve stock
  - waste
  - nutrition retention
  - affordability
- Results are then rendered in the UI.

### 4. Crop Logic

#### Maize
- Storage losses are simulated monthly.
- Moisture above the safe threshold increases loss.
- Prices respond to oversupply or shortage.
- Storage capacity influences surplus waste.

#### Tomato
- Spoilage depends on:
  - storage type
  - temperature
  - days before sale
- Prices respond to shortage or oversupply after spoilage.
- Revenue is crate-based.

### 5. Persistence Flow

#### Save to File
- UI calls `SimulationDataManager.saveSimulation(...)`
- The state is written to `agritwin_save.txt`

#### Load from File
- UI calls `SimulationDataManager.loadSimulation()`
- The text file is parsed
- New crop objects are rebuilt

#### Save to Database
- UI calls `SimulationDataManager.saveSimulationToDatabase(...)`
- `DatabaseManager.saveState(...)` inserts a row into SQLite

#### Load from Database
- UI calls `SimulationDataManager.loadSimulationFromDatabase()`
- `DatabaseManager.loadLatestState()` restores the most recent row

### 6. Reporting and History
- Simulation runs append logs to `agritwin_log.txt`
- Chart history is stored in crop/engine history arrays
- CSV export uses the accumulated simulation history

## Key Data Objects

### `Maize`
- production volume
- storage capacity
- moisture level
- price per ton
- monthly loss percentage
- current stock

### `Tomato`
- production volume
- shelf life
- storage type
- spoilage rate
- market price per crate
- temperature

### `SupplyResult`
- commodity
- supply
- demand
- surplus
- shortage
- waste
- revenue
- adjusted price
- price change percent
- market status

## Reasonableness / Validation Layer
The app now guards against several unrealistic inputs:

- negative demand is clamped to zero in `SupplyDemandEngine`
- days before sale are bounded by shelf life
- maize production, storage, stock, and loss values are clamped to sensible ranges
- tomato production, price, spoilage rate, and storage type are normalized
- prices are clipped to policy floors and ceilings

## Suggested Future Extension
If the project grows further, a clean architecture split would be:

- `ui/` for JavaFX screens
- `domain/` for crop models
- `service/` for simulation logic
- `persistence/` for file and database handling
- `reporting/` for export and flow documents
