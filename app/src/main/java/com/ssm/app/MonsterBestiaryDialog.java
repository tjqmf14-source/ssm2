package com.ssm.app;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import static com.ssm.app.LedgerUi.*;

/** Stage-by-stage visual roster, including enemies from unexplored stages. */
final class MonsterBestiaryDialog {
    private MonsterBestiaryDialog() {}

    static void show(Activity activity, LedgerUi ui, PrivateDialogs dialogs) {
        LinearLayout root = ui.column();
        root.setPadding(ui.dp(14), ui.dp(6), ui.dp(14), ui.dp(12));
        int[] stage = {AnimalCatalog.worldIndexOf(SsmGameEngine.loadProfile(activity).selectedWorld())};
        Runnable[] render = new Runnable[1];
        render[0] = () -> {
            root.removeAllViews();
            var world = SsmGameEngine.WORLDS.get(stage[0]);
            root.addView(ui.button("STAGE " + (stage[0] + 1) + " · " + world.name() + " ▼", true, v -> {
                String[] choices = new String[10];
                for (int i = 0; i < choices.length; i++) choices[i] = (i + 1) + " · " + SsmGameEngine.WORLDS.get(i).name();
                dialogs.builder().setTitle("스테이지 선택").setItems(choices, (d, which) -> { stage[0] = which; render[0].run(); })
                        .setNegativeButton("닫기", null).show();
            }));
            ui.add(root, ui.text("1~2웨이브 선봉 · 3웨이브부터 중갑병 · 6웨이브부터 추가 종. 5웨이브는 중간보스, 10웨이브는 스테이지 보스예요.", 12, MUTED, false), 10);
            LinearLayout mobs = ui.row();
            for (var mob : StageMonsterCatalog.mobs(stage[0])) {
                LinearLayout cell = ui.column(); cell.setGravity(Gravity.CENTER);
                cell.addView(sprite(activity, ui, MonsterSprites.mob(stage[0], mob.variant(), 0), 68), new LinearLayout.LayoutParams(ui.dp(76), ui.dp(76)));
                cell.addView(ui.text(mob.name(), 11, INK, true));
                cell.addView(ui.text(mob.aerial() ? "공중" : "지상", 10, MUTED, false));
                ui.weight(mobs, cell, 2);
            }
            ui.add(root, mobs, 12);
            var mid = StageMonsterCatalog.midBoss(stage[0]);
            addBoss(activity, ui, root, MonsterSprites.midBoss(stage[0], 0), "5웨이브 · " + mid.name(),
                    "중간보스 · " + (mid.aerial() ? "공중" : "지상") + " · 첫 격파 시 치유 성수 루미아 합류");
            var boss = IdleDefenseEngine.stageBossFor(stage[0]);
            addBoss(activity, ui, root, MonsterSprites.boss(stage[0], 0), "10웨이브 · " + boss.name(), boss.subtitle());
            addBoss(activity, ui, root, MonsterSprites.raidDragon(0), "탭 레이드 · 심장로 드래곤", "날개 막 · 용비늘 갑주 · 불꽃 심장 · 연타 격퇴");
        };
        render[0].run();
        ScrollView scroll = new ScrollView(activity); scroll.addView(root);
        dialogs.builder().setTitle("몬스터 도감 · 30종 / 보스 20종").setView(scroll).setPositiveButton("닫기", null).show();
    }

    private static void addBoss(Activity activity, LedgerUi ui, LinearLayout root, Bitmap bitmap, String title, String subtitle) {
        LinearLayout card = ui.card(12);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.addView(sprite(activity, ui, bitmap, 112), new LinearLayout.LayoutParams(ui.dp(144), ui.dp(112)));
        ui.add(card, ui.heading(title, 14), 5);
        ui.add(card, ui.text(subtitle, 11, MUTED, false), 4);
        ui.add(root, card, 10);
    }

    private static ImageView sprite(Activity activity, LedgerUi ui, Bitmap raw, int maxDp) {
        int scale = Math.max(1, Math.min(ui.dp(maxDp) / raw.getWidth(), ui.dp(maxDp) / raw.getHeight()));
        ImageView image = new ImageView(activity);
        image.setImageBitmap(Bitmap.createScaledBitmap(raw, raw.getWidth() * scale, raw.getHeight() * scale, false));
        image.setScaleType(ImageView.ScaleType.CENTER);
        image.setImportantForAccessibility(ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }
}
