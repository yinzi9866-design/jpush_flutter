package cn.jpush.android.net;

import android.text.TextUtils;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.SSLSession;

import cn.jpush.android.helper.Logger;


/**
 * Created by cloud on 17/12/5.
 */

public class DefaultHostVerifier implements HostnameVerifier {
    private static final String TAG = "DefaultHostVerifier";
    public String checkHost = null;

    public DefaultHostVerifier(String host){
        checkHost = host;
    }

    @Override
    public boolean verify(String s, SSLSession sslSession) {
        Logger.d(TAG,"host:"+s + ",checkHost:"+checkHost);
        if(TextUtils.isEmpty(s)){
            return  false;
        }
        return TextUtils.equals(checkHost,s);
    }
}
