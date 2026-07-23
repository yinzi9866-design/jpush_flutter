package cn.jpush.android.thirdpush;

import android.content.Context;

public interface PluginConfigListener {

    void onSuccess(Context context, String configDATA);
    void onFailed();
}
