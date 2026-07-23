package cn.jpush.android.inapp.warpper;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import cn.jpush.android.analytics.JAnalytics;
import cn.jpush.android.briage.JPushActionConstants;
import cn.jpush.android.helper.JPushReportHelper;
import cn.jpush.android.helper.Logger;
import cn.jpush.android.helper.ReportStateCode;
import cn.jpush.android.inapp.InAppManager;
import cn.jpush.android.inapp.helper.InAppConstants;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.notification.NotificationHelper;
import cn.jpush.android.util.ImageUtils;
import cn.jpush.android.util.JumpManager;
import cn.jpush.android.util.Utils;

/**
 * Android 原生代码构建UI 基础类
 */
public abstract class NativeInAppWrapper extends BaseInAppWrapper {
    //    1-url,2-deeplink,3-close
    protected static final int CLICK_URL = 1;
    protected static final int CLICK_DEEP_LINK = 2;
    protected static final int CLICK_CLOSE = 3;
    //布局文件名
    protected static final String LAYOUT_NAME_FULL = "jpush_full";
    protected static final String LAYOUT_NAME_BANNER = "jpush_banner";
    protected static final String LAYOUT_NAME_INTERSTITIAL = "jpush_interstitial";
    protected View mView;

    public NativeInAppWrapper(Context context, InAppLayoutConf mInAppLayoutConf, PushEntity entity, int type) {
        super(context, mInAppLayoutConf, entity, type);
    }

    @Override
    public View getDialogView() {
        return mView;
    }

    public View inflateLayout(String layoutName) {
        int layoutId = mContext.getResources().getIdentifier(layoutName, "layout", mContext.getPackageName());
        if (layoutId <= 0) {
            throw new IllegalArgumentException("\""+layoutName+".xml\" not found,please check res-layout file!!");
        }
        View view = LayoutInflater.from(mContext).inflate(layoutId, null);
        if (view==null) {
            throw new IllegalArgumentException("\""+layoutName+".xml\" not found,please check res-layout file!!");
        }
        return view;
    }

    public final <T extends View> T findViewByName(String id)  {
        int viewId = mContext.getResources().getIdentifier(id, "id", mContext.getPackageName());
        if (viewId <= 0) {
            throw new IllegalArgumentException("view id=\""+id+"\" not found, check layout.xml or not confused keep it");
        }
        T view = mView.findViewById(viewId);
        if (view ==null) {
            throw new IllegalArgumentException("view id=\""+id+"\" not found, check layout.xml or not confused keep it");
        }
        return view;
    }

    @Override
    public boolean inflate() {
        try {
            mView = inflateLayout(getLayoutName());
        } catch (Throwable throwable) {
            Logger.ke(TAG, "inflateLayout throwable " + throwable.getMessage());
            report(ReportStateCode.REPORT_CODE__LAYOUT_XML_NOT_EXIST);
            return false;
        }
        try {
            initView();
        } catch (Throwable throwable) {
            Logger.ke(TAG, "findViewByName throwable =" + throwable.getMessage());
            report(ReportStateCode.REPORT_CODE_VIEW_ID_NOT_FOUND);
            return false;
        }
        return true;
    }

    protected abstract void initView();

    protected abstract String getLayoutName();

    @Override
    public void updateCountDownTime() {

    }

    protected void updateCountDownText(TextView textView) {
        String text = textView.getText().toString();
        int number = Utils.getNumber(text);
        if (number > 1) {
            textView.setText(text.replace("" + number, "" + (number - 1)));
        } else {
            mCallback.onDismiss(mContext, mView, mPushEntity);
        }
    }

