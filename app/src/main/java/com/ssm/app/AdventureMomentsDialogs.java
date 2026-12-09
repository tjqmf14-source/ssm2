package com.ssm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.ssm.app.LedgerUi.*;

final class AdventureMomentsDialogs {
    private AdventureMomentsDialogs() {}

    static void showHub(Activity activity, LedgerUi ui, PrivateDialogs dialogs, Runnable changed) {
        LinearLayout root = ui.column();
        root.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(12));
        OfflineStoryEngine.Story pending;
        List<OfflineStoryEngine.Story> history;
        try (AdventureMomentsStore store = new AdventureMomentsStore(activity)) {
            pending = store.pending(); history = store.history();
        }
        root.addView(ui.text("앱을 5분 이상 떠나 있는 동안 친구들이 작은 모험을 떠나요. 사건 보물은 방치 창고 수확과 별도로 한 번만 받을 수 있어요.", 13, MUTED, false));
        if (pending != null) ui.add(root, ui.button("집사가 없는 사이에… · 새 사건 보기", true,
                v -> showReplay(activity, ui, dialogs, pending, false, false, changed)), 12);
        ui.add(root, ui.button("체험 리플레이 · 보상 없음", false, v -> {
            long start = 1_800_000_000_000L;
            showReplay(activity, ui, dialogs, OfflineStoryEngine.generate(start, start + 8 * 3_600_000L,
                    480, "치즈냥이", "초록 숲", 0), true, false, changed);
        }), 8);
        ui.add(root, ui.heading("지난 모험 · 최근 20개", 14), 16);
        if (history.isEmpty()) ui.add(root, ui.text("첫 번째 사건이 이곳에 기록될 거예요.", 12, MUTED, false), 6);
        for (var story : history) ui.add(root, ui.button(story.world() + " · " + story.minutes() + "분 모험 · 보상 수령 완료", false,
                v -> showReplay(activity, ui, dialogs, story, false, true, changed)), 6);
        dialogs.builder().setTitle("캠프 사건 기록").setView(scroll(activity, root)).setPositiveButton("닫기", null).show();
    }

    static void showReplay(Activity activity, LedgerUi ui, PrivateDialogs dialogs,
                           OfflineStoryEngine.Story story, boolean demo, boolean collected, Runnable changed) {
        if (story == null || activity.isFinishing() || activity.isDestroyed()) return;
        Handler handler = new Handler(Looper.getMainLooper());
        LinearLayout root = ui.column();
        root.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(12));
        TextView progress = ui.pixelLabel("", 11, BRAND);
        root.addView(progress);
        StoryReplayView stage = new StoryReplayView(activity, story);
        ui.add(root, stage, 8);
        stage.setLayoutParams(new LinearLayout.LayoutParams(-1, ui.dp(172)));
        TextView title = ui.heading("", 19);
        ui.add(root, title, 12);
        TextView body = ui.text("", 13, INK, false);
        body.setMinLines(3);
        ui.add(root, body, 8);
        if (demo) ui.add(root, ui.text("체험 영상입니다. 코인·경험치·유물은 지급되지 않아요.", 11, MUTED, false), 8);
        if (collected) ui.add(root, ui.text("이미 보상을 받은 모험입니다.", 11, MUTED, false), 8);
        AlertDialog dialog = dialogs.builder().setTitle("집사가 없는 사이에…")
                .setView(scroll(activity, root)).setPositiveButton("다음 장면", null)
                .setNegativeButton("나중에", null).setNeutralButton("끝 장면", null).create();
        int[] index = {0};
        Runnable[] advance = new Runnable[1];
        Runnable render = () -> {
            var scene = story.scenes().get(index[0]);
            progress.setText(String.format(Locale.KOREA, "%s · %d / %d", demo ? "체험" : story.world(), index[0] + 1, story.scenes().size()));
            title.setText(scene.title()); body.setText(scene.body()); stage.setScene(index[0]);
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText(index[0] == story.scenes().size() - 1
                    ? (demo || collected ? "닫기" : "보물 받기") : "다음 장면");
        };
        advance[0] = () -> {
            if (!dialog.isShowing() || activity.isFinishing() || activity.isDestroyed()) return;
            if (index[0] < story.scenes().size() - 1) { index[0]++; render.run(); handler.postDelayed(advance[0], 1600); }
        };
        root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override public void onViewAttachedToWindow(View v) {}
            @Override public void onViewDetachedFromWindow(View v) { handler.removeCallbacksAndMessages(null); }
        });
        dialog.show(); render.run();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
            handler.removeCallbacksAndMessages(null); index[0] = story.scenes().size() - 1; render.run();
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            handler.removeCallbacksAndMessages(null);
            if (index[0] < story.scenes().size() - 1) { index[0]++; render.run(); return; }
            if (!demo && !collected) {
                try (AdventureMomentsStore store = new AdventureMomentsStore(activity)) {
                    if (store.collect(story.id())) {
                        Toast.makeText(activity, "보물 수령! +" + story.coins() + "● · +" + story.xp() + " XP"
                                + (story.relicId().isEmpty() ? "" : " · 새 유물 해금!"), Toast.LENGTH_LONG).show();
                    }
                }
                changed.run();
            }
            dialog.dismiss();
        });
        boolean minimal = activity.getSharedPreferences("visual_preferences", Activity.MODE_PRIVATE).getBoolean("game_minimal", false);
        if (!minimal && android.animation.ValueAnimator.areAnimatorsEnabled()) handler.postDelayed(advance[0], 1600);
    }

    static void showCircuit(Activity activity, LedgerUi ui, PrivateDialogs dialogs, Runnable changed) {
        LinearLayout root = ui.column();
        root.setPadding(ui.dp(16), ui.dp(8), ui.dp(16), ui.dp(12));
        Runnable[] rebuild = new Runnable[1];
        rebuild[0] = () -> {
            root.removeAllViews();
            root.addView(ui.text("왼쪽에서 오른쪽으로 발동해요. 치명타 → 도토리 → 번개 → 번개로 처치하면 분신! 회로는 1.5초마다 한 번 발동하며, 분신은 최대 3초 동안 다음 적을 기다려요.", 13, INK, false));
            List<String> slots = RelicCircuitState.slots(activity);
            for (int i = 0; i < 3; i++) {
                final int slot = i;
                var equipped = RelicCircuitEngine.find(slots.get(i));
                LinearLayout card = ui.card(12);
                LinearLayout head = ui.row();
                if (equipped != null) head.addView(ui.relicIcon(equipped.id()), new LinearLayout.LayoutParams(ui.dp(43), ui.dp(43)));
                ui.weight(head, ui.heading((i + 1) + "번 · " + (equipped == null ? "빈 슬롯" : equipped.name()), 15), 8);
                card.addView(head);
                if (equipped != null) ui.add(card, ui.text(equipped.description(), 12, MUTED, false), 4);
                ui.add(card, ui.button("유물 선택 / 교체", true, v -> {
                    List<String> ids = new ArrayList<>(); List<String> labels = new ArrayList<>();
                    ids.add(""); labels.add("슬롯 비우기");
                    try (AdventureMomentsStore store = new AdventureMomentsStore(activity)) {
                        for (var relic : RelicCircuitEngine.CATALOG) if (store.unlocked(relic.id())) {
                            ids.add(relic.id()); labels.add(relic.name() + " · " + relic.description());
                        }
                    }
                    dialogs.builder().setTitle((slot + 1) + "번 슬롯 유물 선택")
                            .setItems(labels.toArray(new String[0]), (d, which) -> {
                                RelicCircuitState.equip(activity, slot, ids.get(which));
                                rebuild[0].run(); changed.run();
                            }).setNegativeButton("취소", null).show();
                }), 8);
                ui.add(root, card, 10);
            }
            ui.add(root, ui.heading("모험으로 발견할 유물", 14), 14);
            try (AdventureMomentsStore store = new AdventureMomentsStore(activity)) {
                for (var relic : RelicCircuitEngine.CATALOG) if (!relic.starter()) {
                    ui.add(root, ui.text((store.unlocked(relic.id()) ? "발견 · " : "미발견 · ") + relic.name() + "\n" + relic.description(), 12, MUTED, false), 8);
                }
            }
        };
        rebuild[0].run();
        dialogs.builder().setTitle("유물 연쇄 회로 · 3칸")
                .setView(scroll(activity, root)).setPositiveButton("전투 복귀", (d, w) -> changed.run()).show();
    }

    private static ScrollView scroll(Activity activity, View view) {
        ScrollView scroll = new ScrollView(activity); scroll.addView(view); return scroll;
    }
}
