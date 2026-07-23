package cn.jpush.android.cache;


public class Key<T> {
    public static final String JPUSH_PREF = "cn.jpush.config";
    private static final String OLD_SP_FILE = "cn.jpush.android.user.profile";


    String file;          //所在文件名
    String name;          //索引名称
    T value;                    //值, 不能为空

    boolean multiProcess;       //是否跨进程，true代表，如果第一次取不到，会reload再取一次
    boolean encrypt;            //是否加密保存，key使用appkey


    public Key<T> file(String file) {
        this.file = file;
        return this;
    }

    public Key<T> name(String name) {
        this.name = name;
        return this;
    }

    private Key<T> setMultiProcess() {
        multiProcess = true;
        return this;
    }

    private Key<T> setEncrypt(){
        encrypt = true;
        return this;
    }

    private Key(String file, String name, T value) {
        this.file = file;
        this.name = name;
        if (value == null) {
            throw new IllegalArgumentException("default value can not be null");
        }
        this.value = value;
    }

    public Key<T> set(T value) {
        this.value = value;
        return this;
    }

    public static Key<String> ThirdPush_ClearFlag() {
        return new Key<>(JPUSH_PREF, "third_push_clear_flag", "").setMultiProcess();
    }

    public static Key<String> FCM_ClearFlag() {
        return new Key<>(JPUSH_PREF, "fcm_clear_flag", "").setMultiProcess();
    }

    public static Key<String> ThirdPush_RegID(byte platform){
        return new Key<>(JPUSH_PREF, "pluginPlatformRegid_v2"+platform,"").setMultiProcess();
    }

    public static Key<Boolean> ThirdPush_RegUpload(byte platform){
        return new Key<>(JPUSH_PREF, "pluginPlatformRegidupload"+platform,false).setMultiProcess();
    }

    public static Key<Integer> PushVerCode(){
        return new Key<>(JPUSH_PREF, "versionCode", 0).setMultiProcess();
    }

    public static Key<Integer> BadgeCurNum(){
        return new Key<>(JPUSH_PREF, "badgeCurNum", 0).setMultiProcess();
    }

    public static Key<String> NotiSchedule(){
        return new Key<>(JPUSH_PREF, "NotiSchedule", "").setMultiProcess();
    }

    public static Key<String> NotiCancel(){
        return new Key<>(JPUSH_PREF, "NotiCancel", "").setMultiProcess();
    }

    public static Key<String> NotiShow(){
        return new Key<>(JPUSH_PREF, "NotiShow", "").setMultiProcess();
    }

    public static Key<Long> BlackPagesLastReqTime(){
        return new Key<>(JPUSH_PREF, "BLastReqTime", 0L).setMultiProcess();
    }

    public static Key<Long> BlackPagesInternalTime(){//默认6小时请求一次
        return new Key<>(JPUSH_PREF, "BInternalTime", 21600L).setMultiProcess();
    }

    public static Key<Boolean> UPSRegister(){
        return new Key<>(JPUSH_PREF, "upsRegister", true);
    }

    public static Key<Integer> IsNotificationEnabledLastTime(){
        return new Key<>(JPUSH_PREF, "isNotificationEnabledLastTime", -1).setMultiProcess();
    }

    public static Key<String> SvrAniConfigSign(){
        //服务端动画配置md5标识
        return new Key<>(JPUSH_PREF, "SvrAniConfigSign", "").setMultiProcess();
    }

    public static Key<String> LocalAniConfigSign(){
        //本地动画配置md5标识
        return new Key<>(JPUSH_PREF, "LocalAniConfigSign", "").setMultiProcess();
    }
    public static Key<Long> PushStatusSyncTime(){
        return new Key<>(JPUSH_PREF, "PushStatusSyncTime", 0L).setMultiProcess();
    }
    public static Key<Integer> LocalAniConfigVersion(){
        //本地已经下载的动画配置版本号
        return new Key<>(JPUSH_PREF, "LocalAniConfigVersion", 0).setMultiProcess();
    }

    public static Key<Long> LastAniConfigReqTime(){
        //上次动画配置更新时间
        return new Key<>(JPUSH_PREF, "LastAniConfigReqTime", 0L).setMultiProcess();
    }

    public static Key<String> LastAniConfigPath(){
        //上次动画配置的目录
        return new Key<>(JPUSH_PREF, "LastAniConfigPath", "").setMultiProcess();
    }

    public static Key<Long> LastReportApiStatisticTime(){
        return new Key<>(JPUSH_PREF,"LastReportApiStatisticTime",0L).setMultiProcess();
    }

    public static Key<Boolean> AllowRunningProcess(){
        return new Key<>(JPUSH_PREF,"AllowRunningProcess",false).setMultiProcess();
    }

    public static Key<Boolean> IgnoreLocalAllowRPConfig(){
        return new Key<>(JPUSH_PREF,"IgnoreLocalAllowRPConfig",false).setMultiProcess();
    }

    public static Key<Boolean> isEnableUA(){
        return new Key<>(JPUSH_PREF, "IsEnableUA", true).setMultiProcess();
    }

    public static Key<Integer> registerType(){
        return new Key<>(JPUSH_PREF, "r_type",0).setMultiProcess();
    }

    public static Key<String> JAppKey(String pre){
        return new Key<>(JPUSH_PREF, pre + "j_key", "").setEncrypt();
    }

    public static Key<String> MAppKey(String pre){
        return new Key<>(JPUSH_PREF, pre + "m_key", "").setEncrypt();
    }

    public static Key<String> MAppId(String pre){
        return new Key<>(JPUSH_PREF, pre + "m_id", "").setEncrypt();
    }

    public static Key<String> MAppSecret(String pre){
        return new Key<>(JPUSH_PREF, pre + "m_scrt", "").setEncrypt();
    }
}
