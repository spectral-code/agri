import java.util.ArrayList;

public class Maize {
    // Core maize state used by the simulator, reports, and charts.
    private String  name;
    private String  variety;
    private String  region;
    private double  productionVolume;
    private double  storageCapacity;
    private double  moistureLevel;
    private double  pricePerTon;
    private double  lossPercentagePerMonth;
    private double  currentStock;
    private int     harvestMonth;
    private boolean isOrganicCertified;

    public static final double FRA_RESERVE_THRESHOLD        = 500.0;
    public static final double FRA_CRITICAL_THRESHOLD       = 200.0;
    public static final double MAX_STORAGE_MONTHS           = 12.0;
    public static final double OPTIMAL_MOISTURE_LEVEL       = 13.5;
    public static final double MAX_SAFE_MOISTURE_LEVEL      = 14.5;
    public static final double EXPORT_RESTRICTION_THRESHOLD = 1000.0;
    public static final double PRICE_FLOOR_ZMW              = 1800.0;
    public static final double PRICE_CEILING_ZMW            = 5000.0;
    public static final boolean EXPORT_RESTRICTION_ACTIVE   = true;

    private ArrayList<Double> priceHistory  = new ArrayList<>();
    private ArrayList<Double> stockHistory  = new ArrayList<>();
    private ArrayList<String> monthLabels   = new ArrayList<>();

    // Full constructor used when the program wants to set every maize property directly.
    public Maize(String name, String variety, String region,
                 double productionVolume, double storageCapacity,
                 double moistureLevel, double pricePerTon,
                 double lossPercentagePerMonth, int harvestMonth,
                 boolean isOrganicCertified) {
        this.name                   = name;
        this.variety                = variety;
        this.region                 = region;
        this.productionVolume       = sanitizeNonNegative(productionVolume);
        this.storageCapacity        = sanitizeNonNegative(storageCapacity);
        this.moistureLevel          = clamp(moistureLevel, 0.0, 40.0);
        this.pricePerTon            = clamp(pricePerTon, PRICE_FLOOR_ZMW, PRICE_CEILING_ZMW);
        this.lossPercentagePerMonth = clamp(lossPercentagePerMonth, 0.0, 100.0);
        this.currentStock           = this.productionVolume;
        this.harvestMonth           = harvestMonth;
        this.isOrganicCertified     = isOrganicCertified;
    }

    // Short-form constructor used when only the operational maize values matter.
    public Maize(String name, double productionVolume, double storageCapacity,
                 double moistureLevel, double pricePerTon, double lossPercentagePerMonth) {
        // Convenience constructor for persistence/loading paths that do not care about every metadata field.
        this(name, "SC403", "Lusaka Province", productionVolume, storageCapacity,
             moistureLevel, pricePerTon, lossPercentagePerMonth, 5, false);
    }

    public double simulateStorageLoss(int months) {
        // Moisture above the safe range accelerates storage losses month by month.
        double effectiveLoss = lossPercentagePerMonth;
        if (moistureLevel > MAX_SAFE_MOISTURE_LEVEL)
            effectiveLoss += (moistureLevel - MAX_SAFE_MOISTURE_LEVEL) * 1.5;
        double remaining = productionVolume;
        // Loss is compounded because each month starts from what survived the previous month.
        for (int i = 0; i < months; i++)
            remaining -= remaining * (effectiveLoss / 100.0);
        currentStock = remaining;
        return remaining;
    }

    // Returns stock month by month so charts can draw a storage-loss curve.
    public double[] getStorageLossBreakdown(int months) {
        double effectiveLoss = lossPercentagePerMonth;
        if (moistureLevel > MAX_SAFE_MOISTURE_LEVEL)
            effectiveLoss += (moistureLevel - MAX_SAFE_MOISTURE_LEVEL) * 1.5;
        double[] remaining = new double[months + 1];
        remaining[0] = productionVolume;
        for (int i = 1; i <= months; i++)
            remaining[i] = remaining[i-1] - remaining[i-1] * (effectiveLoss / 100.0);
        return remaining;
    }

    // Used by the UI to describe how safe the national maize reserve level is.
    public String getFRAStatus(double stock) {
        if (stock < FRA_CRITICAL_THRESHOLD) return "CRITICAL";
        if (stock < FRA_RESERVE_THRESHOLD)  return "BELOW THRESHOLD";
        if (stock < FRA_RESERVE_THRESHOLD * 1.5) return "ADEQUATE";
        return "SURPLUS";
    }

    // Moisture is one of the main quality indicators for stored maize.
    public String getMoistureStatus() {
        if (moistureLevel <= OPTIMAL_MOISTURE_LEVEL)     return "OPTIMAL";
        if (moistureLevel <= MAX_SAFE_MOISTURE_LEVEL)    return "ELEVATED";
        return "DANGEROUS";
    }

    // Saves one chart snapshot for the current month label.
    public void recordSnapshot(String label) {
        // Price, stock, and label histories stay aligned by index for chart generation.
        priceHistory.add(pricePerTon);
        stockHistory.add(currentStock);
        monthLabels.add(label);
    }

    // Keeps maize prices inside the allowed policy range.
    public void enforcePriceControls() {
        pricePerTon = Math.max(pricePerTon, PRICE_FLOOR_ZMW);
        pricePerTon = Math.min(pricePerTon, PRICE_CEILING_ZMW);
    }

    // Getters & setters keep the model deliberately simple so the UI can bind to plain values.
    public String  getName()                    { return name; }
    public String  getVariety()                 { return variety; }
    public String  getRegion()                  { return region; }
    public double  getProductionVolume()        { return productionVolume; }
    public void    setProductionVolume(double v){ this.productionVolume = sanitizeNonNegative(v); this.currentStock = Math.min(currentStock, this.productionVolume); }
    public double  getStorageCapacity()         { return storageCapacity; }
    public void    setStorageCapacity(double v) { this.storageCapacity = sanitizeNonNegative(v); }
    public double  getMoistureLevel()           { return moistureLevel; }
    public void    setMoistureLevel(double v)   { this.moistureLevel = clamp(v, 0.0, 40.0); }
    public double  getPricePerTon()             { return pricePerTon; }
    public void    setPricePerTon(double v)     { this.pricePerTon = clamp(v, PRICE_FLOOR_ZMW, PRICE_CEILING_ZMW); }
    public double  getLossPercentagePerMonth()  { return lossPercentagePerMonth; }
    public void    setLossPercentagePerMonth(double v) { this.lossPercentagePerMonth = clamp(v, 0.0, 100.0); }
    public double  getCurrentStock()            { return currentStock; }
    public void    setCurrentStock(double v)    { this.currentStock = clamp(v, 0.0, productionVolume); }
    public int     getHarvestMonth()            { return harvestMonth; }
    public boolean isOrganicCertified()         { return isOrganicCertified; }
    public ArrayList<Double> getPriceHistory()  { return priceHistory; }
    public ArrayList<Double> getStockHistory()  { return stockHistory; }
    public ArrayList<String> getMonthLabels()   { return monthLabels; }

    // Shared validator for fields that should never go below zero.
    private double sanitizeNonNegative(double value) {
        return Math.max(0.0, value);
    }

    // Shared clamp helper keeps values inside their permitted ranges.
    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
