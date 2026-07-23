package cn.jpush.android.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView;

import cn.jpush.android.util.Utils;

public class RoundedImageView extends ImageView {

    private float width, height;

    private int defaultRadius = 45;

    private int radius;

    private int leftTopRadius;

    private int rightTopRadius;

    private int rightBottomRadius;

    private int leftBottomRadius;

    public RoundedImageView(Context context) {

        this(context, null);

        init(context, null);

    }

    public RoundedImageView(Context context, AttributeSet attrs) {

        this(context, attrs, 0);

        init(context, attrs);

    }

    public RoundedImageView(Context context, AttributeSet attrs, int defStyleAttr) {

        super(context, attrs, defStyleAttr);

        init(context, attrs);

    }

    private void init(Context context, AttributeSet attrs) {

        if (Build.VERSION.SDK_INT < 18) {

            setLayerType(View.LAYER_TYPE_SOFTWARE, null);

        }
        leftTopRadius = defaultRadius;
        rightTopRadius = defaultRadius;
        rightBottomRadius = defaultRadius;
        leftBottomRadius = defaultRadius;


    }

    public void setRadius(int leftTopRadius,int rightTopRadius,int rightBottomRadius,int leftBottomRadius) {
        this.leftTopRadius = leftTopRadius;
        this.rightTopRadius = rightTopRadius;
        this.rightBottomRadius = rightBottomRadius;
        this.leftBottomRadius = leftBottomRadius;
        invalidate();
    }

    @Override

    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {

        super.onLayout(changed, left, top, right, bottom);

        width = getWidth();

        height = getHeight();

    }

    @Override

    protected void onDraw(Canvas canvas) {

//这里做下判断，只有图片的宽高大于设置的圆角距离的时候才进行裁剪

        int maxLeft = Math.max(leftTopRadius, leftBottomRadius);

        int maxRight = Math.max(rightTopRadius, rightBottomRadius);

        int minWidth = maxLeft + maxRight;

        int maxTop = Math.max(leftTopRadius, rightTopRadius);

        int maxBottom = Math.max(leftBottomRadius, rightBottomRadius);

        int minHeight = maxTop + maxBottom;

        if (width >= minWidth && height > minHeight) {

            Path path = new Path();
            path.moveTo(leftTopRadius, 0);

            path.lineTo(width - rightTopRadius, 0);

            path.quadTo(width, 0, width, rightTopRadius);

            path.lineTo(width, height - rightBottomRadius);

            path.quadTo(width, height, width - rightBottomRadius, height);

            path.lineTo(leftBottomRadius, height);

            path.quadTo(0, height, 0, height - leftBottomRadius);

            path.lineTo(0, leftTopRadius);

            path.quadTo(0, 0, leftTopRadius, 0);

            canvas.clipPath(path);

        }

        super.onDraw(canvas);

    }

}
