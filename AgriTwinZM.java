
import javafx.animation.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.text.*;
import javafx.stage.*;
import javafx.util.Duration;
import javafx.collections.FXCollections;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;

/**
 * ================================================================
 *  AgriTwinZM.java — MASTER PRESENTATION VERSION
 *  AgriTwin-ZM: Prototype Version 1.0
 *
 *  Version : 1.0 MASTER (Production Build)
 * ================================================================
 */
public class AgriTwinZM extends javafx.application.Application {

    // ─── Dark Theme with Vibrant Accents for Projector ────────────────────
    static final String BG_DARK      = "#1a1a1a";  // Very dark base
    static final String BG_PANEL     = "#2a2a2a";  // Dark panel
    static final String BG_CARD      = "#333333";  // Dark card
    static final String BG_ACCENT    = "#3a3a3a";  // Accent darker grey
    static final String BLUE_PRI     = "#00d4ff";  // Bright cyan primary
    static final String BLUE_BRIGHT  = "#00ff88";  // Bright lime green
    static final String BLUE_LIGHT   = "#ffaa00";  // Vibrant orange
    static final String BLUE_DARK    = "#00ffff";  // Bright cyan dark
    static final String WHITE        = "#ffffff";  // Pure white
    static final String GREY_TEXT    = "#e8e8e8";  // Bright grey text
    static final String GREY_MUT     = "#b0b0b0";  // Medium grey muted
    static final String BORDER       = "#555555";  // Medium grey border
    static final String SHADOW       = "rgba(0,0,0,0.4)"; // Strong shadow

    // Aliases for backward compatibility
    static final String TEXT_PRI     = GREY_TEXT;
    static final String TEXT_MUT     = GREY_MUT;
    static final String GREEN_PRI    = BLUE_PRI;
    static final String GREEN_BRIGHT = BLUE_BRIGHT;
    static final String GREEN_LIGHT  = BLUE_LIGHT;
    static final String GREEN_DARK   = BLUE_DARK;
    static final String GOLD         = BLUE_LIGHT;
    static final String RED          = "#ff6b6b";  // Keep alert red
    static final String ORANGE       = BLUE_DARK;
    static final String CYAN         = BLUE_BRIGHT;
    static final String PURPLE       = BLUE_PRI;

    // ─── Gradient Styles ────────────────────────────────────────
    static final String GRADIENT_BG = "-fx-background-color: radial-gradient(center 25% 10%, radius 90%, #3a3a3a 0%, #2a2a2a 45%, #1a1a1a 100%);";
    static final String GRADIENT_CARD = "-fx-background-color: linear-gradient(to bottom right, #404040 0%, #353535 55%, #2a2a2a 100%);";
    static final String GRADIENT_BUTTON = "-fx-background-color: linear-gradient(to right, #00aaff 0%, #00ffff 100%);";
    static final String GRADIENT_BUTTON_HOVER = "-fx-background-color: linear-gradient(to right, #00ff88 0%, #ffaa00 100%);";
    static final String GRADIENT_PANEL = "-fx-background-color: linear-gradient(to bottom right, #3a3a3a 0%, #2a2a2a 50%, #1f1f1f 100%);";

    // ─── Application State ─────────────────────────────────────
    // These fields represent the current in-memory simulation that the screens display.
    Maize              maize;
    Tomato             tomato;
    SupplyDemandEngine engine  = new SupplyDemandEngine();
    int  currentMonth = 1, simYear = 2026, totalMonths = 0;
    double currentFoodSecurityScore = 74.0;
    double currentNutritionRetention = 100.0;
    double baselineMaizePrice = 2500.0;
    double baselineTomatoPrice = 150.0;
    PolicyEngine.PolicySnapshot currentPolicySnapshot;
    double currentPolicyStockInput = 1200.0;
    double currentPolicySurplusInput = 0.0;
    double currentPolicyTomatoSpoilageRate = 0.0;
    int currentPolicyTomatoDaysToMarket = 4;
    int currentPolicyMaxStorageDays = Tomato.MAX_STORAGE_DAYS_OPEN;

    ArrayList<SupplyDemandEngine.SupplyResult> maizeHist  = new ArrayList<>();
    ArrayList<SupplyDemandEngine.SupplyResult> tomatoHist = new ArrayList<>();

    // ─── UI References ─────────────────────────────────────────
    StackPane contentArea;
    Label     statusLabel, monthBadge;
    Label     topMaizePriceLabel, topTomatoPriceLabel, topMonthsLabel;
    // The active tab pane lets background actions reveal a results tab after work completes.
    TabPane   activeTabsPane;
    SupplyDemandEngine.SupplyResult lastMaizeResult;
    SupplyDemandEngine.SupplyResult lastTomatoResult;
    double lastMaizeDemandInput = 0;
    double lastTomatoDemandInput = 0;
    double lastCombinedRevenue = 0;

    // ════════════════════════════════════════════════════════════
    public static void main(String[] args) { javafx.application.Application.launch(args); }

    @Override
    public void start(Stage stage) {
        loadDefaults();
        // Build the main shell once, then swap center content as the user navigates.
        stage.setTitle("AgriTwin-ZM v1.0 — Zambian Agricultural Supply Chain Digital Twin");
        stage.setWidth(1300);
        stage.setHeight(820);
        stage.setMinWidth(1100);
        stage.setMinHeight(700);

        BorderPane root = new BorderPane();
        root.setStyle(GRADIENT_BG + "-fx-effect: dropshadow(gaussian, " + SHADOW + ", 20, 0, 0, 0);");
        root.setTop(buildTopBar());
        root.setLeft(buildSidebar());
        root.setCenter(buildContent());
        root.setBottom(buildStatusBar());

        stage.setScene(new Scene(root));
        stage.show();
        showOutputs();
    }

    // Default seed data used when the application starts or when no saved state exists.
    void loadDefaults() {
        maize  = new Maize("Zambian White Maize", "SC403", "Lusaka Province",
                1200, 1800, 13.5, 2500, 3.0, 5, false);
        tomato = new Tomato("Local Roma Tomato", "Roma", "Central Province",
                400, 7, "open", 8.0, 150, 28.0, false);
        baselineMaizePrice = maize.getPricePerTon();
        baselineTomatoPrice = tomato.getMarketPricePerCrate();
        currentFoodSecurityScore = engine.estimateFoodSecurityScore(maize, tomato);
        currentNutritionRetention = 100.0;
        currentPolicyTomatoDaysToMarket = Math.min(4, tomato.getShelfLife());
        currentPolicyMaxStorageDays = tomato.getStorageType().equalsIgnoreCase("cold")
                ? Tomato.MAX_STORAGE_DAYS_COLD : Tomato.MAX_STORAGE_DAYS_OPEN;
        updateCurrentPolicySnapshot(0.0, maize.getCurrentStock(), 0.0,
                currentPolicyTomatoDaysToMarket, currentPolicyMaxStorageDays);
    }

