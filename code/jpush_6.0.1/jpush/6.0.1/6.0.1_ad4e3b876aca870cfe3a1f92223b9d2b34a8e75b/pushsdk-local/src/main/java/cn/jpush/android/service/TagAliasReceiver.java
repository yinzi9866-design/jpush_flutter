package cn.jpush.android.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.local.ActionHelper;
import cn.jpush.android.tagalias.TagAliasOperator;


/**
 * Created by wangkw on 2017/2/23.
 */

public class TagAliasReceiver extends BroadcastReceiver {
    private static final String TAG = "TagAliasReceiver";

    public static final String ACTION_TAG_ALIAS_TIMEOUT = "cn.jpush.android.intent.TAG_ALIAS_TIMEOUT";

    public static final String ACTION_TAG_ALIAS_CALLBACK = "cn.jpush.android.intent.TAG_ALIAS_CALLBACK";

    public static final String KEY_TAGALIASOPERATOR_SEQID = "tagalias_seqid";

    public static final String KEY_TAGALIASOPERATOR_CALLBACKCODE = "tagalias_errorcode";

    /**
     * 处理TagAliasOperator的回调
     * 一般在广播的onReceive方法中执行，不能做耗时操作
     */
    public void onReceive(Context context, Intent intent) {
        if (intent == null) {
            Logger.ww(TAG, "TagAliasOperator onReceive intent is null");
            return;
        }
        long rid = intent.getLongExtra(KEY_TAGALIASOPERATOR_SEQID, -1);
        int errorCode = intent.getIntExtra(KEY_TAGALIASOPERATOR_CALLBACKCODE, 0);
        if (rid == -1) {
            Logger.w(TAG, "TagAliasOperator onReceive rid is invalide");
            return;
        }
        ActionHelper.getInstance().onTagAliasResponse(context,rid,errorCode,intent);
    }

}
