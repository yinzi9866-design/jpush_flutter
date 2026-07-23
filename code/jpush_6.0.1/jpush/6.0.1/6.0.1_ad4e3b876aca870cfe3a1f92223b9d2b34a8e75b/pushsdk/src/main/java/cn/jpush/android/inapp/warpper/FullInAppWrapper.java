package cn.jpush.android.inapp.warpper;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import org.json.JSONObject;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.helper.InAppConstants;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.message.PushEntity;

public class FullInAppWrapper extends NativeInAppWrapper {
    private ImageView mCloseView;
    private ImageView mImageView;
    private TextView mBtnCountDown;
    private View mCountDownParent;
    private static final String IMAGE = "image";
    private static final String BTN_COUNTDOWN = "btn_countdown";
    private static final String IMAGE_CLOSE = "image_close";
    private static final String COUNT_DOWN_PARENT = "countdown_container";

    public FullInAppWrapper(Context context, InAppLayoutConf config, PushEntity entity, int type) {
        super(context, config, entity, type);
    }

    @Override
    protected void initView() {
        mImageView = findViewByName(IMAGE);
        mBtnCountDown = findViewByName(BTN_COUNTDOWN);
        mCloseView = findViewByName(IMAGE_CLOSE);
        mCountDownParent = findViewByName(COUNT_DOWN_PARENT);
    }

    @Override
    protected String getLayoutName() {
        return LAYOUT_NAME_FULL;
    }

    @Override
    public void release() {

    }

    @Override
    public void bindDataToView() {
        try {
            JSONObject object = new JSONObject(mPushEntity.originalMessage);
            if (FULL_CLOSE == mType) {
                mCloseView.setVisibility(View.VISIBLE);
                mBtnCountDown.setVisibility(View.GONE);
                mCloseView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startClick(CLICK_CLOSE,null, InAppConstants.VIEW_IMAGE_CLOSE_CLICK);
                    }
                });
            } else {
                mCloseView.setVisibility(View.GONE);
                mBtnCountDown.setVisibility(View.VISIBLE);
                FrameLayout.LayoutParams countDownLayoutParams = (FrameLayout.LayoutParams) mCountDownParent.getLayoutParams();
                countDownLayoutParams.width=getWidth(140);
                mCountDownParent.setLayoutParams(countDownLayoutParams);
                JSONObject full = object.getJSONObject(InAppConstants.FULL);
                updateTextView(mBtnCountDown, full, InAppConstants.VIEW_COUNT_DOWN_CLICK);
                mBtnCountDown.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startClick(CLICK_CLOSE, null, InAppConstants.VIEW_COUNT_DOWN_CLICK);
                    }
                });
            }
            String imageUrl = object.getString(InAppConstants.IMAGE);
            JSONObject jsonObject = object.optJSONObject(InAppConstants.CLICK);
            DisplayMetrics displayMetrics = mContext.getResources().getDisplayMetrics();
            updateImage(mImageView, imageUrl, jsonObject,InAppConstants.VIEW_AD_CLICK,displayMetrics.widthPixels,displayMetrics.heightPixels);

        } catch (Throwable throwable) {
            Logger.d(TAG, "full bindDataToView throwable=" + throwable);
        }
    }

    @Override
    public void updateCountDownTime() {
        updateCountDownText(mBtnCountDown);
    }
}
