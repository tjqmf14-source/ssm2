package com.ssm.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 매일 밤 9시 하루 소비 정산 리마인더 및 부팅 후 재예약 수신기. */
public final class DailyDigestReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (context == null) return;
        String action = intent != null ? intent.getAction() : null;
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            if (BudgetAlertHelper.isDailyDigestEnabled(context)) {
                BudgetAlertHelper.scheduleDailyDigest(context, true);
            }
            return;
        }
        BudgetAlertHelper.postDailyDigestNow(context);
    }
}
