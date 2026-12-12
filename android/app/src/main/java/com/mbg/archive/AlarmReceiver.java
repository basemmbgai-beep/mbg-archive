package com.mbg.archive;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        int id = i.getIntExtra("id", 0);
        String t = i.getStringExtra("t");
        String b = i.getStringExtra("b");
        Alarms.show(c, id, t == null ? "تذكير" : t, b == null ? "" : b);
        c.getSharedPreferences("alarms", Context.MODE_PRIVATE).edit().remove("" + id).apply();
    }
}
