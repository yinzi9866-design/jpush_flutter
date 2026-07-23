package cn.jpush.android.localnotify;

import android.content.Context;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import cn.jpush.android.analytics.JAnalytics;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.briage.JPushGobal;
import cn.jpush.android.api.JPushInterface;
import cn.jpush.android.cache.PushConfig;
import cn.jpush.android.data.JPushLocalNotification;
import cn.jpush.android.helper.JCoreHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.JRunnable;

public class JPushLocalNotificationCenter {
	
	private static final long FIVEMINS = 1000 * 60 * 5;
	private static final String TAG = "JPushLocalNotificationCenter";

	private static volatile JPushLocalNotificationCenter instance = null;
	private Handler mHandler = null;
	private Context mContext = null;
	private String app = "";
	
	//private final static int ALARM_TYPE = 1 ; 
	private final static int HANDLER_TYPE = 0 ;

    private static final Object mObject = new Object();
	
	private JPushLocalNotificationCenter(Context context){
		Logger.d(TAG, "Constructor : JPushLocalNotificationCenter") ;
		mHandler = new Handler(Looper.getMainLooper());
		mContext = context;
		app = mContext.getPackageName();
	}
	
	public static JPushLocalNotificationCenter getInstance(Context context){
		Logger.v(TAG, "getInstance") ;
		if (instance == null){
			synchronized (mObject){
				if(instance == null){
					instance = new JPushLocalNotificationCenter(context);
				}
			}
		}
		return instance;
	}
	
	
	public synchronized void clear(Context context){
		Logger.dd(TAG, "clear all local notification ");
		int[] ids = LocalNotificationDB.getInstance(context).removeAllLN();
		if (ids != null && ids.length > 0){
			Logger.d(TAG, " success") ;
			for (int id : ids){
				JPushInterface.clearNotificationById(mContext, id);
			}
		}
	}

	public synchronized boolean remove(Context context , long notificationId) {
		Logger.dd(TAG, "remove LocalNotification ") ;
		try {
            //当初开放接口时用了long，实际上notificationId只支持int，这里强转一次
            notificationId = (int)notificationId;
			LocalNotificationDB lnDb = LocalNotificationDB.getInstance(context);
			LocalNotificationDBData dbData = lnDb.fetchData(notificationId, 0);
			if (dbData != null){
				Logger.d(TAG, "remove local count : " + dbData.getLn_count() ) ;
//				lnDb.updateData(notificationId, 0 , 0 , 0 , dbData.getLn_extra(), dbData.getLn_trigger_time() , dbData.getLn_add_time());
				lnDb.remove(notificationId);
				JPushInterface.clearNotificationById(mContext, (int)notificationId);
				return true;
			} else {
				return false;
			}
		} catch (Exception e) {
//			e.printStackTrace();
			Logger.e(TAG, "exception:" + e.getMessage());
			return false;
		}
	}
	public synchronized void addInternal(Context context, JPushLocalNotification notification){
		Logger.dd(TAG, "add LocalNotification");

		long curTS = System.currentTimeMillis();
		long delayMillis = notification.getBroadcastTime() - curTS;
		if(PushConfig.isStoped(context)) {	//pushStop 走alarm
			Logger.d(TAG, "push has stopped") ;
		}

		long notificationId = notification.getNotificationId();
		try {
			LocalNotificationDB lnDb = LocalNotificationDB.getInstance(context);
			LocalNotificationDBData dbData = lnDb.fetchData(notificationId, 0);
			if (dbData != null){
				lnDb.updateData(notificationId, 1, 0, 0, notification.toJSON(), notification.getBroadcastTime(), curTS);
			} else {
				lnDb.insertData(notificationId, 1, 0, 0, notification.toJSON(), notification.getBroadcastTime(), curTS);
			}
		} catch (Exception e) {
//			e.printStackTrace();
			Logger.e(TAG, "exception:" + e.getMessage());
		}

		if(delayMillis < FIVEMINS ){	//pushInit 且broad time < 5分钟  走handler
			scheduleReadiedLN(notification.getNotificationId() ,delayMillis , HANDLER_TYPE);
		}
		//大于5分钟 走RTC 直到broad time - 当前时间 < 5分钟再走handler
		 
	}
	
	public synchronized void initLocalNotifications(Context context){
		Logger.d(TAG, "init LocalNotification");
		LocalNotificationDB lnDb = LocalNotificationDB.getInstance(context);
		if (lnDb.open(false)){
			Cursor cursor = null;
			try {
				long curTime = System.currentTimeMillis() ;
				cursor = lnDb.getRtcDatas(curTime, FIVEMINS);
				if (cursor.moveToFirst()){
					do {
						LocalNotificationDBData dbData = LocalNotificationDB.initData(cursor);
						if (dbData != null){
							scheduleReadiedLN(dbData.getLn_id() , dbData.getLn_trigger_time() - curTime , HANDLER_TYPE);
						}
					} while (cursor.moveToNext()) ;
				}
			} catch (Exception e){
				Logger.e(TAG, "init LocalNotification cast expt:"+e);
			} finally {
				if (cursor != null){
					cursor.close();
				}
				lnDb.close(false);
			}
		} else {
			Logger.e(TAG, "init LocalNotification cast expt: db open failed");
		}
	}
	
