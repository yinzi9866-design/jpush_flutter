package cn.jpush.android.localnotify;


import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.util.FileUtils;
import cn.jpush.android.util.Utils;


public class LocalNotificationDB extends MultiDbHelper {

	private static final String TAG = "LocalNotificationDb";

	private final static String DATABASE_NAME = "jpush_local_notification.db";
	private final static int DATABASE_VERSION = 1;
	private final static String DATABASE_TABLE = "t_localnotification";

	private static final String KEY_ROWID = "_id";
	private static final String KEY_LN_ID = "ln_id" ;
	private static final String KEY_LN_COUNT = "ln_count" ;
	private static final String KEY_LN_REMOVE = "ln_remove" ;
	private static final String KEY_LN_TYPE = "ln_type" ;
	private static final String KEY_LN_EXTRA = "ln_extra" ;
	private static final String KEY_TRIGGER_TIME = "ln_trigger_time" ;
	private static final String KEY_LN_ADD_TIME = "ln_add_time" ;


	private static final String[] FIELDS = { KEY_ROWID, KEY_LN_ID, KEY_LN_COUNT, KEY_LN_REMOVE , KEY_LN_TYPE , KEY_LN_EXTRA , KEY_TRIGGER_TIME , KEY_LN_ADD_TIME };

	private final static String DATABASE_CREATE = "CREATE TABLE " + DATABASE_TABLE + " (" +
			KEY_ROWID  + " INTEGER PRIMARY KEY AUTOINCREMENT ," +
			KEY_LN_ID + " long not null," +
			KEY_LN_COUNT + " integer not null," +
			KEY_LN_REMOVE + " integer not null," +
			KEY_LN_TYPE + " integer not null," +
			KEY_LN_EXTRA + " text ," +
			KEY_TRIGGER_TIME + " long ," +
			KEY_LN_ADD_TIME + " long );" ;


	private LocalNotificationDB(Context context) {
		super(context, DATABASE_NAME, null, DATABASE_VERSION);
	}

	private static volatile LocalNotificationDB instance;
	private static final Object lock = new Object();

	public static LocalNotificationDB getInstance(Context context){
		if (instance == null){
			synchronized (lock){
				if (instance == null){
					instance = new LocalNotificationDB(context.getApplicationContext());
				}
			}
		}
		return instance;
	}

	@Override
	public void onCreate(SQLiteDatabase db) {
		try {
			db.execSQL(DATABASE_CREATE);
		} catch (Exception e) {
			Logger.v(TAG, "表已经存在");
		}
	}

