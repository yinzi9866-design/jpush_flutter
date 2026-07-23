package cn.jpush.android.service;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.FrameLayout;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.notification.NotificationHelper;

public class JNotifyActivity extends Activity {
    private static final String TAG = "JNotifyActivity";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try{
            super.onCreate(savedInstanceState);
            getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
            FrameLayout frameLayout = new FrameLayout(this);
            frameLayout.setLayoutParams(new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            frameLayout.setBackgroundColor(0x00000000);
            setContentView(frameLayout);
            handleIntent(getIntent());
        } catch (Throwable e){}
    }

    @Override
    protected void onNewIntent(Intent intent) {
        try {
            super.onNewIntent(intent);
            handleIntent(intent);
        } catch (Throwable e){}
    }
    private void handleIntent(Intent intent){
        try{
            if(intent==null){
                return;
            }
            ActionHelper.getInstance().handleNotificationIntent(this.getApplicationContext(),intent);
        }catch (Throwable throwable){
            Logger.d(TAG,"handle intent failed:"+throwable.getMessage());
        }finally {
            finish();
        }
    }
}