	public void onHeartBeat(final Context context){
		Logger.d(TAG, "LocalNotification onHeartBeat");
		JCoreHelper.futureExecutor(context, TAG, new JRunnable("JPushLocationNotificationCenter#onHeartBeat") {

			@Override
			public void JRun() {
				triggerLNKillProcess(context) ;
				initLocalNotifications(context) ;
			}
		});
	}

	private synchronized void triggerLNKillProcess(Context context) {
		Logger.d(TAG, "triggerLNKillProcess") ;
		LocalNotificationDB lnDb = LocalNotificationDB.getInstance(context);
		if (lnDb.open(false)){
			Cursor cursor = null;
			try {
				long curTime = System.currentTimeMillis() ;
				cursor = lnDb.getOutDatas(1, curTime);
				if (cursor.moveToFirst()){
					do {
						LocalNotificationDBData dbData = LocalNotificationDB.initData(cursor);
						if (dbData != null){
							broadCastToPushReceiver(context, dbData.getLn_extra()) ;
							lnDb.updateData(dbData.getLn_id() , 0 , 0 , 0 , dbData.getLn_extra(), dbData.getLn_trigger_time() , dbData.getLn_add_time());
						}
					} while (cursor.moveToNext()) ;
				}
			} catch (Exception e){
				Logger.ww(TAG, "triggerLNKillProcess: " + e.getMessage()) ;
			} finally {
				if (cursor != null){
					cursor.close();
				}
				lnDb.close(false);
			}
		} else {
			Logger.e(TAG, "init LocalNotification cast expt: db open failed");
		}

	}
	
	private synchronized void scheduleReadiedLN(final long localId, long delayMillis , int type){
		Logger.d(TAG, "LocalNotification scheduleReadiedLN");
//		if(localId < 0 ) {
//			Logger.e(TAG, "notification is null") ;
//			return ;
//		}
		
		if(mHandler != null ){
			Runnable r = new Runnable() {
				@Override
				public void run() {
					try {
						LocalNotificationDB lnDb = LocalNotificationDB.getInstance(mContext);
						LocalNotificationDBData dbData = lnDb.fetchData(localId, 0);

						if (dbData != null){
							if (dbData.getLn_remove() == 1){
								Logger.d(TAG, "remove " ) ;
								lnDb.updateData(dbData.getLn_id() , 0 , 1 , 0 , dbData.getLn_extra(), dbData.getLn_trigger_time() , dbData.getLn_add_time()) ;
							} else if (dbData.getLn_count() > 1){
								Logger.d(TAG, "repeat add") ;
								lnDb.updateData(dbData.getLn_id(), dbData.getLn_count() - 1, 0 , 0 , dbData.getLn_extra(), dbData.getLn_trigger_time() , dbData.getLn_add_time()) ;
							} else if (dbData.getLn_count() == 1){
								Logger.d(TAG, "send broadcast") ;
								long curTime = System.currentTimeMillis() ;
								if(dbData.getLn_trigger_time() > curTime ) {
									Logger.d(TAG, "repeat add") ;
								} else {
									broadCastToPushReceiver(mContext, dbData.getLn_extra());
									lnDb.updateData(dbData.getLn_id(), 0 , 0 , 0 , dbData.getLn_extra(), dbData.getLn_trigger_time() , dbData.getLn_add_time()) ;
								}
							} else {
								Logger.d(TAG, "already triggered") ;
							}
						}
					} catch (Exception e) {
//						e.printStackTrace();
						Logger.e(TAG, "exception:" + e.getMessage()) ;
					}

				}
			};
			
			if(delayMillis <= 0){
				Logger.d(TAG, "post right now ") ;
				mHandler.post(r);
			}else{
				Logger.d(TAG, "post delayed : " + delayMillis) ;
				mHandler.postDelayed(r, delayMillis);
			}
		}
	}
	
	public void broadCastToPushReceiver(Context context, String message){
		Logger.d(TAG, "start LocalNotification broadCastToPushService");
		Bundle bundle = new Bundle();
		bundle.putString(JPushActionConstants.ACTION.KEY.LOCAL_NOTIFY_MESSAGE,message);
		JCoreHelper.runActionWithService(context, JPushGobal.SDK_TYPE, JPushActionConstants.ACTION.ACTION_SHOW_LOCAL_NOTIFICATION,bundle);
		Logger.d(TAG, "end LocalNotification broadCastToPushService");
	}

	
}