	@Override
	public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
		db.execSQL("DROP TABLE IF EXISTS " + DATABASE_TABLE);
		onCreate(db);
	}


	public static LocalNotificationDBData initData(Cursor cursor) {
		if(null == cursor || cursor.getCount() == 0) {
			Logger.d(TAG, "cursor is null") ;
			return null;
		}
		try {
			LocalNotificationDBData dbData = new LocalNotificationDBData();
			dbData.setLn_id(cursor.getLong(1));
			dbData.setLn_count(cursor.getInt(2));
			dbData.setLn_remove(cursor.getInt(3));
			dbData.setLn_type(cursor.getInt(4));
			dbData.setLn_extra(FileUtils.change(cursor.getString(5)));
			dbData.setLn_trigger_time(cursor.getLong(6));
			dbData.setLn_add_time(cursor.getLong(7));
			Logger.i(TAG , dbData.toString()) ;
			return dbData;
		}catch (Exception e){
			e.getStackTrace();
			Logger.w(TAG, "initLocalNotificationDBData exception:" + e.getMessage());
			return null;
		}
	}


	public long insertData(long ln_id, int ln_count , int ln_remove , int ln_type , String ln_extra , long ln_trigger_time , long ln_add_time) {
		long ret = 0;

		if (open(true)){
			try {
				ContentValues content = new ContentValues();
				content.put(KEY_LN_ID, ln_id);
				content.put(KEY_LN_COUNT, ln_count);
				content.put(KEY_LN_REMOVE, ln_remove);
				content.put(KEY_LN_TYPE, ln_type);
				content.put(KEY_LN_EXTRA, FileUtils.change(ln_extra));
				content.put(KEY_TRIGGER_TIME, ln_trigger_time);
				content.put(KEY_LN_ADD_TIME, ln_add_time);
				ret = getWritableDatabase().insert(DATABASE_TABLE, null, content);
			} catch (Exception e){
//				e.printStackTrace();
			} finally {
				close(true);
			}
		}
		return ret;

	}

	public long updateData(long ln_id, int ln_count , int ln_remove , int ln_type , String ln_extra , long ln_trigger_time , long ln_add_time) {
		long ret = 0;

		if (open(true)){
			try {
				String where = KEY_LN_ID + "=" + ln_id;

				ContentValues content = new ContentValues();
				content.put(KEY_LN_ID, ln_id);
				content.put(KEY_LN_COUNT, ln_count);
				content.put(KEY_LN_REMOVE, ln_remove);
				content.put(KEY_LN_TYPE, ln_type);
				content.put(KEY_LN_EXTRA, FileUtils.change(ln_extra));
				content.put(KEY_TRIGGER_TIME, ln_trigger_time);
				content.put(KEY_LN_ADD_TIME, ln_add_time);
				ret = getWritableDatabase().update(DATABASE_TABLE, content, where, null);
			} catch (Exception e){
//				e.printStackTrace();
			} finally {
				close(true);
			}
		}
		return ret;
	}

	public Cursor getRtcDatas(long curTime, long rtcTime) {
		long time = curTime + rtcTime ;
		String where = KEY_LN_COUNT + ">0 and " + KEY_TRIGGER_TIME + "<" + time + " and " + KEY_TRIGGER_TIME + ">" + curTime ;
		try {
			return getReadableDatabase().query(true, DATABASE_TABLE, FIELDS,
					where, null, null, null, null, null);
		} catch (Exception e){
			Logger.w(TAG, "getRtcDatas exception:" + e.getMessage());
		}
		return null;
	}

	public Cursor getOutDatas(int ln_count , long ln_trigger_time) {
		String where = KEY_LN_COUNT + "=" + ln_count + " and " + KEY_TRIGGER_TIME + "<" + ln_trigger_time;
		try {
			return getReadableDatabase().query(true, DATABASE_TABLE, FIELDS,
					where, null, null, null, null, null);
		} catch (Exception e){
			Logger.w(TAG, "getOutDatas exception:" + e.getMessage());
		}
		return null;
	}

	public LocalNotificationDBData fetchData(long ln_id, int ln_type) throws Exception {  //抛出异常是为了区别【失败】和【查到没有】两种情况
		if (open(false)){
			Cursor cursor = null;
			try {
				String where = KEY_LN_ID + "=" + ln_id + " and " + KEY_LN_TYPE + "=" + ln_type ;
				cursor = getReadableDatabase().query(true, DATABASE_TABLE, FIELDS,
						where, null, null, null, null, null);
				if (cursor != null) {
					cursor.moveToFirst();
				}
				return initData(cursor);
			} finally {
				if (cursor != null){
					cursor.close();
				}
				close(false);
			}
		} else {
			throw new Exception("open database failed");
		}
	}

	public int remove(long ln_id){
		if (open(true)){
			try {
				String where = KEY_LN_ID + "=" + ln_id;
				return getWritableDatabase().delete(DATABASE_TABLE, where, null);
			} catch (Exception e){
//				e.printStackTrace();
			} finally {
				close(true);
			}
		}
		return 0;
	}


	public int[] removeAllLN() {
		String where = "1";
		int[] ret = null;
		boolean writableOpen = false;
		if (open(false)){
			Cursor cursor = null;
			try {
				String[] FIELDS = new String[]{KEY_LN_ID};
				cursor = getReadableDatabase().query(true, DATABASE_TABLE, FIELDS, where, null, null, null, null, null);
				if (cursor != null && cursor.getCount() > 0){
					ret = new int[cursor.getCount()];
					cursor.moveToFirst();
					int i = 0;
					do {
						ret[i] = cursor.getInt(0);
						i++;
					} while (cursor.moveToNext());
				}

				if (open(true)){
					writableOpen = true;
					String deleteSQL = "delete from " + DATABASE_TABLE;
					getWritableDatabase().execSQL(deleteSQL);
//					ContentValues content = new ContentValues();
//					content.put(KEY_LN_COUNT, 0);
//					content.put(KEY_LN_REMOVE, 1);
//					content.put(KEY_LN_TYPE, 0);
//					getWritableDatabase().update(DATABASE_TABLE, content, where , null);

				}
			} catch (Exception e){
//				e.printStackTrace();
			} finally {
				if (cursor != null){
					cursor.close();
				}
				close(false);
				if (writableOpen){
					close(true);
				}
			}
		}
		return ret;
	}
}