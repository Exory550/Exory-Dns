package com.exory550.dns.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.VpnService;
import com.exory550.dns.Daedalus;
import com.exory550.dns.util.Logger;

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
public class BootBroadcastReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // Without VPN consent the service cannot start
        if (Daedalus.getPrefs().getBoolean("settings_boot", false) && VpnService.prepare(context) == null) {
            Daedalus.activateService(context, true);
            Logger.info("Triggered boot receiver");
        }
    }
}
