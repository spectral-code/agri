# AgriTwin-ZM Assignment Alignment

## Requirement Coverage

### Commodity Simulation Module
- `Maize.java`
  - production volume
  - storage capacity
  - moisture level
  - price per ton
  - loss percentage per month
- `Tomato.java`
  - production volume
  - shelf life
  - storage type
  - spoilage rate
  - market price per crate

### Supply-Demand Engine
- `SupplyDemandEngine.java`
  - accepts demand inputs
  - calculates surplus, shortage, waste, revenue
  - adjusts price under oversupply and shortage

### Storage and Loss Simulation
- `Maize.simulateStorageLoss(...)`
- `Maize.getStorageLossBreakdown(...)`
- `Tomato.simulateSpoilage(...)`
- `Tomato.getSpoilageBreakdown(...)`
- `Tomato.nutritionalRetention(...)`

### Basic Policy Simulation
- `PolicyEngine.java`
  - FRA reserve threshold logic
  - export restriction logic
  - maximum allowable tomato storage time rule
  - cold-chain / post-harvest loss rule
- `AgriTwinZM.java`
  - live Policy module
  - custom policy checker
  - policy-aware recommendations in simulation results

### Reporting Dashboard
- `AgriTwinZM.java`
  - season report
  - revenue history
  - waste analysis
  - policy brief
  - food security indicator
- `SimulationDataManager.java`
  - `.txt` export
  - `.csv` export

### Technical Requirements
- Java: yes
- OOP: yes
- Arrays / `ArrayList`: yes
- File handling: yes
- Modular class structure: yes

### Bonus Features
- JavaFX GUI: yes
- Charts: yes
- SQLite: yes

## A+ Positioning Notes
- The project goes beyond the minimum brief by adding:
  - JavaFX dashboard
  - charting
  - SQLite persistence
  - structured policy-decision support
  - dedicated smoke-test runner
  - SDLC support documents