    // ════════════════════════════════════════════════════════════
    //  TOP BAR
    // ════════════════════════════════════════════════════════════
    HBox buildTopBar() {
        HBox bar = new HBox(14);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 22, 10, 22));
        bar.setStyle(GRADIENT_PANEL + "-fx-border-color:" + BORDER + ";-fx-border-width:0 0 1 0;" +
                "-fx-effect: dropshadow(gaussian, " + SHADOW + ", 5, 0, 0, 1);");

        // Realistic corn field logo
        StackPane logo = new StackPane();
        logo.setPrefSize(52, 52);
        
        // Background with gradient feel
        Circle bg = new Circle(26, Color.web("#2c3e50"));
        bg.setOpacity(0.95);
        
        // Corn stalks with realistic brown
        javafx.scene.shape.Line stalk1 = new javafx.scene.shape.Line(12, 44, 12, 10);
        stalk1.setStroke(Color.web("#8b7355"));
        stalk1.setStrokeWidth(3);
        
        javafx.scene.shape.Line stalk2 = new javafx.scene.shape.Line(26, 46, 26, 6);
        stalk2.setStroke(Color.web("#7a6247"));
        stalk2.setStrokeWidth(3.5);
        
        javafx.scene.shape.Line stalk3 = new javafx.scene.shape.Line(40, 44, 40, 10);
        stalk3.setStroke(Color.web("#8b7355"));
        stalk3.setStrokeWidth(3);
        
        // Realistic corn cobs (yellow/golden)
        Polygon cob1 = new Polygon(12,20, 8,16, 10,20, 8,24);
        cob1.setFill(Color.web("#f39c12"));
        cob1.setOpacity(0.95);
        
        Polygon cob2L = new Polygon(26,26, 18,22, 20,26, 18,30);
        cob2L.setFill(Color.web("#f1c40f"));
        cob2L.setOpacity(0.95);
        
        Polygon cob2R = new Polygon(26,26, 34,22, 32,26, 34,30);
        cob2R.setFill(Color.web("#f39c12"));
        cob2R.setOpacity(0.95);
        
        // Top grain cluster
        Circle grain1 = new Circle(26, 10, 2.5);
        grain1.setFill(Color.web("#f4d03f"));
        Circle grain2 = new Circle(22, 12, 2);
        grain2.setFill(Color.web("#f1c40f"));
        Circle grain3 = new Circle(30, 12, 2);
        grain3.setFill(Color.web("#f39c12"));
        
        Polygon cob3 = new Polygon(40,20, 44,16, 42,20, 44,24);
        cob3.setFill(Color.web("#f39c12"));
        cob3.setOpacity(0.95);
        
        // Leaves
        Polygon leaf1 = new Polygon(12,24, 6,22, 8,26);
        leaf1.setFill(Color.web("#27ae60"));
        leaf1.setOpacity(0.8);
        
        Polygon leaf2 = new Polygon(26,32, 18,30, 22,34);
        leaf2.setFill(Color.web("#2ecc71"));
        leaf2.setOpacity(0.85);
        
        Polygon leaf3 = new Polygon(40,24, 46,22, 44,26);
        leaf3.setFill(Color.web("#27ae60"));
        leaf3.setOpacity(0.8);
        
        logo.getChildren().addAll(bg, stalk1, stalk2, stalk3, cob1, cob2L, cob2R, grain1, grain2, grain3, cob3, leaf1, leaf2, leaf3);
        
        ScaleTransition st = new ScaleTransition(Duration.seconds(3.0), logo);
        st.setFromX(1); st.setToX(1.08); st.setFromY(1); st.setToY(1.08);
        st.setAutoReverse(true); st.setCycleCount(Animation.INDEFINITE); st.play();

        VBox title = new VBox(1);
        Label t1 = lbl("AgriTwin-ZM", "Verdana", 21, GREEN_BRIGHT, true);
        Label t2 = lbl("Zambian Agricultural Supply Chain Digital Twin", "Verdana", 10, TEXT_MUT, false);
        title.getChildren().addAll(t1, t2);

        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);

        monthBadge = lbl(getMonthName(currentMonth)+" "+simYear, "Verdana", 12, GREEN_BRIGHT, true);
        Label sep1 = lbl("|", "Verdana", 14, BORDER, false);
        topMaizePriceLabel = lbl(String.format("Maize ZMW %.0f/t", maize.getPricePerTon()), "Verdana", 11, GOLD, false);
        Label sep2 = lbl("|", "Verdana", 14, BORDER, false);
        topTomatoPriceLabel = lbl(String.format("Tomato ZMW %.0f/cr", tomato.getMarketPricePerCrate()), "Verdana", 11, GOLD, false);
        Label sep3 = lbl("|", "Verdana", 14, BORDER, false);
        topMonthsLabel = lbl("Months: " + totalMonths, "Verdana", 11, TEXT_MUT, false);

        bar.getChildren().addAll(logo, title, sp, topMaizePriceLabel, sep2, topTomatoPriceLabel, sep3, monthBadge, sep1, topMonthsLabel);
        return bar;
    }

    // ════════════════════════════════════════════════════════════
    //  SIDEBAR
    // ════════════════════════════════════════════════════════════
    VBox buildSidebar() {
        VBox sb = new VBox(3);
        sb.setPrefWidth(215);
        sb.setPadding(new Insets(14, 8, 14, 8));
        sb.setStyle(GRADIENT_PANEL + "-fx-border-color:" + BORDER + ";-fx-border-width:0 1 0 0;" +
                "-fx-effect: dropshadow(gaussian, " + SHADOW + ", 5, 0, 1, 0);");

        Label nav = lbl("NAVIGATION", "Verdana", 9, TEXT_MUT, true);
        nav.setPadding(new Insets(2, 8, 8, 8));
        sb.getChildren().add(nav);

        String[][] items = {
            {"⊞", "Dashboard"},
            {"⊕", "Simulation"},
            {"■", "Maize"},
            {"◼", "Tomato"},
            {"▢", "Storage"},
            {"◯", "Policy"},
            {"◨", "Charts"},
            {"▭", "Reports"},
            {"◎", "Scenarios"},
        };
        Runnable[] actions = {
            this::showDashboard,
            this::showSimulation,
            this::showMaize,
            this::showTomato,
            this::showStorage,
            this::showPolicy,
            this::showCharts,
            this::showReports,
            this::showScenariosRefined,
        };

        for (int i = 0; i < items.length; i++) {
            final int idx = i;
            String displayLabel = switch (idx) {
                case 0 -> "Inputs";
                case 1 -> "Outputs";
                case 5 -> "Policy";
                case 6 -> "Charts";
                case 7 -> "Reports";
                case 8 -> "Scenarios";
                default -> null;
            };
            Runnable displayAction = switch (idx) {
                case 0 -> this::showInputs;
                case 1 -> this::showOutputs;
                case 5 -> this::showPolicy;
                case 6 -> this::showCharts;
                case 7 -> this::showReports;
                case 8 -> this::showScenariosRefined;
                default -> null;
            };
            if (displayLabel == null || displayAction == null) {
                continue;
            }
            Button btn = navBtn(displayLabel, displayAction);
            sb.getChildren().add(btn);
        }

        Region spacer = new Region(); VBox.setVgrow(spacer, Priority.ALWAYS);
        sb.getChildren().add(spacer);

        Label dataLabel = lbl("DATA", "Verdana", 9, TEXT_MUT, true);
        dataLabel.setPadding(new Insets(8, 8, 4, 8));
        sb.getChildren().add(dataLabel);
        // Keep persistence actions routed through dedicated helpers so the UI code stays small.
        sb.getChildren().add(navBtn("⬇  Save to Database", this::saveSimulationToDatabase));
        sb.getChildren().add(navBtn("⬆  Load from Database", this::loadSimulationFromDatabase));
        sb.getChildren().add(navBtn("◧  View Database", this::showDatabaseWindow));
        return sb;
    }

    // Shared persistence helpers keep save/load behaviour in one place instead of inside button lambdas.
    void saveSimulationToFile() {
        SimulationDataManager.saveSimulation(maize, tomato, currentMonth);
        status("Simulation saved to agritwin_save.txt");
        alert("Saved", "Simulation data was saved to agritwin_save.txt.");
    }

    void loadSimulationFromFile() {
        SimulationDataManager.SimulationState state = SimulationDataManager.loadSimulation();
        if (state == null) {
            alert("Not Found", "No saved simulation found in agritwin_save.txt");
            return;
        }
        applyLoadedState(state);
        status("Simulation loaded successfully from file.");
        alertLoadedState("File Loaded", state);
    }

    void saveSimulationToDatabase() {
        if (SimulationDataManager.saveSimulationToDatabase(maize, tomato, currentMonth)) {
            status("Simulation saved to SQLite database.");
            alert("Database Saved", "Simulation state was saved to agritwin.db successfully.");
        } else {
            status("Database save failed.");
            alert("Database Error", "Unable to save to database. Ensure the SQLite JDBC driver is available.");
        }
    }

    void loadSimulationFromDatabase() {
        SimulationDataManager.SimulationState state = SimulationDataManager.loadSimulationFromDatabase();
        if (state == null) {
            status("Database load failed.");
            alert("Database Error", "No database state found or SQLite is not available.");
            return;
        }
        applyLoadedState(state);
        status("Simulation loaded from SQLite database.");
        showDatabaseWindow();
        alertLoadedState("Database Loaded", state);
    }

    void applyLoadedState(SimulationDataManager.SimulationState state) {
        maize = state.maize;
        tomato = state.tomato;
        baselineMaizePrice = maize.getPricePerTon();
        baselineTomatoPrice = tomato.getMarketPricePerCrate();
        currentMonth = state.month;
        totalMonths = Math.max(0, state.month - 1);
        currentFoodSecurityScore = engine.estimateFoodSecurityScore(maize, tomato);
        currentNutritionRetention = tomato.nutritionalRetention(Math.min(1, tomato.getShelfLife()));
        currentPolicyTomatoDaysToMarket = Math.min(4, tomato.getShelfLife());
        currentPolicyMaxStorageDays = tomato.getStorageType().equalsIgnoreCase("cold")
                ? Tomato.MAX_STORAGE_DAYS_COLD : Tomato.MAX_STORAGE_DAYS_OPEN;
        updateCurrentPolicySnapshot(0.0, maize.getCurrentStock(), 0.0,
                currentPolicyTomatoDaysToMarket, currentPolicyMaxStorageDays);
        showOutputs();
    }

    void alertLoadedState(String title, SimulationDataManager.SimulationState state) {
        alert(title,
                "Month: " + getMonthName(state.month)
                        + "\nMaize Production: " + fmt2(state.maize.getProductionVolume()) + " t"
                        + "\nMaize Stock: " + fmt2(state.maize.getCurrentStock()) + " t"
                        + "\nTomato Production: " + fmt2(state.tomato.getProductionVolume()) + " t"
                        + "\nTomato Storage: " + state.tomato.getStorageType());
    }

    // Build a temporary maize copy for scenario testing so sliders can change supply
    // without permanently overwriting the base settings before the run is accepted.
    Maize copyMaizeForScenario(double productionVolume) {
        Maize copy = new Maize(
                maize.getName(),
                maize.getVariety(),
                maize.getRegion(),
                productionVolume,
                maize.getStorageCapacity(),
                maize.getMoistureLevel(),
                baselineMaizePrice,
                maize.getLossPercentagePerMonth(),
                maize.getHarvestMonth(),
                maize.isOrganicCertified());
        copy.setCurrentStock(Math.min(maize.getCurrentStock(), productionVolume));
        return copy;
    }

    // Build a temporary tomato copy for the same reason as maize.
    Tomato copyTomatoForScenario(double productionVolume) {
        return new Tomato(
                tomato.getName(),
                tomato.getVariety(),
                tomato.getRegion(),
                productionVolume,
                tomato.getShelfLife(),
                tomato.getStorageType(),
                tomato.getSpoilageRate(),
                baselineTomatoPrice,
                tomato.getTemperatureCelsius(),
                tomato.isGreenhouse());
    }

    void updateFoodSecurityState(SupplyDemandEngine.SupplyResult maizeResult,
                                 SupplyDemandEngine.SupplyResult tomatoResult,
                                 double stockAfterLoss, double nutritionRetention,
                                 double maizeScenarioPrice, double tomatoScenarioPrice) {
        // Keep the latest food security result in app state so all screens stay in sync.
        currentNutritionRetention = nutritionRetention;
        currentFoodSecurityScore = engine.calculateFoodSecurityScore(
                maizeResult,
                tomatoResult,
                stockAfterLoss,
                nutritionRetention,
                maizeScenarioPrice,
                tomatoScenarioPrice);
    }

    void refreshTopBarMetrics() {
        if (topMaizePriceLabel != null) {
            topMaizePriceLabel.setText(String.format("Maize ZMW %.0f/t", maize.getPricePerTon()));
        }
        if (topTomatoPriceLabel != null) {
            topTomatoPriceLabel.setText(String.format("Tomato ZMW %.0f/cr", tomato.getMarketPricePerCrate()));
        }
        if (topMonthsLabel != null) {
            topMonthsLabel.setText("Months: " + totalMonths);
        }
        if (monthBadge != null) {
            monthBadge.setText(getMonthName(currentMonth)+" "+simYear);
        }
    }

    void applySimulationOutputs(Maize scenarioMaize, Tomato scenarioTomato,
                                SupplyDemandEngine.SupplyResult maizeResult,
                                SupplyDemandEngine.SupplyResult tomatoResult,
                                double finalMaizePrice, double finalTomatoPrice,
                                double stockAfterLoss,
                                double maizeDemand, double tomatoDemand,
                                double combinedRevenue) {
        maize.setProductionVolume(scenarioMaize.getProductionVolume());
        maize.setCurrentStock(stockAfterLoss);
        maize.setPricePerTon(finalMaizePrice);

        tomato.setProductionVolume(scenarioTomato.getProductionVolume());
        tomato.setMarketPricePerCrate(finalTomatoPrice);
        tomato.setStorageType(scenarioTomato.getStorageType());

        lastMaizeResult = maizeResult;
        lastTomatoResult = tomatoResult;
        lastMaizeDemandInput = maizeDemand;
        lastTomatoDemandInput = tomatoDemand;
        lastCombinedRevenue = combinedRevenue;

        refreshTopBarMetrics();
    }

    void updateCurrentPolicySnapshot(double maizeBalance, double stock, double tomatoSpoilageRate,
                                     int tomatoDaysToMarket, int maxStorageDays) {
        currentPolicyStockInput = stock;
        currentPolicySurplusInput = maizeBalance;
        currentPolicyTomatoSpoilageRate = tomatoSpoilageRate;
        currentPolicyTomatoDaysToMarket = tomatoDaysToMarket;
        currentPolicyMaxStorageDays = maxStorageDays;
        currentPolicySnapshot = new PolicyEngine(
                Maize.FRA_RESERVE_THRESHOLD,
                Maize.EXPORT_RESTRICTION_THRESHOLD,
                0.25,
                maxStorageDays
        ).evaluatePolicies(maizeBalance, stock, tomatoSpoilageRate, tomatoDaysToMarket, maxStorageDays);
    }

    void applyPolicyCheckState(double stock, double surplus) {
        double normalizedStock = Math.max(0.0, stock);
        double actualSurplus = Math.max(0.0, surplus);
        double actualShortage = Math.max(0.0, -surplus);
        maize.setCurrentStock(normalizedStock);
        updateCurrentPolicySnapshot(
                surplus,
                normalizedStock,
                currentPolicyTomatoSpoilageRate,
                currentPolicyTomatoDaysToMarket,
                currentPolicyMaxStorageDays
        );

        if (lastMaizeResult != null) {
            double supply = lastMaizeResult.supply;
            double demand = Math.max(0.0, supply - surplus);
            double waste = Math.max(0.0, actualSurplus - maize.getStorageCapacity());
            double revenue = Math.min(supply, demand) * lastMaizeResult.adjustedPrice;
            String marketStatus = surplus > 0 ? "OVERSUPPLY" : surplus < 0 ? "SHORTAGE" : "BALANCED";
            lastMaizeResult = new SupplyDemandEngine.SupplyResult(
                    lastMaizeResult.commodity,
                    supply,
                    demand,
                    actualSurplus,
                    actualShortage,
                    waste,
                    revenue,
                    lastMaizeResult.adjustedPrice,
                    lastMaizeResult.priceChangePct,
                    marketStatus
            );
            lastMaizeDemandInput = demand;
        }

        double tomatoRevenue = 0.0;
        if (lastTomatoResult != null) {
            double soldTomatoTons = Math.min(lastTomatoResult.supply,
                    (lastTomatoResult.demand * Tomato.KG_PER_CRATE) / 1000.0);
            tomatoRevenue = tomato.calculateCrates(soldTomatoTons) * lastTomatoResult.adjustedPrice;
        }

        if (lastMaizeResult != null) {
            lastCombinedRevenue = lastMaizeResult.revenue + tomatoRevenue;
        }

        if (lastMaizeResult != null && lastTomatoResult != null) {
            currentFoodSecurityScore = engine.calculateFoodSecurityScore(
                    lastMaizeResult,
                    lastTomatoResult,
                    normalizedStock,
                    currentNutritionRetention,
                    maize.getPricePerTon(),
                    tomato.getMarketPricePerCrate()
            );
        } else {
            currentFoodSecurityScore = engine.estimateFoodSecurityScore(maize, tomato);
        }

        refreshTopBarMetrics();
    }

    void runSimulationScenario(String maizeDemandText, String tomatoDemandText, String daysText,
                               double yieldMultiplier, double priceMultiplier) {
        try {
            double md = Double.parseDouble(maizeDemandText);
            double td = Double.parseDouble(tomatoDemandText);
            int d = Integer.parseInt(daysText);
            if (md < 0 || td < 0) {
                alert("Input Error", "Demand values cannot be negative.");
                return;
            }
            if (d < 1 || d > tomato.getShelfLife()) {
                alert("Input Error", "Days before market must be between 1 and " + tomato.getShelfLife() + ".");
                return;
            }

            Maize scenarioMaize = copyMaizeForScenario(maize.getProductionVolume() * yieldMultiplier);
            Tomato scenarioTomato = copyTomatoForScenario(tomato.getProductionVolume() * yieldMultiplier);
            SupplyDemandEngine.SupplyResult mr = engine.calculateMaize(scenarioMaize, md);
            SupplyDemandEngine.SupplyResult tr = engine.calculateTomato(scenarioTomato, td, d);

            double adjMzPrice = mr.adjustedPrice * priceMultiplier;
            double adjTmPrice = tr.adjustedPrice * priceMultiplier;
            double soldMaizeTons = Math.min(mr.supply, mr.demand);
            double soldTomatoTons = Math.min(tr.supply, (tr.demand * Tomato.KG_PER_CRATE) / 1000.0);
            double adjMzRevenue = soldMaizeTons * adjMzPrice;
            double adjTmRevenue = scenarioTomato.calculateCrates(soldTomatoTons) * adjTmPrice;
            double stock = calculateMaizeReserveAfterDemandAndLoss(scenarioMaize, md);
            double nutrition = scenarioTomato.nutritionalRetention(d);

            updateFoodSecurityState(mr, tr, stock, nutrition, adjMzPrice, adjTmPrice);
            applySimulationOutputs(scenarioMaize, scenarioTomato, mr, tr, adjMzPrice, adjTmPrice, stock, md, td, adjMzRevenue + adjTmRevenue);
            double maizeBalance = mr.surplus - mr.shortage;
            double tomatoSpoilageRate = tr.supply <= 0 ? 0.0 : Math.min(1.0, tr.waste / Math.max(tr.supply, 1.0));
            int maxStorageDays = tomato.getStorageType().equalsIgnoreCase("cold")
                    ? Tomato.MAX_STORAGE_DAYS_COLD : Tomato.MAX_STORAGE_DAYS_OPEN;
            updateCurrentPolicySnapshot(maizeBalance, stock, tomatoSpoilageRate, d, maxStorageDays);

            maizeHist.add(mr);
            tomatoHist.add(tr);
            maize.recordSnapshot(getMonthName(currentMonth).substring(0, 3));
            tomato.recordSnapshot(getMonthName(currentMonth).substring(0, 3));

            totalMonths++;
            currentMonth++;
            if (currentMonth > 12) {
                currentMonth = 1;
                simYear++;
            }
            refreshTopBarMetrics();
            status("Simulation complete. Outputs were updated.");
            SimulationDataManager.appendLog("SIM", "Revenue ZMW " + fmt2(adjMzRevenue + adjTmRevenue));
            showOutputs();
        } catch (NumberFormatException ex) {
            alert("Input Error", "Please enter valid numbers in all fields.");
        } catch (Exception ex) {
            alert("Simulation Error", "The simulation could not complete: " + ex.getMessage());
        }
    }

    double calculateMaizeReserveAfterDemandAndLoss(Maize scenarioMaize, double maizeDemand) {
        double soldQuantity = Math.min(scenarioMaize.getProductionVolume(), Math.max(maizeDemand, 0));
        double remainingBeforeLoss = Math.max(0, scenarioMaize.getProductionVolume() - soldQuantity);
        double effectiveLoss = scenarioMaize.getLossPercentagePerMonth();
        if (scenarioMaize.getMoistureLevel() > Maize.MAX_SAFE_MOISTURE_LEVEL) {
            effectiveLoss += (scenarioMaize.getMoistureLevel() - Maize.MAX_SAFE_MOISTURE_LEVEL) * 1.5;
        }
        return remainingBeforeLoss - (remainingBeforeLoss * (effectiveLoss / 100.0));
    }

    Button navBtn(String text, Runnable action) {
        Button b = new Button(text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.setPadding(new Insets(9, 12, 9, 12));
        b.setFont(Font.font("Verdana", 11));
        String norm = "-fx-background-color:transparent;-fx-text-fill:"+TEXT_PRI+";-fx-cursor:hand;-fx-background-radius:5;";
        String hov  = "-fx-background-color:"+BG_CARD+";-fx-text-fill:"+GREEN_BRIGHT+";-fx-cursor:hand;-fx-background-radius:5;";
        b.setStyle(norm);
        b.setOnMouseEntered(e -> b.setStyle(hov));
        b.setOnMouseExited(e  -> b.setStyle(norm));
        b.setOnAction(e -> action.run());
        return b;
    }

    // ════════════════════════════════════════════════════════════
    //  CONTENT AREA
    // ════════════════════════════════════════════════════════════
    StackPane buildContent() {
        contentArea = new StackPane();
        contentArea.setStyle("-fx-background-color:"+BG_DARK+";");
        contentArea.setPadding(new Insets(18));
        return contentArea;
    }

    void setContent(Node n) {
        contentArea.setStyle(GRADIENT_BG + "-fx-effect: innershadow(gaussian, " + SHADOW + ", 10, 0, 0, 0);");
        contentArea.getChildren().setAll(n);
        FadeTransition ft = new FadeTransition(Duration.millis(250), n);
        ft.setFromValue(0); ft.setToValue(1); ft.play();
    }

    // ════════════════════════════════════════════════════════════
    //  DASHBOARD
    // ════════════════════════════════════════════════════════════
    void showDashboard() {
        showOutputs();
    }

    void showOutputs() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color:transparent;");
        tabs.getTabs().addAll(
            new Tab("Dashboard", buildDashboardOverviewTab()),
            new Tab("Supply & Revenue", buildOutputsSupplyTab()),
            new Tab("Storage & Loss", buildStorageLossOutputTab()),
            new Tab("Basic Policy Output", buildOutputsPolicyTab())
        );
        tabs.getSelectionModel().selectFirst();
        setContent(tabs);
    }

    void showInputs() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color:transparent;");
        tabs.getTabs().addAll(
            new Tab("Monthly Production Inputs", buildCommodityInputsTab()),
            new Tab("Supply-Demand Inputs", buildMarketInputsTab()),
            new Tab("Basic Policy Simulation", buildPolicyInputTab()),
            new Tab("Save & Load", buildPersistenceInputsTab())
        );
        tabs.getSelectionModel().selectFirst();
        setContent(tabs);
    }

    Node buildDashboardOverviewTab() {
        VBox c = new VBox(18); c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("⊞  Dashboard",
                "AgriTwin-ZM Overview — " + getMonthName(currentMonth) + " " + simYear));

        HBox monthSelector = new HBox(12);
        monthSelector.setAlignment(Pos.CENTER_LEFT);
        monthSelector.setPadding(new Insets(10));
        monthSelector.setStyle("-fx-background-color:"+BG_PANEL+";-fx-background-radius:10;");
        Label msLbl = lbl("Jump to Month:", "Verdana", 11, TEXT_PRI, false);
        ComboBox<Integer> monthBox = new ComboBox<>(FXCollections.observableArrayList(1,2,3,4,5,6,7,8,9,10,11,12));
        monthBox.setValue(currentMonth);
        monthBox.setStyle("-fx-background-color:"+BG_DARK+";-fx-text-fill:"+TEXT_PRI+";");
        ComboBox<Integer> yearBox = new ComboBox<>(FXCollections.observableArrayList(2024,2025,2026,2027,2028));
        yearBox.setValue(simYear);
        yearBox.setStyle("-fx-background-color:"+BG_DARK+";-fx-text-fill:"+TEXT_PRI+";");
        Button jumpBtn = secondaryBtn("Jump");
        jumpBtn.setOnAction(e -> {
            if (monthBox.getValue() != null && yearBox.getValue() != null) {
                currentMonth = monthBox.getValue();
                simYear = yearBox.getValue();
                monthBadge.setText(getMonthName(currentMonth)+" "+simYear);
                showDashboard();
                status("Jumped to "+getMonthName(currentMonth)+" "+simYear);
            }
        });
        monthSelector.getChildren().addAll(msLbl, monthBox, yearBox, jumpBtn);
        c.getChildren().add(monthSelector);

        HBox statusBar = new HBox(12);
        statusBar.setAlignment(Pos.CENTER_LEFT);
        double fsScore = currentFoodSecurityScore;
        String fsStatusStr = fsStatus(fsScore);
        String maizeHealth = maize.getMoistureLevel() > 14 ? "CRITICAL" : maize.getMoistureLevel() > 12 ? "WARNING" : "HEALTHY";
        String tomatoHealth = tomato.getSpoilageRate() > 8 ? "HIGH RISK" : tomato.getSpoilageRate() > 5 ? "MODERATE" : "OPTIMAL";
        statusBar.getChildren().addAll(
            createStatusBadge("MAIZE HEALTH", maizeHealth, "⬢", statusColor(maizeHealth)),
            createStatusBadge("TOMATO STATUS", tomatoHealth, "◆", statusColor(tomatoHealth)),
            createStatusBadge("FOOD SECURITY", fsStatusStr, "◉", statusColor(fsStatusStr))
        );
        statusBar.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
        c.getChildren().add(statusBar);

        HBox r1 = kpiRow(
            kpi("Maize Production",   fmt2(maize.getProductionVolume())+" t",  "Current season", GREEN_BRIGHT),
            kpi("Tomato Production",  fmt2(tomato.getProductionVolume())+" t",  "Available volume", GREEN_DARK),
            kpi("Maize Price",        "ZMW "+fmt0(maize.getPricePerTon())+"/t", "Per ton", GOLD),
            kpi("FRA Status",         maize.getFRAStatus(maize.getCurrentStock()), "Reserve check",
                    statusColor(maize.getFRAStatus(maize.getCurrentStock())))
        );
        addTooltip(r1, "Key Performance Indicators — Current month snapshot");
        HBox r2 = kpiRow(
            kpi("Tomato Price",  "ZMW "+fmt0(tomato.getMarketPricePerCrate())+"/cr", "Per crate", GOLD),
            kpi("Storage Type",  tomato.getStorageType().toUpperCase(), "Tomato storage", GREEN_LIGHT),
            kpi("Moisture",      fmt1(maize.getMoistureLevel())+"%", maize.getMoistureStatus(),
                    statusColor(maize.getMoistureStatus())),
            kpi("Months Simulated", String.valueOf(totalMonths), "Simulation cycles", GREEN_BRIGHT)
        );
        c.getChildren().addAll(r1, r2);

        ScrollPane scroll = styledScroll();
        scroll.setContent(c);
        return scroll;
    }

    Node buildDashboardQualityTab() {
        VBox c = new VBox(18); c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Storage & Quality", "Quality metrics and loss indicators"));

        VBox metrics = new VBox(14);
        metrics.setPadding(new Insets(16));
        metrics.setStyle("-fx-background-color:"+BG_PANEL+";-fx-background-radius:12;");
        metrics.getChildren().addAll(
            lbl("Maize & Tomato quality overview","Verdana",12,TEXT_PRI,true),
            createProgressRow("Maize Moisture", maize.getMoistureLevel()/15*100),
            createProgressRow("Tomato Spoilage", tomato.getSpoilageRate()/10*100)
        );

        HBox charts = new HBox(16);
        charts.getChildren().addAll(metrics, buildOverviewBarChart(), buildFoodSecGauge());
        charts.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
        c.getChildren().add(charts);

        ScrollPane scroll = styledScroll();
        scroll.setContent(c);
        return scroll;
    }

    Node buildStorageLossOutputTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Storage & Loss", "View maize storage loss and tomato spoilage clearly in one output place"));

        VBox mCard = card("Maize Storage Loss");
        HBox mCtrl = new HBox(12); mCtrl.setAlignment(Pos.CENTER_LEFT);
        Label mLbl = lbl("Months:", "Verdana", 11, TEXT_PRI, false);
        Slider mSl = new Slider(1,12,6); mSl.setShowTickLabels(true); mSl.setMajorTickUnit(3);
        Label mVal = lbl("6 months", "Verdana", 11, GREEN_BRIGHT, true);
        mSl.valueProperty().addListener((o,ov,nv)->mVal.setText((int)nv.doubleValue()+" months"));
        mCtrl.getChildren().addAll(mLbl, mSl, mVal);
        TableView<double[]> mTable = lossTable("Month","Remaining (tons)","Loss (tons)","Cumul. %");
        Button mCalc = primaryBtn("Calculate Maize Losses");
        mCalc.setOnAction(e -> populateMaizeLossTable(mTable, (int) mSl.getValue()));
        populateMaizeLossTable(mTable, (int) mSl.getValue());
        mCard.getChildren().addAll(mCtrl, mCalc, mTable);

        VBox tCard = card("Tomato Spoilage");
        HBox tCtrl = new HBox(12); tCtrl.setAlignment(Pos.CENTER_LEFT);
        Label tLbl = lbl("Days before sale:", "Verdana", 11, TEXT_PRI, false);
        Slider tSl = new Slider(1, tomato.getShelfLife(), Math.min(4, tomato.getShelfLife()));
        tSl.setShowTickLabels(true); tSl.setMajorTickUnit(1);
        Label tVal = lbl(Math.min(4, tomato.getShelfLife()) + " days", "Verdana", 11, GREEN_BRIGHT, true);
        tSl.valueProperty().addListener((o,ov,nv)->tVal.setText((int)nv.doubleValue()+" days"));
        tCtrl.getChildren().addAll(tLbl, tSl, tVal);
        TableView<double[]> tTable = lossTable("Day","Remaining (tons)","Daily Loss (t)","Nutrition %");
        Button tCalc = primaryBtn("Calculate Tomato Spoilage");
        tCalc.setOnAction(e -> populateTomatoLossTable(tTable, (int) tSl.getValue()));
        populateTomatoLossTable(tTable, (int) tSl.getValue());
        tCard.getChildren().addAll(tCtrl, tCalc, tTable);

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, mCard, tCard));
        return scroll;
    }

    Node buildDashboardTrendTab() {
        VBox c = new VBox(18); c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Trend Analysis", "Revenue, supply and storage trends"));

        HBox summary = new HBox(16);
        summary.getChildren().addAll(buildMaizeSummaryCard(), buildTomatoSummaryCard());
        summary.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
        c.getChildren().add(summary);

        if (maizeHist.size() > 1) {
            HBox trendRow = new HBox(16);
            double lastMzRev = maizeHist.get(maizeHist.size()-1).revenue;
            double prevMzRev = maizeHist.size() > 1 ? maizeHist.get(maizeHist.size()-2).revenue : lastMzRev;
            double lastTmRev = tomatoHist.get(tomatoHist.size()-1).revenue;
            double prevTmRev = tomatoHist.size() > 1 ? tomatoHist.get(tomatoHist.size()-2).revenue : lastTmRev;

            VBox mzTrend = new VBox(8);
            mzTrend.getChildren().addAll(lbl("Maize Revenue Trend","Verdana",11,TEXT_PRI,true), createTrendIndicator(lastMzRev, prevMzRev));
            VBox tmTrend = new VBox(8);
            tmTrend.getChildren().addAll(lbl("Tomato Revenue Trend","Verdana",11,TEXT_PRI,true), createTrendIndicator(lastTmRev, prevTmRev));
            trendRow.getChildren().addAll(mzTrend, tmTrend);
            trendRow.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
            c.getChildren().add(trendRow);
        }

        ScrollPane scroll = styledScroll();
        scroll.setContent(c);
        return scroll;
    }

    HBox createProgressRow(String label, double value) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getChildren().addAll(lbl(label+":" ,"Verdana",11,TEXT_PRI,false), createProgressBar(value));
        return row;
    }

    Node buildCommodityInputsTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Monthly Production Inputs", "Enter maize and tomato production values for the current month"));

        VBox maizeCard = card("Maize Monthly Inputs");
        GridPane maizeGrid = new GridPane();
        maizeGrid.setHgap(20);
        maizeGrid.setVgap(12);
        TextField maizeProd = field(fmt0(maize.getProductionVolume()), "tons");
        TextField maizeCap = field(fmt0(maize.getStorageCapacity()), "tons");
        TextField maizeMoist = field(fmt1(maize.getMoistureLevel()), "%");
        TextField maizePrice = field(fmt0(maize.getPricePerTon()), "ZMW/ton");
        TextField maizeLoss = field(fmt1(maize.getLossPercentagePerMonth()), "% per month");
        maizeGrid.add(flbl("Production volume (tons):"), 0, 0); maizeGrid.add(maizeProd, 1, 0);
        maizeGrid.add(flbl("Storage capacity (tons):"), 0, 1); maizeGrid.add(maizeCap, 1, 1);
        maizeGrid.add(flbl("Moisture level (%):"), 0, 2); maizeGrid.add(maizeMoist, 1, 2);
        maizeGrid.add(flbl("Price per ton:"), 0, 3); maizeGrid.add(maizePrice, 1, 3);
        maizeGrid.add(flbl("Loss percentage per month:"), 0, 4); maizeGrid.add(maizeLoss, 1, 4);
        maizeCard.getChildren().add(maizeGrid);

        VBox tomatoCard = card("Tomato Monthly Inputs");
        GridPane tomatoGrid = new GridPane();
        tomatoGrid.setHgap(20);
        tomatoGrid.setVgap(12);
        TextField tomatoProd = field(fmt0(tomato.getProductionVolume()), "tons");
        TextField tomatoShelf = field(String.valueOf(tomato.getShelfLife()), "days");
        ComboBox<String> tomatoStorage = new ComboBox<>(FXCollections.observableArrayList("open", "cold"));
        tomatoStorage.setValue(tomato.getStorageType());
        tomatoStorage.setStyle("-fx-background-color:"+BG_DARK+";-fx-text-fill:"+TEXT_PRI+";");
        TextField tomatoSpoilage = field(fmt1(tomato.getSpoilageRate()), "%");
        TextField tomatoPrice = field(fmt0(tomato.getMarketPricePerCrate()), "ZMW/crate");
        tomatoGrid.add(flbl("Production volume (tons):"), 0, 0); tomatoGrid.add(tomatoProd, 1, 0);
        tomatoGrid.add(flbl("Shelf life (days):"), 0, 1); tomatoGrid.add(tomatoShelf, 1, 1);
        tomatoGrid.add(flbl("Storage type:"), 0, 2); tomatoGrid.add(tomatoStorage, 1, 2);
        tomatoGrid.add(flbl("Spoilage rate (%):"), 0, 3); tomatoGrid.add(tomatoSpoilage, 1, 3);
        tomatoGrid.add(flbl("Market price per crate:"), 0, 4); tomatoGrid.add(tomatoPrice, 1, 4);
        tomatoCard.getChildren().add(tomatoGrid);

        HBox buttons = new HBox(12);
        Button applyBtn = primaryBtn("Apply Inputs");
        Button defaultsBtn = secondaryBtn("Load Defaults");
        applyBtn.setOnAction(e -> {
            try {
                maize = new Maize(
                        maize.getName(),
                        maize.getVariety(),
                        maize.getRegion(),
                        Double.parseDouble(maizeProd.getText().trim()),
                        Double.parseDouble(maizeCap.getText().trim()),
                        Double.parseDouble(maizeMoist.getText().trim()),
                        Double.parseDouble(maizePrice.getText().trim()),
                        Double.parseDouble(maizeLoss.getText().trim()),
                        maize.getHarvestMonth(),
                        maize.isOrganicCertified());
                tomato = new Tomato(
                        tomato.getName(),
                        tomato.getVariety(),
                        tomato.getRegion(),
                        Double.parseDouble(tomatoProd.getText().trim()),
                        Integer.parseInt(tomatoShelf.getText().trim()),
                        tomatoStorage.getValue(),
                        Double.parseDouble(tomatoSpoilage.getText().trim()),
                        Double.parseDouble(tomatoPrice.getText().trim()),
                        25.0, // Default temperature
                        tomato.isGreenhouse());
                baselineMaizePrice = maize.getPricePerTon();
                baselineTomatoPrice = tomato.getMarketPricePerCrate();
                currentFoodSecurityScore = engine.estimateFoodSecurityScore(maize, tomato);
                currentNutritionRetention = 100.0;
                refreshTopBarMetrics();
                status("Commodity inputs updated.");
                alert("Inputs Updated", "The commodity input values were applied successfully.");
            } catch (NumberFormatException ex) {
                alert("Input Error", "Please enter valid numeric values for all commodity inputs.");
            }
        });
        defaultsBtn.setOnAction(e -> {
            loadDefaults();
            refreshTopBarMetrics();
            showInputs();
            status("Default inputs reloaded.");
        });
        buttons.getChildren().addAll(applyBtn, defaultsBtn);

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, maizeCard, tomatoCard, buttons));
        return scroll;
    }

    Node buildMarketInputsTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Supply-Demand Inputs", "Enter monthly demand and storage time, then run the supply-demand engine"));

        VBox formCard = card("Supply-Demand Engine Inputs");
        GridPane g = new GridPane();
        g.setHgap(20);
        g.setVgap(12);
        TextField mzDem = field("1100", "tons");
        TextField tmDem = field("18000", "crates");
        TextField days = field("4", "days");
        g.add(flbl("Maize market demand (tons):"), 0, 0); g.add(mzDem, 1, 0);
        g.add(flbl("Tomato market demand (crates):"), 0, 1); g.add(tmDem, 1, 1);
        g.add(flbl("Days tomatoes stay before sale:"), 0, 2); g.add(days, 1, 2);
        formCard.getChildren().add(g);

        Button runBtn = primaryBtn("Run Simulation");
        runBtn.setOnAction(e -> runSimulationScenario(
                mzDem.getText().trim(),
                tmDem.getText().trim(),
                days.getText().trim(),
                1.0, // Default yield multiplier
                1.0)); // Default price multiplier

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, formCard, runBtn));
        return scroll;
    }

    Node buildPersistenceInputsTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Save & Load", "Manage saved simulation data from one input workspace"));

        VBox fileCard = card("Text File Persistence");
        Button saveFileBtn = primaryBtn("Save to agritwin_save.txt");
        Button loadFileBtn = secondaryBtn("Load from agritwin_save.txt");
        saveFileBtn.setOnAction(e -> saveSimulationToFile());
        loadFileBtn.setOnAction(e -> loadSimulationFromFile());
        fileCard.getChildren().addAll(saveFileBtn, loadFileBtn);

        VBox dbCard = card("SQLite Persistence");
        Label dbStatus = lbl("Database status: " + SimulationDataManager.getDatabaseStatus(), "Verdana", 11, TEXT_PRI, false);
        Button saveDbBtn = primaryBtn("Save to Database");
        Button loadDbBtn = secondaryBtn("Load from Database");
        Button viewDbBtn = secondaryBtn("View Database Records");
        saveDbBtn.setOnAction(e -> { saveSimulationToDatabase(); dbStatus.setText("Database status: " + SimulationDataManager.getDatabaseStatus()); });
        loadDbBtn.setOnAction(e -> { loadSimulationFromDatabase(); dbStatus.setText("Database status: " + SimulationDataManager.getDatabaseStatus()); });
        viewDbBtn.setOnAction(e -> showDatabaseWindow());
        dbCard.getChildren().addAll(dbStatus, saveDbBtn, loadDbBtn, viewDbBtn);

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, fileCard, dbCard));
        return scroll;
    }

    Node buildPolicyInputTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Basic Policy Simulation", "Run simple FRA reserve, export restriction, and maximum storage time checks using if-else rules"));

        VBox simCard = card("Policy Inputs");
        GridPane pg = new GridPane();
        pg.setHgap(16);
        pg.setVgap(12);
        TextField stkF = field(String.valueOf((int) maize.getCurrentStock()), "tons");
        TextField surF = field(lastMaizeResult == null ? "0" : fmt0(lastMaizeResult.surplus), "tons");
        TextField daysF = field(String.valueOf(currentPolicyTomatoDaysToMarket), "days");
        TextField maxDaysF = field(String.valueOf(currentPolicyMaxStorageDays), "days");
        pg.add(flbl("Current maize stock (tons):"), 0, 0); pg.add(stkF, 1, 0);
        pg.add(flbl("Current maize surplus (tons):"), 0, 1); pg.add(surF, 1, 1);
        pg.add(flbl("Tomato days to market:"), 0, 2); pg.add(daysF, 1, 2);
        pg.add(flbl("Maximum allowable storage days:"), 0, 3); pg.add(maxDaysF, 1, 3);

        VBox resultsBox = new VBox(10);
        resultsBox.setPadding(new Insets(8));
        resultsBox.setStyle("-fx-background-color:"+BG_DARK+";");
        updatePolicyResults(resultsBox, maize.getCurrentStock(), lastMaizeResult == null ? 0 : lastMaizeResult.surplus,
                currentPolicyTomatoDaysToMarket, currentPolicyMaxStorageDays);

        Button pBtn = primaryBtn("Run Basic Policy Simulation");
        pBtn.setOnAction(e -> {
            try {
                double stk = Double.parseDouble(stkF.getText().trim());
                double sur = Double.parseDouble(surF.getText().trim());
                int days = Integer.parseInt(daysF.getText().trim());
                int maxDays = Integer.parseInt(maxDaysF.getText().trim());
                if (days < 0 || maxDays < 1) {
                    alert("Error", "Days to market must be 0 or more, and maximum storage days must be at least 1.");
                    return;
                }
                updatePolicyResults(resultsBox, stk, sur, days, maxDays);
                currentPolicyTomatoDaysToMarket = days;
                currentPolicyMaxStorageDays = maxDays;
                updateCurrentPolicySnapshot(
                        sur,
                        stk,
                        currentPolicyTomatoSpoilageRate,
                        days,
                        maxDays
                );
                applyPolicyCheckState(stk, sur);
                status("Basic policy simulation completed with FRA, export, and storage-time rules.");
                showOutputs();
            } catch (NumberFormatException ex) {
                alert("Error", "Please enter valid stock, surplus, and storage-time values.");
            }
        });
        simCard.getChildren().addAll(pg, pBtn, resultsBox);

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, simCard));
        return scroll;
    }

    Node buildOutputsSupplyTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Outputs", "All calculated supply, shortage, waste, revenue, and food security results"));

        VBox latestCard = card("Latest Calculated Output");
        if (lastMaizeResult == null || lastTomatoResult == null) {
            latestCard.getChildren().add(lbl("No output yet. Run the simulation from the Inputs section first.",
                    "Verdana", 11, TEXT_MUT, false));
        } else {
            latestCard.getChildren().addAll(
                    lbl("Maize", "Verdana", 12, GREEN_BRIGHT, true),
                    lbl("Supply: " + fmt2(lastMaizeResult.supply) + " t | Demand: " + fmt2(lastMaizeResult.demand)
                                    + " t | Surplus: " + fmt2(lastMaizeResult.surplus) + " t | Shortage: "
                                    + fmt2(lastMaizeResult.shortage) + " t | Waste: " + fmt2(lastMaizeResult.waste) + " t",
                            "Verdana", 11, TEXT_PRI, false),
                    lbl("Price: ZMW " + fmt2(lastMaizeResult.adjustedPrice) + " per ton | Revenue: ZMW "
                                    + fmt2(Math.min(lastMaizeResult.supply, lastMaizeResult.demand) * lastMaizeResult.adjustedPrice),
                            "Verdana", 11, TEXT_PRI, false),
                    lbl("Tomato", "Verdana", 12, GREEN_BRIGHT, true),
                    lbl("Supply: " + fmt2(lastTomatoResult.supply) + " t | Demand: " + fmt0(lastTomatoResult.demand)
                                    + " crates | Surplus: " + fmt2(lastTomatoResult.surplus) + " t | Shortage: "
                                    + fmt2(lastTomatoResult.shortage) + " t | Waste: " + fmt2(lastTomatoResult.waste) + " t",
                            "Verdana", 11, TEXT_PRI, false),
                    lbl("Price: ZMW " + fmt2(lastTomatoResult.adjustedPrice) + " per crate | Combined Revenue: ZMW "
                                    + fmt2(lastCombinedRevenue),
                            "Verdana", 11, TEXT_PRI, false)
            );
        }

        HBox summary = kpiRow(
                kpi("Food Security", fmt1(currentFoodSecurityScore) + "%", fsStatus(currentFoodSecurityScore), statusColor(fsStatus(currentFoodSecurityScore))),
                kpi("Nutrition Retention", fmt1(currentNutritionRetention) + "%", "Tomato quality", GREEN_LIGHT),
                kpi("FRA Status", maize.getFRAStatus(maize.getCurrentStock()), "Reserve check", statusColor(maize.getFRAStatus(maize.getCurrentStock()))),
                kpi("Months Simulated", String.valueOf(totalMonths), "Completed runs", GREEN_BRIGHT)
        );

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, latestCard, summary));
        return scroll;
    }

    Node buildOutputsPolicyTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Policy & Security", "See the current reserve status, policy stance, and recommendations"));

        if (currentPolicySnapshot == null) {
            updateCurrentPolicySnapshot(0.0, maize.getCurrentStock(), 0.0,
                    Math.min(4, tomato.getShelfLife()),
                    tomato.getStorageType().equalsIgnoreCase("cold") ? Tomato.MAX_STORAGE_DAYS_COLD : Tomato.MAX_STORAGE_DAYS_OPEN);
        }
        PolicyEngine.PolicySnapshot snapshot = currentPolicySnapshot;

        VBox stanceCard = card("Current Policy Snapshot");
        stanceCard.getChildren().addAll(
                lbl("Policy stance: " + snapshot.policyStance(), "Verdana", 12, statusColor(snapshot.policyStance()), true),
                lbl(snapshot.headline(), "Verdana", 11, TEXT_PRI, false),
                lbl("FRA status: " + maize.getFRAStatus(currentPolicyStockInput) + " | Reserve stock used: " + fmt2(currentPolicyStockInput) + " t",
                        "Verdana", 11, TEXT_PRI, false),
                lbl("Maize balance used in policy simulation: " +
                        (currentPolicySurplusInput > 0 ? fmt2(currentPolicySurplusInput) + " t surplus"
                                : currentPolicySurplusInput < 0 ? fmt2(-currentPolicySurplusInput) + " t shortage"
                                : "Balanced"),
                        "Verdana", 11, TEXT_PRI, false),
                lbl("Food security: " + fsStatus(currentFoodSecurityScore) + " (" + fmt1(currentFoodSecurityScore) + "%)",
                        "Verdana", 11, TEXT_PRI, false)
        );

        VBox recCard = card("Current Recommendations");
        String[] recs = recommendations(
                lastMaizeResult != null ? lastMaizeResult : new SupplyDemandEngine.SupplyResult("MAIZE", maize.getProductionVolume(), 0, 0, 0, 0, 0, maize.getPricePerTon(), 0, "BALANCED"),
                lastTomatoResult != null ? lastTomatoResult : new SupplyDemandEngine.SupplyResult("TOMATO", tomato.getProductionVolume(), 0, 0, 0, 0, 0, tomato.getMarketPricePerCrate(), 0, "BALANCED"),
                maize.getCurrentStock(),
                currentNutritionRetention
        ).split("\n");
        for (String rec : recs) {
            if (!rec.trim().isEmpty()) {
                recCard.getChildren().add(lbl(rec.replace("  â€¢ ", "").trim(), "Verdana", 11, TEXT_PRI, false));
            }
        }

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, stanceCard, recCard));
        return scroll;
    }

    // ════════════════════════════════════════════════════════════
    //  MONTHLY SIMULATION
    // ════════════════════════════════════════════════════════════
    void showSimulation() {
        // Input tab: baseline demand values plus a simple tomato time-to-market control.
        VBox formCard = card("Input Parameters");
        GridPane g = new GridPane(); g.setHgap(20); g.setVgap(12);
        TextField mzDem  = field("1100", "tons");
        TextField tmDem  = field("18000", "crates");
        TextField days   = field("4", "days (1–"+tomato.getShelfLife()+")");
        g.add(flbl("Maize Market Demand (tons):"),    0,0); g.add(mzDem, 1,0);
        g.add(flbl("Tomato Market Demand (crates):"), 0,1); g.add(tmDem, 1,1);
        g.add(flbl("Days Tomatoes Before Market:"),   0,2); g.add(days,  1,2);
        g.add(hlbl("Seasonal estimate: ~"+fmt0(1100*seasonMaize(currentMonth))+" t"),  2,0);
        g.add(hlbl("Seasonal estimate: ~"+fmt0(18000*seasonTomato(currentMonth))+" cr"), 2,1);
        formCard.getChildren().add(g);

        VBox whatIfCard = card("❓  What-If Scenario Adjustment");
        HBox sliderRow = new HBox(12);
        Label priceLabel = lbl("Price Multiplier: 1.0x", "Verdana", 10, GREEN_BRIGHT, false);
        Slider priceSlider = new Slider(0.5, 1.5, 1.0);
        priceSlider.setShowTickLabels(true);
        priceSlider.setMajorTickUnit(0.25);
        priceSlider.setPrefWidth(250);
        priceSlider.valueProperty().addListener((o,ov,nv)->{
            priceLabel.setText(String.format("Price Multiplier: %.2fx", nv.doubleValue()));
        });
        sliderRow.getChildren().addAll(lbl("Price Impact:", "Verdana", 10, TEXT_PRI, false), priceSlider, priceLabel);
        HBox sliderRow2 = new HBox(12);
        Label yieldLabel = lbl("Yield Multiplier: 1.0x", "Verdana", 10, GREEN_BRIGHT, false);
        Slider yieldSlider = new Slider(0.7, 1.3, 1.0);
        yieldSlider.setShowTickLabels(true);
        yieldSlider.setMajorTickUnit(0.15);
        yieldSlider.setPrefWidth(250);
        yieldSlider.valueProperty().addListener((o,ov,nv)->{
            yieldLabel.setText(String.format("Yield Multiplier: %.2fx", nv.doubleValue()));
        });
        sliderRow2.getChildren().addAll(lbl("Yield Impact:", "Verdana", 10, TEXT_PRI, false), yieldSlider, yieldLabel);
        whatIfCard.getChildren().addAll(sliderRow, sliderRow2);

        Button run = primaryBtn("▶  Run Simulation");

        // Results start hidden so the first successful run can reveal the cards intentionally.
        HBox kpiRow = new HBox(12);
        kpiRow.setVisible(false); kpiRow.setManaged(false);

        VBox recCard = card("💡  Recommendations & Actions");
        VBox recContent = new VBox(8);
        recCard.getChildren().add(recContent);
        recCard.setVisible(false); recCard.setManaged(false);

        VBox resultCard = card("Simulation Results Summary");
        VBox resultContent = new VBox(8);
        resultCard.getChildren().add(resultContent);
        resultCard.setVisible(false); resultCard.setManaged(false);

        run.setOnAction(e -> {
            try {
                // 1. Read user inputs from the form.
                double md  = Double.parseDouble(mzDem.getText().trim());
                double td  = Double.parseDouble(tmDem.getText().trim());
                int    d   = Integer.parseInt(days.getText().trim());
                double yieldMultiplier = yieldSlider.getValue();
                double priceMultiplier = priceSlider.getValue();
                if (md < 0 || td < 0) {
                    alert("Input Error", "Demand values cannot be negative.");
                    return;
                }
                if (d < 1 || d > tomato.getShelfLife()) {
                    alert("Input Error", "Days before market must be between 1 and " + tomato.getShelfLife() + ".");
                    return;
                }

                // 2. Create temporary crop copies so the scenario slider affects supply, not demand.
                Maize scenarioMaize = copyMaizeForScenario(maize.getProductionVolume() * yieldMultiplier);
                Tomato scenarioTomato = copyTomatoForScenario(tomato.getProductionVolume() * yieldMultiplier);

                // 3. Run the market engine for maize and tomato using the scenario values.
                SupplyDemandEngine.SupplyResult mr = engine.calculateMaize(scenarioMaize, md);
                SupplyDemandEngine.SupplyResult tr = engine.calculateTomato(scenarioTomato, td, d);

                // 4. Apply the what-if price slider after the market engine has produced a base price.
                double adjMzPrice = mr.adjustedPrice * priceMultiplier;
                double adjTmPrice = tr.adjustedPrice * priceMultiplier;
                double soldMaizeTons = Math.min(mr.supply, mr.demand);
                double soldTomatoTons = Math.min(tr.supply, (tr.demand * Tomato.KG_PER_CRATE) / 1000.0);
                double adjMzRevenue = soldMaizeTons * adjMzPrice;
                double adjTmRevenue = scenarioTomato.calculateCrates(soldTomatoTons) * adjTmPrice;
                double stock      = calculateMaizeReserveAfterDemandAndLoss(scenarioMaize, md);
                double nutrition  = scenarioTomato.nutritionalRetention(d);

                // 5. Update the food security state with the latest scenario-sensitive values.
                updateFoodSecurityState(mr, tr, stock, nutrition, adjMzPrice, adjTmPrice);
                double fsScore    = currentFoodSecurityScore;
                applySimulationOutputs(scenarioMaize, scenarioTomato, mr, tr, adjMzPrice, adjTmPrice, stock, md, td, adjMzRevenue + adjTmRevenue);
                double maizeBalance = mr.surplus - mr.shortage;
                double tomatoSpoilageRate = tr.supply <= 0 ? 0.0 : Math.min(1.0, tr.waste / Math.max(tr.supply, 1.0));
                int maxStorageDays = tomato.getStorageType().equalsIgnoreCase("cold")
                        ? Tomato.MAX_STORAGE_DAYS_COLD : Tomato.MAX_STORAGE_DAYS_OPEN;
                updateCurrentPolicySnapshot(maizeBalance, stock, tomatoSpoilageRate, d, maxStorageDays);

                // 6. Keep result history for charts and reports.
                maizeHist.add(mr); tomatoHist.add(tr);
                maize.recordSnapshot(getMonthName(currentMonth).substring(0,3));
                tomato.recordSnapshot(getMonthName(currentMonth).substring(0,3));

                // 7. Refresh the on-screen result summary and KPI cards.
                resultContent.getChildren().setAll(
                    lbl("Maize: Supply "+fmt2(mr.supply)+"t | Demand "+fmt2(mr.demand)+"t | Revenue ZMW "+fmt0(adjMzRevenue), "Verdana", 10, TEXT_PRI, false),
                    lbl("Tomato: Supply "+fmt2(tr.supply)+"t | Demand "+fmt0(tr.demand)+"cr | Revenue ZMW "+fmt0(adjTmRevenue), "Verdana", 10, TEXT_PRI, false),
                    lbl("Nutrition Retention: "+fmt1(currentNutritionRetention)+"%", "Verdana", 10, TEXT_PRI, false),
                    lbl("Food Security: "+fsStatus(fsScore)+" ("+fmt1(fsScore)+"%)", "Verdana", 10, GREEN_BRIGHT, true)
                );
                resultCard.setVisible(true); resultCard.setManaged(true);

                recContent.getChildren().clear();
                String[] recs = recommendations(mr, tr, stock, nutrition).split("\n");
                for (String rec : recs) {
                    if (!rec.trim().isEmpty()) {
                        HBox recItem = new HBox(8);
                        recItem.setPadding(new Insets(8));
                        recItem.setStyle("-fx-background-color:"+BG_DARK+";-fx-background-radius:6;");
                        String icon = rec.contains("MAIZE") ? "⬢" : rec.contains("TOMATO") ? "◆" : "✓";
                        recItem.getChildren().addAll(
                            lbl(icon, "Verdana", 14, GREEN_BRIGHT, false),
                            lbl(rec.replace("  • ", "").trim(), "Verdana", 10, TEXT_PRI, false)
                        );
                        recContent.getChildren().add(recItem);
                    }
                }
                recCard.setVisible(true); recCard.setManaged(true);

                kpiRow.getChildren().setAll(
                    kpi("Maize Revenue",  "ZMW "+fmt0(adjMzRevenue), "This month", GREEN_BRIGHT),
                    kpi("Tomato Revenue", "ZMW "+fmt0(adjTmRevenue), "This month", GREEN_DARK),
                    kpi("Total Waste",    fmt2(mr.waste+tr.waste)+" t", "Combined", RED),
                    kpi("Food Security",  fmt1(fsScore)+"%", fsStatus(fsScore), statusColor(fsStatus(fsScore)))
                );
                kpiRow.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));
                kpiRow.setVisible(true); kpiRow.setManaged(true);

                // 8. Advance the simulation clock after a successful run.
                totalMonths++;
                currentMonth++;
                if (currentMonth > 12) { currentMonth = 1; simYear++; }
                refreshTopBarMetrics();
                status("Simulation complete. Month advanced to "+getMonthName(currentMonth));
                SimulationDataManager.appendLog("SIM","Revenue ZMW "+fmt2(adjMzRevenue + adjTmRevenue));
                showDashboard();
            } catch (NumberFormatException ex) {
                alert("Input Error", "Please enter valid numbers in all fields.");
            } catch (Exception ex) {
                alert("Simulation Error", "The simulation could not complete: " + ex.getMessage());
            }
        });

        VBox inputTabContent = new VBox(18, formCard, whatIfCard, run);
        inputTabContent.setPadding(new Insets(8));
        VBox resultsTabContent = new VBox(18, kpiRow, resultCard, recCard);
        resultsTabContent.setPadding(new Insets(8));
        Tab inputTab = new Tab("Input", inputTabContent);
        Tab resultsTab = new Tab("Results", resultsTabContent);
        inputTab.setClosable(false);
        resultsTab.setClosable(false);

        setContent(buildTabbedScreen("⊕  Simulation", "Run for " + getMonthName(currentMonth) + " " + simYear, inputTab, resultsTab));
    }

    // ════════════════════════════════════════════════════════════
    //  MAIZE ANALYSIS
    // ════════════════════════════════════════════════════════════
    void showMaize() {
        VBox detail = card("Commodity Details");
        GridPane g = new GridPane(); g.setHgap(28); g.setVgap(9);
        detRow(g,0,"Name",          maize.getName());
        detRow(g,1,"Variety",        maize.getVariety());
        detRow(g,2,"Region",         maize.getRegion());
        detRow(g,3,"Production",     fmt2(maize.getProductionVolume())+" tons");
        detRow(g,4,"Storage Cap.",   fmt2(maize.getStorageCapacity())+" tons");
        detRow(g,5,"Moisture Level", fmt1(maize.getMoistureLevel())+"% — ["+maize.getMoistureStatus()+"]");
        detRow(g,6,"Current Price",  "ZMW "+fmt2(maize.getPricePerTon())+"/ton");
        detRow(g,7,"Monthly Loss",   fmt1(maize.getLossPercentagePerMonth())+"%/month");
        detRow(g,8,"Current Stock",  fmt2(maize.getCurrentStock())+" tons");
        detRow(g,9,"FRA Threshold",  Maize.FRA_RESERVE_THRESHOLD+" tons   FRA Status: "+maize.getFRAStatus(maize.getCurrentStock()));
        detRow(g,10,"Price Floor",   "ZMW "+Maize.PRICE_FLOOR_ZMW+"/ton");
        detRow(g,11,"Price Ceiling", "ZMW "+Maize.PRICE_CEILING_ZMW+"/ton");
        detail.getChildren().add(g);

        VBox edit = card("Update Maize Parameters");
        GridPane eg = new GridPane(); eg.setHgap(16); eg.setVgap(10);
        TextField prodF  = field(String.valueOf(maize.getProductionVolume()), "tons");
        TextField priceF = field(String.valueOf(maize.getPricePerTon()), "ZMW/ton");
        TextField moistF = field(String.valueOf(maize.getMoistureLevel()), "%");
        TextField storF  = field(String.valueOf(maize.getStorageCapacity()), "tons");
        eg.add(flbl("Production Volume:"), 0,0); eg.add(prodF,  1,0);
        eg.add(flbl("Price Per Ton:"),     0,1); eg.add(priceF, 1,1);
        eg.add(flbl("Moisture Level:"),    0,2); eg.add(moistF, 1,2);
        eg.add(flbl("Storage Capacity:"),  0,3); eg.add(storF,  1,3);
        Button upd = primaryBtn("Update Maize Data");
        upd.setOnAction(e -> {
            try {
                maize.setProductionVolume(Double.parseDouble(prodF.getText()));
                baselineMaizePrice = Double.parseDouble(priceF.getText());
                maize.setPricePerTon(baselineMaizePrice);
                maize.setMoistureLevel(Double.parseDouble(moistF.getText()));
                maize.setStorageCapacity(Double.parseDouble(storF.getText()));
                status("Maize data updated."); showMaize();
            } catch (NumberFormatException ex) { alert("Error","Invalid input values."); }
        });
        edit.getChildren().addAll(eg, upd);

        VBox lossChart = card("Storage Loss Projection — 12 Months");
        lossChart.getChildren().add(buildMaizeLossAreaChart());

        Tab overview = new Tab("Overview", new VBox(16, detail));
        Tab update   = new Tab("Update", new VBox(16, edit));
        Tab projection = new Tab("Projection", new VBox(16, lossChart));
        overview.setClosable(false); update.setClosable(false); projection.setClosable(false);

        setContent(buildTabbedScreen("■  Maize", maize.getName()+" — "+maize.getVariety(), overview, update, projection));
    }

    // ════════════════════════════════════════════════════════════
    //  TOMATO ANALYSIS
    // ════════════════════════════════════════════════════════════
    void showTomato() {
        VBox detail = card("Commodity Details");
        GridPane g = new GridPane(); g.setHgap(28); g.setVgap(9);
        detRow(g,0,"Name",          tomato.getName());
        detRow(g,1,"Variety",        tomato.getVariety());
        detRow(g,2,"Region",         tomato.getRegion());
        detRow(g,3,"Production",     fmt2(tomato.getProductionVolume())+" tons");
        detRow(g,4,"Shelf Life",     tomato.getShelfLife()+" days");
        detRow(g,5,"Storage Type",   tomato.getStorageType().toUpperCase());
        detRow(g,6,"Spoilage Rate",  fmt1(tomato.getSpoilageRate())+"%/day (open air baseline)");
        detRow(g,7,"Market Price",   "ZMW "+fmt2(tomato.getMarketPricePerCrate())+"/crate");
        detRow(g,8,"Temperature",    fmt1(tomato.getTemperatureCelsius())+"°C");
        detRow(g,9,"Price Floor",    "ZMW "+Tomato.PRICE_FLOOR_ZMW+"/crate");
        detRow(g,10,"Price Ceiling", "ZMW "+Tomato.PRICE_CEILING_ZMW+"/crate");
        detail.getChildren().add(g);

        VBox edit = card("Update Tomato Parameters");
        GridPane eg = new GridPane(); eg.setHgap(16); eg.setVgap(10);
        TextField tpF  = field(String.valueOf(tomato.getProductionVolume()), "tons");
        TextField tprF = field(String.valueOf(tomato.getMarketPricePerCrate()), "ZMW/crate");
        ComboBox<String> storSel = new ComboBox<>(FXCollections.observableArrayList("open","cold"));
        storSel.setValue(tomato.getStorageType());
        storSel.setStyle("-fx-background-color:"+BG_CARD+";-fx-text-fill:"+TEXT_PRI+";");
        eg.add(flbl("Production Volume:"), 0,0); eg.add(tpF,    1,0);
        eg.add(flbl("Price Per Crate:"),   0,1); eg.add(tprF,   1,1);
        eg.add(flbl("Storage Type:"),      0,2); eg.add(storSel,1,2);
        Button upd = primaryBtn("Update Tomato Data");
        upd.setOnAction(e -> {
            try {
                tomato.setProductionVolume(Double.parseDouble(tpF.getText()));
                baselineTomatoPrice = Double.parseDouble(tprF.getText());
                tomato.setMarketPricePerCrate(baselineTomatoPrice);
                tomato.setStorageType(storSel.getValue());
                status("Tomato data updated."); showTomato();
            } catch (NumberFormatException ex) { alert("Error","Invalid input."); }
        });
        edit.getChildren().addAll(eg, upd);

        VBox spoilChart = card("Spoilage Comparison — Cold vs Open Storage");
        spoilChart.getChildren().add(buildTomatoSpoilChart());

        Tab overview = new Tab("Overview", new VBox(16, detail));
        Tab update   = new Tab("Update", new VBox(16, edit));
        Tab projection = new Tab("Projection", new VBox(16, spoilChart));
        overview.setClosable(false); update.setClosable(false); projection.setClosable(false);

        setContent(buildTabbedScreen("◼  Tomato", tomato.getName()+" — "+tomato.getVariety(), overview, update, projection));
    }

    // ════════════════════════════════════════════════════════════
    //  STORAGE & LOSS
    // ════════════════════════════════════════════════════════════
    void showStorage() {
        VBox mCard = card("Maize Storage Loss — Select Duration");
        HBox mCtrl = new HBox(12); mCtrl.setAlignment(Pos.CENTER_LEFT);
        Label mLbl = lbl("Months:", "Verdana", 11, TEXT_PRI, false);
        Slider mSl = new Slider(1,12,6); mSl.setShowTickLabels(true); mSl.setMajorTickUnit(3);
        Label mVal = lbl("6 months", "Verdana", 11, GREEN_BRIGHT, true);
        mSl.valueProperty().addListener((o,ov,nv)->mVal.setText((int)nv.doubleValue()+" months"));
        mCtrl.getChildren().addAll(mLbl, mSl, mVal);
        TableView<double[]> mTable = lossTable("Month","Remaining (tons)","Loss (tons)","Cumul. %");
        Button mCalc = primaryBtn("Calculate Maize Losses");
        mCalc.setOnAction(e -> populateMaizeLossTable(mTable, (int) mSl.getValue()));
        populateMaizeLossTable(mTable, (int) mSl.getValue());
        mCard.getChildren().addAll(mCtrl, mCalc, mTable);

        VBox tCard = card("Tomato Spoilage — Select Duration");
        HBox tCtrl = new HBox(12); tCtrl.setAlignment(Pos.CENTER_LEFT);
        Label tLbl = lbl("Days:", "Verdana", 11, TEXT_PRI, false);
        Slider tSl = new Slider(1,tomato.getShelfLife(), Math.min(4,tomato.getShelfLife()));
        tSl.setShowTickLabels(true); tSl.setMajorTickUnit(1);
        Label tVal = lbl("4 days", "Verdana", 11, GREEN_BRIGHT, true);
        tSl.valueProperty().addListener((o,ov,nv)->tVal.setText((int)nv.doubleValue()+" days"));
        tCtrl.getChildren().addAll(tLbl, tSl, tVal);
        TableView<double[]> tTable = lossTable("Day","Remaining (tons)","Daily Loss (t)","Nutrition %");
        Button tCalc = primaryBtn("Calculate Tomato Spoilage");
        tCalc.setOnAction(e -> populateTomatoLossTable(tTable, (int) tSl.getValue()));
        populateTomatoLossTable(tTable, (int) tSl.getValue());
        tCard.getChildren().addAll(tCtrl, tCalc, tTable);

        Tab maizeTab = new Tab("Maize Loss", new VBox(18, mCard));
        Tab tomatoTab = new Tab("Tomato Spoilage", new VBox(18, tCard));
        maizeTab.setClosable(false); tomatoTab.setClosable(false);

        setContent(buildTabbedScreen("▢  Storage & Loss", "Project losses over time for both commodities", maizeTab, tomatoTab));
    }

    // ════════════════════════════════════════════════════════════
    //  POLICY SIMULATION
    // ════════════════════════════════════════════════════════════
    void showPolicy() {
        String fra = maize.getFRAStatus(maize.getCurrentStock());
        HBox pRow = new HBox(16);
        pRow.getChildren().addAll(
            policyCard("FRA Reserve Status", fra,
                    String.format("Stock: %.0f t  |  Threshold: %.0f t  |  Critical: %.0f t",
                            maize.getCurrentStock(), Maize.FRA_RESERVE_THRESHOLD, Maize.FRA_CRITICAL_THRESHOLD),
                    statusColor(fra)),
            policyCard("Export Restriction",
                    Maize.EXPORT_RESTRICTION_ACTIVE ? "ACTIVE" : "INACTIVE",
                    "Export threshold: "+Maize.EXPORT_RESTRICTION_THRESHOLD+" t  |  60% of surplus exportable",
                    Maize.EXPORT_RESTRICTION_ACTIVE ? ORANGE : GREEN_BRIGHT),
            policyCard("Moisture Compliance", maize.getMoistureStatus(),
                    String.format("Current: %.1f%%  Optimal: %.1f%%  Max Safe: %.1f%%",
                            maize.getMoistureLevel(), Maize.OPTIMAL_MOISTURE_LEVEL, Maize.MAX_SAFE_MOISTURE_LEVEL),
                    statusColor(maize.getMoistureStatus())),
            policyCard("Price Controls", "ACTIVE",
                    String.format("Maize: ZMW %.0f–%.0f/t   Tomato: ZMW %.0f–%.0f/cr",
                            Maize.PRICE_FLOOR_ZMW, Maize.PRICE_CEILING_ZMW,
                            Tomato.PRICE_FLOOR_ZMW, Tomato.PRICE_CEILING_ZMW),
                    GREEN_BRIGHT)
        );
        pRow.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        VBox simCard = card("Custom Policy Check");
        GridPane pg = new GridPane(); pg.setHgap(16); pg.setVgap(12);
        TextField stkF = field(String.valueOf((int)maize.getCurrentStock()), "tons");
        TextField surF = field(fmt0(currentPolicySurplusInput), "tons");
        pg.add(flbl("Current Maize Stock (tons):"), 0,0); pg.add(stkF, 1,0);
        pg.add(flbl("Maize balance (tons):"),      0,1); pg.add(surF, 1,1);
        
        // Results will show in modern card layout instead of console text
        VBox resultsBox = new VBox(10);
        resultsBox.setPadding(new Insets(8));
        resultsBox.setStyle("-fx-background-color:"+BG_DARK+";");
        
        // Show current policy status by default
        updatePolicyResults(resultsBox, maize.getCurrentStock(), currentPolicySurplusInput);
        
        Button pBtn = primaryBtn("Run Custom Policy Check");
        pBtn.setOnAction(e -> {
            try {
                double stk = Double.parseDouble(stkF.getText().trim());
                double sur = Double.parseDouble(surF.getText().trim());
                updatePolicyResults(resultsBox, stk, sur);
                applyPolicyCheckState(stk, sur);
                status("Custom policy check completed for " + stkF.getText() + " tons stock");
                showPolicy();
            } catch (NumberFormatException ex) { alert("Error","Please enter valid numbers."); }
        });
        simCard.getChildren().addAll(pg, pBtn, resultsBox);

        Tab overview = new Tab("Overview", new VBox(18, pRow));
        Tab tools = new Tab("Tools", new VBox(18, simCard));
        overview.setClosable(false); tools.setClosable(false);

        setContent(buildTabbedScreen("◯  Policy", "FRA Reserve, Export Restriction, Moisture & Price Controls", overview, tools));
    }

    // ════════════════════════════════════════════════════════════
    //  CHARTS
    // ════════════════════════════════════════════════════════════
    void showCharts() {
        if (maizeHist.isEmpty()) {
            VBox c = new VBox(18); c.setPadding(new Insets(8));
            c.getChildren().add(pageHeader("◨  Price & Charts", "Historical simulation data visualisation"));
            VBox empty = card("No Data Yet");
            empty.getChildren().add(lbl("Run at least one monthly simulation to see charts.", "Verdana", 13, TEXT_MUT, false));
            c.getChildren().add(empty);
            ScrollPane scroll = styledScroll();
            scroll.setContent(c);
            setContent(scroll);
            return;
        }

        VBox priceTabContent = new VBox(18);
        priceTabContent.setPadding(new Insets(8));
        priceTabContent.getChildren().addAll(card("Maize Price Trend"), buildMaizePriceChart(), card("Monthly Revenue — Maize vs Tomato"), buildRevenueBarChart());

        VBox wasteTabContent = new VBox(18);
        wasteTabContent.setPadding(new Insets(8));
        wasteTabContent.getChildren().addAll(card("Total Waste Per Month"), buildWasteChart());

        Tab priceTab = new Tab("Price & Revenue", priceTabContent);
        Tab wasteTab = new Tab("Waste", wasteTabContent);
        priceTab.setClosable(false); wasteTab.setClosable(false);

        setContent(buildTabbedScreen("◨  Charts", "Historical simulation data visualisation", priceTab, wasteTab));
    }

    // ════════════════════════════════════════════════════════════
    //  REPORTS
    // ════════════════════════════════════════════════════════════
    void showReports() {
        VBox optCard = card("Report Options");
        HBox optRow1 = new HBox(12);
        Button genBtn = primaryBtn("◉ Generate Season Report");
        Button histBtn = primaryBtn("▲ View Revenue History");
        Button wstBtn = primaryBtn("▼  Waste Analysis");
        optRow1.getChildren().addAll(genBtn, histBtn, wstBtn);
        optRow1.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        HBox optRow2 = new HBox(12);
        Button consoleBtn = secondaryBtn("Print To Console");
        Button expBtn = secondaryBtn("⬇ Export .TXT");
        Button csvBtn = secondaryBtn("⬡ Export .CSV");
        Label expNote = lbl("Monthly summary, total production, total waste, revenue, and food security are shown below", "Verdana", 9, TEXT_MUT, false);
        optRow2.getChildren().addAll(consoleBtn, expBtn, csvBtn, expNote);
        optRow2.getChildren().forEach(n -> HBox.setHgrow(n, Priority.ALWAYS));

        optCard.getChildren().addAll(optRow1, optRow2);

        VBox statsCard = card("⬡ Quick Stats Summary");
        VBox statContent = new VBox(8);
        if (!maizeHist.isEmpty()) {
            double totRev = 0, totWaste = 0;
            for (int i = 0; i < maizeHist.size(); i++) {
                totRev += maizeHist.get(i).revenue + tomatoHist.get(i).revenue;
                totWaste += maizeHist.get(i).waste + tomatoHist.get(i).waste;
            }
            statContent.getChildren().addAll(
                lbl("Total Months Simulated: " + totalMonths, "Verdana", 11, GREEN_BRIGHT, true),
                lbl("Total Revenue Generated: ZMW " + fmt0(totRev), "Verdana", 11, GREEN_LIGHT, false),
                lbl("Total Waste Recorded: " + fmt2(totWaste) + " tons", "Verdana", 11, ORANGE, false),
                lbl("Average Monthly Revenue: ZMW " + fmt0(totRev / Math.max(1, maizeHist.size())), "Verdana", 11, GREEN_DARK, false)
            );
        } else {
            statContent.getChildren().add(lbl("Run simulations first to see statistics", "Verdana", 11, TEXT_MUT, false));
        }
        statsCard.getChildren().add(statContent);

        VBox monthlySummaryCard = card("Monthly Summary Report");
        VBox monthlySummaryContent = new VBox(8);
        monthlySummaryContent.getChildren().addAll(
            lbl("Month: " + getMonthName(currentMonth) + " " + simYear, "Verdana", 11, GREEN_BRIGHT, true),
            lbl("Maize Production: " + fmt2(maize.getProductionVolume()) + " tons", "Verdana", 11, TEXT_PRI, false),
            lbl("Tomato Production: " + fmt2(tomato.getProductionVolume()) + " tons", "Verdana", 11, TEXT_PRI, false),
            lbl("Food Security Indicator: " + fmt1(currentFoodSecurityScore) + "% (" + fsStatus(currentFoodSecurityScore) + ")", "Verdana", 11, TEXT_PRI, false)
        );
        if (currentPolicySnapshot != null) {
            monthlySummaryContent.getChildren().add(
                lbl("Policy Stance: " + currentPolicySnapshot.policyStance(), "Verdana", 11, TEXT_PRI, false)
            );
        }
        if (lastMaizeResult != null && lastTomatoResult != null) {
            monthlySummaryContent.getChildren().addAll(
                lbl("Monthly Waste: " + fmt2(lastMaizeResult.waste + lastTomatoResult.waste) + " tons", "Verdana", 11, ORANGE, false),
                lbl("Monthly Revenue: ZMW " + fmt2(lastCombinedRevenue), "Verdana", 11, GREEN_LIGHT, false)
            );
        } else {
            monthlySummaryContent.getChildren().add(
                lbl("Run a simulation to populate the latest monthly summary values.", "Verdana", 11, TEXT_MUT, false)
            );
        }
        monthlySummaryCard.getChildren().add(monthlySummaryContent);

        genBtn.setOnAction(e -> showReportModal("Monthly Summary Report"));
        histBtn.setOnAction(e -> showReportModal("Revenue History"));
        wstBtn.setOnAction(e -> showReportModal("Waste Analysis"));
        consoleBtn.setOnAction(e -> {
            String reportText = buildPrintableReportText();
            if (reportText == null) { alert("Info","Generate a report first."); return; }
            System.out.println(reportText);
            status("Report printed to console.");
            alert("Success","The report was printed to the console output.");
        });

        expBtn.setOnAction(e -> {
            String reportText = buildPrintableReportText();
            if (reportText == null) { alert("Info","Generate a report first."); return; }
            try {
                String fn = "AgriTwinZM_Report_"+LocalDate.now()+".txt";
                java.io.FileWriter fw = new java.io.FileWriter(fn);
                fw.write(reportText); fw.close();
                status("✓ Report saved to "+fn);
                alert("Success","Professional report exported to "+fn);
            } catch (java.io.IOException ex) { alert("Error","Export failed: "+ex.getMessage()); }
        });

        csvBtn.setOnAction(e -> {
            if (maizeHist.isEmpty()) { alert("Info","Generate a report first."); return; }
            try {
                int start = (currentMonth - maizeHist.size() - 1 + 12) % 12 + 1;
                SimulationDataManager.exportCSV(maizeHist, tomatoHist, start);
                status("CSV exported to agritwin_history.csv");
                alert("Success","CSV exported to agritwin_history.csv");
            } catch (java.io.IOException ex) { alert("Error","CSV export failed: "+ex.getMessage()); }
        });

        Tab optionsTab = new Tab("Options", new VBox(18, optCard));
        Tab dashboardTab = new Tab("Reporting Dashboard", buildReportingDashboardTab());
        VBox summaryBox = new VBox(18, monthlySummaryCard, statsCard);
        summaryBox.setPadding(new Insets(8));
        Tab summaryTab = new Tab("Summary", summaryBox);
        optionsTab.setClosable(false); dashboardTab.setClosable(false); summaryTab.setClosable(false);

        setContent(buildTabbedScreen("▭  Reports", "Generate, view and save reports", optionsTab, dashboardTab, summaryTab));
    }

    Node buildReportingDashboardTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Reporting Dashboard",
                "Monthly summary report, total production, total waste, revenue generated, and food security indicator"));

        double totalMaizeProduction = 0.0;
        double totalTomatoProduction = 0.0;
        double totalWaste = 0.0;
        double totalRevenue = 0.0;
        for (int i = 0; i < maizeHist.size(); i++) {
            totalMaizeProduction += maizeHist.get(i).supply;
            totalTomatoProduction += tomatoHist.get(i).supply;
            totalWaste += maizeHist.get(i).waste + tomatoHist.get(i).waste;
            totalRevenue += maizeHist.get(i).revenue + tomatoHist.get(i).revenue;
        }
        double totalProduction = totalMaizeProduction + totalTomatoProduction;
        double monthlyWaste = (lastMaizeResult != null && lastTomatoResult != null)
                ? lastMaizeResult.waste + lastTomatoResult.waste : 0.0;
        double monthlyRevenue = lastCombinedRevenue;

        HBox topRow = kpiRow(
                kpi("Monthly Summary", getMonthName(currentMonth) + " " + simYear, "Current report month", GREEN_BRIGHT),
                kpi("Total Production", fmt2(totalProduction) + " t", "Maize + tomato output", GREEN_LIGHT),
                kpi("Total Waste", fmt2(totalWaste) + " t", "All recorded losses", ORANGE),
                kpi("Revenue Generated", "ZMW " + fmt0(totalRevenue), "Total from all runs", GOLD)
        );
        HBox secondRow = kpiRow(
                kpi("Food Security", fmt1(currentFoodSecurityScore) + "%", fsStatus(currentFoodSecurityScore), statusColor(fsStatus(currentFoodSecurityScore))),
                kpi("Maize Production", fmt2(totalMaizeProduction) + " t", "Cumulative maize output", GREEN_DARK),
                kpi("Tomato Production", fmt2(totalTomatoProduction) + " t", "Cumulative tomato output", GREEN_DARK),
                kpi("Monthly Revenue", "ZMW " + fmt2(monthlyRevenue), "Latest monthly result", CYAN)
        );

        VBox monthlyCard = card("Monthly Summary Report");
        monthlyCard.getChildren().addAll(
                lbl("Month: " + getMonthName(currentMonth) + " " + simYear, "Verdana", 11, GREEN_BRIGHT, true),
                lbl("Total production this view combines maize and tomato output in tons.", "Verdana", 11, TEXT_MUT, false),
                lbl("Latest monthly waste: " + fmt2(monthlyWaste) + " tons", "Verdana", 11, ORANGE, false),
                lbl("Latest monthly revenue: ZMW " + fmt2(monthlyRevenue), "Verdana", 11, GREEN_LIGHT, false),
                lbl("Food security indicator: " + fmt1(currentFoodSecurityScore) + "% (" + fsStatus(currentFoodSecurityScore) + ")", "Verdana", 11, TEXT_PRI, false)
        );
        if (currentPolicySnapshot != null) {
            monthlyCard.getChildren().add(
                    lbl("Current policy stance: " + currentPolicySnapshot.policyStance(), "Verdana", 11, TEXT_PRI, false)
            );
        }

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, topRow, secondRow, monthlyCard));
        return scroll;
    }

    String buildPrintableReportText() {
        if (maizeHist.isEmpty()) return null;

        double totRev = 0, totMzRev = 0, totTmRev = 0, totWaste = 0, totMzWaste = 0, totTmWaste = 0;
        double totMzProduction = 0, totTmProduction = 0;
        for (int i = 0; i < maizeHist.size(); i++) {
            totMzRev += maizeHist.get(i).revenue;
            totTmRev += tomatoHist.get(i).revenue;
            totRev += maizeHist.get(i).revenue + tomatoHist.get(i).revenue;
            totMzWaste += maizeHist.get(i).waste;
            totTmWaste += tomatoHist.get(i).waste;
            totWaste += maizeHist.get(i).waste + tomatoHist.get(i).waste;
            totMzProduction += maizeHist.get(i).supply;
            totTmProduction += tomatoHist.get(i).supply;
        }
        double totProduction = totMzProduction + totTmProduction;
        double avgMonthlyRev = totRev / Math.max(1, maizeHist.size());
        double avgWaste = totWaste / Math.max(1, maizeHist.size());

        StringBuilder sb = new StringBuilder();
        sb.append("AGRI TWIN ZM REPORT\n");
        sb.append("===================\n\n");
        sb.append("Report details\n");
        sb.append("--------------\n");
        sb.append(String.format("Generated date   : %s\n", LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMMM yyyy"))));
        sb.append(String.format("Simulation period: %d months\n", totalMonths));
        sb.append(String.format("Current month    : %s %d\n\n", getMonthName(currentMonth), simYear));
        sb.append("Summary\n");
        sb.append("-------\n");
        sb.append(String.format("Monthly summary report : %s %d\n", getMonthName(currentMonth), simYear));
        sb.append(String.format("Total production       : %.2f tons\n", totProduction));
        sb.append(String.format("Maize production       : %.2f tons\n", totMzProduction));
        sb.append(String.format("Tomato production      : %.2f tons\n", totTmProduction));
        sb.append(String.format("Total waste            : %.2f tons\n", totWaste));
        sb.append(String.format("Revenue generated      : ZMW %.2f\n", totRev));
        sb.append(String.format("Food security indicator: %s (%.1f%%)\n\n", fsStatus(currentFoodSecurityScore), currentFoodSecurityScore));
        sb.append("Financial summary\n");
        sb.append("-----------------\n");
        sb.append(String.format("Total revenue : ZMW %.2f\n", totRev));
        sb.append(String.format("Maize revenue : ZMW %.2f\n", totMzRev));
        sb.append(String.format("Tomato revenue: ZMW %.2f\n\n", totTmRev));
        sb.append("Waste and loss\n");
        sb.append("--------------\n");
        sb.append(String.format("Total waste     : %.2f tons\n", totWaste));
        sb.append(String.format("Maize loss      : %.2f tons\n", totMzWaste));
        sb.append(String.format("Tomato spoilage : %.2f tons\n\n", totTmWaste));
        sb.append("Monthly breakdown\n");
        sb.append("-----------------\n");
        sb.append(String.format("%-10s %-12s %-12s %-12s %-15s\n", "Month", "Maize", "Tomato", "Waste", "Revenue"));
        sb.append("-".repeat(65)).append("\n");
        for (int i = 0; i < maizeHist.size(); i++) {
            SupplyDemandEngine.SupplyResult mr = maizeHist.get(i);
            SupplyDemandEngine.SupplyResult tr = tomatoHist.get(i);
            int mo = (currentMonth - maizeHist.size() + i - 1 + 12) % 12 + 1;
            double combined = mr.revenue + tr.revenue;
            sb.append(String.format("%-10s %-12.1f %-12.1f %-12.2f ZMW %-10.0f\n",
                    getMonthName(mo).substring(0,3),
                    mr.supply,
                    tr.supply,
                    mr.waste + tr.waste,
                    combined));
        }
        sb.append("-".repeat(65)).append("\n\n");
        sb.append("Key indicators\n");
        sb.append("--------------\n");
        sb.append(String.format("Average monthly revenue : ZMW %.2f\n", avgMonthlyRev));
        sb.append(String.format("Average monthly waste   : %.2f tons\n", avgWaste));
        sb.append(String.format("Maize contribution      : %.1f%% of total revenue\n", totRev == 0 ? 0.0 : (totMzRev / totRev) * 100));
        sb.append(String.format("Tomato contribution     : %.1f%% of total revenue\n", totRev == 0 ? 0.0 : (totTmRev / totRev) * 100));
        sb.append(String.format("Waste percentage        : %.1f%% of total production\n",
                totProduction == 0 ? 0.0 : (totWaste / totProduction) * 100));
        sb.append(String.format("Food security indicator : %s (%.1f%%)\n", fsStatus(currentFoodSecurityScore), currentFoodSecurityScore));
        return sb.toString();
    }

    Node buildFormulasTab() {
        VBox c = new VBox(18);
        c.setPadding(new Insets(16));
        c.getChildren().add(pageHeader("Simple Mathematical Formulas",
                "View the exact simple formulas used by AgriTwin-ZM for supply, waste, price, storage, and policy checks"));

        VBox coreCard = card("Core Supply, Surplus, Shortage, and Revenue");
        coreCard.getChildren().addAll(
                lbl("Maize supply = maize production volume", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize surplus = max(0, supply - demand)", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize shortage = max(0, demand - supply)", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize waste = max(0, surplus - storage capacity)", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize revenue = min(supply, demand) x maize price", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato demand in tons = demand in crates x 20 / 1000", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato surplus = max(0, available supply - demand in tons)", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato shortage = max(0, demand in tons - available supply)", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato waste = spoilage loss + unsold surplus", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato revenue = crates sold x tomato price", "Verdana", 11, TEXT_PRI, false),
                lbl("Crates sold = (tons sold x 1000) / 20", "Verdana", 11, TEXT_PRI, false)
        );

        VBox priceCard = card("Price Adjustment Formulas");
        priceCard.getChildren().addAll(
                lbl("Maize oversupply ratio = surplus / supply", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize price drop = min(oversupply ratio x 0.10, 0.25)", "Verdana", 11, TEXT_PRI, false),
                lbl("New maize price = old price x (1 - price drop)", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize shortage ratio = shortage / demand", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize price rise = min(shortage ratio x 0.10, 0.25)", "Verdana", 11, TEXT_PRI, false),
                lbl("New maize price = old price x (1 + price rise)", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato oversupply ratio = surplus / available supply", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato price drop = min(oversupply ratio x 0.15, 0.25)", "Verdana", 11, TEXT_PRI, false),
                lbl("New tomato price = old price x (1 - price drop)", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato shortage ratio = shortage / demand in tons", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato price rise = min(shortage ratio x 0.15, 0.25)", "Verdana", 11, TEXT_PRI, false),
                lbl("New tomato price = old price x (1 + price rise)", "Verdana", 11, TEXT_PRI, false),
                lbl("Final maize price stays between ZMW 1800 and ZMW 5000", "Verdana", 11, TEXT_PRI, false),
                lbl("Final tomato price stays between ZMW 80 and ZMW 400", "Verdana", 11, TEXT_PRI, false),
                lbl("Price change % = ((new price - old price) / old price) x 100", "Verdana", 11, TEXT_PRI, false)
        );

        VBox storageCard = card("Storage Loss, Spoilage, and Nutrition");
        storageCard.getChildren().addAll(
                lbl("Effective maize loss % = monthly loss %", "Verdana", 11, TEXT_PRI, false),
                lbl("If maize moisture > 14.5, add (moisture - 14.5) x 1.5 to maize loss %", "Verdana", 11, TEXT_PRI, false),
                lbl("Remaining maize next month = current maize - (current maize x effective loss % / 100)", "Verdana", 11, TEXT_PRI, false),
                lbl("If tomato storage is cold, effective spoilage % = spoilage rate x 0.4", "Verdana", 11, TEXT_PRI, false),
                lbl("If tomato storage is open, effective spoilage % = spoilage rate", "Verdana", 11, TEXT_PRI, false),
                lbl("If open storage temperature > 30 C, add (temperature - 30) x 0.5 to spoilage %", "Verdana", 11, TEXT_PRI, false),
                lbl("Remaining tomatoes next day = current tomatoes - (current tomatoes x effective spoilage % / 100)", "Verdana", 11, TEXT_PRI, false),
                lbl("If cold storage, nutrition loss per day = 4%", "Verdana", 11, TEXT_PRI, false),
                lbl("If open storage, nutrition loss per day = 11%", "Verdana", 11, TEXT_PRI, false),
                lbl("Nutrition next day = current nutrition - (current nutrition x daily loss % / 100)", "Verdana", 11, TEXT_PRI, false)
        );

        VBox securityCard = card("Food Security, Forecast, and Policy Thresholds");
        securityCard.getChildren().addAll(
                lbl("Maize coverage = 1 - (maize shortage / maize demand)", "Verdana", 11, TEXT_PRI, false),
                lbl("Tomato coverage = 1 - (tomato shortage / tomato demand in tons)", "Verdana", 11, TEXT_PRI, false),
                lbl("Reserve ratio = maize stock after loss / 500", "Verdana", 11, TEXT_PRI, false),
                lbl("Combined waste ratio = (maize waste + tomato waste) / (maize supply + tomato supply)", "Verdana", 11, TEXT_PRI, false),
                lbl("Nutrition ratio = nutrition retention / 100", "Verdana", 11, TEXT_PRI, false),
                lbl("Food security score = (maize coverage x 40) + (tomato coverage x 20) + (reserve ratio x 20) + ((1 - combined waste ratio) x 10) + (nutrition ratio x 10)", "Verdana", 11, TEXT_PRI, false),
                lbl("Forecast demand = average of last N demand values", "Verdana", 11, TEXT_PRI, false),
                lbl("Maize balance = surplus - shortage", "Verdana", 11, TEXT_PRI, false),
                lbl("FRA CRITICAL if stock < 200", "Verdana", 11, TEXT_PRI, false),
                lbl("FRA BELOW THRESHOLD if stock < 500", "Verdana", 11, TEXT_PRI, false),
                lbl("FRA ADEQUATE if stock < 750", "Verdana", 11, TEXT_PRI, false),
                lbl("FRA SURPLUS if stock >= 750", "Verdana", 11, TEXT_PRI, false),
                lbl("Strong maize surplus if maize balance > 1000", "Verdana", 11, TEXT_PRI, false),
                lbl("High tomato spoilage if spoilage rate > 25%", "Verdana", 11, TEXT_PRI, false)
        );

        ScrollPane scroll = styledScroll();
        scroll.setContent(new VBox(18, coreCard, priceCard, storageCard, securityCard));
        return scroll;
    }

    // Modal Dialog for detailed reports (Enhancement 6)
    void showReportModal(String type) {
        Stage reportStage = new Stage();
        reportStage.setTitle("AgriTwin-ZM - " + type);
        reportStage.initModality(Modality.APPLICATION_MODAL);
        reportStage.setResizable(true);
        reportStage.setMinWidth(600);
        reportStage.setMinHeight(500);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color:white;");

        // Header
        HBox header = new HBox();
        header.setPadding(new Insets(15));
        header.setStyle("-fx-background-color:#f8f9fa;-fx-border-color:#dee2e6;-fx-border-width:0 0 1 0;");
        Label title = lbl("◉ " + type, "Verdana", 18, "#000000", true);
        header.getChildren().add(title);
        root.setTop(header);

        ScrollPane content = new ScrollPane();
        content.setStyle("-fx-background:white;-fx-control-inner-background:white;");
        content.setFitToWidth(true);

        if (maizeHist.isEmpty()) {
            Label noData = lbl("No simulation data available.\n\nRun monthly simulations first to generate reports.", "Verdana", 14, "#000000", false);
            noData.setPadding(new Insets(20));
            content.setContent(noData);
        } else {
            VBox reportContent = new VBox(15);
            reportContent.setPadding(new Insets(20));
            reportContent.setStyle("-fx-background-color:white;");

            // Report header
            VBox headerBox = new VBox(5);
            headerBox.getChildren().addAll(
                lbl("AgriTwin-ZM Agricultural Digital Twin", "Verdana", 16, "#2e7d32", true),
                lbl("Report Generated: " + LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")), "Verdana", 12, "#000000", false),
                lbl("Simulation Period: " + totalMonths + " months", "Verdana", 12, "#000000", false)
            );
            reportContent.getChildren().add(headerBox);
            reportContent.getChildren().add(new Separator());

            if ("Season Report".equals(type) || "Monthly Summary Report".equals(type)) {
                reportContent.getChildren().add(lbl("═══ SEASON SUMMARY ═══", "Verdana", 14, "#2e7d32", true));
                
                double totRev = 0, totWaste = 0;
                for (int i = 0; i < maizeHist.size(); i++) {
                    totRev += maizeHist.get(i).revenue + tomatoHist.get(i).revenue;
                    totWaste += maizeHist.get(i).waste + tomatoHist.get(i).waste;
                }
                
                GridPane summary = new GridPane();
                summary.setHgap(20);
                summary.setVgap(10);
                summary.setPadding(new Insets(10));
                summary.add(lbl("Total Months Simulated:", "Verdana", 12, "#000000", false), 0, 0);
                summary.add(lbl(String.valueOf(totalMonths), "Verdana", 12, "#2e7d32", true), 1, 0);
                summary.add(lbl("Total Revenue Generated:", "Verdana", 12, "#000000", false), 0, 1);
                summary.add(lbl("ZMW " + fmt0(totRev), "Verdana", 12, "#27ae60", true), 1, 1);
                summary.add(lbl("Total Waste Recorded:", "Verdana", 12, "#000000", false), 0, 2);
                summary.add(lbl(fmt2(totWaste) + " tons", "Verdana", 12, "#e67e22", true), 1, 2);
                summary.add(lbl("Average Monthly Revenue:", "Verdana", 12, "#000000", false), 0, 3);
                summary.add(lbl("ZMW " + fmt0(totRev / Math.max(1, maizeHist.size())), "Verdana", 12, "#27ae60", true), 1, 3);
                
                reportContent.getChildren().add(summary);
                
            } else if ("Revenue History".equals(type)) {
                reportContent.getChildren().add(lbl("═══ MONTHLY REVENUE HISTORY ═══", "Verdana", 14, "#2e7d32", true));
                
                VBox historyBox = new VBox(5);
                for (int i = 0; i < maizeHist.size(); i++) {
                    double combined = maizeHist.get(i).revenue + tomatoHist.get(i).revenue;
                    int mo = (currentMonth - maizeHist.size() + i - 1 + 12) % 12 + 1;
                    HBox row = new HBox(15);
                    row.setPadding(new Insets(8));
                    row.setStyle("-fx-background-color:#f8f9fa;-fx-background-radius:4;");
                    row.getChildren().addAll(
                        lbl(getMonthName(mo) + " " + simYear, "Verdana", 12, "#000000", false),
                        lbl("ZMW " + fmt0(combined), "Verdana", 13, "#27ae60", true)
                    );
                    HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
                    ((Label)row.getChildren().get(1)).setAlignment(Pos.CENTER_RIGHT);
                    historyBox.getChildren().add(row);
                }
                reportContent.getChildren().add(historyBox);
                
            } else if ("Waste Analysis".equals(type)) {
                reportContent.getChildren().add(lbl("═══ WASTE ANALYSIS ═══", "Verdana", 14, "#2e7d32", true));
                
                VBox wasteBox = new VBox(5);
                for (int i = 0; i < maizeHist.size(); i++) {
                    double waste = maizeHist.get(i).waste + tomatoHist.get(i).waste;
                    int mo = (currentMonth - maizeHist.size() + i - 1 + 12) % 12 + 1;
                    HBox row = new HBox(15);
                    row.setPadding(new Insets(8));
                    row.setStyle("-fx-background-color:#f8f9fa;-fx-background-radius:4;");
                    row.getChildren().addAll(
                        lbl(getMonthName(mo) + " " + simYear, "Verdana", 12, "#000000", false),
                        lbl(fmt2(waste) + " tons", "Verdana", 13, "#e74c3c", true)
                    );
                    HBox.setHgrow(row.getChildren().get(1), Priority.ALWAYS);
                    ((Label)row.getChildren().get(1)).setAlignment(Pos.CENTER_RIGHT);
                    wasteBox.getChildren().add(row);
                }
                reportContent.getChildren().add(wasteBox);
            }

            content.setContent(reportContent);
        }

        root.setCenter(content);

        // Footer with close button
        HBox footer = new HBox();
        footer.setPadding(new Insets(15));
        footer.setStyle("-fx-background-color:#f8f9fa;-fx-border-color:#dee2e6;-fx-border-width:1 0 0 0;");
        footer.setAlignment(Pos.CENTER_RIGHT);
        Button closeBtn = new Button("Close Report");
        closeBtn.setFont(Font.font("Verdana", 12));
        closeBtn.setPadding(new Insets(8, 16, 8, 16));
        closeBtn.setStyle("-fx-background-color:#007bff;-fx-text-fill:white;-fx-background-radius:4;-fx-cursor:hand;");
        closeBtn.setOnMouseEntered(e -> closeBtn.setStyle("-fx-background-color:#0056b3;-fx-text-fill:white;-fx-background-radius:4;-fx-cursor:hand;"));
        closeBtn.setOnMouseExited(e -> closeBtn.setStyle("-fx-background-color:#007bff;-fx-text-fill:white;-fx-background-radius:4;-fx-cursor:hand;"));
        closeBtn.setOnAction(e -> reportStage.close());
        footer.getChildren().add(closeBtn);
        root.setBottom(footer);

        Scene scene = new Scene(root);
        reportStage.setScene(scene);
        reportStage.showAndWait();
    }

    // ════════════════════════════════════════════════════════════
    //  SCENARIO ANALYSIS
    // ════════════════════════════════════════════════════════════
    void showScenarios() {
        VBox dCard = card("Drought Scenario — Reduced Production");
        GridPane dg = new GridPane(); dg.setHgap(16); dg.setVgap(10);
        TextField dRed = field("30", "%");
        dg.add(flbl("Production reduction (%):"), 0,0); dg.add(dRed, 1,0);
        VBox dOut = scenarioOutputBox();
        Button dBtn = primaryBtn("Run Drought Scenario");
        dBtn.setOnAction(e -> {
            try {
                double red = Double.parseDouble(dRed.getText());
                double reduced  = maize.getProductionVolume() * (1 - red/100);
                double pImpact  = Math.min(maize.getPricePerTon()*(1+(red/100)*1.5), Maize.PRICE_CEILING_ZMW);
                double sImpact  = maize.getCurrentStock() - (maize.getProductionVolume()-reduced);
                double revLoss  = (maize.getProductionVolume()-reduced)*maize.getPricePerTon();
                String fraStatus = maize.getFRAStatus(sImpact);
                String recommendation = sImpact < Maize.FRA_RESERVE_THRESHOLD
                        ? "Activate pre-emptive import contracts and reserve protection measures."
                        : "Reserves remain above the safety line, but close monitoring is still advised.";
                dOut.getChildren().setAll(
                    scenarioMetricRow(
                        kpi("Production", fmt2(reduced)+" t", "After drought impact", ORANGE),
                        kpi("Shortfall", fmt2(maize.getProductionVolume()-reduced)+" t", "Lost output", RED),
                        kpi("Projected Price", "ZMW "+fmt0(pImpact)+"/t", "Market reaction", GOLD)),
                    scenarioMetricRow(
                        kpi("Projected Stock", fmt2(sImpact)+" t", "Reserve balance", statusColor(fraStatus)),
                        kpi("Revenue Loss", "ZMW "+fmt0(revLoss), "Estimated downside", RED),
                        kpi("FRA Status", fraStatus, "Reserve check", statusColor(fraStatus))),
                    buildResultCard("Scenario Narrative", fraStatus,
                        String.format("A %.0f%% production shock cuts maize output from %s t to %s t and pushes the market toward tighter supply.",
                            red, fmt2(maize.getProductionVolume()), fmt2(reduced)),
                        statusColor(fraStatus)),
                    buildResultCard("Recommended Response",
                        sImpact < Maize.FRA_RESERVE_THRESHOLD ? "URGENT ACTION" : "WATCH CLOSELY",
                        recommendation,
                        sImpact < Maize.FRA_RESERVE_THRESHOLD ? RED : ORANGE)
                );
                dOut.setVisible(true); dOut.setManaged(true);
            } catch (NumberFormatException ex) { alert("Error","Invalid input."); }
        });
        dCard.getChildren().addAll(dg, dBtn, dOut);

        VBox bCard = card("Bumper Harvest Scenario — Increased Production");
        GridPane bg = new GridPane(); bg.setHgap(16); bg.setVgap(10);
        TextField bInc = field("40", "%");
        bg.add(flbl("Production increase (%):"), 0,0); bg.add(bInc, 1,0);
        TextArea bOut = resultArea();
        Button bBtn = primaryBtn("Run Bumper Harvest Scenario");
        bBtn.setOnAction(e -> {
            try {
                double inc = Double.parseDouble(bInc.getText());
                double increased = maize.getProductionVolume()*(1+inc/100);
                double pImpact   = Math.max(maize.getPricePerTon()*(1-(inc/100)*0.6), Maize.PRICE_FLOOR_ZMW);
                double overflow  = Math.max(0, increased - maize.getStorageCapacity());
                double revGain   = (increased-maize.getProductionVolume())*pImpact;
                bOut.setText(String.format(
                    "=== BUMPER HARVEST: +%.0f%% production ===%n" +
                    "  Normal production   : %.2f t%n" +
                    "  Bumper production   : %.2f t%n" +
                    "  Storage capacity    : %.2f t%n" +
                    "  Storage overflow    : %.2f t%n" +
                    "  Projected price     : ZMW %.2f/t%n" +
                    "  Extra revenue est.  : ZMW %.2f%n" +
                    "  Recommendation      : %s",
                    inc, maize.getProductionVolume(), increased,
                    maize.getStorageCapacity(), overflow, pImpact, revGain,
                    overflow > 0
                        ? "ALERT: "+fmt2(overflow)+" t cannot be stored — rent emergency warehouse space."
                        : "All surplus can be stored within current capacity."));
            } catch (NumberFormatException ex) { alert("Error","Invalid input."); }
        });
        bCard.getChildren().addAll(bg, bBtn, bOut);

        VBox csCard = card("Cold Storage Upgrade — Tomato Value Saved");
        HBox csRow = new HBox(12); csRow.setAlignment(Pos.CENTER_LEFT);
        Label dLabel = lbl("Days before market:", "Verdana", 11, TEXT_PRI, false);
        Slider csSl = new Slider(1, tomato.getShelfLife(), 4);
        csSl.setShowTickLabels(true); csSl.setMajorTickUnit(1);
        Label csVal = lbl("4 days", "Verdana", 11, GREEN_BRIGHT, true);
        csSl.valueProperty().addListener((o,ov,nv)->csVal.setText((int)nv.doubleValue()+" days"));
        csRow.getChildren().addAll(dLabel, csSl, csVal);
        TextArea csOut = resultArea();
        Button csBtn = primaryBtn("Compare Open vs Cold Storage");
        csBtn.setOnAction(e -> {
            int d = (int)csSl.getValue();
            double openRem = tomato.getProductionVolume()*1000;
            double coldRem = tomato.getProductionVolume()*1000;
            double openRate = tomato.getSpoilageRate();
            double coldRate = tomato.getSpoilageRate() * Tomato.COLD_SPOILAGE_MULTIPLIER;
            for (int i=0; i<d && i<tomato.getShelfLife(); i++) {
                openRem -= openRem*(openRate/100);
                coldRem -= coldRem*(coldRate/100);
            }
            double openT = openRem/1000, coldT = coldRem/1000;
            double openRev = tomato.calculateCrates(openT)*tomato.getMarketPricePerCrate();
            double coldRev = tomato.calculateCrates(coldT)*tomato.getMarketPricePerCrate();
            csOut.setText(String.format(
                "=== STORAGE COMPARISON: %d days ===%n%n" +
                "  %-22s %-16s %s%n" +
                "  %-22s %-16s %s%n" +
                "  %-22s %-16s %s%n" +
                "  %-22s %-16s %s%n%n" +
                "  Revenue gain from cold storage: ZMW %.2f%n" +
                "  RECOMMENDATION: %s",
                d,
                "Metric", "OPEN STORAGE", "COLD STORAGE",
                "Remaining stock (t)", fmt2(openT), fmt2(coldT),
                "Spoilage loss (t)", fmt2(tomato.getProductionVolume()-openT), fmt2(tomato.getProductionVolume()-coldT),
                "Revenue (ZMW)", fmt2(openRev), fmt2(coldRev),
                coldRev-openRev,
                coldRev > openRev
                    ? "Cold storage saves ZMW "+fmt2(coldRev-openRev)+" — invest in cold chain!"
                    : "Open storage sufficient for this time window."));
        });
        csCard.getChildren().addAll(csRow, csBtn, csOut);

        Tab droughtTab = new Tab("Drought", new VBox(18, dCard));
        Tab bumperTab = new Tab("Bumper Harvest", new VBox(18, bCard));
        Tab coldTab = new Tab("Cold Storage", new VBox(18, csCard));
        droughtTab.setClosable(false); bumperTab.setClosable(false); coldTab.setClosable(false);

        setContent(buildTabbedScreen("◎  Scenarios", "Drought, Bumper Harvest and Storage Upgrade Scenarios", droughtTab, bumperTab, coldTab));
    }

    // ════════════════════════════════════════════════════════════
    //  CHART BUILDERS
    // ════════════════════════════════════════════════════════════
    // Refined scenario screen with dashboard-style outputs instead of console-like text dumps.
    void showScenariosRefined() {
        VBox dCard = card("Drought Stress Test");
        GridPane dg = new GridPane(); dg.setHgap(16); dg.setVgap(10);
        TextField dRed = field("30", "%");
        dg.add(flbl("Production reduction (%):"), 0,0); dg.add(dRed, 1,0);
        VBox dOut = scenarioOutputBox();
        Button dBtn = primaryBtn("Model Drought");
        dBtn.setOnAction(e -> {
            try {
                double red = Double.parseDouble(dRed.getText());
                double reduced = maize.getProductionVolume() * (1 - red / 100);
                double pImpact = Math.min(maize.getPricePerTon() * (1 + (red / 100) * 1.5), Maize.PRICE_CEILING_ZMW);
                double sImpact = maize.getCurrentStock() - (maize.getProductionVolume() - reduced);
                double revLoss = (maize.getProductionVolume() - reduced) * maize.getPricePerTon();
                String fraStatus = maize.getFRAStatus(sImpact);
                dOut.getChildren().setAll(
                        scenarioMetricRow(
                                kpi("Output", fmt2(reduced) + " t", "After drought shock", ORANGE),
                                kpi("Shortfall", fmt2(maize.getProductionVolume() - reduced) + " t", "Lost production", RED),
                                kpi("Price", "ZMW " + fmt0(pImpact) + "/t", "Likely price response", GOLD)),
                        scenarioMetricRow(
                                kpi("Reserve Stock", fmt2(sImpact) + " t", "Projected reserve", statusColor(fraStatus)),
                                kpi("Revenue Loss", "ZMW " + fmt0(revLoss), "Estimated downside", RED),
                                kpi("FRA Status", fraStatus, "Food reserve health", statusColor(fraStatus))),
                        buildResultCard("Scenario Narrative", fraStatus,
                                String.format("A %.0f%% drought shock cuts maize output from %s t to %s t and tightens supply across the market.",
                                        red, fmt2(maize.getProductionVolume()), fmt2(reduced)),
                                statusColor(fraStatus)),
                        buildResultCard("Recommended Response",
                                sImpact < Maize.FRA_RESERVE_THRESHOLD ? "ACTIVATE RESPONSE" : "MONITOR CLOSELY",
                                sImpact < Maize.FRA_RESERVE_THRESHOLD
                                        ? "Protect reserve stock, line up imports, and prioritize distribution to high-risk areas."
                                        : "Reserves remain above the threshold, but price pressure suggests early contingency planning.",
                                sImpact < Maize.FRA_RESERVE_THRESHOLD ? RED : ORANGE)
                );
                dOut.setVisible(true); dOut.setManaged(true);
            } catch (NumberFormatException ex) {
                alert("Error", "Invalid input.");
            }
        });
        dCard.getChildren().addAll(dg, dBtn, dOut);

        VBox bCard = card("Bumper Harvest Outlook");
        GridPane bg = new GridPane(); bg.setHgap(16); bg.setVgap(10);
        TextField bInc = field("40", "%");
        bg.add(flbl("Production increase (%):"), 0,0); bg.add(bInc, 1,0);
        VBox bOut = scenarioOutputBox();
        Button bBtn = primaryBtn("Model Surplus");
        bBtn.setOnAction(e -> {
            try {
                double inc = Double.parseDouble(bInc.getText());
                double increased = maize.getProductionVolume() * (1 + inc / 100);
                double pImpact = Math.max(maize.getPricePerTon() * (1 - (inc / 100) * 0.6), Maize.PRICE_FLOOR_ZMW);
                double overflow = Math.max(0, increased - maize.getStorageCapacity());
                double revGain = (increased - maize.getProductionVolume()) * pImpact;
                bOut.getChildren().setAll(
                        scenarioMetricRow(
                                kpi("Output", fmt2(increased) + " t", "Enhanced harvest", GREEN_BRIGHT),
                                kpi("Overflow", fmt2(overflow) + " t", "Storage pressure", overflow > 0 ? ORANGE : GREEN_BRIGHT),
                                kpi("Price", "ZMW " + fmt0(pImpact) + "/t", "Lower due to surplus", GOLD)),
                        scenarioMetricRow(
                                kpi("Revenue Upside", "ZMW " + fmt0(revGain), "Added value", GREEN_BRIGHT),
                                kpi("Storage Capacity", fmt2(maize.getStorageCapacity()) + " t", "Warehouse limit", CYAN),
                                kpi("Readiness", overflow > 0 ? "EXPAND STORAGE" : "CAPACITY OK", "Operational status", overflow > 0 ? ORANGE : GREEN_BRIGHT)),
                        buildResultCard("Scenario Narrative", overflow > 0 ? "SURPLUS PRESSURE" : "MANAGEABLE SURPLUS",
                                String.format("A %.0f%% bumper harvest pushes production to %s t and softens prices as more grain reaches market.",
                                        inc, fmt2(increased)),
                                overflow > 0 ? ORANGE : GREEN_BRIGHT),
                        buildResultCard("Recommended Response",
                                overflow > 0 ? "ADD WAREHOUSING" : "STAGGER SALES",
                                overflow > 0
                                        ? "Secure temporary warehouse space and phase sales to avoid avoidable losses."
                                        : "Current storage can absorb the harvest, so focus on timing sales for better prices.",
                                overflow > 0 ? ORANGE : GREEN_BRIGHT)
                );
                bOut.setVisible(true); bOut.setManaged(true);
            } catch (NumberFormatException ex) {
                alert("Error", "Invalid input.");
            }
        });
        bCard.getChildren().addAll(bg, bBtn, bOut);

        VBox csCard = card("Cold Chain Value Recovery");
        HBox csRow = new HBox(12); csRow.setAlignment(Pos.CENTER_LEFT);
        Label dLabel = lbl("Days before market:", "Verdana", 11, TEXT_PRI, false);
        Slider csSl = new Slider(1, tomato.getShelfLife(), 4);
        csSl.setShowTickLabels(true); csSl.setMajorTickUnit(1);
        Label csVal = lbl("4 days", "Verdana", 11, GREEN_BRIGHT, true);
        csSl.valueProperty().addListener((o,ov,nv)->csVal.setText((int)nv.doubleValue()+" days"));
        csRow.getChildren().addAll(dLabel, csSl, csVal);
        VBox csOut = scenarioOutputBox();
        Button csBtn = primaryBtn("Compare Storage Modes");
        csBtn.setOnAction(e -> {
            int d = (int) csSl.getValue();
            double openRem = tomato.getProductionVolume() * 1000;
            double coldRem = tomato.getProductionVolume() * 1000;
            double openRate = tomato.getSpoilageRate();
            double coldRate = tomato.getSpoilageRate() * Tomato.COLD_SPOILAGE_MULTIPLIER;
            for (int i = 0; i < d && i < tomato.getShelfLife(); i++) {
                openRem -= openRem * (openRate / 100);
                coldRem -= coldRem * (coldRate / 100);
            }
            double openT = openRem / 1000;
            double coldT = coldRem / 1000;
            double openRev = tomato.calculateCrates(openT) * tomato.getMarketPricePerCrate();
            double coldRev = tomato.calculateCrates(coldT) * tomato.getMarketPricePerCrate();
            double valueSaved = coldRev - openRev;
            csOut.getChildren().setAll(
                    scenarioMetricRow(
                            kpi("Open Stock", fmt2(openT) + " t", "After " + d + " days", ORANGE),
                            kpi("Cold Stock", fmt2(coldT) + " t", "After " + d + " days", GREEN_BRIGHT),
                            kpi("Value Saved", "ZMW " + fmt0(valueSaved), "Cold-chain edge", valueSaved > 0 ? GOLD : TEXT_MUT)),
                    scenarioMetricRow(
                            kpi("Open Loss", fmt2(tomato.getProductionVolume() - openT) + " t", "Spoilage", RED),
                            kpi("Cold Loss", fmt2(tomato.getProductionVolume() - coldT) + " t", "Spoilage", GREEN_DARK),
                            kpi("Decision", valueSaved > 0 ? "UPGRADE STORAGE" : "CURRENT METHOD OK", "Best choice", valueSaved > 0 ? GREEN_BRIGHT : CYAN)),
                    buildResultCard("Storage Comparison", valueSaved > 0 ? "COLD CHAIN WINS" : "SMALL GAP",
                            String.format("Over %d days, cold storage preserves %s t versus %s t in open storage and improves revenue by ZMW %s.",
                                    d, fmt2(coldT), fmt2(openT), fmt0(valueSaved)),
                            valueSaved > 0 ? GREEN_BRIGHT : ORANGE),
                    buildResultCard("Recommended Response",
                            valueSaved > 0 ? "INVEST IN COOLING" : "MAINTAIN CURRENT FLOW",
                            valueSaved > 0
                                    ? "Cold storage materially protects tomato value and should be prioritized where spoilage is recurring."
                                    : "For this window, the value difference is small enough that current handling remains acceptable.",
                            valueSaved > 0 ? GOLD : GREEN_DARK)
            );
            csOut.setVisible(true); csOut.setManaged(true);
        });
        csCard.getChildren().addAll(csRow, csBtn, csOut);

        Tab droughtTab = new Tab("Drought", new VBox(18, dCard));
        Tab bumperTab = new Tab("Bumper Harvest", new VBox(18, bCard));
        Tab coldTab = new Tab("Cold Storage", new VBox(18, csCard));
        droughtTab.setClosable(false); bumperTab.setClosable(false); coldTab.setClosable(false);

        setContent(buildTabbedScreen("◎  Scenarios", "Stress-test production, reserves and storage strategy with polished scenario dashboards", droughtTab, bumperTab, coldTab));
    }

    AreaChart<String,Number> buildMaizeLossAreaChart() {
        CategoryAxis x = ax("Month"); NumberAxis y = nx("Stock (tons)");
        AreaChart<String,Number> ch = new AreaChart<>(x,y);
        ch.setTitle("Maize Stock Over 12 Months"); ch.setPrefHeight(260);
        ch.setStyle("-fx-background-color:transparent;");
        ch.setCreateSymbols(false); ch.setLegendVisible(false);
        XYChart.Series<String,Number> s = new XYChart.Series<>();
        double[] data = maize.getStorageLossBreakdown(12);
        for (int i=0; i<data.length; i++) s.getData().add(new XYChart.Data<>("M"+i, data[i]));
        ch.getData().add(s); return ch;
    }

    @SuppressWarnings("unchecked")
    LineChart<String,Number> buildTomatoSpoilChart() {
        CategoryAxis x = ax("Day"); NumberAxis y = nx("Stock (tons)");
        LineChart<String,Number> ch = new LineChart<>(x,y);
        ch.setTitle("Tomato Spoilage: Open vs Cold Storage"); ch.setPrefHeight(260);
        ch.setStyle("-fx-background-color:transparent;");
        XYChart.Series<String,Number> os = new XYChart.Series<>(); os.setName("Open");
        XYChart.Series<String,Number> cs2 = new XYChart.Series<>(); cs2.setName("Cold");
        String orig = tomato.getStorageType();
        int d = tomato.getShelfLife();
        double[] od = tomato.getSpoilageBreakdown(d);
        tomato.setStorageType("cold");
        double[] cd = tomato.getSpoilageBreakdown(d);
        tomato.setStorageType(orig);
        for (int i=0; i<od.length; i++) {
            os.getData().add(new XYChart.Data<>("D"+i, od[i]));
            cs2.getData().add(new XYChart.Data<>("D"+i, cd[i]));
        }
        ch.getData().addAll(os, cs2); return ch;
    }

    LineChart<String,Number> buildMaizePriceChart() {
        CategoryAxis x = ax("Month"); NumberAxis y = nx("Price (ZMW/ton)");
        LineChart<String,Number> ch = new LineChart<>(x,y);
        ch.setTitle("Maize Price Trend"); ch.setPrefHeight(270);
        ch.setStyle("-fx-background-color:transparent;");
        XYChart.Series<String,Number> s = new XYChart.Series<>(); s.setName("Maize Price");
        ArrayList<Double> h2 = maize.getPriceHistory();
        ArrayList<String> lb = maize.getMonthLabels();
        for (int i=0; i<h2.size(); i++) s.getData().add(new XYChart.Data<>(i<lb.size()?lb.get(i):"M"+(i+1), h2.get(i)));
        ch.getData().add(s); return ch;
    }

    @SuppressWarnings("unchecked")
    BarChart<String,Number> buildRevenueBarChart() {
        CategoryAxis x = ax("Month"); NumberAxis y = nx("Revenue (ZMW)");
        BarChart<String,Number> ch = new BarChart<>(x,y);
        ch.setTitle("Monthly Revenue"); ch.setPrefHeight(270);
        ch.setStyle("-fx-background-color:transparent;");
        XYChart.Series<String,Number> ms = new XYChart.Series<>(); ms.setName("Maize");
        XYChart.Series<String,Number> ts = new XYChart.Series<>(); ts.setName("Tomato");
        ArrayList<String> lb = maize.getMonthLabels();
        for (int i=0; i<maizeHist.size(); i++) {
            String l = i<lb.size()?lb.get(i):"M"+(i+1);
            ms.getData().add(new XYChart.Data<>(l, maizeHist.get(i).revenue));
            ts.getData().add(new XYChart.Data<>(l, tomatoHist.get(i).revenue));
        }
        ch.getData().addAll(ms,ts); return ch;
    }

    @SuppressWarnings("unchecked")
    AreaChart<String,Number> buildWasteChart() {
        CategoryAxis x = ax("Month"); NumberAxis y = nx("Waste (tons)");
        AreaChart<String,Number> ch = new AreaChart<>(x,y);
        ch.setTitle("Total Waste Per Month"); ch.setPrefHeight(260);
        ch.setStyle("-fx-background-color:transparent;");
        XYChart.Series<String,Number> s = new XYChart.Series<>(); s.setName("Waste");
        ArrayList<String> lb = maize.getMonthLabels();
        for (int i=0; i<maizeHist.size(); i++) {
            String l = i<lb.size()?lb.get(i):"M"+(i+1);
            s.getData().add(new XYChart.Data<>(l, maizeHist.get(i).waste+tomatoHist.get(i).waste));
        }
        ch.getData().add(s); return ch;
    }

    VBox buildOverviewBarChart() {
        VBox card = card("Supply vs Demand Overview");
        CategoryAxis x = ax(""); NumberAxis y = nx("tons");
        BarChart<String,Number> ch = new BarChart<>(x,y);
        ch.setStyle("-fx-background-color:transparent;"); ch.setPrefHeight(200);
        XYChart.Series<String,Number> ss = new XYChart.Series<>(); ss.setName("Supply");
        XYChart.Series<String,Number> ds = new XYChart.Series<>(); ds.setName("Est. Demand");
        ss.getData().add(new XYChart.Data<>("Maize", maize.getProductionVolume()));
        ds.getData().add(new XYChart.Data<>("Maize", 1100));
        ss.getData().add(new XYChart.Data<>("Tomato", tomato.getProductionVolume()));
        ds.getData().add(new XYChart.Data<>("Tomato", 300));
        ch.getData().addAll(ss,ds);
        card.getChildren().add(ch);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    VBox buildFoodSecGauge() {
        VBox card = card("Food Security Score");
        double score = currentFoodSecurityScore;
        StackPane gauge = new StackPane();
        gauge.setPrefSize(180,180);
        Arc bg2 = new Arc(90,90,70,70,-210,240); bg2.setType(ArcType.OPEN);
        bg2.setFill(Color.TRANSPARENT); bg2.setStroke(Color.web(BG_DARK)); bg2.setStrokeWidth(13);
        Arc arc = new Arc(90,90,70,70,-210,240*(score/100));
        arc.setType(ArcType.OPEN); arc.setFill(Color.TRANSPARENT);
        arc.setStroke(Color.web(score>=70?GREEN_BRIGHT:score>=50?ORANGE:RED));
        arc.setStrokeWidth(13); arc.setStrokeLineCap(StrokeLineCap.ROUND);
        Label sl = lbl(String.format("%.0f%%",score),"Verdana",28,GREEN_BRIGHT,true);
        Label st2 = lbl(fsStatus(score),"Verdana",9,TEXT_MUT,false);
        VBox inner = new VBox(2); inner.setAlignment(Pos.CENTER);
        inner.getChildren().addAll(sl,st2);
        gauge.getChildren().addAll(bg2,arc,inner);
        gauge.setMaxWidth(180);
        card.getChildren().add(gauge);
        card.setAlignment(Pos.TOP_CENTER);
        return card;
    }

    VBox buildMaizeSummaryCard() {
        VBox card = card("■  Maize Summary");
        detRow2(card,"Variety",     maize.getVariety());
        detRow2(card,"Production",  fmt2(maize.getProductionVolume())+" tons");
        detRow2(card,"Stock",       fmt2(maize.getCurrentStock())+" tons");
        detRow2(card,"Price",       "ZMW "+fmt0(maize.getPricePerTon())+"/ton");
        detRow2(card,"Moisture",    fmt1(maize.getMoistureLevel())+"% — "+maize.getMoistureStatus());
        detRow2(card,"FRA Status",  maize.getFRAStatus(maize.getCurrentStock()));
        return card;
    }

    VBox buildTomatoSummaryCard() {
        VBox card = card("◼  Tomato Summary");
        detRow2(card,"Variety",    tomato.getVariety());
        detRow2(card,"Production", fmt2(tomato.getProductionVolume())+" tons");
        detRow2(card,"Storage",    tomato.getStorageType().toUpperCase());
        detRow2(card,"Shelf Life", tomato.getShelfLife()+" days");
        detRow2(card,"Price",      "ZMW "+fmt0(tomato.getMarketPricePerCrate())+"/crate");
        detRow2(card,"Temperature",fmt1(tomato.getTemperatureCelsius())+"°C");
        return card;
    }

    VBox buildResultCard(String title, String status, String details, String statusColor) {
        VBox resultCard = new VBox(6);
        resultCard.setPadding(new Insets(12));
        resultCard.setStyle("-fx-background-color:"+BG_CARD+";-fx-background-radius:8;" +
                "-fx-border-color:"+statusColor+"60;-fx-border-radius:8;-fx-border-width:2;");
        
        HBox titleRow = new HBox(8);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        Circle indicator = new Circle(6);
        indicator.setFill(Color.web(statusColor));
        Label titleLbl = lbl(title, "Verdana", 12, TEXT_PRI, true);
        Label statusLbl = lbl(status, "Verdana", 13, statusColor, true);
        titleRow.getChildren().addAll(indicator, titleLbl);
        
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox statusRow = new HBox(8);
        statusRow.setAlignment(Pos.CENTER_RIGHT);
        statusRow.getChildren().addAll(spacer, statusLbl);
        
        Label detailsLbl = lbl(details, "Verdana", 10, TEXT_MUT, false);
        detailsLbl.setWrapText(true);
        
        resultCard.getChildren().addAll(titleRow, statusRow, detailsLbl);
        return resultCard;
    }

    // Scenario outputs reuse the same polished container instead of falling back to raw text areas.
    VBox scenarioOutputBox() {
        VBox box = new VBox(14);
        box.setPadding(new Insets(6, 0, 0, 0));
        box.setVisible(false);
        box.setManaged(false);
        return box;
    }

    HBox scenarioMetricRow(VBox... metrics) {
        HBox row = new HBox(14);
        row.getChildren().addAll(metrics);
        row.getChildren().forEach(node -> HBox.setHgrow(node, Priority.ALWAYS));
        return row;
    }

    void updatePolicyResults(VBox resultsBox, double stk, double sur) {
        updatePolicyResults(resultsBox, stk, sur, currentPolicyTomatoDaysToMarket, currentPolicyMaxStorageDays);
    }

    void updatePolicyResults(VBox resultsBox, double stk, double sur, int tomatoDaysToMarket, int maxStorageDays) {
        resultsBox.getChildren().clear();
        
        // FRA Status Card
        String fraStatus = maize.getFRAStatus(stk);
        VBox fraCard = buildResultCard("FRA Reserve Status", fraStatus, 
            String.format("Stock: %.0f t | Threshold: %.0f t | Critical: %.0f t",
                stk, Maize.FRA_RESERVE_THRESHOLD, Maize.FRA_CRITICAL_THRESHOLD),
            statusColor(fraStatus));
        
        // Export Restriction Card
        String exportStatus = (Maize.EXPORT_RESTRICTION_ACTIVE && stk < Maize.EXPORT_RESTRICTION_THRESHOLD) ? "BLOCKED" : 
                              (sur > 0) ? "PARTIAL" : "OPEN";
        String exportDetail = (Maize.EXPORT_RESTRICTION_ACTIVE && stk < Maize.EXPORT_RESTRICTION_THRESHOLD) ?
            "Exports not permitted because reserve stock is below the threshold" :
            (sur > 0) ? String.format("Up to %.0f t may be exported from the maize surplus", sur*0.6) : "No export restrictions";
        VBox exportCard = buildResultCard("Export Restriction", exportStatus, exportDetail,
            exportStatus.equals("BLOCKED") ? RED : (exportStatus.equals("PARTIAL") ? ORANGE : GREEN_BRIGHT));

        String storageStatus;
        String storageDetail;
        if (tomatoDaysToMarket > maxStorageDays) {
            storageStatus = "EXCEEDED";
            storageDetail = String.format("Tomato days to market (%d) exceed the maximum allowable storage time (%d).",
                tomatoDaysToMarket, maxStorageDays);
        } else if (tomatoDaysToMarket >= Math.max(1, maxStorageDays - 1)) {
            storageStatus = "NEAR LIMIT";
            storageDetail = String.format("Tomato days to market (%d) are close to the maximum allowable storage time (%d).",
                tomatoDaysToMarket, maxStorageDays);
        } else {
            storageStatus = "WITHIN LIMIT";
            storageDetail = String.format("Tomato days to market (%d) remain within the maximum allowable storage time (%d).",
                tomatoDaysToMarket, maxStorageDays);
        }
        VBox storageRuleCard = buildResultCard("Maximum Allowable Storage Time", storageStatus, storageDetail,
            storageStatus.equals("EXCEEDED") ? RED : (storageStatus.equals("NEAR LIMIT") ? ORANGE : GREEN_BRIGHT));
        
        // Moisture Card
        VBox moistureCard = buildResultCard("Moisture Compliance", maize.getMoistureStatus(),
            String.format("Current: %.1f%% | Optimal: %.1f%% | Max Safe: %.1f%%",
                maize.getMoistureLevel(), Maize.OPTIMAL_MOISTURE_LEVEL, Maize.MAX_SAFE_MOISTURE_LEVEL),
            statusColor(maize.getMoistureStatus()));
        
        // Price Controls Card
        VBox priceCard = buildResultCard("Price Controls", "ACTIVE",
            String.format("Maize: ZMW %.0f–%.0f/t | Tomato: ZMW %.0f–%.0f/crate",
                Maize.PRICE_FLOOR_ZMW, Maize.PRICE_CEILING_ZMW,
                Tomato.PRICE_FLOOR_ZMW, Tomato.PRICE_CEILING_ZMW),
            GREEN_BRIGHT);
        
        resultsBox.getChildren().addAll(fraCard, exportCard, storageRuleCard, moistureCard, priceCard);
    }

    // ════════════════════════════════════════════════════════════
    //  STATUS BAR
    // ════════════════════════════════════════════════════════════
    HBox buildStatusBar() {
        HBox bar = new HBox(16);
        bar.setPadding(new Insets(7,20,7,20));
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setStyle("-fx-background-color:"+BG_PANEL+";-fx-border-color:"+BORDER+";-fx-border-width:1 0 0 0;");
        statusLabel = lbl("AgriTwin-ZM ready. Select a module from the sidebar.", "Verdana", 11, TEXT_MUT, false);
        Region sp = new Region(); HBox.setHgrow(sp, Priority.ALWAYS);
        Label ver = lbl("AgriTwin-ZM v1.0  |  Agricultural Digital Twin  |  Zambia", "Verdana", 10, TEXT_MUT, false);
        bar.getChildren().addAll(statusLabel, sp, ver);
        return bar;
    }

    // ════════════════════════════════════════════════════════════
    //  INTERACTIVE HELPERS & ANIMATIONS (Enhancement 1-6)
    // ════════════════════════════════════════════════════════════
    void addTooltip(Node n, String text) {
        Tooltip tip = new Tooltip(text);
        tip.setStyle("-fx-font-size:11;-fx-background-color:"+BG_CARD+";-fx-text-fill:"+TEXT_PRI+";");
        Tooltip.install(n, tip);
    }

    VBox createStatusBadge(String title, String status, String icon, String col) {
        VBox b = new VBox(4); b.setPadding(new Insets(10));
        b.setStyle("-fx-background-color:"+BG_CARD+";-fx-background-radius:8;-fx-border-color:"+col+"50;-fx-border-radius:8;-fx-border-width:2;");
        b.setAlignment(Pos.CENTER);
        b.getChildren().addAll(
            lbl(icon, "Verdana", 24, col, false),
            lbl(status.toUpperCase(), "Verdana", 11, col, true),
            lbl(title, "Verdana", 8, TEXT_MUT, false)
        );
        return b;
    }

    ProgressBar createProgressBar(double value) {
        ProgressBar pb = new ProgressBar(Math.min(1.0, Math.max(0.0, value/100.0)));
        pb.setPrefHeight(12);
        pb.setStyle("-fx-accent: "+GREEN_BRIGHT+";");
        return pb;
    }

    HBox createTrendIndicator(double current, double previous) {
        HBox h = new HBox(6);
        String trend = current > previous ? "▲" : current < previous ? "▼" : "→";
        String color = current > previous ? GREEN_BRIGHT : current < previous ? ORANGE : TEXT_MUT;
        double pct = previous != 0 ? ((current - previous) / previous) * 100 : 0;
        h.getChildren().addAll(
            lbl(trend, "Verdana", 14, color, true),
            lbl(String.format("%.1f%%", Math.abs(pct)), "Verdana", 11, color, false)
        );
        return h;
    }

    // ════════════════════════════════════════════════════════════
    //  UI HELPER BUILDERS
    // ════════════════════════════════════════════════════════════
    Label lbl(String t, String font, int sz, String col, boolean bold) {
        Label l = new Label(t);
        l.setFont(bold ? Font.font(font, FontWeight.BOLD, sz) : Font.font(font, sz));
        l.setTextFill(Color.web(col));
        return l;
    }

    VBox pageHeader(String title, String sub) {
        VBox h = new VBox(6);
        Region accent = new Region();
        accent.setPrefSize(84, 4);
        accent.setStyle("-fx-background-color:"+GREEN_BRIGHT+";-fx-background-radius:999;");
        Label titleLabel = lbl(title,"Georgia",24,TEXT_PRI,true);
        titleLabel.setStyle("-fx-letter-spacing: 0.8px;");
        Label subLabel = lbl(sub,"Verdana",11,TEXT_MUT,false);
        subLabel.setWrapText(true);
        h.getChildren().addAll(accent, titleLabel, subLabel);
        return h;
    }

    ScrollPane buildTabbedScreen(String title, String subtitle, Tab... tabs) {
        VBox c = new VBox(18);
        c.setPadding(new Insets(12));
        c.getChildren().add(pageHeader(title, subtitle));
        TabPane tabsPane = new TabPane(tabs);
        // Store the current tab pane so actions triggered inside a screen can reveal sibling tabs.
        activeTabsPane = tabsPane;
        tabsPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabsPane.setStyle(
                "-fx-background-color:transparent;"
                + "-fx-tab-min-width:118;"
                + "-fx-tab-max-height:34;"
                + "-fx-open-tab-animation:NONE;"
                + "-fx-close-tab-animation:NONE;");
        VBox.setVgrow(tabsPane, Priority.ALWAYS);
        c.getChildren().add(tabsPane);
        ScrollPane scroll = styledScroll();
        scroll.setContent(c);
        return scroll;
    }

    VBox card(String title) {
        VBox c = new VBox(12); c.setPadding(new Insets(18));
        c.setStyle(GRADIENT_CARD
                + "-fx-background-radius:18;"
                + "-fx-border-color:"+BORDER+"80;"
                + "-fx-border-radius:18;"
                + "-fx-border-width:1.2;"
                + "-fx-effect:dropshadow(gaussian, "+SHADOW+", 18, 0.22, 0, 6);");
        if (!title.isEmpty()) {
            Label t = lbl(title,"Georgia",14,GREEN_LIGHT,true);
            Separator s = new Separator();
            s.setStyle("-fx-background-color:"+BORDER+";");
            c.getChildren().addAll(t,s);
        }
        return c;
    }

    VBox kpi(String title, String val, String sub, String col) {
        VBox c = new VBox(6); c.setPadding(new Insets(16));
        c.setStyle("-fx-background-color: rgba(255,255,255,0.03);"
                + "-fx-background-radius:16;"
                + "-fx-border-color:"+col+"55;"
                + "-fx-border-radius:16;"
                + "-fx-border-width:1.4;"
                + "-fx-effect:dropshadow(gaussian, "+SHADOW+", 14, 0.18, 0, 4);");
        Label titleLbl = lbl(title.toUpperCase(),"Verdana",8,TEXT_MUT,false);
        Label valLbl = lbl(val,"Georgia",21,col,true);
        Label subLbl = lbl(sub,"Verdana",9,TEXT_MUT,false);
        c.getChildren().addAll(titleLbl, valLbl, subLbl);
        
        // Add animation on hover
        c.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), c);
            st.setToX(1.02); st.setToY(1.02); st.play();
        });
        c.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), c);
            st.setToX(1.0); st.setToY(1.0); st.play();
        });
        c.setCursor(javafx.scene.Cursor.HAND);
        
        return c;
    }

    HBox kpiRow(VBox... items) {
        HBox row = new HBox(14);
        for (VBox v : items) { row.getChildren().add(v); HBox.setHgrow(v, Priority.ALWAYS); }
        return row;
    }

    VBox policyCard(String title, String status, String detail, String col) {
        VBox c = new VBox(7); c.setPadding(new Insets(14));
        c.setStyle("-fx-background-color:"+BG_CARD+";-fx-background-radius:9;-fx-border-color:"+col+"60;-fx-border-radius:9;-fx-border-width:1;");
        Label d = lbl(detail,"Verdana",9,TEXT_MUT,false); d.setWrapText(true);
        c.getChildren().addAll(lbl(title,"Verdana",11,TEXT_PRI,true),lbl(status,"Verdana",15,col,true),d);
        return c;
    }

    TextField field(String def, String prompt) {
        TextField f = new TextField(def); f.setPromptText(prompt);
        f.setStyle("-fx-background-color: rgba(255,255,255,0.04);"
                + "-fx-text-fill:"+TEXT_PRI+";"
                + "-fx-prompt-text-fill:"+TEXT_MUT+";"
                + "-fx-border-color:"+BORDER+";"
                + "-fx-border-radius:10;"
                + "-fx-background-radius:10;"
                + "-fx-font-size:13;"
                + "-fx-pref-width:200;"
                + "-fx-padding:10 12 10 12;");
        return f;
    }

    Label flbl(String t) { return lbl(t,"Verdana",11,TEXT_PRI,false); }
    Label hlbl(String t) { return lbl(t,"Verdana",9,GREEN_DARK,true); }

    Button primaryBtn(String t) {
        Button b = new Button(t);
        b.setFont(Font.font("Georgia",FontWeight.BOLD,13));
        b.setPadding(new Insets(11,26,11,26));
        String n=GRADIENT_BUTTON+"-fx-text-fill:"+BG_DARK+";-fx-background-radius:999;-fx-cursor:hand;-fx-effect:dropshadow(gaussian, "+SHADOW+", 12, 0.16, 0, 4);";
        String h=GRADIENT_BUTTON_HOVER+"-fx-text-fill:"+BG_DARK+";-fx-background-radius:999;-fx-cursor:hand;-fx-effect:dropshadow(gaussian, "+SHADOW+", 16, 0.2, 0, 6);";
        b.setStyle(n); b.setOnMouseEntered(e->b.setStyle(h)); b.setOnMouseExited(e->b.setStyle(n));
        return b;
    }

    Button secondaryBtn(String t) {
        Button b = new Button(t);
        b.setFont(Font.font("Verdana",11)); b.setPadding(new Insets(8,18,8,18));
        String n="-fx-background-color: rgba(255,255,255,0.02);-fx-text-fill:"+BLUE_PRI+";-fx-border-color:"+BLUE_DARK+";-fx-border-radius:999;-fx-background-radius:999;-fx-cursor:hand;";
        String h="-fx-background-color: rgba(255,255,255,0.06);-fx-text-fill:"+BLUE_BRIGHT+";-fx-border-color:"+BLUE_BRIGHT+";-fx-border-radius:999;-fx-background-radius:999;-fx-cursor:hand;";
        b.setStyle(n); b.setOnMouseEntered(e->b.setStyle(h)); b.setOnMouseExited(e->b.setStyle(n));
        return b;
    }

    TextArea resultArea() {
        TextArea ta = new TextArea();
        ta.setStyle("-fx-control-inner-background:"+BG_PANEL+";-fx-text-fill:"+TEXT_PRI+";-fx-highlight-fill:"+GREEN_DARK+";-fx-font-family:'Verdana';-fx-font-size:11;-fx-background-radius:14;-fx-border-radius:14;-fx-border-color:"+BORDER+";");
        ta.setEditable(false); ta.setPrefHeight(180);
        return ta;
    }

    void detRow(GridPane g, int row, String k, String v) {
        Label kl = lbl(k+":","Verdana",11,TEXT_MUT,false); kl.setMinWidth(170);
        g.add(kl,0,row); g.add(lbl(v,"Verdana",11,TEXT_PRI,true),1,row);
    }

    void detRow2(VBox card, String k, String v) {
        HBox r = new HBox();
        Label kl = lbl(k+": ","Verdana",11,TEXT_MUT,false); kl.setMinWidth(110);
        r.getChildren().addAll(kl, lbl(v,"Verdana",11,TEXT_PRI,true));
        card.getChildren().add(r);
    }

    CategoryAxis ax(String label) { CategoryAxis a = new CategoryAxis(); a.setLabel(label); a.setStyle("-fx-tick-label-fill:"+TEXT_MUT+";"); return a; }
    NumberAxis   nx(String label) { NumberAxis a = new NumberAxis();     a.setLabel(label); a.setStyle("-fx-tick-label-fill:"+TEXT_MUT+";"); return a; }

    ScrollPane styledScroll() {
        ScrollPane s = new ScrollPane();
        s.setStyle("-fx-background:transparent;-fx-background-color:transparent;");
        s.setFitToWidth(true);
        return s;
    }

    // Shared table-population helper for maize storage analysis.
    void populateMaizeLossTable(TableView<double[]> table, int months) {
        double[] breakdown = maize.getStorageLossBreakdown(months);
        table.getItems().clear();
        for (int i = 1; i < breakdown.length; i++) {
            double loss = breakdown[i - 1] - breakdown[i];
            double lossPct = maize.getProductionVolume() == 0 ? 0 : (loss / maize.getProductionVolume()) * 100;
            table.getItems().add(new double[]{i, breakdown[i], loss, lossPct});
        }
    }

    // Shared table-population helper for tomato spoilage analysis.
    void populateTomatoLossTable(TableView<double[]> table, int days) {
        double[] breakdown = tomato.getSpoilageBreakdown(days);
        table.getItems().clear();
        for (int i = 1; i < breakdown.length; i++) {
            double loss = breakdown[i - 1] - breakdown[i];
            table.getItems().add(new double[]{i, breakdown[i], loss, tomato.nutritionalRetention(i)});
        }
    }

    @SuppressWarnings("unchecked")
    TableView<double[]> lossTable(String c1, String c2, String c3, String c4) {
        TableView<double[]> table = new TableView<>();
        table.setPrefHeight(220);
        table.setStyle("-fx-background-color:"+BG_DARK+";");
        // Keep the table wiring simple here to stay compatible with older JavaFX setups.
        TableColumn<double[],Number> col1 = new TableColumn<>(c1);
        col1.setCellValueFactory(d -> new javafx.beans.property.SimpleDoubleProperty(d.getValue()[0]));
        col1.setPrefWidth(130);
        TableColumn<double[],Number> col2 = new TableColumn<>(c2);
        col2.setCellValueFactory(d -> new javafx.beans.property.SimpleDoubleProperty(d.getValue()[1]));
        col2.setPrefWidth(180);
        TableColumn<double[],Number> col3 = new TableColumn<>(c3);
        col3.setCellValueFactory(d -> new javafx.beans.property.SimpleDoubleProperty(d.getValue()[2]));
        col3.setPrefWidth(180);
        TableColumn<double[],Number> col4 = new TableColumn<>(c4);
        col4.setCellValueFactory(d -> new javafx.beans.property.SimpleDoubleProperty(d.getValue()[3]));
        col4.setPrefWidth(180);
        table.getColumns().addAll(col1, col2, col3, col4);
        return table;
    }

    void alert(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION);
        a.setTitle(title); a.setHeaderText(null); a.setContentText(msg);
        DialogPane pane = a.getDialogPane();
        pane.setStyle("-fx-background-color:"+BG_CARD+";");
        Node contentLabel = pane.lookup(".content.label");
        if (contentLabel != null) {
            contentLabel.setStyle("-fx-text-fill:"+TEXT_PRI+";-fx-font-size:12px;");
        }
        for (ButtonType buttonType : a.getButtonTypes()) {
            Node button = pane.lookupButton(buttonType);
            if (button != null) {
                button.setStyle("-fx-background-color:"+GREEN_DARK+";-fx-text-fill:white;-fx-background-radius:6;");
            }
        }
        a.showAndWait();
    }

    // Spreadsheet-style database viewer so saved rows are one click away.
    void showDatabaseWindow() {
        try {
            ArrayList<DatabaseManager.DatabaseRecord> records = DatabaseManager.loadAllStates();
            if (records.isEmpty()) {
                alert("Database Empty", "No saved records were found in agritwin.db.");
                return;
            }

            Stage dbStage = new Stage();
            dbStage.setTitle("AgriTwin-ZM Database Records");
            dbStage.initModality(Modality.APPLICATION_MODAL);

            VBox root = new VBox(12);
            root.setPadding(new Insets(16));
            root.setStyle(GRADIENT_BG);

            Label title = lbl("Database Records", "Verdana", 18, GREEN_BRIGHT, true);
            Label subtitle = lbl("Saved simulation rows from agritwin.db", "Verdana", 11, TEXT_MUT, false);

            TableView<DatabaseManager.DatabaseRecord> table = new TableView<>();
            table.setItems(FXCollections.observableArrayList(records));
            table.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
            table.setPrefHeight(420);
            table.setStyle("-fx-background-color:"+BG_DARK+";-fx-control-inner-background:"+BG_DARK+";"
                    + "-fx-table-cell-border-color:"+BORDER+";-fx-selection-bar:"+GREEN_DARK+";"
                    + "-fx-selection-bar-non-focused:"+BG_ACCENT+";");

            table.getColumns().add(textCol("ID", 70, r -> String.valueOf(r.id)));
            table.getColumns().add(textCol("Saved At", 150, r -> r.savedAt));
            table.getColumns().add(textCol("Month", 90, r -> getMonthName(r.month)));
            table.getColumns().add(textCol("Maize Prod", 110, r -> fmt2(r.maizeProd)));
            table.getColumns().add(textCol("Maize Storage", 120, r -> fmt2(r.maizeStorage)));
            table.getColumns().add(textCol("Maize Stock", 110, r -> fmt2(r.maizeStock)));
            table.getColumns().add(textCol("Maize Price", 110, r -> fmt2(r.maizePrice)));
            table.getColumns().add(textCol("Maize Loss", 100, r -> fmt2(r.maizeLoss) + "%"));
            table.getColumns().add(textCol("Moisture", 100, r -> fmt1(r.maizeMoisture) + "%"));
            table.getColumns().add(textCol("Tomato Prod", 110, r -> fmt2(r.tomatoProd)));
            table.getColumns().add(textCol("Tomato Shelf", 100, r -> String.valueOf(r.tomatoShelf)));
            table.getColumns().add(textCol("Tomato Storage", 120, r -> r.tomatoStorage));
            table.getColumns().add(textCol("Tomato Spoilage", 120, r -> fmt2(r.tomatoSpoilage) + "%"));
            table.getColumns().add(textCol("Tomato Price", 110, r -> fmt2(r.tomatoPrice)));
            table.getColumns().add(textCol("Tomato Temp", 100, r -> fmt1(r.tomatoTemp) + " C"));

            TextArea details = new TextArea();
            details.setEditable(false);
            details.setPrefRowCount(7);
            details.setStyle("-fx-control-inner-background:"+BG_CARD+";-fx-text-fill:"+TEXT_PRI+";-fx-highlight-fill:"+GREEN_DARK+";-fx-font-family:'Courier New';-fx-font-size:11;");

            table.getSelectionModel().selectedItemProperty().addListener((obs, oldRow, newRow) -> {
                if (newRow != null) {
                    details.setText(databaseDetails(newRow));
                }
            });
            table.getSelectionModel().selectFirst();

            Button closeBtn = primaryBtn("Close");
            closeBtn.setOnAction(e -> dbStage.close());

            root.getChildren().addAll(title, subtitle, table, details, closeBtn);
            dbStage.setScene(new Scene(root, 1220, 620));
            dbStage.showAndWait();
        } catch (SQLException ex) {
            alert("Database Error", "Unable to read records from agritwin.db.");
        }
    }

    TableColumn<DatabaseManager.DatabaseRecord, String> textCol(
            String title, double width,
            java.util.function.Function<DatabaseManager.DatabaseRecord, String> mapper) {
        TableColumn<DatabaseManager.DatabaseRecord, String> col = new TableColumn<>(title);
        col.setPrefWidth(width);
        col.setCellValueFactory(data ->
                new javafx.beans.property.SimpleStringProperty(mapper.apply(data.getValue())));
        col.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setTextFill(Color.web(TEXT_PRI));
                    setStyle("-fx-background-color:"+BG_DARK+";");
                }
            }
        });
        return col;
    }

    String databaseDetails(DatabaseManager.DatabaseRecord record) {
        return "Saved At: " + record.savedAt + "\n"
                + "Month: " + getMonthName(record.month) + "\n"
                + "Maize Production: " + fmt2(record.maizeProd) + " t\n"
                + "Maize Stock: " + fmt2(record.maizeStock) + " t\n"
                + "Maize Storage Capacity: " + fmt2(record.maizeStorage) + " t\n"
                + "Maize Moisture: " + fmt1(record.maizeMoisture) + "%\n"
                + "Maize Price: ZMW " + fmt2(record.maizePrice) + " /t\n"
                + "Tomato Production: " + fmt2(record.tomatoProd) + " t\n"
                + "Tomato Shelf Life: " + record.tomatoShelf + " days\n"
                + "Tomato Storage: " + record.tomatoStorage + "\n"
                + "Tomato Spoilage: " + fmt2(record.tomatoSpoilage) + "%\n"
                + "Tomato Price: ZMW " + fmt2(record.tomatoPrice) + " /crate\n"
                + "Tomato Temperature: " + fmt1(record.tomatoTemp) + " C";
    }

    void status(String msg) { if (statusLabel!=null) statusLabel.setText(msg); }

    // ════════════════════════════════════════════════════════════
    //  LOGIC HELPERS
    // ════════════════════════════════════════════════════════════
    String recommendations(SupplyDemandEngine.SupplyResult mr, SupplyDemandEngine.SupplyResult tr, double stock, double nut) {
        StringBuilder sb = new StringBuilder();
        if (mr.shortage>0) sb.append("  • MAIZE: Demand is higher than supply by ").append(fmt2(mr.shortage)).append(" t, so release FRA reserves.\n");
        if (mr.surplus>0)  sb.append("  • MAIZE: Supply is higher than demand, so store the surplus safely.\n");
        if (stock < Maize.FRA_RESERVE_THRESHOLD) sb.append("  • MAIZE: Reserve stock is low, so replenish FRA reserves.\n");
        if (tr.waste > tr.supply*0.25) sb.append("  • TOMATO: Too much produce is being lost before sale, so upgrade to cold storage.\n");
        if (tr.shortage>0) sb.append("  • TOMATO: Source additional supply from nearby districts.\n");
        if (nut<70)        sb.append("  • TOMATO: Nutritional quality is falling, so reduce time to market.\n");
        if (sb.isEmpty())  sb.append("  • All indicators within acceptable range.\n");
        return sb.toString();
    }

    String fsStatus(double s) {
        if (s>=85) return "FOOD SECURE";
        if (s>=70) return "MODERATELY SECURE";
        if (s>=50) return "AT RISK";
        return "CRITICAL";
    }

    String statusColor(String s) {
        return switch(s) {
            case "OPTIMAL","ADEQUATE","SURPLUS","FOOD SECURE","BALANCED","INACTIVE" -> GREEN_BRIGHT;
            case "ELEVATED","BELOW THRESHOLD","MODERATELY SECURE","AT RISK","ACTIVE","SHORTAGE","OVERSUPPLY" -> ORANGE;
            case "DANGEROUS","CRITICAL" -> RED;
            default -> GREEN_LIGHT;
        };
    }

    double seasonMaize(int mo) { double[] idx={1.10,1.05,0.95,0.90,1.15,1.20,1.25,1.30,1.20,1.10,1.05,1.15}; return mo>=1&&mo<=12?idx[mo-1]:1.0; }
    double seasonTomato(int mo){ double[] idx={0.95,0.90,1.10,1.20,1.30,1.25,1.15,1.10,1.00,0.95,0.90,0.95}; return mo>=1&&mo<=12?idx[mo-1]:1.0; }
    String getMonthName(int m) { String[] n={"January","February","March","April","May","June","July","August","September","October","November","December"}; return m>=1&&m<=12?n[m-1]:"M"+m; }
    String fmt0(double v) { return String.format("%.0f",v); }
    String fmt1(double v) { return String.format("%.1f",v); }
    String fmt2(double v) { return String.format("%.2f",v); }
}
