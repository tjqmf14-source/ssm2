package com.ssm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Locale;

/**
 * Interactive pixel reward chest dialog with spring squash-and-stretch opening,
 * pixel coin particles, direct cat dress-up item unlock preview + 1-tap equip,
 * haptic confirmation, and idempotent RewardLedger grant.
 */
final class RewardChestDialog {
    private RewardChestDialog() {}

    static void show(Activity activity, LedgerUi ui, PrivateDialogs dialogs,
                     SsmGameEngine.MissionStatus mission, Runnable onClaimed) {
        LinearLayout body = ui.column();
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(ui.dp(22), ui.dp(14), ui.dp(22), ui.dp(14));

        SsmGameEngine.PlayerProfile initial = SsmGameEngine.loadProfile(activity);
        ChestStage stage = new ChestStage(activity, initial.equippedHat(), initial.equippedScarf(), initial.equippedPack());
        body.addView(stage, new LinearLayout.LayoutParams(ui.dp(210), ui.dp(128)));

        TextView title = ui.heading(mission.title(), 18);
        title.setGravity(Gravity.CENTER);
        ui.add(body, title, 8);

        String rewardSummary = String.format(Locale.KOREA, "+%d XP · +%d 산행 코인 · 꾸미기 보상",
                mission.xpReward(), mission.coinReward());
        TextView rewardLine = ui.text(rewardSummary, 14, LedgerUi.BRAND, true);
        rewardLine.setGravity(Gravity.CENTER);
        ui.add(body, rewardLine, 6);

        TextView itemBadge = ui.pixelLabel("", 12, LedgerUi.BRAND_DARK);
        itemBadge.setGravity(Gravity.CENTER);
        itemBadge.setPadding(ui.dp(12), ui.dp(5), ui.dp(12), ui.dp(5));
        itemBadge.setBackground(ui.shape(LedgerUi.GOLD, 99, 0));
        itemBadge.setVisibility(View.GONE);
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(-2, -2);
        badgeLp.topMargin = ui.dp(8);
        body.addView(itemBadge, badgeLp);

        TextView status = ui.text("상자를 터치해서 열어보세요!", 13, LedgerUi.MUTED, false);
        status.setGravity(Gravity.CENTER);
        ui.add(body, status, 6);

        final boolean[] opened = {false};
        final SsmGameEngine.ShopItem[] unlockedItem = {null};
        AlertDialog dialog = dialogs.builder()
                .setView(body)
                .setNegativeButton("닫기", null)
                .create();

        Button openBtn = ui.button("보상 상자 열기", true, null);
        SsmHaptics.attachSpringPress(openBtn, 0.94f);
        Runnable openAction = () -> {
            if (opened[0]) {
                if (unlockedItem[0] != null) {
                    SsmHaptics.confirm(stage);
                    SsmGameEngine.equipItem(activity, unlockedItem[0].id());
                    if (onClaimed != null) onClaimed.run();
                }
                dialog.dismiss();
                return;
            }
            opened[0] = true;
            SsmHaptics.confirm(stage);
            SsmGameEngine.GrantResult result = SsmGameEngine.grantReward(
                    activity, mission.rewardEventId(), mission.id(),
                    mission.xpReward(), mission.coinReward(), mission.rewardEventId());
            SsmGameEngine.ShopItem drop = (result.unlockedItemId() != null && !result.unlockedItemId().isEmpty())
                    ? SsmGameEngine.itemById(result.unlockedItemId()) : null;
            if (drop != null) {
                unlockedItem[0] = drop;
                stage.previewEquipped(drop);
                String badgeText = String.format(Locale.KOREA, "꾸미기 획득 · %s", drop.name());
                itemBadge.setText(badgeText);
                itemBadge.setVisibility(View.VISIBLE);
            }
            stage.openWithSpring();
            if (result.granted()) {
                String doneMsg;
                if (result.newLevel() > result.previousLevel()) {
                    doneMsg = String.format(Locale.KOREA, "보상을 받았어요!\n레벨 업! Lv.%d 달성!", result.newLevel());
                } else if (drop != null) {
                    doneMsg = String.format(Locale.KOREA, "새 꾸미기 아이템 ‘%s’을(를) 얻었어요!", drop.name());
                } else {
                    doneMsg = "보상을 받았어요!";
                }
                status.setText(doneMsg);
                openBtn.setText(drop != null ? "바로 착용하기" : "확인");
                if (onClaimed != null) onClaimed.run();
            } else {
                status.setText("이미 수령한 보상이에요.");
                openBtn.setText("확인");
            }
        };
        openBtn.setOnClickListener(v -> openAction.run());
        stage.setOnClickListener(v -> openAction.run());
        ui.add(body, openBtn, 16);
        dialog.show();
    }

