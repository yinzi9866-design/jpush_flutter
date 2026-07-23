package com.meizu.cloud.pushsdk;

import android.app.IntentService;
import android.content.Intent;

/**
 * Created by shikk on 2020-03-24 .
 */
public class NotificationService extends IntentService {
    /**
     * Creates an IntentService.  Invoked by your subclass's constructor.
     *
     * @param name Used to name the worker thread, important only for debugging.
     */
    public NotificationService(String name) {
        super(name);
    }

    @Override
    protected void onHandleIntent(Intent intent) {

    }
}
