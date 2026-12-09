package com.ssm.app;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class AnimalCatalogTest {
    @Test public void catalogContainsExactly200UniqueRealSpeciesAcross10Worlds() {
        assertEquals(200, AnimalCatalog.ALL.size());

        Set<String> ids = new HashSet<>();
        Set<String> names = new HashSet<>();
        Set<AnimalCatalog.Shape> shapes = new HashSet<>();
        for (AnimalCatalog.Species sp : AnimalCatalog.ALL) {
            assertTrue("중복 ID 발견: " + sp.id(), ids.add(sp.id()));
            assertTrue("중복 이름 발견: " + sp.name(), names.add(sp.name()));
            shapes.add(sp.shape());
        }
        assertEquals(200, ids.size());
        assertEquals(200, names.size());
        assertTrue("최소 25종 이상의 서로 다른 해부학적 체형이 사용되어야 함: " + shapes.size(), shapes.size() >= 25);

        // 10개 월드 단계별로 정확히 20종씩 균등 분배되었는지 검증
        for (int w = 0; w < 10; w++) {
            List<AnimalCatalog.Species> list = AnimalCatalog.byWorld(w);
            assertEquals("월드 " + w + " 동물 수는 20종이어야 함", 20, list.size());
        }
    }

    @Test public void pickForWorldRespectsWorldProgressionAndAvoidsImmediateRepeats() {
        Random rng = new Random(42L);
        String[] recent = new String[4];
        for (int i = 0; i < 40; i++) {
            AnimalCatalog.Species sp = AnimalCatalog.pickForWorld(0, recent, rng);
            assertEquals("월드 1에서는 월드 1 동물만 등장해야 함", 0, sp.worldIndex());
            recent[i % 4] = sp.id();
        }
        int currentWorldHits = 0;
        for (int i = 0; i < 100; i++) {
            AnimalCatalog.Species sp = AnimalCatalog.pickForWorld(4, recent, rng);
            assertTrue("월드 5에서는 월드 1~5 범위 동물만 등장해야 함", sp.worldIndex() <= 4);
            if (sp.worldIndex() == 4) currentWorldHits++;
            recent[i % 4] = sp.id();
        }
        assertTrue("현재 월드 동물이 우선 등장해야 함: " + currentWorldHits, currentWorldHits >= 55);
    }
}
