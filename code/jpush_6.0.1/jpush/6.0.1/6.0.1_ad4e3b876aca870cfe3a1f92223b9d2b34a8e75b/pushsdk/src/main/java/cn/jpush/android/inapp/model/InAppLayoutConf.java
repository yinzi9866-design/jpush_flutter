package cn.jpush.android.inapp.model;


public class InAppLayoutConf {

    private float maxImageHeightWeight;
    private float maxImageWidthWeight;
    private int maxDialogHeightPx;
    private int maxDialogWidthPx;
    private int windowFlag;
    private int viewWindowGravity;
    private int windowWidth;
    private int windowHeight;
    private boolean backgroundEnabled;
    private boolean animate;
    private boolean autoDismiss;

    private float showThresholdTime;//需要展示时间 0如果展示时长为0，则不自动消失
    private float toShowThresholdTime; //出现动画时长
    private float toDismissThresholdTime; //动画消息时长

    private boolean isSwipeDismiss;

    public float maxImageHeightWeight() {
        return this.maxImageHeightWeight;
    }

    public float maxImageWidthWeight() {
        return this.maxImageWidthWeight;
    }

    public int maxDialogHeightPx() {
        return this.maxDialogHeightPx;
    }

    public int maxDialogWidthPx() {
        return this.maxDialogWidthPx;
    }

    public int windowFlag() {
        return this.windowFlag;
    }

    public int viewWindowGravity() {
        return this.viewWindowGravity;
    }

    public int windowWidth() {
        return this.windowWidth;
    }

    public int windowHeight() {
        return this.windowHeight;
    }

    public boolean backgroundEnabled() {
        return this.backgroundEnabled;
    }

    public boolean isAnimateShow() {
        return this.animate;
    }

    public boolean isAutoDismiss() {
        return this.autoDismiss;
    }

    public boolean isSwipeDismiss() {
        return this.isSwipeDismiss;
    }

    public int getMaxImageHeight() {
        return (int) (maxImageHeightWeight() * maxDialogHeightPx());
    }

    public int getMaxImageWidth() {
        return (int) (maxImageWidthWeight() * maxDialogWidthPx());
    }

    public float getShowThresholdTime() {
        return showThresholdTime;
    }

    public float getToShowThresholdTime() {
        return toShowThresholdTime;
    }

    public float getToDismissThresholdTime() {
        return toDismissThresholdTime;
    }

    public boolean isBackgroundEnabled() {
        return backgroundEnabled;
    }

    public InAppLayoutConf setMaxImageHeightWeight(Float value) {
        this.maxImageHeightWeight = value;
        return this;
    }

    public InAppLayoutConf setMaxImageWidthWeight(Float value) {
        this.maxImageWidthWeight = value;
        return this;
    }

    public InAppLayoutConf setBackgroundEnabled(boolean value) {
        this.backgroundEnabled = value;
        return this;
    }

    public InAppLayoutConf setMaxDialogHeightPx(Integer value) {
        this.maxDialogHeightPx = value;
        return this;
    }

    public InAppLayoutConf setMaxDialogWidthPx(Integer value) {
        this.maxDialogWidthPx = value;
        return this;
    }

    public InAppLayoutConf setViewWindowGravity(Integer value) {
        this.viewWindowGravity = value;
        return this;
    }

    public InAppLayoutConf setWindowFlag(Integer windowFlag) {
        this.windowFlag = windowFlag;
        return this;
    }

    public InAppLayoutConf setWindowWidth(Integer value) {
        this.windowWidth = value;
        return this;
    }

    public InAppLayoutConf setWindowHeight(Integer value) {
        this.windowHeight = value;
        return this;
    }

    public InAppLayoutConf setAnimate(Boolean value) {
        this.animate = value;
        return this;
    }

    public InAppLayoutConf setAutoDismiss(Boolean value) {
        this.autoDismiss = value;
        return this;
    }

    public InAppLayoutConf setShowThresholdTime(float value) {
        this.showThresholdTime = value;
        return this;
    }

    public InAppLayoutConf setToShowThresholdTime(float value) {
        this.toShowThresholdTime = value;
        return this;
    }

    public InAppLayoutConf setToDismissThresholdTime(float value) {
        this.toDismissThresholdTime = value;
        return this;
    }

    public InAppLayoutConf setSwipeDismiss(boolean dismiss) {
        this.isSwipeDismiss = dismiss;
        return this;
    }
}
