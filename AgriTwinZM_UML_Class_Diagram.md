# AgriTwin-ZM UML Class Diagram

```mermaid
classDiagram
    class AgriTwinZM {
        -Maize maize
        -Tomato tomato
        -SupplyDemandEngine engine
        -PolicyEngine policyEngine
        -ArrayList~SupplyResult~ maizeHist
        -ArrayList~SupplyResult~ tomatoHist
        +start(Stage stage)
        +showDashboard()
        +showSimulation()
        +showPolicyV2()
        +showReports()
    }

    class Maize {
        +simulateStorageLoss(months)
        +getStorageLossBreakdown(months)
        +getFRAStatus(stock)
        +getMoistureStatus()
    }

    class Tomato {
        +simulateSpoilage(days)
        +getSpoilageBreakdown(days)
        +nutritionalRetention(days)
        +calculateCrates(volumeTons)
    }

    class SupplyDemandEngine {
        +calculateMaize(maize, demand)
        +calculateTomato(tomato, demandCrates, daysBeforeSale)
        +calculateFoodSecurityScore(...)
    }

    class PolicyEngine {
        +evaluatePolicies(...)
        +buildSimulationRecommendations(...)
    }

    class SimulationDataManager {
        +saveSimulation(...)
        +loadSimulation()
        +saveSimulationToDatabase(...)
        +loadSimulationFromDatabase()
        +exportCSV(...)
    }

    class DatabaseManager {
        +initialize()
        +saveState(...)
        +loadLatestState()
        +loadAllStates()
    }

    AgriTwinZM --> Maize
    AgriTwinZM --> Tomato
    AgriTwinZM --> SupplyDemandEngine
    AgriTwinZM --> PolicyEngine
    AgriTwinZM --> SimulationDataManager
    SimulationDataManager --> DatabaseManager
    SupplyDemandEngine ..> Maize
    SupplyDemandEngine ..> Tomato
```

## Design Notes
- `AgriTwinZM` is the presentation and orchestration layer.
- `Maize` and `Tomato` hold commodity-specific state and formulas.
- `SupplyDemandEngine` performs market simulation.
- `PolicyEngine` evaluates government-style rules and recommendations.
- `SimulationDataManager` and `DatabaseManager` handle persistence.
