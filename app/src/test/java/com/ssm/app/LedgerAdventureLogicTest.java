package com.ssm.app;

import org.junit.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LedgerAdventureLogicTest {
    @Test public void spendAuraSwitchesBetweenPiggyAndReceiptWind() {
        TerrainEngine.BudgetMetrics calm = TerrainEngine.evaluateBudget(
                YearMonth.of(2026, 12), 8, 0L, 120_000L, 1_000_000L, 0L, TerrainEngine.Slope.FLAT);
        assertEquals(LedgerAdventureLogic.SpendAuraMode.PIGGY_BUDDY, LedgerAdventureLogic.resolveSpendAura(calm));

        TerrainEngine.BudgetMetrics over = TerrainEngine.evaluateBudget(
                YearMonth.of(2026, 12), 8, 180_000L, 1_100_000L, 1_000_000L, 0L, TerrainEngine.Slope.STEEP_UPHILL);
        assertEquals(LedgerAdventureLogic.SpendAuraMode.NEUTRAL, LedgerAdventureLogic.resolveSpendAura(over));
    }

    @Test public void transactionCommentsAndPrivacyFormattingWork() {
        Transaction tx = new Transaction(1L, "t1", "k", "pkg", "밥상극장", 8_900L,
                Transaction.TYPE_EXPENSE, "식비", "카드", 1_700_000_000_000L, "", false);
        assertTrue(LedgerAdventureLogic.commentForTransaction(tx, false).contains("밥상극장"));
        assertFalse(LedgerAdventureLogic.commentForTransaction(tx, true).contains("밥상극장"));
        assertEquals("8,900원", LedgerAdventureLogic.formatBadgeAmount(8_900L, false));
        assertEquals("••••", LedgerAdventureLogic.formatBadgeAmount(8_900L, true));
        assertEquals("15.4만", LedgerAdventureLogic.formatBadgeAmount(153_800L, false));
    }

    @Test public void temptationOffersAndCategoryPropsRespondToContext() {
        Random rng = new Random(7L);
        LedgerAdventureLogic.TemptationOffer nightOffer = LedgerAdventureLogic.pickTemptationOffer(true, "식비", rng);
        assertFalse(nightOffer.headline().isBlank());
        assertFalse(nightOffer.rejectReply().isBlank());

        assertEquals(LedgerAdventureLogic.TopCategoryProp.FOOD, LedgerAdventureLogic.resolveTopCategoryProp("식비"));
        assertEquals(LedgerAdventureLogic.TopCategoryProp.CAFE, LedgerAdventureLogic.resolveTopCategoryProp("카페"));
        assertEquals(LedgerAdventureLogic.TopCategoryProp.SHOPPING, LedgerAdventureLogic.resolveTopCategoryProp("쇼핑"));
        assertEquals(LedgerAdventureLogic.TopCategoryProp.MEDICAL, LedgerAdventureLogic.resolveTopCategoryProp("의료"));

        Transaction cafe = new Transaction(2L, "t2", "k", "pkg", "스타벅스", 5_500L,
                Transaction.TYPE_EXPENSE, "카페", "카드", 1_700_000_000_000L, "", false);
        assertEquals(LedgerAdventureLogic.SpendEncounterKind.COFFEE_CUP,
                LedgerAdventureLogic.pickSpendEncounterKind(List.of(cafe), rng));
    }
}
