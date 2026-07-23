package cn.jpush.android.inapp.warpper;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.text.method.ScrollingMovementMethod;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RelativeLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.helper.InAppConstants;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.ui.RoundedImageView;
import cn.jpush.android.util.Utils;

public class InterstitialInAppWrapper extends NativeInAppWrapper {
    private static final int BOTTOM_CENTER = 1;
    private static final int TOP_RIGHT = 2;
    private TextView mTitle;
    private TextView mContent;
    private TextView mBtnSecond;
    private TextView mBtnMain;
    private ImageView mCloseTopView;
    private ImageView mCloseBottomView;
    private View mContentView;
    private View mMargeView;
    private View mBgView;
    private View mBtnParentView;
    private FrameLayout mFrameView;
    private RoundedImageView mImageView;
    private RoundedImageView mImageOnly;
    private static final String IMAGE = "image";
    private static final String IMG_BOTTOM_CLOSE = "img_bottom_close";
    private static final String IMG_TOP_CLOSE = "img_top_close";
    private static final String IMAGE_ONLY = "image_only";
    private static final String BTN_TWO = "btn_two";
    private static final String BTN_ONE = "btn_one";
    private static final String TEXT_CONTENT = "text_content";
    private static final String TEXT_TITLE = "text_title";
    private static final String CONTENT_VIEW = "content_view";
    private static final String FRAME = "frame";
    private static final String MARGEVIEW = "margeview";
    private static final String BG_VIEW = "bg_view";
    private static final String BTN_PARENT_VIEW = "btn_parent_view";

    public InterstitialInAppWrapper(Context context, InAppLayoutConf config, PushEntity entity, int type) {
        super(context, config, entity, type);
    }

    @Override
    protected void initView() {
        mImageView = findViewByName(IMAGE);
        mCloseBottomView = findViewByName(IMG_BOTTOM_CLOSE);
        mCloseTopView = findViewByName(IMG_TOP_CLOSE);
        mImageOnly = findViewByName(IMAGE_ONLY);
        mBtnMain = findViewByName(BTN_TWO);
        mBtnSecond = findViewByName(BTN_ONE);
        mContent = findViewByName(TEXT_CONTENT);
        mTitle = findViewByName(TEXT_TITLE);
        mContentView = findViewByName(CONTENT_VIEW);
        mFrameView = findViewByName(FRAME);
        mMargeView = findViewByName(MARGEVIEW);
        mBgView = findViewByName(BG_VIEW);
        mBtnParentView = findViewByName(BTN_PARENT_VIEW);
        mContent.setMovementMethod(ScrollingMovementMethod.getInstance());
        mContent.setMaxHeight(getHeight(150));
    }

    @Override
    protected String getLayoutName() {
        return LAYOUT_NAME_INTERSTITIAL;
    }

    @Override
    public void release() {
       if(mView!=null){
           mView = null;
       }
    }

