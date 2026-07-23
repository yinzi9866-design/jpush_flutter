package cn.jpush.android.api;

import android.app.ListActivity;

/**
 * Base list activity to be extended by developer. 
 * 
 * Then JPush can collect user usage data
 */
public class InstrumentedListActivity extends ListActivity {

	@Override
	public void onStart() {
		super.onStart();
		//JPushInterface.activityStarted(this);
	}
	
	@Override
	public void onStop() {
		super.onStop();
		//JPushInterface.activityStopped(this);
	}

	@Override
	protected void onResume() {
		super.onResume();
		//JPushInterface.onResume(this);
	}



	@Override
	protected void onPause() {
		super.onPause();
		//JPushInterface.onPause(this);
	}

}
