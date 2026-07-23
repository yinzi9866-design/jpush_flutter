package cn.jpush.android.inapp.warpper;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import org.json.JSONObject;

import cn.jpush.android.helper.Logger;
import cn.jpush.android.inapp.helper.InAppConstants;
import cn.jpush.android.inapp.model.InAppLayoutConf;
import cn.jpush.android.message.PushEntity;
import cn.jpush.android.ui.RoundedImageView;
import cn.jpush.android.util.Utils;

public class BannerInAppWrapper extends NativeInAppWrapper {

    public BannerInAppWrapper(Context context, InAppLayoutConf config, PushEntity entity, int type) {
        super(context,config, entity,type);
    }

    public static final int DEFAULT_HEIGHT_BANNER = 92;

    private View mContentView;//内容的父view
    private RoundedImageView mImageOnly;//纯图
    private RoundedImageView mImageSmall;//略所图
    private TextView mTextContent;
    private TextView mTextTitle;
    private View mBannerView;
    private View mBGView;
    private static final String BANNER_CONTENT="banner_content";
    private static final String IMAGE_ONLY="image_only";
    private static final String TEXT_CONTENT="text_content";
    private static final String TEXT_TITLE="text_title";
    private static final String IMAGE_SMALL="image_small";
    private static final String BANNER_VIEW="banner";
    private static final String BG_VIEW="bg_view";

    @Override
    protected void initView() {
        mContentView = findViewByName(BANNER_CONTENT);
        mImageOnly = findViewByName(IMAGE_ONLY);
        mTextContent = findViewByName(TEXT_CONTENT);
        mTextTitle = findViewByName(TEXT_TITLE);
        mImageSmall = findViewByName(IMAGE_SMALL);
        mBannerView = findViewByName(BANNER_VIEW);
        mBGView = findViewByName(BG_VIEW);


    }
    @Override
    protected String getLayoutName() {
        return LAYOUT_NAME_BANNER;
    }
    @Override
    public void release() {

    }

    @Override
    public void bindDataToView() {
        try {
            JSONObject object = new JSONObject(mPushEntity.originalMessage);
            JSONObject click = object.optJSONObject(InAppConstants.CLICK);
            FrameLayout.LayoutParams banner = (FrameLayout.LayoutParams) mBannerView.getLayoutParams();
            banner.leftMargin = getWidth(14);
            banner.width=getWidth(345);
            banner.rightMargin = getWidth(14);
            if(click!=null){
                final int clickType = click.optInt(InAppConstants.TYPE);
                final String action = click.optString(InAppConstants.ACTION);
                mView.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        startClick(clickType,action, InAppConstants.VIEW_AD_CLICK);
                    }
                });
            }
            if(BANNER_IMAGE_ONLY ==mType){
                banner.height=getHeight(DEFAULT_HEIGHT_BANNER);
                mBannerView.setLayoutParams(banner);
                mBGView.setVisibility(View.GONE);
                mImageOnly.setVisibility(View.VISIBLE);
                String imageUrl = object.getString(InAppConstants.IMAGE);
                int radius=45;
                mImageOnly.setRadius(radius,radius,radius,radius);
                updateImage(mImageOnly, imageUrl, null,-1,-1,-1);
            }else {
                mBGView.setVisibility(View.VISIBLE);
                mImageOnly.setVisibility(View.GONE);
                mBannerView.setLayoutParams(banner);
                RelativeLayout.LayoutParams contentView = (RelativeLayout.LayoutParams) mContentView.getLayoutParams();
                contentView.leftMargin = getWidth(17);
                contentView.rightMargin = getWidth(19);
                contentView.topMargin=getHeight(15);
                contentView.bottomMargin=getHeight(12);
                mContentView.setLayoutParams(contentView);

                JSONObject json = object.getJSONObject(InAppConstants.BANNER);
                try {
                    if (json.has(InAppConstants.SMALL_IMAGE)) {
                        String string = json.optString(InAppConstants.SMALL_IMAGE);
                        if (!TextUtils.isEmpty(string)) {
                            mImageSmall.setVisibility(View.VISIBLE);
                            RelativeLayout.LayoutParams smallImage = (RelativeLayout.LayoutParams) mImageSmall.getLayoutParams();
                            smallImage.width = getWidth(42);
                            smallImage.height = getWidth(42);
                            mImageSmall.setLayoutParams(smallImage);
                            int radius=0;
                            mImageSmall.setRadius(radius,radius,radius,radius);
                            updateImage(mImageSmall, string, null, -1, -1, -1);
                        } else {
                            mImageSmall.setVisibility(View.GONE);
                        }
                    } else {
                        mImageSmall.setVisibility(View.GONE);
                    }
                    JSONObject titleJson = json.getJSONObject(InAppConstants.TITLE);
                    updateTextView(mTextTitle,titleJson,-1);
                    JSONObject contentJson = json.getJSONObject(InAppConstants.CONTENT);
                    updateTextView(mTextContent,contentJson,-1);
                }catch (Throwable throwable){
                    Logger.d(TAG,"banner bindDataToView throwable="+throwable);

                }
            }


        }catch (Throwable throwable){
            Logger.d(TAG,"banner bindDataToView throwable="+throwable);
        }
    }


}
