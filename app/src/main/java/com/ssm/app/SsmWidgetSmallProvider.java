package com.ssm.app;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;

public final class SsmWidgetSmallProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] appWidgetIds) {
        SsmWidgetHelper.updateSmall(context, manager, appWidgetIds);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                || PaymentNotificationListener.ACTION_TRANSACTION_CHANGED.equals(action)) {
            SsmWidgetHelper.updateAll(context);
        }
    }
}
