# Monster overhaul and legendary healer implementation plan

**Goal:** Distinct enemy rosters for ten difficulty stages, wave-5 minibosses, redesigned stage bosses and tap raid dragon, plus a recruitable legendary healer.

**Architecture:** Pure pixel grids in MonsterArt, cached Android adapter MonsterSprites, pure StageMonsterCatalog for roster/wave rules. Existing battle pools gain a miniboss flag and catalog combat multipliers. A fifth legendary animal uses a target-independent heal timer; the historical four guardian list stays intact.

## Decisions
- 30 unique mobs, 10 unique wave-5 minibosses, 10 unique wave-10 bosses. First stage remains all-ground. Later flying mobs join from wave 6.
- Mobs 32×32, minibosses 48×48, bosses 64×64, raid dragon 112×88; four animation frames, integer scaling, distinct silhouettes and anatomy.
- Wave 5 is one miniboss; only wave 10 boss defeat unlocks next stage. Existing final boss timer/parry rules stay intact.
- LUNAR_KIRIN (월광 기린 루미아) unlocks from the first miniboss. Free slot may auto-equip, existing companion is never replaced.
- Heals a living cat at <=75% HP every 8 seconds; 22–30% max HP by star rank, capped at missing HP. No enemy target required; no revive and no damage-trigger recursion.
- User authorized USB app updates earlier; carry this through with the same-signature install and before/after ledger fingerprint. No uninstall or destructive tests on the personal package.

## Tasks
- [x] Author and inspect enemy sprite contact sheets and detailed raid dragon.
- [x] Implement stage roster, midboss wave/stats/rewards/progression and integration tests.
- [x] Add legendary healer catalog/sculpting/acquisition/independent heal timer and tests.
- [x] Integrate rendering and user-facing descriptions; review independently.
- [x] Run full unit suite and isolated device regression tests; inspect actual new sprites and healing.
- [x] Update USB phone and compare all transaction values before/after.
- [x] Propose new game ideas separately; do not implement unapproved ideas.
