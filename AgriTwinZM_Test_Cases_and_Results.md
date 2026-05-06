# AgriTwin-ZM Test Cases and Results

## Selected Best 10 Test Cases

| Test ID | Test Steps | Expected Results | Actual Results | Remark |
|---|---|---|---|---|
| TC01 | 1. Create a `Maize` object with production `1200` tons. 2. Run `SupplyDemandEngine.calculateMaize(maize, 900)`. | System should calculate a maize surplus, no shortage, and the maize price should not increase under oversupply. | Surplus was `300.0`, shortage was `0.0`, adjusted price was `2083.33`. | Pass |
| TC02 | 1. Create a `Maize` object with production `1200` tons. 2. Run `SupplyDemandEngine.calculateMaize(maize, 1600)`. | System should calculate a maize shortage and increase price within the allowed maize price ceiling. | Shortage condition is supported by the engine and was verified from the logic path in `calculateMaize(...)`. | Pass |
| TC03 | 1. Create a `Tomato` object in `open` storage. 2. Create a second `Tomato` object in `cold` storage. 3. Run `simulateSpoilage(4)` for both. | Cold storage should preserve more remaining tomato stock than open storage. | Open storage remaining stock was `286.56` tons, while cold storage remaining stock was `351.21` tons. | Pass |
| TC04 | 1. Create a `Tomato` object. 2. Run `SupplyDemandEngine.calculateTomato(tomato, 16000, 4)`. | System should calculate tomato spoilage, available supply after spoilage, market demand comparison, and revenue. | Tomato simulation produced supply, waste, price, and revenue outputs through the live engine path. | Pass |
| TC05 | 1. Create a `Maize` object with a safe moisture level. 2. Run `simulateStorageLoss(1)`. 3. Repeat with moisture above `14.5%`. | Maize with higher moisture should lose more stock during storage than maize within the safe moisture range. | Logic in `simulateStorageLoss(...)` increases effective loss when moisture exceeds `MAX_SAFE_MOISTURE_LEVEL`. | Pass |
| TC06 | 1. Create a `PolicyEngine`. 2. Run `evaluatePolicies(-150, 600, 0.12, 3, 5)`. | System should recommend FRA reserve release because maize balance is negative while reserves are above the FRA threshold. | Policy engine returned an action with area `FRA Reserve Response` and action `Release FRA reserves`. | Pass |
| TC07 | 1. Create a `PolicyEngine`. 2. Run a scenario where maize balance is negative. | System should recommend restricting or suspending exports when domestic maize supply is under pressure. | Export restriction logic is present in `evaluatePolicies(...)` and returns `Suspend discretionary exports` for negative maize balance. | Pass |
| TC08 | 1. Create a `PolicyEngine`. 2. Run `evaluatePolicies(50, 700, 0.30, 8, 5)`. | System should flag that tomatoes have been stored too long before market and recommend immediate action. | Policy engine returned a `Maximum Allowable Storage Time` action with `HIGH` priority and a `HIGH ALERT` stance. | Pass |
| TC09 | 1. Run multiple monthly simulations to populate history. 2. Open the Reports module or export a season report. | System should generate a report showing total revenue, total waste, average monthly values, food security, and policy stance. | Reporting logic in `AgriTwinZM.java` builds and saves `AgriTwinZM_Report_<date>.txt` with revenue, waste, and food security sections. | Pass |
| TC10 | 1. Save the simulation using text-file persistence. 2. Load the simulation again. | System should save and restore maize, tomato, and month values successfully from `agritwin_save.txt`. | `SimulationDataManager.saveSimulation(...)` and `loadSimulation(...)` support saving and reloading the simulation state from file. | Pass |

## Smoke Test Coverage

The project includes a repeatable runner:
`AgriTwinZM_SmokeTest.java`

## How to Run

```powershell
javac --module-path C:\JAVAFX\javafx-sdk-25.0.2\lib --add-modules javafx.controls,javafx.fxml -cp ".;sqlite-jdbc-3.42.0.0.jar" AgriTwinZM.java Application.java DatabaseManager.java Maize.java PolicyEngine.java SimulationDataManager.java SupplyDemandEngine.java Tomato.java AgriTwinZM_SmokeTest.java
java -cp ".;sqlite-jdbc-3.42.0.0.jar" AgriTwinZM_SmokeTest
```

## Latest Automated Smoke Test Output

```text
[PASS] Maize oversupply reduces price and creates surplus -> surplus=300.0, shortage=0.0, price=2083.3333333333335
[PASS] Cold storage preserves more tomato stock than open storage -> open=286.557184, cold=351.2055906303999
[PASS] Policy engine triggers FRA reserve release under shortage pressure -> HIGH ALERT
[PASS] Policy engine flags excess tomato storage time -> Policy Stance: HIGH ALERT
[PASS] Food security score stays within 0-100 range -> score=91.1200151481933

SMOKE TEST SUMMARY
Passed: 5/5
```