    protected void updateTextView(TextView textView, JSONObject json, final int whichViewClick) {
        try {
            String text = json.optString(InAppConstants.TEXT);
            if (json.has(InAppConstants.DURATION)) {
                int duration = json.optInt(InAppConstants.DURATION) / 1000;
                textView.setText(duration + "s" + text);
            } else {
                textView.setText(text);
            }
            if (json.has(InAppConstants.STYLE)) {
                JSONArray style = json.optJSONArray(InAppConstants.STYLE);
                if (style!=null && style.length() == 4) {
                    //0-不加粗，1-加粗
                    if (style.optInt(0) == 1) {
                        textView.setTypeface(Typeface.DEFAULT_BOLD);
                    }
                    //设置字体大小
                    int px = style.optInt(1);
                    if (px > 0) {
                        textView.setTextSize(px);
                    }
                    //设置文字对齐方式
                    int align = style.optInt(2);
                    if (align > 0) {
                        textView.setGravity(getGravity(align));
                    }
                    //设置文字颜色
                    String textColor = style.optString(3);
                    if (!TextUtils.isEmpty(textColor) && textColor.startsWith("#")) {
                        textView.setTextColor(Color.parseColor(textColor));
                    }
                }
            }

            //设置点击事件
            if (json.has(InAppConstants.CLICK)) {
                final JSONObject click = json.optJSONObject(InAppConstants.CLICK);
                if (click != null){
                    final int clickType = click.optInt(InAppConstants.TYPE);
                    final String action = click.optString(InAppConstants.ACTION);
                    textView.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            startClick(clickType, action, whichViewClick);
                        }
                    });
                }
            }
            //设置背景色
            if (json.has(InAppConstants.BG_COLOR)) {
                String bgColor = json.optString(InAppConstants.BG_COLOR);
                if (!TextUtils.isEmpty(bgColor) && bgColor.startsWith("#")) {
                    GradientDrawable gradientDrawable = (GradientDrawable) textView.getBackground();
                    gradientDrawable.setColor(Color.parseColor(bgColor));
                }
            }

        } catch (Throwable throwable) {
            Logger.d(TAG, "native updateTextView throwable=" + throwable);

        }
    }

    protected void startClick(int clickType, String action, int whichViewClick) {
        switch (clickType) {
            case CLICK_DEEP_LINK:
            case CLICK_URL:
                JAnalytics.sendClickNotificationMessage(mContext,mPushEntity);
                boolean result = JumpManager.getInstance().jumpDeepLink(mContext, -1, action, null, null);
                reportJumpResultCode(clickType, result);
                break;
            case CLICK_CLOSE:
                break;
        }
        NotificationHelper.sendToUserReceiver(mContext, JPushActionConstants.NotifyInApp.Action.ACTION_IN_APP_MSG_CLICK, mPushEntity, null,action);

        if (null != mCallback) {
            mCallback.onDismiss(mContext, getDialogView(), mPushEntity);
        }
        reportClickCode(whichViewClick);
    }

    private void reportJumpResultCode(int clickType, boolean result) {
        long code = -1;
        switch (clickType) {
            case CLICK_DEEP_LINK:
                if (result) {
                    code = ReportStateCode.REPORT_CODE_JUMP_SUCCESS;
                } else {
                    code = ReportStateCode.REPORT_CODE_JUMP_FAILED;
                }
                break;
            case CLICK_URL:
                if (result) {
                    code = ReportStateCode.REPORT_CODE_URL_JUMP_SUCCESS;
                } else {
                    code = ReportStateCode.REPORT_CODE_URL_JUMP_FAILED;
                }
                break;
        }
        report(code);
    }

    private void reportClickCode(int whichViewClick) {
        long code = -1;
        switch (whichViewClick) {
            case InAppConstants.VIEW_AD_CLICK:
                code = ReportStateCode.REPORT_CODE_CLICK;
                break;
            case InAppConstants.VIEW_IMAGE_CLOSE_CLICK:
                code = ReportStateCode.REPORT_CODE_CLICK_CLOSE_BTN;
                break;
            case InAppConstants.VIEW_COUNT_DOWN_CLICK:
                code = ReportStateCode.REPORT_CODE_CLICK_COUNT_DOWN_BTN;
                break;
            case InAppConstants.VIEW_SECOND_BTN_CLICK:
                code = ReportStateCode.REPORT_CODE_CLICK_SECOND_BTN;
                break;
            case InAppConstants.VIEW_MAIN_BTN_CLICK:
                code = ReportStateCode.REPORT_CODE_CLICK_MAIN_BTN;
                break;
        }
        report(code);
    }

    private void report(long code) {
        Logger.d(TAG, "report code=" + code);
        if (code > 0) {
            JPushReportHelper.reportMsgResult(mContext, mPushEntity.messageId, code, JPushActionConstants.BUSINESS.INAPP);
        }
    }

    //"1"-居中对齐，"2"-左对齐，"3"-右对齐，没有值则默认-1
    private int getGravity(int align) {
        switch (align) {
            case 1:
                return Gravity.CENTER;
            case 2:
                return Gravity.LEFT;
            case 3:
                return Gravity.RIGHT;
        }
        return Gravity.CENTER;
    }

    protected void updateImage(ImageView imageView, String url, JSONObject click, final int whichViewClick,int maxWidth,int maxHeight) {
        try {
            if (!TextUtils.isEmpty(url)) {
                imageView.setImageBitmap(ImageUtils.getBitmap(url,maxWidth,maxHeight));
            }
            if (click != null) {
                final int clickType = click.optInt(InAppConstants.TYPE);
                final String action = click.optString(InAppConstants.ACTION);
                imageView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startClick(clickType, action, whichViewClick);
                    }
                });
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "native updateImage throwable=" + throwable);

        }

    }

}
