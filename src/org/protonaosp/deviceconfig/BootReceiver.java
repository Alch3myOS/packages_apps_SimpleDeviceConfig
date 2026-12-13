/*
 * SPDX-FileCopyrightText: 2020 The Proton AOSP Project
 * SPDX-License-Identifier: Apache-2.0
 */

package org.protonaosp.deviceconfig;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.DeviceConfig;
import android.util.Log;

public class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "SimpleDeviceConfig";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent != null ? intent.getAction() : null;
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)
                && !Intent.ACTION_LOCKED_BOOT_COMPLETED.equals(action)) {
            return;
        }
        final PendingResult pendingResult = goAsync();
        final Context appContext = context.getApplicationContext();
        new Thread(() -> {
            try {
                Log.i(TAG, "Updating device config at boot");
                updateDefaultConfigs(appContext);
            } finally {
                pendingResult.finish();
            }
        }).start();
    }

    private void updateDefaultConfigs(Context context) {
        updateConfig(context, R.array.configs_base);
        updateConfig(context, R.array.configs_device);
        updateConfig(context, R.array.configs_product);
    }

    private void updateConfig(Context context, int configArray) {
        // Set current properties
        String[] rawProperties = context.getResources().getStringArray(configArray);
        for (String property : rawProperties) {
            // Format: namespace/key=value
            String[] kv = property.split("=", 2);
            String fullKey = kv[0];
            String[] nsKey = fullKey.split("/", 2);
            if (nsKey.length < 2) {
                Log.w(TAG, "Skipping malformed config entry: " + property);
                continue;
            }

            String namespace = nsKey[0];
            String key = nsKey[1];
            String value = kv.length > 1 ? kv[1] : "";

            DeviceConfig.setProperty(namespace, key, value, true);
        }
    }
}