    private static final class ChestStage extends View {
        private final Paint pixelPaint = PixelCatSprites.pixelPaint();
        private final Paint particlePaint = new Paint();
        private String previewHat;
        private String previewScarf;
        private String previewPack;
        private boolean open;
        private float burst;
        private SpringAnimator scaleSpring;
        private SpringAnimator burstSpring;

        ChestStage(Context context, String hat, String scarf, String pack) {
            super(context);
            this.previewHat = hat == null ? "" : hat;
            this.previewScarf = scarf == null ? "" : scarf;
            this.previewPack = pack == null ? "" : pack;
            particlePaint.setAntiAlias(false);
            scaleSpring = new SpringAnimator(SpringPhysics.TACTILE_PRESS, s -> {
                setScaleX(s);
                setScaleY(s);
            });
            burstSpring = new SpringAnimator(SpringPhysics.BAR_SCALE, b -> {
                burst = b;
                invalidate();
            });
        }

        void previewEquipped(SsmGameEngine.ShopItem item) {
            if (item == null) return;
            switch (item.slot()) {
                case SsmGameEngine.SLOT_HAT -> previewHat = item.id();
                case SsmGameEngine.SLOT_SCARF -> previewScarf = item.id();
                case SsmGameEngine.SLOT_PACK -> previewPack = item.id();
                default -> { }
            }
        }

        void openWithSpring() {
            open = true;
            scaleSpring.setImmediate(0.84f);
            scaleSpring.animateTo(1.0f, 3.2f);
            burstSpring.setImmediate(0f);
            burstSpring.animateTo(1f, 2.6f);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            int scale = Math.max(3, Math.round(getResources().getDisplayMetrics().density * 3.0f));
            Bitmap chest = PixelCatSprites.chest(open);
            float chestLeft = w * 0.62f - (chest.getWidth() * scale) / 2f;
            float chestTop = h * 0.68f - (chest.getHeight() * scale) / 2f;
            PixelCatSprites.drawPixelBitmap(canvas, chest, chestLeft, chestTop, scale, pixelPaint);

            Bitmap cat = PixelCatSprites.cat(open ? PixelCatSprites.Pose.CELEBRATE : PixelCatSprites.Pose.IDLE_0,
                    previewHat, previewScarf, previewPack);
            int catScale = Math.max(2, Math.round(getResources().getDisplayMetrics().density * 2.8f));
            PixelCatSprites.drawPixelBitmap(canvas, cat, w * 0.06f, h * 0.60f - (cat.getHeight() * catScale) / 2f,
                    catScale, true, pixelPaint);

            if (open && burst > 0f) {
                Bitmap coin = PixelCatSprites.coin();
                int cScale = Math.max(2, Math.round(getResources().getDisplayMetrics().density * 1.8f));
                for (int i = 0; i < 5; i++) {
                    float angle = (float) (-Math.PI * 0.85 + i * Math.PI * 0.175);
                    float dist = burst * h * 0.42f;
                    float cx = w * 0.62f + (float) Math.cos(angle) * dist;
                    float cy = h * 0.52f + (float) Math.sin(angle) * dist;
                    PixelCatSprites.drawPixelBitmap(canvas, coin, cx, cy, cScale, pixelPaint);
                }
            }
        }

        @Override protected void onDetachedFromWindow() {
            scaleSpring.cancel();
            burstSpring.cancel();
            super.onDetachedFromWindow();
        }
    }
}
