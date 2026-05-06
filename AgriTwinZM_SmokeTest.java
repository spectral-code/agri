public class AgriTwinZM_SmokeTest {

    public static void main(String[] args) {
        int passed = 0;
        int total = 0;

        total++;
        if (testMaizeOversupply()) passed++;

        total++;
        if (testTomatoColdStorageAdvantage()) passed++;

        total++;
        if (testMaizeShortageRaisesPrice()) passed++;

        total++;
        if (testTomatoMarketSimulation()) passed++;

        total++;
        if (testMoistureIncreasesMaizeStorageLoss()) passed++;

        total++;
        if (testPolicyReserveTrigger()) passed++;

        total++;
        if (testPolicyExportSuspensionTrigger()) passed++;

        total++;
        if (testPolicyStorageTimeTrigger()) passed++;

        total++;
        if (testFoodSecurityScoreRange()) passed++;

        total++;
        if (testSaveLoadRoundTrip()) passed++;

        System.out.println();
        System.out.println("SMOKE TEST SUMMARY");
        System.out.println("Passed: " + passed + "/" + total);
        if (passed != total) {
            System.exit(1);
        }
    }

    static boolean testMaizeOversupply() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
        SupplyDemandEngine engine = new SupplyDemandEngine();
        SupplyDemandEngine.SupplyResult result = engine.calculateMaize(maize, 900);
        boolean pass = result.surplus > 0 && result.shortage == 0 && result.adjustedPrice <= 2500;
        return printResult("Maize oversupply reduces price and creates surplus", pass,
                "surplus=" + result.surplus + ", shortage=" + result.shortage + ", price=" + result.adjustedPrice);
    }

    static boolean testTomatoColdStorageAdvantage() {
        Tomato open = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
        Tomato cold = new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 8.0, 150, 8.0, false);
        double openRemaining = open.simulateSpoilage(4);
        double coldRemaining = cold.simulateSpoilage(4);
        boolean pass = coldRemaining > openRemaining;
        return printResult("Cold storage preserves more tomato stock than open storage", pass,
                "open=" + openRemaining + ", cold=" + coldRemaining);
    }

    static boolean testMaizeShortageRaisesPrice() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
        SupplyDemandEngine engine = new SupplyDemandEngine();
        SupplyDemandEngine.SupplyResult result = engine.calculateMaize(maize, 1600);
        boolean pass = result.shortage > 0 && result.surplus == 0 && result.adjustedPrice > 2500
                && result.adjustedPrice <= Maize.PRICE_CEILING_ZMW;
        return printResult("Maize shortage increases price within policy ceiling", pass,
                "shortage=" + result.shortage + ", price=" + result.adjustedPrice);
    }

    static boolean testTomatoMarketSimulation() {
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
        SupplyDemandEngine engine = new SupplyDemandEngine();
        SupplyDemandEngine.SupplyResult result = engine.calculateTomato(tomato, 16000, 4);
        boolean pass = result.supply > 0 && result.waste > 0 && result.adjustedPrice >= Tomato.PRICE_FLOOR_ZMW
                && result.revenue > 0;
        return printResult("Tomato market simulation returns supply, waste, price, and revenue", pass,
                "supply=" + result.supply + ", waste=" + result.waste + ", price=" + result.adjustedPrice + ", revenue=" + result.revenue);
    }

    static boolean testMoistureIncreasesMaizeStorageLoss() {
        Maize safe = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
        Maize wet = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 16.0, 2500, 3.0, 5, false);
        double safeRemaining = safe.simulateStorageLoss(1);
        double wetRemaining = wet.simulateStorageLoss(1);
        boolean pass = wetRemaining < safeRemaining;
        return printResult("Higher maize moisture causes more storage loss", pass,
                "safe=" + safeRemaining + ", wet=" + wetRemaining);
    }

    static boolean testPolicyReserveTrigger() {
        PolicyEngine policy = new PolicyEngine(Maize.FRA_RESERVE_THRESHOLD, Maize.EXPORT_RESTRICTION_THRESHOLD, 0.25);
        PolicyEngine.PolicySnapshot snapshot = policy.evaluatePolicies(-150, 600, 0.12, 3, 5);
        boolean pass = snapshot.actions().stream().anyMatch(action ->
                action.area().equals("FRA Reserve Response") && action.action().equals("Release FRA reserves"));
        return printResult("Policy engine triggers FRA reserve release under shortage pressure", pass,
                snapshot.policyStance());
    }

    static boolean testPolicyExportSuspensionTrigger() {
        PolicyEngine policy = new PolicyEngine(Maize.FRA_RESERVE_THRESHOLD, Maize.EXPORT_RESTRICTION_THRESHOLD, 0.25);
        PolicyEngine.PolicySnapshot snapshot = policy.evaluatePolicies(-150, 600, 0.12, 3, 5);
        boolean pass = snapshot.actions().stream().anyMatch(action ->
                action.area().equals("Export Control") && action.action().equals("Suspend discretionary exports"));
        return printResult("Policy engine suspends exports during maize shortage pressure", pass,
                snapshot.policyStance());
    }

    static boolean testPolicyStorageTimeTrigger() {
        PolicyEngine policy = new PolicyEngine(Maize.FRA_RESERVE_THRESHOLD, Maize.EXPORT_RESTRICTION_THRESHOLD, 0.25);
        PolicyEngine.PolicySnapshot snapshot = policy.evaluatePolicies(50, 700, 0.30, 8, 5);
        boolean pass = snapshot.actions().stream().anyMatch(action ->
                action.area().equals("Maximum Allowable Storage Time") && action.priority().equals("HIGH"));
        return printResult("Policy engine flags excess tomato storage time", pass,
                snapshot.summaryText().split("\n")[0]);
    }

    static boolean testFoodSecurityScoreRange() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 7, "open", 8.0, 150, 28.0, false);
        SupplyDemandEngine engine = new SupplyDemandEngine();
        SupplyDemandEngine.SupplyResult mr = engine.calculateMaize(maize, 1000);
        SupplyDemandEngine.SupplyResult tr = engine.calculateTomato(tomato, 16000, 4);
        double score = engine.calculateFoodSecurityScore(mr, tr, maize.simulateStorageLoss(1), tomato.nutritionalRetention(4), mr.adjustedPrice, tr.adjustedPrice);
        boolean pass = score >= 0 && score <= 100;
        return printResult("Food security score stays within 0-100 range", pass,
                "score=" + score);
    }

    static boolean testSaveLoadRoundTrip() {
        Maize maize = new Maize("Maize", "SC403", "Lusaka", 1200, 1800, 13.5, 2500, 3.0, 5, false);
        Tomato tomato = new Tomato("Tomato", "Roma", "Central", 400, 7, "cold", 8.0, 150, 8.0, false);
        maize.setCurrentStock(900);
        SimulationDataManager.saveSimulation(maize, tomato, 6);
        SimulationDataManager.SimulationState state = SimulationDataManager.loadSimulation();
        boolean pass = state != null
                && state.month == 6
                && state.maize.getProductionVolume() == 1200
                && state.maize.getCurrentStock() == 900
                && state.tomato.getProductionVolume() == 400
                && state.tomato.getStorageType().equals("cold");
        return printResult("Simulation save/load restores maize, tomato, and month state", pass,
                state == null ? "state=null" : "month=" + state.month + ", maizeStock=" + state.maize.getCurrentStock() + ", tomatoStorage=" + state.tomato.getStorageType());
    }

    static boolean printResult(String name, boolean pass, String details) {
        System.out.println((pass ? "[PASS] " : "[FAIL] ") + name + " -> " + details);
        return pass;
    }
}
