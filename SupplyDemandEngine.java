import java.util.ArrayList;

public class SupplyDemandEngine {
    // The assignment brief asks for simple mathematical modelling, so the engine uses
    // direct surplus/shortage formulas and small capped price adjustments.
    private static final double MAIZE_PRICE_STEP = 0.10;
    private static final double TOMATO_PRICE_STEP = 0.15;
    private static final double MAX_PRICE_CHANGE = 0.25;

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

    // Runs one monthly maize market cycle and returns the calculated outcome.
    public SupplyResult calculateMaize(Maize maize, double demand) {
        demand = sanitizeDemand(demand);
        double supply = maize.getProductionVolume();
        double oldPrice = maize.getPricePerTon();
        double newPrice = oldPrice;
        double surplus = Math.max(0.0, supply - demand);
        double shortage = Math.max(0.0, demand - supply);
        double waste = Math.max(0.0, surplus - maize.getStorageCapacity());
        String status;

        if (surplus > 0) {
            // Oversupply lowers price by a simple percentage tied to the size of the surplus.
            double oversupplyRatio = ratioOf(surplus, Math.max(supply, 1.0));
            double priceDrop = Math.min(oversupplyRatio * MAIZE_PRICE_STEP, MAX_PRICE_CHANGE);
            newPrice = oldPrice * (1.0 - priceDrop);
            status = "OVERSUPPLY";
        } else if (shortage > 0) {
            // Shortage raises price by a simple percentage tied to the size of the shortage.
            double shortageRatio = ratioOf(shortage, Math.max(demand, 1.0));
            double priceRise = Math.min(shortageRatio * MAIZE_PRICE_STEP, MAX_PRICE_CHANGE);
            newPrice = oldPrice * (1.0 + priceRise);
            status = "SHORTAGE";
        } else {
            status = "BALANCED";
        }

        newPrice = Math.max(newPrice, Maize.PRICE_FLOOR_ZMW);
        newPrice = Math.min(newPrice, Maize.PRICE_CEILING_ZMW);
        double revenue = Math.min(supply, demand) * newPrice;
        double pctChange = ((newPrice - oldPrice) / oldPrice) * 100.0;
        maize.setPricePerTon(newPrice);
        maizeDemandHistory.add(demand);
        return new SupplyResult("MAIZE", supply, demand, surplus, shortage, waste, revenue, newPrice, pctChange, status);
    }

    // Runs one tomato market cycle, factoring in spoilage before the crop reaches the market.
    public SupplyResult calculateTomato(Tomato tomato, double demandCrates, int daysBeforeSale) {
        demandCrates = sanitizeDemand(demandCrates);
        daysBeforeSale = Math.max(0, Math.min(daysBeforeSale, tomato.getShelfLife()));
        double originalSupply = tomato.getProductionVolume();
        double available = tomato.simulateSpoilage(daysBeforeSale);
        double spoilWaste = Math.max(0.0, originalSupply - available);
        double oldPrice = tomato.getMarketPricePerCrate();
        double newPrice = oldPrice;
        double demandTons = demandCrates * Tomato.KG_PER_CRATE / 1000.0;
        double surplus = Math.max(0.0, available - demandTons);
        double shortage = Math.max(0.0, demandTons - available);
        double marketWaste = surplus;
        String status;

        if (surplus > 0) {
            double oversupplyRatio = ratioOf(surplus, Math.max(available, 1.0));
            double priceDrop = Math.min(oversupplyRatio * TOMATO_PRICE_STEP, MAX_PRICE_CHANGE);
            newPrice = oldPrice * (1.0 - priceDrop);
            status = "OVERSUPPLY";
        } else if (shortage > 0) {
            double shortageRatio = ratioOf(shortage, Math.max(demandTons, 1.0));
            double priceRise = Math.min(shortageRatio * TOMATO_PRICE_STEP, MAX_PRICE_CHANGE);
            newPrice = oldPrice * (1.0 + priceRise);
            status = "SHORTAGE";
        } else {
            status = "BALANCED";
        }

        newPrice = Math.max(newPrice, Tomato.PRICE_FLOOR_ZMW);
        newPrice = Math.min(newPrice, Tomato.PRICE_CEILING_ZMW);
        double sold = Math.min(available, demandTons);
        double revenue = tomato.calculateCrates(sold) * newPrice;
        double pctChange = ((newPrice - oldPrice) / oldPrice) * 100.0;
        tomato.setMarketPricePerCrate(newPrice);
        tomatoDemandHistory.add(demandCrates);
        return new SupplyResult("TOMATO", available, demandCrates, surplus, shortage,
                spoilWaste + marketWaste, revenue, newPrice, pctChange, status);
    }

