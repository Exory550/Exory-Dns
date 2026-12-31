package com.exory550.dns.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import com.exory550.dns.Daedalus;
import com.exory550.dns.service.DaedalusVpnService;

/**
 * Invisible step between the widget and the service. Android only lets a visible
 * screen start the service reliably.
 */
public class WidgetToggleActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (DaedalusVpnService.isActivated() || DaedalusVpnService.isStandby()) {
            Daedalus.deactivateService(getApplicationContext());
        } else if (!Daedalus.prepareAndActivateService(getApplicationContext())) {
            // The VPN permission has to be asked from the main screen
            startActivity(new Intent(this, MainActivity.class)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .putExtra(MainActivity.LAUNCH_ACTION, MainActivity.LAUNCH_ACTION_ACTIVATE));
        }
        finish();
    }
}
