package cn.jpush.android.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;

import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.local.ProxyActivityAction;

public class PushActivity extends Activity {
    private static final String TAG = "PushActivity";
    public static final String FROM_OTHER_WAY = "from_way";
    public static final String FROM_UNION_AD = "from_union_ad";
    private ProxyActivityAction activityAction;
	@Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE);
        activityAction = ActionHelper.getInstance().getPushActivity(this.getApplicationContext());
        if(activityAction!=null){
            activityAction.onCreate(this,savedInstanceState);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if(activityAction!=null){
            activityAction.onNewIntent(this,intent);
        }
    }



    @Override
    protected void onResume() {
        super.onResume();
        if(activityAction!=null){
            activityAction.onResume(this);
        }

    }

    @Override
    protected void onPause() {
        super.onPause();
        if(activityAction!=null){
            activityAction.onPause(this);
        }
    }

    @Override
    protected void onDestroy() {
        if(activityAction!=null){
            activityAction.onDestroy(this);
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
	    if(activityAction!=null){
            activityAction.onBackPressed(this);
        }
    }
    public void showTitleBar(){
	    if(activityAction!=null){
            activityAction.onEvent(this, JPushActionConstants.ACTION.ACTION_PUSH_SHOW_TITLE_BAR,null);
        }
    }

}