    @Override
    public void bindDataToView() {
        try {
            JSONObject json = new JSONObject(mPushEntity.originalMessage);
            int margeWidth = getWidth(30);
            RelativeLayout.LayoutParams frame = (RelativeLayout.LayoutParams) mFrameView.getLayoutParams();
            frame.leftMargin = margeWidth;
            frame.rightMargin = margeWidth;
            mFrameView.setLayoutParams(frame);
            RelativeLayout.LayoutParams close = (RelativeLayout.LayoutParams) mCloseTopView.getLayoutParams();
            close.rightMargin = margeWidth;
            mCloseTopView.setLayoutParams(close);
            if (BaseInAppWrapper.INTERSTITIAL_IMAGE_ONLY == mType) {
                mImageOnly.setVisibility(View.VISIBLE);
                FrameLayout.LayoutParams imageOnlyParams = (FrameLayout.LayoutParams) mImageOnly.getLayoutParams();
                imageOnlyParams.width = getWidth(315);
                imageOnlyParams.height = getHeight(292);
                mImageOnly.setLayoutParams(imageOnlyParams);
                int radius=45;
                mImageView.setRadius(radius,radius,radius,radius);
                mContentView.setVisibility(View.GONE);
                if (json.has(InAppConstants.IMAGE)) {
                    String imageUrl = json.getString(InAppConstants.IMAGE);
                    JSONObject jsonObject = json.optJSONObject(InAppConstants.CLICK);
                    updateImage(mImageOnly, imageUrl, jsonObject, InAppConstants.VIEW_AD_CLICK, getWidth(315), getHeight(292));
                }
            } else {
                mImageOnly.setVisibility(View.GONE);
                mContentView.setVisibility(View.VISIBLE);
                LinearLayout.LayoutParams margeView = (LinearLayout.LayoutParams) mMargeView.getLayoutParams();
                margeView.leftMargin = getWidth(22);
                margeView.rightMargin = getWidth(21);
                mMargeView.setLayoutParams(margeView);
                if (json.has(InAppConstants.IMAGE)) {
                    String imageUrl = json.optString(InAppConstants.IMAGE);
                    if (!TextUtils.isEmpty(imageUrl)) {
                        mImageView.setVisibility(View.VISIBLE);
                        JSONObject jsonObject = json.optJSONObject(InAppConstants.CLICK);
                        updateImage(mImageView, imageUrl, jsonObject, InAppConstants.VIEW_AD_CLICK,getWidth(22),getWidth(22));
                        LinearLayout.LayoutParams layoutParams = (LinearLayout.LayoutParams) mImageView.getLayoutParams();
                        layoutParams.height = getHeight(142);
                        layoutParams.width = getWidth(315);
                        mImageView.setLayoutParams(layoutParams);
                        int radius=45;
                        mImageView.setRadius(radius,radius,0,0);
                    } else {
                        updateView();
                    }
                } else {
                    updateView();
                }
            }

            JSONObject originData = json.getJSONObject(InAppConstants.INTERSTITIAL);
            if (originData.has(InAppConstants.TITLE)) {
                JSONObject titleJson = originData.optJSONObject(InAppConstants.TITLE);
                if (titleJson == null) {
                    return;
                }
                mTitle.setVisibility(View.VISIBLE);
                updateTextView(mTitle, titleJson, -1);
            } else {
                mTitle.setVisibility(View.GONE);
            }

            if (originData.has(InAppConstants.CONTENT)) {
                JSONObject contentJson = originData.optJSONObject(InAppConstants.CONTENT);
                if (contentJson == null) {
                    return;
                }
                mContent.setVisibility(View.VISIBLE);
                updateTextView(mContent, contentJson, -1);
            } else {
                mContent.setVisibility(View.GONE);
            }
            if (originData.has(InAppConstants.CLOSE_LOCATION)) {
                int closeLocation = originData.optInt(InAppConstants.CLOSE_LOCATION, BOTTOM_CENTER);
                View mTemp = null;
                if (closeLocation == BOTTOM_CENTER) {
                    mTemp = mCloseBottomView;
                } else if (closeLocation == TOP_RIGHT) {
                    mTemp = mCloseTopView;
                }
                if (null == mTemp) {
                    return;
                }
                mTemp.setVisibility(View.VISIBLE);
                mTemp.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startClick(CLICK_CLOSE, "", InAppConstants.VIEW_IMAGE_CLOSE_CLICK);
                    }
                });
            } else {
                mCloseBottomView.setVisibility(View.GONE);
                mCloseTopView.setVisibility(View.GONE);
            }


            if (originData.has(InAppConstants.BUTTONS)) {
                JSONArray jsonArray = originData.optJSONArray(InAppConstants.BUTTONS);
                if (jsonArray == null || jsonArray.length() <= 0) {
                    mBtnParentView.setVisibility(View.GONE);
                    return;
                }
                mBtnParentView.setVisibility(View.VISIBLE);
                if (jsonArray.length() > 1) {
                    mBtnSecond.setVisibility(View.VISIBLE);
                    JSONObject btnOne = (JSONObject) jsonArray.get(0);
                    updateTextView(mBtnSecond, btnOne, InAppConstants.VIEW_SECOND_BTN_CLICK);
                    JSONObject btnTwo = (JSONObject) jsonArray.get(1);
                    updateTextView(mBtnMain, btnTwo, InAppConstants.VIEW_MAIN_BTN_CLICK);
                } else {
                    mBtnSecond.setVisibility(View.GONE);
                    JSONObject btn = (JSONObject) jsonArray.get(0);
                    updateTextView(mBtnMain, btn, InAppConstants.VIEW_MAIN_BTN_CLICK);
                }
            } else {
                mBtnParentView.setVisibility(View.GONE);
            }
        } catch (Throwable throwable) {
            Logger.d(TAG, "interstitial bindDataToView throwable=" + throwable);
        }
    }

    private void updateView() {
        mImageView.setVisibility(View.GONE);
        GradientDrawable gradientDrawable = (GradientDrawable) mBgView.getBackground();
        //修改圆角前一定要调用这个，否则resource资源下的背景也会被修改
        gradientDrawable.mutate();
        gradientDrawable.setCornerRadius(Utils.dpToPx(mContext, 15));
    }
}
