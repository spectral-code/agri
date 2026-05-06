import java.util.ArrayList;
import java.util.List;

public class PolicyEngine {

    // These thresholds are injected so the policy engine can be tuned without rewriting its rules.
    private final double fraReserveThreshold;
    private final double exportSurplusLimit;
    private final double maxTomatoSpoilageRate;
    private final int maxTomatoMarketDays;

    // Uses the default open-storage day limit for tomatoes unless the caller overrides it.
    public PolicyEngine(double fraReserveThreshold, double exportSurplusLimit, double maxTomatoSpoilageRate) {
        this(fraReserveThreshold, exportSurplusLimit, maxTomatoSpoilageRate, Tomato.MAX_STORAGE_DAYS_OPEN);
    }

    public PolicyEngine(double fraReserveThreshold, double exportSurplusLimit,
                        double maxTomatoSpoilageRate, int maxTomatoMarketDays) {
        this.fraReserveThreshold = fraReserveThreshold;
        this.exportSurplusLimit = exportSurplusLimit;
        this.maxTomatoSpoilageRate = maxTomatoSpoilageRate;
        this.maxTomatoMarketDays = maxTomatoMarketDays;
    }

    // Convenience overload for callers that only need the basic policy checks.
    public PolicySnapshot evaluatePolicies(double maizeBalance, double fraReserve, double tomatoSpoilageRate) {
        return evaluatePolicies(maizeBalance, fraReserve, tomatoSpoilageRate, 0, maxTomatoMarketDays);
    }

    // Builds a scenario object first so all policy rules run through one shared pathway.
    public PolicySnapshot evaluatePolicies(double maizeBalance, double fraReserve,
                                           double tomatoSpoilageRate, int tomatoDaysToMarket,
                                           int maxStorageDays) {
        PolicyScenario scenario = new PolicyScenario(
                maizeBalance,
                fraReserve,
                tomatoSpoilageRate,
                tomatoDaysToMarket,
                maxStorageDays);
        return evaluatePolicies(scenario);
    }

