import java.util.ArrayList;

public class SupplyDemandEngine {
    // These thresholds control when the market is treated as stable, surplus, or shortage.

    private static final double SURPLUS_THRESHOLD_PCT  = 10.0;
    private static final double SHORTAGE_THRESHOLD_PCT = 10.0;
    private static final double PRICE_CHANGE_RATE      = 0.05;
    private static final double MAX_SINGLE_PRICE_MOVE  = 0.30;

    // Demand history is used for simple forecasting.
    private ArrayList<Double> maizeDemandHistory  = new ArrayList<>();
    private ArrayList<Double> tomatoDemandHistory = new ArrayList<>();

    // SupplyResult is the "answer" returned after a simulation step for one crop.
    public static class SupplyResult {
        public final String commodity;
        public final double supply, demand, surplus, shortage, waste, revenue, adjustedPrice, priceChangePct;
        public final String marketStatus;

        public SupplyResult(String commodity, double supply, double demand,
                            double surplus, double shortage, double waste,
                            double revenue, double adjustedPrice,
                            double priceChangePct, String marketStatus) {
            this.commodity     = commodity;
            this.supply        = supply;
            this.demand        = demand;
            this.surplus       = surplus;
            this.shortage      = shortage;
            this.waste         = waste;
            this.revenue       = revenue;
            this.adjustedPrice = adjustedPrice;
            this.priceChangePct= priceChangePct;
            this.marketStatus  = marketStatus;
        }
    }

    public SupplyResult calculateMaize(Maize maize, double demand) {
        // Maize uses the current production volume as this month's available supply.
        demand = sanitizeDemand(demand);
        double supply   = maize.getProductionVolume();
        double oldPrice = maize.getPricePerTon();
        double newPrice = oldPrice;
        double surplus = 0, shortage = 0, waste = 0;
        String status;

        if (supply > demand) {
            // Too much supply pushes prices down and may create waste if storage is limited.
            surplus = supply - demand;
            double pct = percentageOf(surplus, demand);
            if (pct > SURPLUS_THRESHOLD_PCT)
                newPrice = oldPrice * (1 - Math.min(PRICE_CHANGE_RATE * (pct / SURPLUS_THRESHOLD_PCT), MAX_SINGLE_PRICE_MOVE));
            // Any surplus beyond the available storage envelope is treated as waste.
            waste = Math.max(0, surplus - maize.getStorageCapacity());
            status = pct > 30 ? "SEVERE OVERSUPPLY" : pct > 10 ? "MODERATE OVERSUPPLY" : "SLIGHT OVERSUPPLY";
        } else if (demand > supply) {
            // Too little supply pushes prices up and creates shortage pressure.
            shortage = demand - supply;
            double pct = percentageOf(shortage, demand);
            if (pct > SHORTAGE_THRESHOLD_PCT)
                newPrice = oldPrice * (1 + Math.min(PRICE_CHANGE_RATE * (pct / SHORTAGE_THRESHOLD_PCT), MAX_SINGLE_PRICE_MOVE));
            status = pct > 30 ? "SEVERE SHORTAGE" : pct > 10 ? "MODERATE SHORTAGE" : "SLIGHT SHORTAGE";
        } else {
            status = "BALANCED";
        }

        // Policy limits are applied after the market response so the simulator respects the pricing envelope.
        newPrice = Math.max(newPrice, Maize.PRICE_FLOOR_ZMW);
        newPrice = Math.min(newPrice, Maize.PRICE_CEILING_ZMW);
        // Revenue only counts the quantity that can actually be sold into demand.
        double revenue = Math.min(supply, demand) * newPrice;
        double pctChange = ((newPrice - oldPrice) / oldPrice) * 100.0;
        // The crop object keeps the latest live price so downstream screens stay consistent.
        maize.setPricePerTon(newPrice);
        maizeDemandHistory.add(demand);
        return new SupplyResult("MAIZE", supply, demand, surplus, shortage, waste, revenue, newPrice, pctChange, status);
    }

