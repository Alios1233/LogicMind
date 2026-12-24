package com.example.logicmind;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Recreates the inexact daily alarm after the device restarts. */
public class ReminderBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (new DailyChallengeRepository(context).isReminderEnabled()) {
            new DailyChallengeRepository(context).setReminderEnabled(context, true);
        }
    }
}
