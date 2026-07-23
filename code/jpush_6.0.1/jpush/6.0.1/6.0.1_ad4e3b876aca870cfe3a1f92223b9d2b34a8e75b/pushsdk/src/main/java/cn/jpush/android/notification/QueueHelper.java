package cn.jpush.android.notification;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Created by wangmeng on 16/4/20.
 */
public class QueueHelper {

    private static final String TAG = "NotificationQueueHelper";

    private static Queue<Integer> mIdQueue = new ConcurrentLinkedQueue<Integer>();

    public static int queuePoll () {
        if (mIdQueue.size() > 0) {
            int nid = mIdQueue.poll();
            return nid;
        }
        return 0;
    }

    public static boolean queueOffer(int notifiId) {
        return mIdQueue.offer(notifiId);
    }

    public static boolean queueContains(int notifiId) {
        return mIdQueue.contains(notifiId);
    }

    public static int queueSize() {
        return mIdQueue.size();
    }
}




