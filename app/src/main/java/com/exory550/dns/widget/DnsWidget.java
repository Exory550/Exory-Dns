package com.exory550.dns.widget;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.widget.RemoteViews;
import com.exory550.dns.R;
import com.exory550.dns.activity.WidgetToggleActivity;
import com.exory550.dns.service.DaedalusVpnService;
import com.exory550.dns.util.Locales;

/** Home screen widget: shows the state and switches it with one tap. */
public class DnsWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        update(context);
    }

    public static void update(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        if (manager == null) {
            return;
        }
        ComponentName name = new ComponentName(context, DnsWidget.class);
        if (manager.getAppWidgetIds(name).length == 0) {
            return;
        }
        boolean active = DaedalusVpnService.isActivated();
        int state = active ? R.string.home_status_on
                : DaedalusVpnService.getPausedUntil() != 0 ? R.string.widget_paused
                : DaedalusVpnService.isStandby() ? R.string.home_status_standby
                : R.string.home_status_off;

        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_dns);
        views.setTextViewText(R.id.widget_status, Locales.wrap(context).getString(state));
        views.setInt(R.id.widget_root, "setBackgroundResource",
                active ? R.drawable.bg_widget_on : R.drawable.bg_widget_off);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT
                | (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE : 0);
        views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, 0,
                new Intent(context, WidgetToggleActivity.class)
                        .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK), flags));
        manager.updateAppWidget(name, views);
    }
}
