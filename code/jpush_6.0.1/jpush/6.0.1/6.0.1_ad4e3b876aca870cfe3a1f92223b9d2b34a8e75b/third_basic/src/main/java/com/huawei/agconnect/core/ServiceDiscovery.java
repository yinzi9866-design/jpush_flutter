package com.huawei.agconnect.core;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/**
 * Created by shikk on 2020-03-24 .
 */
public class ServiceDiscovery extends Service {
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
