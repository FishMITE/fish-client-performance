package com.pixulse.terrain;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TerrainBudgetTest {
    @Test void budgetOnlyLimitsRetriesAfterWarmup() {
        TerrainBudget budget = new TerrainBudget();
        for (int i = 0; i < 7; i++) {
            budget.begin(i, i * 16_000_000L, 0, 60, false);
            assertTrue(budget.finish(true, 1_000_000));
        }
        budget.begin(7, 112_000_000, 0, 60, false);
        assertFalse(budget.finish(false, 4_000_000));
        assertTrue(budget.finish(false, 9_000_000));
        budget.begin(7, 112_000_000, 0, 60, true);
        assertFalse(budget.finish(false, 20_000_000));
        budget.begin(10, 160_000_000, 0, 60, false);
        assertFalse(budget.finish(false, 20_000_000));
    }
}
