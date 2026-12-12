package com.mbg.archive;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Map;

public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        SharedPreferences sp = c.getSharedPreferences("alarms", Context.MODE_PRIVATE);
        long now = System.currentTimeMillis();
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            try {
                String[] p = String.valueOf(e.getValue()).split("\t", 3);
                long at = Long.parseLong(p[0]);
                int id = Integer.parseInt(e.getKey());
                if (at > now) Alarms.set(c, id, at, p.length > 1 ? p[1] : "", p.length > 2 ? p[2] : "");
                else sp.edit().remove(e.getKey()).apply();
            } catch (Exception ex) { /* skip */ }
        }
    }
}