    // Main rule engine: every branch below answers a policy question and records an action.
    public PolicySnapshot evaluatePolicies(PolicyScenario scenario) {
        ArrayList<PolicyAction> actions = new ArrayList<>();
        boolean shortagePressure = scenario.maizeBalance() < 0;
        boolean lowReserve = scenario.fraReserve() < fraReserveThreshold;
        boolean criticalReserve = scenario.fraReserve() < (fraReserveThreshold * 0.4);
        boolean strongSurplus = scenario.maizeBalance() > exportSurplusLimit;
        boolean spoilageHigh = scenario.tomatoSpoilageRate() > maxTomatoSpoilageRate;
        boolean storageLate = scenario.tomatoDaysToMarket() > scenario.maxStorageDays();

        if (shortagePressure && !lowReserve) {
            actions.add(new PolicyAction(
                    "FRA Reserve Response",
                    "Maize demand is higher than supply, but reserves remain above the FRA threshold.",
                    "Release FRA reserves",
                    "Reserve grain can cushion shortages without immediate imports.",
                    "HIGH",
                    "Short-term market supply improves and price pressure is reduced."));
        } else if (criticalReserve) {
            actions.add(new PolicyAction(
                    "FRA Reserve Response",
                    "FRA reserve stock is critically low.",
                    "Replenish reserves immediately and suspend emergency drawdowns",
                    "Strategic grain is too low to absorb another shock safely.",
                    "HIGH",
                    "The reserve base is protected while recovery measures are activated."));
        } else if (lowReserve) {
            actions.add(new PolicyAction(
                    "FRA Reserve Response",
                    "FRA reserve stock is below the national safety threshold.",
                    "Replenish reserves",
                    "Strategic stock should be rebuilt before the next stress period.",
                    "MEDIUM",
                    "National reserve resilience improves steadily."));
        } else {
            actions.add(new PolicyAction(
                    "FRA Reserve Response",
                    "Reserve stock remains above the FRA threshold.",
                    "Maintain reserve monitoring",
                    "No emergency release is required under the current maize balance.",
                    "LOW",
                    "The reserve remains stable while routine monitoring continues."));
        }

        if (shortagePressure || lowReserve) {
            actions.add(new PolicyAction(
                    "Export Control",
                    lowReserve
                            ? "Reserve stock is below the maize safety threshold."
                            : "Domestic maize balance is negative.",
                    "Suspend discretionary exports",
                    "Exports should not continue normally when the local market or national reserve is under pressure.",
                    "HIGH",
                    "More grain stays within Zambia to support food security and reserve recovery."));
        } else if (strongSurplus) {
            actions.add(new PolicyAction(
                    "Export Control",
                    "Maize surplus is above the export safety band.",
                    "Allow controlled exports under quota",
                    "A quota can absorb surplus while protecting the domestic market from abrupt depletion.",
                    "MEDIUM",
                    "Domestic oversupply is reduced while reserve safety is preserved."));
        } else {
            actions.add(new PolicyAction(
                    "Export Control",
                    "Maize balance is within the export management range.",
                    "Keep exports open with monitoring",
                    "Current supply does not justify stronger export intervention.",
                    "LOW",
                    "Trade can continue without destabilizing the domestic market."));
        }

        if (spoilageHigh) {
            actions.add(new PolicyAction(
                    "Post-Harvest Losses",
                    "Projected tomato spoilage is above the accepted policy ceiling.",
                    "Prioritize cold-chain support",
                    "High spoilage shows that storage and transport conditions are inefficient.",
                    "HIGH",
                    "Waste falls and more tomatoes reach markets in saleable condition."));
        } else {
            actions.add(new PolicyAction(
                    "Post-Harvest Losses",
                    "Projected tomato spoilage is within the control band.",
                    "Maintain current handling controls",
                    "Losses are acceptable, so immediate capital intervention is not required.",
                    "LOW",
                    "Tomato losses stay manageable under present conditions."));
        }

        if (storageLate) {
            actions.add(new PolicyAction(
                    "Maximum Allowable Storage Time",
                    "Time before tomato sale exceeds the storage policy limit.",
                    "Reroute tomatoes to market immediately",
                    "Selling beyond the allowable storage window sharply increases spoilage and nutritional loss.",
                    "HIGH",
                    "Tomato waste and quality deterioration are reduced before market arrival."));
        } else if (scenario.tomatoDaysToMarket() >= Math.max(1, scenario.maxStorageDays() - 1)) {
            actions.add(new PolicyAction(
                    "Maximum Allowable Storage Time",
                    "Tomatoes are close to the allowable storage time limit.",
                    "Fast-track transport and distribution",
                    "The system is approaching the point where spoilage risk escalates quickly.",
                    "MEDIUM",
                    "Produce reaches consumers before crossing the risky storage threshold."));
        } else {
            actions.add(new PolicyAction(
                    "Maximum Allowable Storage Time",
                    "Tomatoes remain within the allowable storage window.",
                    "Keep current dispatch schedule",
                    "The marketing timeline is still compliant with the storage policy rule.",
                    "LOW",
                    "Quality remains protected without emergency logistics changes."));
        }

        String stance = classifyStance(actions);
        String headline = switch (stance) {
            case "HIGH ALERT" -> "Immediate policy action is required to protect food security and reduce losses.";
            case "WATCHLIST" -> "The supply chain remains operational, but policy intervention should be prepared.";
            default -> "Current policy controls are broadly stable under the simulated conditions.";
        };

        return new PolicySnapshot(scenario, actions, headline, stance);
    }

