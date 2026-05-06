# AgriTwin-ZM Algorithms and Pseudocode

## Algorithm 1: Monthly Simulation

### Steps
1. Read maize demand, tomato demand, and days before sale.
2. Validate inputs.
3. Create temporary scenario copies of maize and tomato.
4. Run maize market calculation.
5. Run tomato market calculation.
6. Apply price/yield scenario multipliers.
7. Compute storage loss and nutritional retention.
8. Update food security score.
9. Generate policy recommendations.
10. Save results into history arrays and update the UI.

### Pseudocode
```text
START simulation
  INPUT maizeDemand, tomatoDemand, daysBeforeSale
  IF input invalid THEN
      show error
      STOP
  ENDIF

  maizeScenario <- copy maize with adjusted production
  tomatoScenario <- copy tomato with adjusted production

  maizeResult <- calculateMaize(maizeScenario, maizeDemand)
  tomatoResult <- calculateTomato(tomatoScenario, tomatoDemand, daysBeforeSale)

  stockAfterLoss <- maizeScenario.simulateStorageLoss(1)
  nutrition <- tomatoScenario.nutritionalRetention(daysBeforeSale)

  foodSecurity <- calculateFoodSecurityScore(...)
  policyActions <- PolicyEngine.buildSimulationRecommendations(...)

  append results to history
  update dashboard, reports, charts, policy snapshot
END simulation
```

## Algorithm 2: Policy Evaluation

### Steps
1. Read maize balance, FRA reserve, tomato spoilage rate, storage days, and storage policy limit.
2. Check FRA reserve threshold.
3. Check export restriction condition.
4. Check spoilage ceiling.
5. Check maximum allowable storage time.
6. Produce structured actions with triggers, rationale, and expected outcomes.

### Pseudocode
```text
START policy_evaluation
  IF maizeBalance < 0 AND fraReserve > threshold THEN
      action <- release reserves
  ELSE IF fraReserve < threshold THEN
      action <- replenish reserves / import
  ELSE
      action <- maintain reserve monitoring
  ENDIF

  IF maizeBalance > exportSurplusLimit THEN
      action <- activate export quota controls
  ELSE IF maizeBalance < 0 THEN
      action <- suspend discretionary exports
  ELSE
      action <- keep exports open with monitoring
  ENDIF

  IF tomatoSpoilageRate > maxSpoilageRate THEN
      action <- prioritize cold-chain support
  ELSE
      action <- maintain current handling controls
  ENDIF

  IF tomatoDaysToMarket > maxStorageDays THEN
      action <- reroute tomatoes to market immediately
  ELSE IF tomatoDaysToMarket near maxStorageDays THEN
      action <- fast-track transport
  ELSE
      action <- keep dispatch schedule
  ENDIF
END policy_evaluation
```