    public SupplyResult calculateTomato(Tomato tomato, double demandCrates, int daysBeforeSale) {
        // Tomato supply is more volatile because spoilage depends on storage and time before sale.
        demandCrates = sanitizeDemand(demandCrates);
        daysBeforeSale = Math.max(0, Math.min(daysBeforeSale, tomato.getShelfLife()));
        double originalSupply = tomato.getProductionVolume();
        double available      = tomato.simulateSpoilage(daysBeforeSale);
        double spoilWaste     = originalSupply - available;
        double oldPrice       = tomato.getMarketPricePerCrate();
        double newPrice       = oldPrice;
        double demandTons     = demandCrates * Tomato.KG_PER_CRATE / 1000.0;
        double surplus = 0, shortage = 0, marketWaste = 0;
        String status;

        if (available > demandTons) {
            // Surplus tomatoes are treated as market waste because they spoil quickly.
            surplus    = available - demandTons;
            marketWaste= surplus;
            double pct = percentageOf(surplus, demandTons);
            if (pct > SURPLUS_THRESHOLD_PCT)
                newPrice = oldPrice * (1 - Math.min(PRICE_CHANGE_RATE * (pct / SURPLUS_THRESHOLD_PCT), MAX_SINGLE_PRICE_MOVE));
            status = pct > 30 ? "SEVERE OVERSUPPLY" : pct > 10 ? "MODERATE OVERSUPPLY" : "SLIGHT OVERSUPPLY";
        } else if (demandTons > available) {
            // Shortage means demand is higher than the usable tomatoes left after spoilage.
            shortage = demandTons - available;
            double pct = percentageOf(shortage, demandTons);
            if (pct > SHORTAGE_THRESHOLD_PCT)
                newPrice = oldPrice * (1 + Math.min(PRICE_CHANGE_RATE * (pct / SHORTAGE_THRESHOLD_PCT), MAX_SINGLE_PRICE_MOVE));
            status = pct > 30 ? "SEVERE SHORTAGE" : pct > 10 ? "MODERATE SHORTAGE" : "SLIGHT SHORTAGE";
        } else {
            status = "BALANCED";
        }

        // Tomato pricing is also clipped to the policy range after supply/demand pressure is applied.
        newPrice = Math.max(newPrice, Tomato.PRICE_FLOOR_ZMW);
        newPrice = Math.min(newPrice, Tomato.PRICE_CEILING_ZMW);
        double sold    = Math.min(available, demandTons);
        // Revenue is crate-based because tomatoes are priced at crate level in the UI and reports.
        double revenue = tomato.calculateCrates(sold) * newPrice;
        double pctChange = ((newPrice - oldPrice) / oldPrice) * 100.0;
        tomato.setMarketPricePerCrate(newPrice);
        tomatoDemandHistory.add(demandCrates);
        // Available post-spoilage supply is the most realistic number to expose to the UI.
        return new SupplyResult("TOMATO", available, demandCrates, surplus, shortage,
                spoilWaste + marketWaste, revenue, newPrice, pctChange, status);
    }

    public double forecastMaizeDemand(int window) { return movingAverage(maizeDemandHistory, window); }
    public double forecastTomatoDemand(int window) { return movingAverage(tomatoDemandHistory, window); }

    // Very simple forecast: average of the last N demand values.
    private double movingAverage(ArrayList<Double> hist, int window) {
        if (hist.size() < window) return -1;
        double sum = 0;
        for (int i = hist.size() - window; i < hist.size(); i++) sum += hist.get(i);
        return sum / window;
    }