    // Forecast helpers reuse the same simple moving-average logic for both commodities.
    public double forecastMaizeDemand(int window) { return movingAverage(maizeDemandHistory, window); }
    public double forecastTomatoDemand(int window) { return movingAverage(tomatoDemandHistory, window); }

    // Very simple forecast: average of the last N demand values.
    private double movingAverage(ArrayList<Double> hist, int window) {
        if (hist.size() < window) return -1;
        double sum = 0;
        for (int i = hist.size() - window; i < hist.size(); i++) sum += hist.get(i);
        return sum / window;
    }

    // The dashboard score is also intentionally simple for Version 1.0:
    // supply coverage + reserve safety + low waste + nutrition retention.
    public double calculateFoodSecurityScore(SupplyResult maizeResult, SupplyResult tomatoResult,
                                             double stockAfterLoss, double nutritionRetention,
                                             double maizePricePerTon, double tomatoPricePerCrate) {
        double maizeCoverage = 1.0 - (maizeResult.shortage / Math.max(maizeResult.demand, 1.0));
        double tomatoDemandTons = tomatoResult.demand * Tomato.KG_PER_CRATE / 1000.0;
        double tomatoCoverage = 1.0 - (tomatoResult.shortage / Math.max(tomatoDemandTons, 1.0));
        double reserveRatio = stockAfterLoss / Math.max(Maize.FRA_RESERVE_THRESHOLD, 1.0);
        double combinedWasteRatio = (maizeResult.waste + tomatoResult.waste)
                / Math.max(maizeResult.supply + tomatoResult.supply, 1.0);
        double nutritionRatio = nutritionRetention / 100.0;
        double score =
                clamp01(maizeCoverage) * 40.0
                + clamp01(tomatoCoverage) * 20.0
                + clamp01(reserveRatio) * 20.0
                + clamp01(1.0 - combinedWasteRatio) * 10.0
                + clamp01(nutritionRatio) * 10.0;
        return Math.min(100.0, Math.max(0.0, score));
    }

    // Used when loading saved data or showing the dashboard before a simulation has been run.
    public double estimateFoodSecurityScore(Maize maize, Tomato tomato) {
        double reserveRatio = maize.getCurrentStock() / Math.max(Maize.FRA_RESERVE_THRESHOLD, 1.0);
        double maizeStorageHealth = maize.getMoistureLevel() <= Maize.MAX_SAFE_MOISTURE_LEVEL ? 1.0 : 0.5;
        double tomatoStorageHealth = tomato.getStorageType().equalsIgnoreCase("cold") ? 1.0 : 0.6;
        if (tomato.getSpoilageRate() > 8.0) tomatoStorageHealth -= 0.2;
        if (tomato.getTemperatureCelsius() > 30.0) tomatoStorageHealth -= 0.2;
        double score =
                clamp01(reserveRatio) * 40.0
                + clamp01(maizeStorageHealth) * 30.0
                + clamp01(tomatoStorageHealth) * 30.0;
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

    // Ratio helper for simple price movement calculations.
    private double ratioOf(double part, double whole) {
        return whole <= 0 ? 0.0 : Math.max(0.0, Math.min(1.0, part / whole));
    }

    // History getters feed charts, reports, and any lightweight forecasting screens.
    public ArrayList<Double> getMaizeDemandHistory()  { return maizeDemandHistory; }
    public ArrayList<Double> getTomatoDemandHistory() { return tomatoDemandHistory; }
}
