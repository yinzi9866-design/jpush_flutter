package cn.jpush.android.localnotify;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteException;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Build;


/**
 * 读共用同一个db连接，写共用另一个db连接
 * 使读写相互独立，优化效率，避免多线程下有冲突操作
 * 内置db连接的打开计数，仅在所有打开的地方都关闭了，才会真正关闭连接。避免关闭时另一个线程正在操作。
 *
 * 使用方式是继承此类，并且一个db文件对应一个单例类
 * 在数据操作时，成对的使用open和close方法。
 * Created by efan on 2017/4/1.
 */

public abstract class MultiDbHelper extends SQLiteOpenHelper {


    private volatile int openReadCount = 0;
    private volatile int openWriteCount = 0;

    private volatile SQLiteDatabase readDb;
    private volatile SQLiteDatabase writeDb;

    private final Object writeLock = new Object();
    private final Object readLock = new Object();

    private final Context mContext;
    private final String mName;
    private final int mNewVersion;
    private final SQLiteDatabase.CursorFactory mFactory;


    public MultiDbHelper(Context context, String name, SQLiteDatabase.CursorFactory factory, int version) {
        super(context, name, factory, version);
        mContext = context;
        mName = name;
        mNewVersion = version;
        mFactory = factory;
    }

    public boolean open(boolean writable){
        try {
            if (writable){
                synchronized (writeLock){
                    getWritableDatabase();
                    openWriteCount++;
                }
                return true;
            } else {
                synchronized (readLock){
                    getReadableDatabase();
                    openReadCount++;
                }
                return true;
            }
        } catch (Exception e){
            return false;
        }
    }



    @Override
    public SQLiteDatabase getReadableDatabase() {
        if (readDb == null || !readDb.isOpen()){
            synchronized (readLock){
                if  (readDb == null || !readDb.isOpen()){
                    try {
                        getWritableDatabase();   //调用读写db是为了执行数据库升级方法
                    } catch (SQLiteException ignore) {}

                    String path = mContext.getDatabasePath(mName).getPath();
                    readDb = SQLiteDatabase.openDatabase(path, mFactory, SQLiteDatabase.OPEN_READONLY);
                    if (readDb.getVersion() != mNewVersion) {
                        throw new SQLiteException("Can't upgrade read-only database from version " +
                                readDb.getVersion() + " to " + mNewVersion + ": " + path);
                    }
                    openReadCount = 0;
                    onOpen(readDb);
                }
            }
        }
        return readDb;
    }

    @Override
    public SQLiteDatabase getWritableDatabase() {
        if (writeDb == null || !writeDb.isOpen()){
            synchronized (writeLock){
                if  (writeDb == null || !writeDb.isOpen()){
                    openWriteCount = 0;
                    writeDb = super.getWritableDatabase();
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.HONEYCOMB) {
                        writeDb.enableWriteAheadLogging();  //开启这个选项可以极大提升效率，同时避免读写冲突
                    }
                }
            }
        }
        return writeDb;
    }

    @Override
    @Deprecated
    /*
     * 由于这个类内置读、写两个db链接，所以不用原有的close方法以避免在不应该的时候关闭链接。
     */
    public void close(){
    }

    public void close(boolean writable) {
        if (writable) {
            synchronized (writeLock) {
                //数据库为空或者已关闭，则直接进入关闭流程；否则则根据计数是否到0来决定是否要关闭
                boolean needClose =  (writeDb == null) || (!writeDb.isOpen()) || (--openWriteCount <= 0);
                if (needClose) {
                    openWriteCount = 0;
                    if (writeDb != null) {
                        writeDb.close();
                    }
                    writeDb = null;
                }
            }
        } else {
            synchronized (readLock) {
                boolean needClose =  (readDb == null) || (!readDb.isOpen()) || ( --openReadCount <= 0);
                if (needClose) {
                    openReadCount = 0;
                    if (readDb != null) {
                        readDb.close();
                    }
                    readDb = null;
                }
            }
        }
    }
}
