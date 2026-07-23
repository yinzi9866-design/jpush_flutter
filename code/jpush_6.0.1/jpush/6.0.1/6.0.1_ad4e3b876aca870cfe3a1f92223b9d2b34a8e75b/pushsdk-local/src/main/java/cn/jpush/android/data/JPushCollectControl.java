package cn.jpush.android.data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;


public class JPushCollectControl implements Serializable {
    private static final long serialVersionUID = -3135447319267654288L;
    private ArrayList<Integer> mEnableDatas = new ArrayList<>();
    private ArrayList<Integer> mDisableDatas = new ArrayList<>();
    private static final int GPS = 1000;//经纬度信息
    private static final int APP_LISTS = GPS+1;//应用列表
//    private static final int APP_ACTIVE = GPS+2;//应用活跃
    private static final int IMEI = GPS+3;//IMEI
//    private static final int MEID = GPS+4;//MEID
    private static final int MAC = GPS+5;//MAC
    private static final int SSID = GPS+6;//SSID
    private static final int BSSID = GPS+7;//BSSID
    private static final int CELL = GPS+8;//基站信息
//    private static final int LANGUAGE = GPS+9;//设备系统语言
    public static final int IMSI = GPS+10;//IMSI
//    public static final int UAID = GPS+11;//UAID
    public static final int WIFI = GPS + 12; //WIFI
    public static final int APP_RUNNING = GPS + 13;//APP_RUNNING
    public JPushCollectControl(Builder builder) {
        if (null != builder.mDisableDatas) {
            if (!builder.mDisableDatas.isEmpty()) {
                mDisableDatas.addAll(builder.mDisableDatas);
            }
        }

        if (null != builder.mEnableDatas) {
            if (!builder.mEnableDatas.isEmpty()) {
                mEnableDatas.addAll(builder.mEnableDatas);
            }
        }
    }

    public ArrayList<Integer> getEnableDatas(){
        return mEnableDatas;
    }
    public ArrayList<Integer> getDisableDatas(){
        return mDisableDatas;
    }


    public static class Builder {
        private Set<Integer> mEnableDatas = new HashSet<>();
        private Set<Integer> mDisableDatas = new HashSet<>();
        private void enable(int i) {
            mDisableDatas.remove(i);
            mEnableDatas.add(i);
        }
        private void disable(int i) {
            mEnableDatas.remove(i);
            mDisableDatas.add(i);
        }
        private void set(boolean enable, int i) {
            if (enable) {
                enable(i);
            } else {
                disable(i);
            }
        }
//        public Builder appActive(boolean enable) {
//            int i =  APP_ACTIVE;
//            set(enable, i);
//            return this;
//        }
//        public Builder gps(boolean enable) {
//            int i =  GPS;
//            set(enable, i);
//            return this;
//        }
//        public Builder appList(boolean enable) {
//            int i =  APP_LISTS;
//            set(enable, i);
//            //应用列表： applist + apprunning
//            set(enable, APP_RUNNING);
//            return this;
//        }
        public Builder imei(boolean enable) {
            int i =  IMEI;
            set(enable, i);
            return this;
        }
//        public Builder meid(boolean enable) {
//            int i =  MEID;
//            set(enable, i);
//            return this;
//        }
        public Builder mac(boolean enable) {
            int i =  MAC;
            set(enable, i);
            return this;
        }
        public Builder ssid(boolean enable) {
            int i =  SSID;
            set(enable, i);
            if(!enable){
                //wifi列表中也会采集SSID，关闭SSID则需要同步关闭WIFI列表采集
                wifi(false);
            }
            return this;
        }
        public Builder bssid(boolean enable) {
            int i =  BSSID;
            set(enable, i);
            if(!enable){
                //wifi列表中也会采集BSSID，关闭BSSID则需要同步关闭WIFI列表采集
                wifi(false);
            }
            return this;
        }
        public Builder cell(boolean enable) {
            int i =  CELL;
            set(enable, i);
            return this;
        }
//        public Builder language(boolean enable) {
//            int i =  LANGUAGE;
//            set(enable, i);
//            return this;
//        }
        public Builder imsi(boolean enable) {
            int i =  IMSI;
            set(enable, i);
            return this;
        }
//        public Builder uaid(boolean enable) {
//            int i =  UAID;
//            set(enable, i);
//            return this;
//        }

        public Builder wifi(boolean enable){
            int i = WIFI;
            set(enable, i);
            return this;
        }

        public JPushCollectControl build() {
            return new JPushCollectControl(this);
        }
    }
}