    // Richer food security model that responds to both maize and tomato outcomes, storage losses,
    // nutrition retention, and affordability after price changes.
    public double calculateFoodSecurityScore(SupplyResult maizeResult, SupplyResult tomatoResult,
                                             double stockAfterLoss, double nutritionRetention,
                                             double maizePricePerTon, double tomatoPricePerCrate) {
        // Coverage asks: how much of demand was actually satisfied?
        double maizeCoverage = 1.0 - (maizeResult.shortage / Math.max(maizeResult.demand, 1.0));
        double tomatoDemandTons = tomatoResult.demand * Tomato.KG_PER_CRATE / 1000.0;
        double tomatoCoverage = 1.0 - (tomatoResult.shortage / Math.max(tomatoDemandTons, 1.0));

        // Reserve ratio rewards having enough maize left in storage after post-harvest losses.
        double reserveRatio = stockAfterLoss / Math.max(Maize.FRA_RESERVE_THRESHOLD, 1.0);

        // Waste ratio penalizes the system when too much food is lost before it reaches people.
        double combinedWasteRatio = (maizeResult.waste + tomatoResult.waste)
                / Math.max(maizeResult.supply + tomatoResult.supply, 1.0);

        // Nutrition ratio keeps quality in the score, not just quantity.
        double nutritionRatio = nutritionRetention / 100.0;

        // Affordability drops when prices move close to the policy ceiling.
        double maizeAffordability = 1.0 - ((maizePricePerTon - Maize.PRICE_FLOOR_ZMW)
                / Math.max(Maize.PRICE_CEILING_ZMW - Maize.PRICE_FLOOR_ZMW, 1.0));
        double tomatoAffordability = 1.0 - ((tomatoPricePerCrate - Tomato.PRICE_FLOOR_ZMW)
                / Math.max(Tomato.PRICE_CEILING_ZMW - Tomato.PRICE_FLOOR_ZMW, 1.0));

        // Final score is a weighted mix of availability, reserves, waste, nutrition, and affordability.
        double score =
                clamp01(maizeCoverage) * 30.0
                + clamp01(tomatoCoverage) * 20.0
                + clamp01(reserveRatio) * 15.0
                + clamp01(1.0 - combinedWasteRatio) * 15.0
                + clamp01(nutritionRatio) * 10.0
                + clamp01((maizeAffordability + tomatoAffordability) / 2.0) * 10.0;
        return Math.min(100.0, Math.max(0.0, score));
    }

    // Used when loading saved data or showing the dashboard before a simulation has been run.
    public double estimateFoodSecurityScore(Maize maize, Tomato tomato) {
        double reserveRatio = maize.getCurrentStock() / Math.max(Maize.FRA_RESERVE_THRESHOLD, 1.0);
        double maizeStorageHealth = maize.getMoistureLevel() <= Maize.OPTIMAL_MOISTURE_LEVEL ? 1.0
                : maize.getMoistureLevel() <= Maize.MAX_SAFE_MOISTURE_LEVEL ? 0.7 : 0.35;
        double tomatoStorageHealth = tomato.getStorageType().equalsIgnoreCase("cold") ? 1.0 : 0.75;
        if (tomato.getSpoilageRate() > 8.0) {
            tomatoStorageHealth -= 0.25;
        }
        if (tomato.getTemperatureCelsius() > 30.0) {
            tomatoStorageHealth -= 0.20;
        }
        double maizeAffordability = 1.0 - ((maize.getPricePerTon() - Maize.PRICE_FLOOR_ZMW)
                / Math.max(Maize.PRICE_CEILING_ZMW - Maize.PRICE_FLOOR_ZMW, 1.0));
        double tomatoAffordability = 1.0 - ((tomato.getMarketPricePerCrate() - Tomato.PRICE_FLOOR_ZMW)
                / Math.max(Tomato.PRICE_CEILING_ZMW - Tomato.PRICE_FLOOR_ZMW, 1.0));

        // This fallback score is intentionally simpler because it is used before a live market run exists.
        double score =
                clamp01(reserveRatio) * 35.0
                + clamp01(maizeStorageHealth) * 25.0
                + clamp01(tomatoStorageHealth) * 20.0
                + clamp01((maizeAffordability + tomatoAffordability) / 2.0) * 20.0;
        return Math.min(100.0, Math.max(0.0, score));
    }

    // Utility helper so every score component stays between 0 and 1.
    private double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    // Shared demand sanitiser prevents unrealistic negative demand from breaking downstream logic.
    private double sanitizeDemand(double demand) {
        return Math.max(0.0, demand);
    }

    // Percentage calculations fall back safely when the reference amount is zero or near zero.
    private double percentageOf(double part, double whole) {
        return whole <= 0 ? (part > 0 ? 100.0 : 0.0) : (part / whole) * 100.0;
    }

    public ArrayList<Double> getMaizeDemandHistory()  { return maizeDemandHistory; }
    public ArrayList<Double> getTomatoDemandHistory() { return tomatoDemandHistory; }
}
