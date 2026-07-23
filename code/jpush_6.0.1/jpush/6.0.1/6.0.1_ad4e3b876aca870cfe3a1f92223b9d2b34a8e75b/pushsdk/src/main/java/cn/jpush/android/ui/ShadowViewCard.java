package cn.jpush.android.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.widget.FrameLayout;
import android.widget.RelativeLayout;

import cn.jpush.android.R;

public class ShadowViewCard extends RelativeLayout {
    private static final int DEFAULT_VALUE_SHADOW_COLOR =Color.parseColor("#1f253044");
    private static final int DEFAULT_VALUE_SHADOW_ROUND = 52;

    private static final int DEFAULT_VALUE_SHADOW_RADIUS = 11;
    private static final int DEFAULT_VALUE_SHADOW_TOP_HEIGHT = 15;
    private static final int DEFAULT_VALUE_SHADOW_LEFT_HEIGHT =5;
    private static final int DEFAULT_VALUE_SHADOW_RIGHT_HEIGHT = 5;
    private static final int DEFAULT_VALUE_SHADOW_BOTTOM_HEIGHT = 20;
    private static final int DEFAULT_VALUE_SHADOW_OFFSET_X = 0;
    private static final int DEFAULT_VALUE_SHADOW_OFFSET_Y = 8;

    private int shadowRound;
    private int shadowColor;
    private int shadowRadius;
    private int shadowOffsetX;
    private int shadowOffsetY;
    private int shadowTopHeight;
    private int shadowLeftHeight;
    private int shadowRightHeight;
    private int shadowBottomHeight;

    public ShadowViewCard(Context context) {
        this(context, null);
    }

    public ShadowViewCard(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public ShadowViewCard(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initView(context, attrs);
    }

    private void initView(Context context, AttributeSet attrs) {
        shadowRound = DEFAULT_VALUE_SHADOW_ROUND;
        shadowColor = DEFAULT_VALUE_SHADOW_COLOR;
        shadowTopHeight = DEFAULT_VALUE_SHADOW_TOP_HEIGHT;
        shadowRightHeight = DEFAULT_VALUE_SHADOW_RIGHT_HEIGHT;
        shadowLeftHeight = DEFAULT_VALUE_SHADOW_LEFT_HEIGHT;
        shadowBottomHeight = DEFAULT_VALUE_SHADOW_BOTTOM_HEIGHT;
        shadowOffsetX = DEFAULT_VALUE_SHADOW_OFFSET_X;
        shadowOffsetY = DEFAULT_VALUE_SHADOW_OFFSET_Y;
        shadowRadius = DEFAULT_VALUE_SHADOW_RADIUS;
        setPadding(shadowLeftHeight, shadowTopHeight, shadowRightHeight, shadowBottomHeight);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public static int dp2px(Context context, float dipValue) {
        final float scale = context.getResources().getDisplayMetrics().density;
        return (int) (dipValue * scale + 0.5f);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        Paint shadowPaint = new Paint();
        shadowPaint.setColor(Color.WHITE);
        shadowPaint.setStyle(Paint.Style.FILL);
        shadowPaint.setAntiAlias(true);
        float left = shadowLeftHeight;
        float top = shadowTopHeight;
        float right = getWidth() - shadowRightHeight;
        float bottom = getHeight() - shadowBottomHeight;
        shadowPaint.setShadowLayer(shadowRadius, shadowOffsetX, shadowOffsetY, shadowColor);
        RectF rectF = new RectF(left, top, right, bottom);
        canvas.drawRoundRect(rectF, shadowRound, shadowRound, shadowPaint);
        canvas.save();
        super.dispatchDraw(canvas);
    }

}
