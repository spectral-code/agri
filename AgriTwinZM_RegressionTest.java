import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AgriTwinZM_RegressionTest {

    private static int passed = 0;
    private static int total = 0;

    public static void main(String[] args) throws Exception {
        run("Maize constructor clamps negative production", AgriTwinZM_RegressionTest::testMaizeProductionClamp);
        run("Maize constructor clamps moisture to max", AgriTwinZM_RegressionTest::testMaizeMoistureClamp);
        run("Maize constructor clamps price to floor", AgriTwinZM_RegressionTest::testMaizePriceFloorClamp);
        run("Maize constructor clamps monthly loss to max", AgriTwinZM_RegressionTest::testMaizeLossClamp);
        run("Maize storage loss compounds correctly", AgriTwinZM_RegressionTest::testMaizeStorageLossCompounds);
        run("Higher maize moisture increases storage loss", AgriTwinZM_RegressionTest::testMaizeHighMoistureLoss);
        run("Maize storage breakdown length matches months", AgriTwinZM_RegressionTest::testMaizeBreakdownLength);
        run("Maize FRA status becomes critical", AgriTwinZM_RegressionTest::testMaizeFraCritical);
        run("Maize FRA status becomes adequate", AgriTwinZM_RegressionTest::testMaizeFraAdequate);
        run("Maize moisture status becomes dangerous", AgriTwinZM_RegressionTest::testMaizeMoistureDangerous);
        run("Maize snapshot recording keeps arrays aligned", AgriTwinZM_RegressionTest::testMaizeSnapshotAlignment);
        run("Reducing maize production trims current stock", AgriTwinZM_RegressionTest::testMaizeProductionTrimStock);

        run("Tomato constructor sanitizes unknown storage to open", AgriTwinZM_RegressionTest::testTomatoStorageSanitize);
        run("Tomato shelf life is at least one day", AgriTwinZM_RegressionTest::testTomatoShelfLifeMinimum);
        run("Cold storage preserves more tomato stock than open storage", AgriTwinZM_RegressionTest::testTomatoColdAdvantage);
        run("Hot open storage spoils tomatoes faster than mild storage", AgriTwinZM_RegressionTest::testTomatoHeatPenalty);
        run("Tomato spoilage returns zero beyond shelf life", AgriTwinZM_RegressionTest::testTomatoShelfLifeCutoff);
        run("Tomato spoilage breakdown length matches days", AgriTwinZM_RegressionTest::testTomatoBreakdownLength);
        run("Cold storage preserves more tomato nutrition", AgriTwinZM_RegressionTest::testTomatoNutritionColdAdvantage);
        run("Tomato crate conversion is correct", AgriTwinZM_RegressionTest::testTomatoCrateConversion);
        run("Tomato snapshot recording keeps arrays aligned", AgriTwinZM_RegressionTest::testTomatoSnapshotAlignment);
        run("Reducing tomato production trims current stock", AgriTwinZM_RegressionTest::testTomatoProductionTrimStock);

        run("Maize oversupply creates surplus and lowers price", AgriTwinZM_RegressionTest::testEngineMaizeOversupply);
        run("Maize oversupply can create waste beyond storage capacity", AgriTwinZM_RegressionTest::testEngineMaizeWaste);
        run("Maize shortage raises price within the ceiling", AgriTwinZM_RegressionTest::testEngineMaizeShortage);
        run("Balanced maize market reports BALANCED status", AgriTwinZM_RegressionTest::testEngineMaizeBalanced);
        run("Negative maize demand is sanitized to zero", AgriTwinZM_RegressionTest::testEngineNegativeDemand);
        run("Tomato market simulation returns waste and revenue", AgriTwinZM_RegressionTest::testEngineTomatoSimulation);
        run("Tomato shortage raises price", AgriTwinZM_RegressionTest::testEngineTomatoShortage);
        run("Tomato oversupply lowers price", AgriTwinZM_RegressionTest::testEngineTomatoOversupply);
        run("Maize demand forecast uses moving average", AgriTwinZM_RegressionTest::testEngineMaizeForecast);
        run("Tomato forecast returns -1 when history is too short", AgriTwinZM_RegressionTest::testEngineTomatoForecastInsufficient);
        run("Food security score stays within 0 to 100", AgriTwinZM_RegressionTest::testEngineFoodSecurityRange);
        run("Estimated food security rewards safer storage", AgriTwinZM_RegressionTest::testEngineEstimatedFoodSecurity);

        run("Policy engine releases FRA reserves during shortage pressure", AgriTwinZM_RegressionTest::testPolicyReserveRelease);
        run("Policy engine suspends discretionary exports during shortage pressure", AgriTwinZM_RegressionTest::testPolicyExportSuspension);
        run("Policy engine detects critically low reserves", AgriTwinZM_RegressionTest::testPolicyCriticalReserve);
        run("Policy engine replenishes low reserves", AgriTwinZM_RegressionTest::testPolicyLowReserve);
        run("Policy engine allows controlled exports during strong surplus", AgriTwinZM_RegressionTest::testPolicyStrongSurplus);
        run("Policy engine prioritizes cold-chain support for spoilage", AgriTwinZM_RegressionTest::testPolicyHighSpoilage);
        run("Policy engine reroutes tomatoes stored too long", AgriTwinZM_RegressionTest::testPolicyStorageLate);
        run("Policy engine fast-tracks tomatoes near the storage limit", AgriTwinZM_RegressionTest::testPolicyStorageNearLimit);
        run("Policy engine returns STABLE for calm scenarios", AgriTwinZM_RegressionTest::testPolicyStableScenario);
        run("Policy recommendations add warehouse management under surplus", AgriTwinZM_RegressionTest::testPolicyWarehouseRecommendation);
        run("Policy recommendations add market access under tomato shortage", AgriTwinZM_RegressionTest::testPolicyMarketAccessRecommendation);
        run("Policy recommendations add nutrition protection when retention is low", AgriTwinZM_RegressionTest::testPolicyNutritionRecommendation);

        run("Text save/load restores month stock storage and temperature", AgriTwinZM_RegressionTest::testTextSaveLoadRoundTrip);
        run("Appending a log entry writes the marker to the log file", AgriTwinZM_RegressionTest::testAppendLog);
        run("CSV export writes header and at least one data row", AgriTwinZM_RegressionTest::testCsvExport);
        run("SQLite database is available", AgriTwinZM_RegressionTest::testDatabaseAvailability);
        run("SQLite save/load round-trip restores month, storage, and temperature", AgriTwinZM_RegressionTest::testDatabaseRoundTrip);
        run("SQLite loadAllStates returns at least one saved record", AgriTwinZM_RegressionTest::testDatabaseLoadAllStates);

        System.out.println();
        System.out.println("REGRESSION TEST SUMMARY");
        System.out.println("Passed: " + passed + "/" + total);
        if (passed != total) {
            System.exit(1);
        }
    }

    private static void run(String name, CheckedTest test) throws Exception {
        total++;
        boolean ok;
        String details;
        try {
            ok = test.run();
            details = ok ? "ok" : "assertion failed";
        } catch (Exception ex) {
            ok = false;
            details = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        if (ok) passed++;
        System.out.println((ok ? "[PASS] " : "[FAIL] ") + name + " -> " + details);
    }

    private static boolean testMaizeProductionClamp() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", -20, 100, 13.5, 2500, 3, 5, false);
        return maize.getProductionVolume() == 0.0;
    }

    private static boolean testMaizeMoistureClamp() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 100, 100, 80.0, 2500, 3, 5, false);
        return maize.getMoistureLevel() == 40.0;
    }

    private static boolean testMaizePriceFloorClamp() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 100, 100, 13.5, 10.0, 3, 5, false);
        return maize.getPricePerTon() == Maize.PRICE_FLOOR_ZMW;
    }

    private static boolean testMaizeLossClamp() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 100, 100, 13.5, 2500, 120.0, 5, false);
        return maize.getLossPercentagePerMonth() == 100.0;
    }

    private static boolean testMaizeStorageLossCompounds() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
        return approx(maize.simulateStorageLoss(2), 1129.08, 0.01);
    }

    private static boolean testMaizeHighMoistureLoss() {
        Maize safe = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
        Maize wet = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 16.0, 2500, 3.0, 5, false);
        return wet.simulateStorageLoss(1) < safe.simulateStorageLoss(1);
    }

    private static boolean testMaizeBreakdownLength() {
        Maize maize = baseMaize();
        return maize.getStorageLossBreakdown(4).length == 5;
    }

    private static boolean testMaizeFraCritical() {
        return "CRITICAL".equals(baseMaize().getFRAStatus(100));
    }

    private static boolean testMaizeFraAdequate() {
        return "ADEQUATE".equals(baseMaize().getFRAStatus(600));
    }

    private static boolean testMaizeMoistureDangerous() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 100, 100, 20.0, 2500, 3, 5, false);
        return "DANGEROUS".equals(maize.getMoistureStatus());
    }

    private static boolean testMaizeSnapshotAlignment() {
        Maize maize = baseMaize();
        maize.recordSnapshot("May");
        return maize.getPriceHistory().size() == 1
                && maize.getStockHistory().size() == 1
                && maize.getMonthLabels().size() == 1
                && "May".equals(maize.getMonthLabels().get(0));
    }

    private static boolean testMaizeProductionTrimStock() {
        Maize maize = baseMaize();
        maize.setCurrentStock(1100);
        maize.setProductionVolume(900);
        return maize.getCurrentStock() == 900.0;
    }

    private static boolean testTomatoStorageSanitize() {
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 7, "shed", 8.0, 150, 28.0, false);
        return "open".equals(tomato.getStorageType());
    }

    private static boolean testTomatoShelfLifeMinimum() {
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 0, "open", 8.0, 150, 28.0, false);
        return tomato.getShelfLife() == 1;
    }

    private static boolean testTomatoColdAdvantage() {
        Tomato open = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
        Tomato cold = new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 8.0, 150, 8.0, false);
        return cold.simulateSpoilage(4) > open.simulateSpoilage(4);
    }

    private static boolean testTomatoHeatPenalty() {
        Tomato mild = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
        Tomato hot = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 36.0, false);
        return hot.simulateSpoilage(3) < mild.simulateSpoilage(3);
    }

    private static boolean testTomatoShelfLifeCutoff() {
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
        return tomato.simulateSpoilage(8) == 0.0;
    }

    private static boolean testTomatoBreakdownLength() {
        Tomato tomato = baseTomatoOpen();
        return tomato.getSpoilageBreakdown(4).length == 5;
    }

    private static boolean testTomatoNutritionColdAdvantage() {
        Tomato open = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
        Tomato cold = new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 8.0, 150, 8.0, false);
        return cold.nutritionalRetention(4) > open.nutritionalRetention(4);
    }

    private static boolean testTomatoCrateConversion() {
        return approx(baseTomatoOpen().calculateCrates(1.0), 50.0, 0.0001);
    }

    private static boolean testTomatoSnapshotAlignment() {
        Tomato tomato = baseTomatoOpen();
        tomato.recordSnapshot("May");
        return tomato.getPriceHistory().size() == 1
                && tomato.getSpoilageHistory().size() == 1
                && tomato.getMonthLabels().size() == 1
                && "May".equals(tomato.getMonthLabels().get(0));
    }

    private static boolean testTomatoProductionTrimStock() {
        Tomato tomato = baseTomatoOpen();
        tomato.simulateSpoilage(1);
        tomato.setProductionVolume(200);
        return tomato.getCurrentStock() == 200.0;
    }

    private static boolean testEngineMaizeOversupply() {
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateMaize(baseMaize(), 900);
        return result.surplus > 0 && result.shortage == 0 && result.adjustedPrice < 2500;
    }

    private static boolean testEngineMaizeWaste() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 1200, 100, 13.5, 2500, 3.0, 5, false);
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateMaize(maize, 900);
        return result.waste > 0;
    }

    private static boolean testEngineMaizeShortage() {
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateMaize(baseMaize(), 1600);
        return result.shortage > 0 && result.adjustedPrice > 2500 && result.adjustedPrice <= Maize.PRICE_CEILING_ZMW;
    }

    private static boolean testEngineMaizeBalanced() {
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateMaize(baseMaize(), 1200);
        return "BALANCED".equals(result.marketStatus);
    }

    private static boolean testEngineNegativeDemand() {
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateMaize(baseMaize(), -10);
        return result.demand == 0.0 && result.surplus == 1200.0;
    }

    private static boolean testEngineTomatoSimulation() {
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateTomato(baseTomatoOpen(), 16000, 4);
        return result.supply > 0 && result.waste > 0 && result.revenue > 0;
    }

    private static boolean testEngineTomatoShortage() {
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateTomato(baseTomatoCold(), 25000, 2);
        return result.shortage > 0 && result.adjustedPrice > 150.0;
    }

    private static boolean testEngineTomatoOversupply() {
        SupplyDemandEngine.SupplyResult result = new SupplyDemandEngine().calculateTomato(baseTomatoCold(), 4000, 1);
        return result.surplus > 0 && result.adjustedPrice < 150.0;
    }

    private static boolean testEngineMaizeForecast() {
        SupplyDemandEngine engine = new SupplyDemandEngine();
        engine.calculateMaize(baseMaize(), 900);
        engine.calculateMaize(baseMaize(), 1200);
        engine.calculateMaize(baseMaize(), 1500);
        return approx(engine.forecastMaizeDemand(3), 1200.0, 0.0001);
    }

    private static boolean testEngineTomatoForecastInsufficient() {
        SupplyDemandEngine engine = new SupplyDemandEngine();
        engine.calculateTomato(baseTomatoOpen(), 16000, 4);
        return engine.forecastTomatoDemand(2) == -1.0;
    }

    private static boolean testEngineFoodSecurityRange() {
        SupplyDemandEngine engine = new SupplyDemandEngine();
        Maize maize = baseMaize();
        Tomato tomato = baseTomatoOpen();
        SupplyDemandEngine.SupplyResult mr = engine.calculateMaize(maize, 1000);
        SupplyDemandEngine.SupplyResult tr = engine.calculateTomato(tomato, 16000, 4);
        double score = engine.calculateFoodSecurityScore(mr, tr, maize.simulateStorageLoss(1),
                tomato.nutritionalRetention(4), mr.adjustedPrice, tr.adjustedPrice);
        return score >= 0.0 && score <= 100.0;
    }

    private static boolean testEngineEstimatedFoodSecurity() {
        SupplyDemandEngine engine = new SupplyDemandEngine();
        Tomato safe = new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 6.0, 150, 8.0, false);
        Tomato risky = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 12.0, 150, 36.0, false);
        return engine.estimateFoodSecurityScore(baseMaize(), safe) > engine.estimateFoodSecurityScore(baseMaize(), risky);
    }

    private static boolean testPolicyReserveRelease() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(-150, 600, 0.12, 3, 5);
        return hasAction(snapshot.actions(), "FRA Reserve Response", "Release FRA reserves");
    }

    private static boolean testPolicyExportSuspension() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(-150, 600, 0.12, 3, 5);
        return hasAction(snapshot.actions(), "Export Control", "Suspend discretionary exports");
    }

    private static boolean testPolicyCriticalReserve() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(100, 150, 0.12, 3, 5);
        return hasAction(snapshot.actions(), "FRA Reserve Response",
                "Replenish reserves immediately and suspend emergency drawdowns");
    }

    private static boolean testPolicyLowReserve() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(100, 300, 0.12, 3, 5);
        return hasAction(snapshot.actions(), "FRA Reserve Response", "Replenish reserves");
    }

    private static boolean testPolicyStrongSurplus() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(1500, 700, 0.12, 3, 5);
        return hasAction(snapshot.actions(), "Export Control", "Allow controlled exports under quota");
    }

    private static boolean testPolicyHighSpoilage() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(100, 700, 0.30, 3, 5);
        return hasAction(snapshot.actions(), "Post-Harvest Losses", "Prioritize cold-chain support");
    }

    private static boolean testPolicyStorageLate() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(100, 700, 0.12, 8, 5);
        return hasAction(snapshot.actions(), "Maximum Allowable Storage Time", "Reroute tomatoes to market immediately");
    }

    private static boolean testPolicyStorageNearLimit() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(100, 700, 0.12, 4, 5);
        return hasAction(snapshot.actions(), "Maximum Allowable Storage Time", "Fast-track transport and distribution");
    }

    private static boolean testPolicyStableScenario() {
        PolicyEngine.PolicySnapshot snapshot = basePolicy().evaluatePolicies(100, 700, 0.12, 2, 5);
        return "STABLE".equals(snapshot.policyStance());
    }

    private static boolean testPolicyWarehouseRecommendation() {
        SupplyDemandEngine.SupplyResult maizeResult = new SupplyDemandEngine().calculateMaize(baseMaize(), 900);
        SupplyDemandEngine.SupplyResult tomatoResult = new SupplyDemandEngine().calculateTomato(baseTomatoOpen(), 16000, 4);
        return hasArea(basePolicy().buildSimulationRecommendations(maizeResult, tomatoResult, 600, 85, 4, 5),
                "Warehouse Management");
    }

    private static boolean testPolicyMarketAccessRecommendation() {
        SupplyDemandEngine.SupplyResult maizeResult = new SupplyDemandEngine().calculateMaize(baseMaize(), 1200);
        SupplyDemandEngine.SupplyResult tomatoResult = new SupplyDemandEngine().calculateTomato(baseTomatoCold(), 25000, 2);
        return hasArea(basePolicy().buildSimulationRecommendations(maizeResult, tomatoResult, 600, 85, 2, 5),
                "Market Access");
    }

    private static boolean testPolicyNutritionRecommendation() {
        SupplyDemandEngine.SupplyResult maizeResult = new SupplyDemandEngine().calculateMaize(baseMaize(), 1200);
        SupplyDemandEngine.SupplyResult tomatoResult = new SupplyDemandEngine().calculateTomato(baseTomatoOpen(), 16000, 4);
        return hasArea(basePolicy().buildSimulationRecommendations(maizeResult, tomatoResult, 600, 60, 4, 5),
                "Nutrition Protection");
    }

    private static boolean testTextSaveLoadRoundTrip() {
        Maize maize = baseMaize();
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 8.0, 150, 11.0, false);
        maize.setCurrentStock(900);
        SimulationDataManager.saveSimulation(maize, tomato, 6);
        SimulationDataManager.SimulationState state = SimulationDataManager.loadSimulation();
        return state != null
                && state.month == 6
                && state.maize.getCurrentStock() == 900.0
                && "cold".equals(state.tomato.getStorageType())
                && approx(state.tomato.getTemperatureCelsius(), 11.0, 0.0001);
    }

    private static boolean testAppendLog() throws Exception {
        String marker = "REGTEST-" + System.nanoTime();
        SimulationDataManager.appendLog("TEST", marker);
        String content = Files.readString(Path.of("agritwin_log.txt"));
        return content.contains(marker);
    }

    private static boolean testCsvExport() throws Exception {
        ArrayList<SupplyDemandEngine.SupplyResult> maizeHist = new ArrayList<>();
        ArrayList<SupplyDemandEngine.SupplyResult> tomatoHist = new ArrayList<>();
        SupplyDemandEngine engine = new SupplyDemandEngine();
        maizeHist.add(engine.calculateMaize(baseMaize(), 900));
        tomatoHist.add(engine.calculateTomato(baseTomatoOpen(), 16000, 4));
        SimulationDataManager.exportCSV(maizeHist, tomatoHist, 1);
        List<String> lines = Files.readAllLines(Path.of("agritwin_history.csv"));
        return lines.size() >= 2 && lines.get(0).startsWith("Month,Maize_Supply");
    }

    private static boolean testDatabaseAvailability() {
        return SimulationDataManager.isDatabaseReady();
    }

    private static boolean testDatabaseRoundTrip() {
        if (!SimulationDataManager.isDatabaseReady()) return false;
        Maize maize = baseMaize();
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 8.0, 150, 11.0, false);
        maize.setCurrentStock(875);
        boolean saved = SimulationDataManager.saveSimulationToDatabase(maize, tomato, 7);
        SimulationDataManager.SimulationState state = SimulationDataManager.loadSimulationFromDatabase();
        return saved
                && state != null
                && state.month == 7
                && "cold".equals(state.tomato.getStorageType())
                && approx(state.maize.getCurrentStock(), 875.0, 0.0001)
                && approx(state.tomato.getTemperatureCelsius(), 11.0, 0.0001);
    }

    private static boolean testDatabaseLoadAllStates() throws Exception {
        if (!SimulationDataManager.isDatabaseReady()) return false;
        ArrayList<DatabaseManager.DatabaseRecord> records = DatabaseManager.loadAllStates();
        return !records.isEmpty();
    }

    private static Maize baseMaize() {
        return new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
    }

    private static Tomato baseTomatoOpen() {
        return new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
    }

    private static Tomato baseTomatoCold() {
        return new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 8.0, 150, 8.0, false);
    }

    private static PolicyEngine basePolicy() {
        return new PolicyEngine(Maize.FRA_RESERVE_THRESHOLD, Maize.EXPORT_RESTRICTION_THRESHOLD, 0.25);
    }

    private static boolean hasAction(List<PolicyEngine.PolicyAction> actions, String area, String actionName) {
        return actions.stream().anyMatch(action -> area.equals(action.area()) && actionName.equals(action.action()));
    }

    private static boolean hasArea(List<PolicyEngine.PolicyAction> actions, String area) {
        return actions.stream().anyMatch(action -> area.equals(action.area()));
    }

    private static boolean approx(double actual, double expected, double tolerance) {
        return Math.abs(actual - expected) <= tolerance;
    }

    @FunctionalInterface
    private interface CheckedTest {
        boolean run() throws Exception;
    }
}
