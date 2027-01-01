package com.exory550.dns.service;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.VpnService;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.ParcelFileDescriptor;
import android.system.OsConstants;
import android.util.Log;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.NotificationCompat;
import com.exory550.dns.Daedalus;
import com.exory550.dns.R;
import com.exory550.dns.activity.MainActivity;
import com.exory550.dns.provider.Provider;
import com.exory550.dns.provider.ProviderPicker;
import com.exory550.dns.receiver.StatusBarBroadcastReceiver;
import com.exory550.dns.server.AbstractDnsServer;
import com.exory550.dns.server.DnsServer;
import com.exory550.dns.server.DnsServerHelper;
import com.exory550.dns.util.DnsServersDetector;
import com.exory550.dns.util.Logger;
import com.exory550.dns.util.RuleResolver;
import com.exory550.dns.util.Stats;
import com.exory550.dns.widget.DnsWidget;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;

/**
 * Daedalus Project
 *
 * @author iTX Technologies
 * @link https://itxtech.org
 * <p>
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
public class DaedalusVpnService extends VpnService implements Runnable {

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.exory550.dns.util.Locales.wrap(base));
    }
    public static final String ACTION_ACTIVATE = "com.exory550.dns.service.DaedalusVpnService.ACTION_ACTIVATE";
    public static final String ACTION_DEACTIVATE = "com.exory550.dns.service.DaedalusVpnService.ACTION_DEACTIVATE";

    public static final String ACTION_PAUSE = "com.exory550.dns.service.DaedalusVpnService.ACTION_PAUSE";
    public static final String EXTRA_MINUTES = "minutes";
    public static final String EXTRA_FOREGROUND = "foreground";

    // startForeground() does not accept 0
    private static final int NOTIFICATION_ACTIVATED = 1;

    private static final String TAG = "DaedalusVpnService";
    private static final String CHANNEL_ID = "daedalus_channel_1";
    private static final String CHANNEL_NAME = "daedalus_channel";

    public static AbstractDnsServer primaryServer;
    public static AbstractDnsServer secondaryServer;
    private static InetAddress aliasPrimary;
    private static InetAddress aliasSecondary;

    private NotificationCompat.Builder notification = null;
    private boolean running = false;
    private long lastUpdate = 0;
    private boolean statisticQuery;
    private Provider provider;
    private ParcelFileDescriptor descriptor;
    private Thread mThread = null;
    public HashMap<String, AbstractDnsServer> dnsServers;
    private static boolean activated = false;
    private static BroadcastReceiver receiver;

    /** Wall clock time the pause ends, for display; 0 when not paused. */
    private static volatile long pausedUntil = 0;
    /** The same moment on the clock that cannot be changed by the user. */
    private long resumeAt = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable pauseCheck = new Runnable() {
        @Override
        public void run() {
            if (pausedUntil == 0) {
                return;
            }
            if (SystemClock.elapsedRealtime() >= resumeAt) {
                resume();
            } else {
                handler.postDelayed(this, 1000);
            }
        }
    };

    public static final String PREF_AUTO_NETWORK = "settings_auto_network";
    public static final String AUTO_OFF = "off";
    private static final String AUTO_MOBILE_ONLY = "mobile";
    private static final String AUTO_WIFI_ONLY = "wifi";

    private static final int NETWORK_NONE = 0;
    private static final int NETWORK_WIFI = 1;
    private static final int NETWORK_MOBILE = 2;

    /** Turned on, but waiting because of the network rule. */
    private static volatile boolean standby = false;
    private ConnectivityManager.NetworkCallback networkCallback;
    private boolean networkCheckPending = false;
    private final Runnable networkCheck = this::applyNetworkRule;

    public static boolean isStandby() {
        return standby;
    }

    public static boolean isAutoNetwork() {
        return !AUTO_OFF.equals(Daedalus.getPrefs().getString(PREF_AUTO_NETWORK, AUTO_OFF));
    }

    public static boolean isActivated() {
        return activated;
    }

    public static long getPausedUntil() {
        return pausedUntil;
    }

    private static int getPendingIntent(int flag) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.M ? PendingIntent.FLAG_IMMUTABLE | flag : flag;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        if (Daedalus.getPrefs().getBoolean("settings_use_system_dns", false)) {
            registerReceiver(receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    updateUpstreamServers(context);
                }
            }, new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
        }
    }

    private static void updateUpstreamServers(Context context) {
        String[] servers = DnsServersDetector.getServers(context);
        if (servers != null) {
            if (servers.length >= 2 && (aliasPrimary == null || !aliasPrimary.getHostAddress().equals(servers[0])) &&
                    (aliasSecondary == null || !aliasSecondary.getHostAddress().equals(servers[0])) &&
                    (aliasPrimary == null || !aliasPrimary.getHostAddress().equals(servers[1])) &&
                    (aliasSecondary == null || !aliasSecondary.getHostAddress().equals(servers[1]))) {
                primaryServer.setAddress(servers[0]);
                primaryServer.setPort(DnsServer.DNS_SERVER_DEFAULT_PORT);
                secondaryServer.setAddress(servers[1]);
                secondaryServer.setPort(DnsServer.DNS_SERVER_DEFAULT_PORT);
            } else if ((aliasPrimary == null || !aliasPrimary.getHostAddress().equals(servers[0])) &&
                    (aliasSecondary == null || !aliasSecondary.getHostAddress().equals(servers[0]))) {
                primaryServer.setAddress(servers[0]);
                primaryServer.setPort(DnsServer.DNS_SERVER_DEFAULT_PORT);
                secondaryServer.setAddress(servers[0]);
                secondaryServer.setPort(DnsServer.DNS_SERVER_DEFAULT_PORT);
            } else {
                StringBuilder buf = new StringBuilder();
                for (String server : servers) {
                    buf.append(server).append(" ");
                }
                Logger.error("Invalid upstream DNS " + buf);
            }
            Logger.info("Upstream DNS updated: " + primaryServer.getAddress() + " " + secondaryServer.getAddress());
        } else {
            Logger.error("Cannot obtain upstream DNS server!");
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && intent.getAction() != null) {
            switch (intent.getAction()) {
                case ACTION_ACTIVATE:
                    cancelPause();
                    if (isAutoNetwork()) {
                        watchNetwork();
                    } else {
                        unwatchNetwork();
                    }
                    if (networkAllows()) {
                        activate(intent.getBooleanExtra(EXTRA_FOREGROUND, false));
                    } else {
                        enterStandby();
                    }
                    return START_STICKY;
                case ACTION_PAUSE:
                    if (activated) {
                        pause(intent.getIntExtra(EXTRA_MINUTES, 5));
                        return START_STICKY;
                    }
                    if (pausedUntil == 0) {
                        stopSelf();
                    }
                    return START_NOT_STICKY;
                case ACTION_DEACTIVATE:
                    stopThread();
                    return START_NOT_STICKY;
            }
        }
        return START_NOT_STICKY;
    }

    private void activate(boolean foreground) {
        activated = true;
        standby = false;
        // The network rule switches in the background, which needs a foreground service
        foreground = foreground || isAutoNetwork();
        // Removes what is left from a pause or an earlier start. A foreground start replaces
        // the notification instead, as leaving the foreground may not be undone later.
        if (!foreground) {
            stopForeground(true);
        }
        notification = null;
        if (foreground || Daedalus.getPrefs().getBoolean("settings_notification", true)) {
            NotificationCompat.Builder builder = newNotification();
            builder.setContentTitle(getResources().getString(R.string.notice_activated))
                    .setTicker(getResources().getString(R.string.notice_activated))
                    .addAction(R.drawable.ic_clear, getResources().getString(R.string.button_text_deactivate),
                            receiverIntent(StatusBarBroadcastReceiver.STATUS_BAR_BTN_DEACTIVATE_CLICK_ACTION))
                    .addAction(R.drawable.ic_security, getResources().getString(R.string.button_pause_5),
                            receiverIntent(StatusBarBroadcastReceiver.STATUS_BAR_BTN_PAUSE_CLICK_ACTION))
                    .addAction(R.drawable.ic_settings, getResources().getString(R.string.action_settings),
                            settingsIntent());
            if (foreground) {
                startForeground(NOTIFICATION_ACTIVATED, builder.build());
            } else {
                getNotificationManager().notify(NOTIFICATION_ACTIVATED, builder.build());
            }
            notification = builder;
        }

        Daedalus.initRuleResolver();
        startThread();
        refreshUserInterface();
    }

    /** Takes the VPN down but stays running, so it can come back by itself. */
    private void pause(int minutes) {
        long duration = minutes * 60000L;
        pausedUntil = System.currentTimeMillis() + duration;
        resumeAt = SystemClock.elapsedRealtime() + duration;

        String until = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date(pausedUntil));
        NotificationCompat.Builder builder = newNotification();
        builder.setContentTitle(getString(R.string.notice_paused, until))
                .addAction(R.drawable.ic_security, getResources().getString(R.string.button_resume),
                        receiverIntent(StatusBarBroadcastReceiver.STATUS_BAR_BTN_RESUME_CLICK_ACTION))
                .addAction(R.drawable.ic_clear, getResources().getString(R.string.button_text_deactivate),
                        receiverIntent(StatusBarBroadcastReceiver.STATUS_BAR_BTN_DEACTIVATE_CLICK_ACTION));
        try {
            startForeground(NOTIFICATION_ACTIVATED, builder.build());
        } catch (Exception e) {
            Logger.logException(e);
            getNotificationManager().notify(NOTIFICATION_ACTIVATED, builder.build());
        }
        notification = null;

        closeVpn();

        // The handler sleeps together with the phone, so an alarm backs it up
        AlarmManager alarm = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        PendingIntent resume = receiverIntent(StatusBarBroadcastReceiver.STATUS_BAR_BTN_RESUME_CLICK_ACTION);
        // An inexact alarm can be held back for many minutes while the phone is idle
        boolean exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && exact) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, resumeAt, resume);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarm.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, resumeAt, resume);
        } else {
            alarm.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, resumeAt, resume);
        }
        handler.postDelayed(pauseCheck, 1000);
        Logger.info("Paused for " + minutes + " minutes");
        refreshUserInterface();
    }

    private void resume() {
        cancelPause();
        if (VpnService.prepare(this) != null) {
            // Another VPN took over while paused
            stopThread();
            refreshUserInterface();
            return;
        }
        if (!networkAllows()) {
            enterStandby();
            return;
        }
        Daedalus.prepareServers();
        activate(Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && Daedalus.getPrefs().getBoolean("settings_foreground", false));
    }

    private int currentNetwork() {
        ConnectivityManager manager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        int found = NETWORK_NONE;
        for (Network network : manager.getAllNetworks()) {
            NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
            if (capabilities == null
                    || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
                    || !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                continue;
            }
            // Android prefers Wi-Fi, while mobile data may stay connected next to it
            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
                return NETWORK_WIFI;
            }
            if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                found = NETWORK_MOBILE;
            }
        }
        return found;
    }

    private boolean networkAllows() {
        String rule = Daedalus.getPrefs().getString(PREF_AUTO_NETWORK, AUTO_OFF);
        int network = currentNetwork();
        return !(AUTO_MOBILE_ONLY.equals(rule) && network == NETWORK_WIFI)
                && !(AUTO_WIFI_ONLY.equals(rule) && network == NETWORK_MOBILE);
    }

    private void watchNetwork() {
        if (networkCallback != null) {
            return;
        }
        networkCallback = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(Network network) {
                scheduleNetworkCheck();
            }

            @Override
            public void onCapabilitiesChanged(Network network, NetworkCapabilities capabilities) {
                scheduleNetworkCheck();
            }

            @Override
            public void onLost(Network network) {
                scheduleNetworkCheck();
            }
        };
        ((ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE)).registerNetworkCallback(
                new NetworkRequest.Builder()
                        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build(),
                networkCallback);
    }

    private void unwatchNetwork() {
        handler.removeCallbacks(networkCheck);
        networkCheckPending = false;
        if (networkCallback != null) {
            ((ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE))
                    .unregisterNetworkCallback(networkCallback);
            networkCallback = null;
        }
    }

    /** Waits for the change to settle. Frequent signal updates do not postpone a pending check. */
    private void scheduleNetworkCheck() {
        handler.post(() -> {
            if (networkCallback != null && !networkCheckPending) {
                networkCheckPending = true;
                handler.postDelayed(networkCheck, 1500);
            }
        });
    }

    private void applyNetworkRule() {
        networkCheckPending = false;
        // A pause is applied first; with no network at all there is nothing to decide
        if (pausedUntil != 0 || networkCallback == null || currentNetwork() == NETWORK_NONE) {
            return;
        }
        boolean allowed = networkAllows();
        if (activated && !allowed) {
            enterStandby();
        } else if (standby && allowed) {
            if (VpnService.prepare(this) != null) {
                stopThread();
                return;
            }
            Daedalus.prepareServers();
            activate(Daedalus.getPrefs().getBoolean("settings_foreground", false));
        }
    }

    private void enterStandby() {
        standby = true;
        NotificationCompat.Builder builder = newNotification();
        builder.setContentTitle(getString(R.string.notice_standby))
                .addAction(R.drawable.ic_clear, getResources().getString(R.string.button_text_deactivate),
                        receiverIntent(StatusBarBroadcastReceiver.STATUS_BAR_BTN_DEACTIVATE_CLICK_ACTION));
        try {
            startForeground(NOTIFICATION_ACTIVATED, builder.build());
        } catch (Exception e) {
            Logger.logException(e);
        }
        notification = null;
        closeVpn();
        Logger.info("Waiting because of the network rule");
        refreshUserInterface();
    }

    private void cancelPause() {
        if (pausedUntil == 0) {
            return;
        }
        pausedUntil = 0;
        handler.removeCallbacks(pauseCheck);
        ((AlarmManager) getSystemService(Context.ALARM_SERVICE))
                .cancel(receiverIntent(StatusBarBroadcastReceiver.STATUS_BAR_BTN_RESUME_CLICK_ACTION));
    }

    private NotificationManager getNotificationManager() {
        return (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
    }

    private NotificationCompat.Builder newNotification() {
        NotificationCompat.Builder builder;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getNotificationManager().createNotificationChannel(
                    new NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW));
            builder = new NotificationCompat.Builder(this, CHANNEL_ID);
        } else {
            builder = new NotificationCompat.Builder(this);
        }
        builder.setWhen(0)
                .setDefaults(NotificationCompat.DEFAULT_LIGHTS)
                .setSmallIcon(R.drawable.ic_security)
                .setColor(getResources().getColor(R.color.colorPrimary)) //backward compatibility
                .setAutoCancel(false)
                .setOngoing(true)
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class), getPendingIntent(PendingIntent.FLAG_UPDATE_CURRENT)));
        return builder;
    }

    /** Android 12 and newer do not let a receiver open a screen from a notification. */
    private PendingIntent settingsIntent() {
        // Its own request code, or it would replace the extras of the notification's tap intent
        return PendingIntent.getActivity(this, 1,
                new Intent(this, MainActivity.class)
                        .putExtra(MainActivity.LAUNCH_FRAGMENT, MainActivity.FRAGMENT_SETTINGS),
                getPendingIntent(PendingIntent.FLAG_UPDATE_CURRENT));
    }

    private PendingIntent receiverIntent(String action) {
        Intent intent = new Intent(action);
        intent.setClass(this, StatusBarBroadcastReceiver.class);
        return PendingIntent.getBroadcast(this, 0, intent, getPendingIntent(PendingIntent.FLAG_UPDATE_CURRENT));
    }

    private void refreshUserInterface() {
        Daedalus.updateShortcut(getApplicationContext());
        DnsWidget.update(getApplicationContext());
    }

    private void startThread() {
        if (this.mThread == null) {
            this.mThread = new Thread(this, "DaedalusVpn");
            this.running = true;
            this.mThread.start();
        }
    }

    @Override
    public void onDestroy() {
        stopThread();
        if (receiver != null) {
            unregisterReceiver(receiver);
            receiver = null;
        }
    }

    private void stopThread() {
        Log.d(TAG, "stopThread");
        boolean wasPaused = pausedUntil != 0;
        boolean wasStandby = standby;
        standby = false;
        cancelPause();
        unwatchNetwork();
        boolean wasRunning = closeVpn();
        try {
            stopForeground(true);
            getNotificationManager().cancel(NOTIFICATION_ACTIVATED);
            notification = null;
        } catch (Exception e) {
            Logger.logException(e);
        }
        stopSelf();

        if (wasRunning) {
            Logger.info("Exory-Dns VPN service has stopped");
        }
        if (wasRunning || wasPaused || wasStandby) {
            refreshUserInterface();
        }
    }

    /** Returns true if the VPN was running. */
    private boolean closeVpn() {
        activated = false;
        boolean wasRunning = false;
        try {
            if (this.descriptor != null) {
                this.descriptor.close();
                this.descriptor = null;
            }
            if (mThread != null) {
                running = false;
                wasRunning = true;
                Thread thread = mThread;
                mThread = null;
                if (provider != null) {
                    provider.shutdown();
                    thread.interrupt();
                    provider.stop();
                    provider = null;
                } else {
                    thread.interrupt();
                }
            }
            dnsServers = null;
        } catch (Exception e) {
            Logger.logException(e);
        }
        Stats.flush();
        if (wasRunning) {
            RuleResolver.clear();
            DnsServerHelper.clearCache();
        }
        return wasRunning;
    }

    @Override
    public void onRevoke() {
        stopThread();
    }

    private InetAddress addDnsServer(Builder builder, String format, byte[] ipv6Template, AbstractDnsServer addr)
            throws UnknownHostException {
        int size = dnsServers.size();
        size++;
        if (addr.getAddress().contains("/")) {//https uri
            String alias = String.format(format, size + 1);
            dnsServers.put(alias, addr);
            builder.addRoute(alias, 32);
            return InetAddress.getByName(alias);
        }
        InetAddress address = InetAddress.getByName(addr.getAddress());
        if (address instanceof Inet6Address && ipv6Template == null) {
            Log.i(TAG, "addDnsServer: Ignoring DNS server " + address);
        } else if (address instanceof Inet4Address) {
            String alias = String.format(format, size + 1);
            addr.setHostAddress(address.getHostAddress());
            dnsServers.put(alias, addr);
            builder.addRoute(alias, 32);
            return InetAddress.getByName(alias);
        } else if (address instanceof Inet6Address) {
            ipv6Template[ipv6Template.length - 1] = (byte) (size + 1);
            InetAddress i6addr = Inet6Address.getByAddress(ipv6Template);
            addr.setHostAddress(address.getHostAddress());
            dnsServers.put(i6addr.getHostAddress(), addr);
            return i6addr;
        }
        return null;
    }

    @Override
    public void run() {
        try {
            DnsServerHelper.buildCache();
            Builder builder = new Builder()
                    .setSession("Exory-Dns")
                    .setConfigureIntent(PendingIntent.getActivity(this, 0,
                            new Intent(this, MainActivity.class).putExtra(MainActivity.LAUNCH_FRAGMENT, MainActivity.FRAGMENT_SETTINGS),
                            getPendingIntent(PendingIntent.FLAG_ONE_SHOT)));

            if (Daedalus.getPrefs().getBoolean("settings_app_filter_switch", false)) {
                ArrayList<String> apps = Daedalus.configurations.getAppObjects();
                if (apps.size() > 0) {
                    boolean mode = Daedalus.getPrefs().getBoolean("settings_app_filter_mode_switch", false);
                    for (String app : apps) {
                        try {
                            if (mode) {
                                builder.addDisallowedApplication(app);
                            } else {
                                builder.addAllowedApplication(app);
                            }
                            Logger.debug("Added app to list: " + app);
                        } catch (PackageManager.NameNotFoundException e) {
                            Logger.error("Package Not Found:" + app);
                        }
                    }
                }
            }

            String format = null;

            for (String prefix : new String[]{"10.0.0", "192.0.2", "198.51.100", "203.0.113", "192.168.50"}) {
                try {
                    builder.addAddress(prefix + ".1", 24);
                } catch (IllegalArgumentException e) {
                    continue;
                }

                format = prefix + ".%d";
                break;
            }

            boolean advanced = Daedalus.getPrefs().getBoolean("settings_advanced_switch", false);
            statisticQuery = Daedalus.getPrefs().getBoolean("settings_count_query_times", false);
            byte[] ipv6Template = new byte[]{32, 1, 13, (byte) (184 & 0xFF), 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};

            try {
                InetAddress addr = Inet6Address.getByAddress(ipv6Template);
                Log.d(TAG, "configure: Adding IPv6 address" + addr);
                builder.addAddress(addr, 120);
            } catch (Exception e) {
                Logger.logException(e);

                ipv6Template = null;
            }

            if (advanced) {
                dnsServers = new HashMap<>();
                aliasPrimary = addDnsServer(builder, format, ipv6Template, primaryServer);
                aliasSecondary = addDnsServer(builder, format, ipv6Template, secondaryServer);
            } else {
                aliasPrimary = InetAddress.getByName(primaryServer.getAddress());
                aliasSecondary = InetAddress.getByName(secondaryServer.getAddress());
            }

            Logger.info("Exory-Dns VPN service is listening on " + primaryServer.getAddress() + " as " + aliasPrimary.getHostAddress());
            Logger.info("Exory-Dns VPN service is listening on " + secondaryServer.getAddress() + " as " + aliasSecondary.getHostAddress());
            builder.addDnsServer(aliasPrimary).addDnsServer(aliasSecondary);

            if (advanced) {
                builder.setBlocking(true);
                builder.allowFamily(OsConstants.AF_INET);
                builder.allowFamily(OsConstants.AF_INET6);
            }

            descriptor = builder.establish();
            Logger.info("Exory-Dns VPN service is started");

            if (advanced) {
                provider = ProviderPicker.getProvider(descriptor, this);
                provider.start();
                provider.process();
            } else {
                while (running) {
                    Thread.sleep(1000);
                }
            }
        } catch (InterruptedException ignored) {
        } catch (Exception e) {
            MainActivity activity = MainActivity.getInstance();
            if (activity != null && mThread == Thread.currentThread()) {
                activity.runOnUiThread(() ->
                        new AlertDialog.Builder(activity)
                                .setTitle(R.string.error_occurred)
                                .setMessage(Logger.getExceptionMessage(e))
                                .setPositiveButton(android.R.string.ok, (d, id) -> {
                                })
                                .show());
            }
            Logger.logException(e);
        } finally {
            // A thread that was replaced or stopped from outside must not stop the service
            if (mThread == Thread.currentThread()) {
                stopThread();
            }
        }
    }

    public void providerLoopCallback() {
        if (statisticQuery) {
            updateUserInterface();
        }
    }

    private void updateUserInterface() {
        long time = System.currentTimeMillis();
        if (time - lastUpdate >= 1000) {
            lastUpdate = time;
            if (notification != null) {
                notification.setContentTitle(getResources().getString(R.string.notice_queries) + " " + provider.getDnsQueryTimes());
                NotificationManager manager = (NotificationManager) this.getSystemService(Context.NOTIFICATION_SERVICE);
                manager.notify(NOTIFICATION_ACTIVATED, notification.build());
            }
        }
    }

    public static class VpnNetworkException extends Exception {
        public VpnNetworkException(String s) {
            super(s);
        }

        public VpnNetworkException(String s, Throwable t) {
            super(s, t);
        }
    }
}