    // Enriches the core policy snapshot with extra recommendations that are specific to a live simulation run.
    public List<PolicyAction> buildSimulationRecommendations(
            SupplyDemandEngine.SupplyResult maizeResult,
            SupplyDemandEngine.SupplyResult tomatoResult,
            double stockAfterLoss,
            double nutritionRetention,
            int tomatoDaysToMarket,
            int maxStorageDays) {

        ArrayList<PolicyAction> actions = new ArrayList<>(evaluatePolicies(
                maizeResult.surplus - maizeResult.shortage,
                stockAfterLoss,
                tomatoResult.supply == 0 ? 0 : tomatoResult.waste / tomatoResult.supply,
                tomatoDaysToMarket,
                maxStorageDays).actions());

        if (maizeResult.surplus > 0 && stockAfterLoss >= fraReserveThreshold) {
            actions.add(new PolicyAction(
                    "Warehouse Management",
                    "Maize supply is above market demand.",
                    "Store surplus in approved facilities",
                    "Structured storage prevents avoidable post-harvest loss and preserves grain for later market release.",
                    "MEDIUM",
                    "Surplus maize is preserved for later release or reserve use."));
        }

        if (tomatoResult.shortage > 0) {
            actions.add(new PolicyAction(
                    "Market Access",
                    "Tomato demand is higher than available marketable supply.",
                    "Source tomatoes from nearby districts",
                    "Regional balancing can reduce shortages faster than waiting for the next harvest cycle.",
                    "MEDIUM",
                    "Urban markets receive additional supply and price pressure eases."));
        }

        if (nutritionRetention < 70) {
            actions.add(new PolicyAction(
                    "Nutrition Protection",
                    "Projected nutritional retention has fallen below the safe quality band.",
                    "Reduce time to market",
                    "Faster handling protects consumer nutrition and reduces invisible quality loss.",
                    "MEDIUM",
                    "More nutritional value is preserved by the time produce reaches buyers."));
        }

        return actions;
    }

    // The overall policy stance is derived from the highest priority action present.
    private String classifyStance(List<PolicyAction> actions) {
        boolean hasHigh = actions.stream().anyMatch(action -> "HIGH".equals(action.priority()));
        boolean hasMedium = actions.stream().anyMatch(action -> "MEDIUM".equals(action.priority()));
        if (hasHigh) return "HIGH ALERT";
        if (hasMedium) return "WATCHLIST";
        return "STABLE";
    }

    // Immutable input bundle representing one evaluated simulation context.
    public record PolicyScenario(double maizeBalance, double fraReserve,
                                 double tomatoSpoilageRate, int tomatoDaysToMarket,
                                 int maxStorageDays) { }

    // Immutable recommendation object consumed by the UI, reports, and summaries.
    public record PolicyAction(String area, String trigger, String action,
                               String rationale, String priority,
                               String expectedOutcome) { }

    // Full evaluated output from the policy engine for one scenario.
    public record PolicySnapshot(PolicyScenario scenario, List<PolicyAction> actions,
                                 String headline, String policyStance) {
        public String summaryText() {
            // Produces a report-friendly plain-text version of the policy decision set.
            StringBuilder summary = new StringBuilder();
            summary.append("Policy Stance: ").append(policyStance).append("\n");
            summary.append(headline).append("\n\n");
            summary.append(String.format(
                    "Scenario Inputs\n- Maize balance: %.2f t\n- FRA reserve: %.2f t\n- Tomato spoilage: %.1f%%\n- Time to market: %d days\n- Max allowable tomato storage: %d days\n\n",
                    scenario.maizeBalance(),
                    scenario.fraReserve(),
                    scenario.tomatoSpoilageRate() * 100.0,
                    scenario.tomatoDaysToMarket(),
                    scenario.maxStorageDays()));
            summary.append("Recommended Policy Actions\n");
            for (PolicyAction action : actions) {
                summary.append("- ").append(action.area()).append(": ")
                        .append(action.action()).append(" [").append(action.priority()).append("]\n")
                        .append("  Trigger: ").append(action.trigger()).append("\n")
                        .append("  Rationale: ").append(action.rationale()).append("\n")
                        .append("  Expected outcome: ").append(action.expectedOutcome()).append("\n");
            }
            return summary.toString().trim();
        }
    }
}
