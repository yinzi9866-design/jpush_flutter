package cn.jpush.android.data;

public class JPushConfigEx extends JPushConfig{

    private String hwAppId;
    private String honorAppId;
    private String vivoAppKey;
    private String vivoAppId;

    public JPushConfigEx(){ }

    public JPushConfigEx(JPushConfig config){
        this.setjAppKey(config.getjAppKey());
        this.setMzAppId(config.getMzAppId());
        this.setMzAppKey(config.getMzAppKey());
        this.setOppoAppId(config.getOppoAppId());
        this.setOppoAppKey(config.getOppoAppKey());
        this.setOppoAppSecret(config.getOppoAppSecret());
        this.setXmAppId(config.getXmAppId());
        this.setXmAppKey(config.getXmAppKey());
    }

    public String getHwAppId() {
        return hwAppId;
    }

    public void setHwAppId(String hwAppId) {
        this.hwAppId = hwAppId;
    }

    public String getHonorAppId() {
        return honorAppId;
    }

    public void setHonorAppId(String honorAppId) {
        this.honorAppId = honorAppId;
    }

    public String getVivoAppKey() {
        return vivoAppKey;
    }

    public void setVivoAppKey(String vivoAppKey) {
        this.vivoAppKey = vivoAppKey;
    }

    public String getVivoAppId() {
        return vivoAppId;
    }

    public void setVivoAppId(String vivoAppId) {
        this.vivoAppId = vivoAppId;
    }
}
