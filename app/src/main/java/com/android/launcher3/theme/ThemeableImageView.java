package com.android.launcher3.theme;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.Log;
import java.io.File;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 主题化ImageView - 支持动态主题切换的ImageView
 */
public class ThemeableImageView extends BaseThemeableView {
    private static final String TAG = "ThemeableImageView";
    
    private Bitmap mBitmap;
    private String mImagePath;
    private int mImageWidth = 200;
    private int mImageHeight = 200;
    private ScaleType mScaleType = ScaleType.FIT_CENTER;
    private int mTintColor = Color.TRANSPARENT;
    private Paint mTintPaint;
    
    /**
     * 图片缩放类型
     */
    public enum ScaleType {
        FIT_XY,
        FIT_CENTER,
        CENTER,
        CENTER_CROP,
        CENTER_INSIDE
    }
    
    public ThemeableImageView(Context context) {
        super(context);
        initImageView();
    }
    
    public ThemeableImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initImageView();
    }
    
    public ThemeableImageView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initImageView();
    }
    
    private void initImageView() {
        mTintPaint = new Paint();
        mTintPaint.setColor(mTintColor);
        mTintPaint.setAlpha(0); // 默认完全透明
        
        Log.v(TAG, "ThemeableImageView初始化: " + getThemeKey());
    }
    
    @Override
    protected Set<String> getWatchedThemeKeys() {
        Set<String> keys = new HashSet<>();
        keys.add("image_src");
        keys.add("image_width");
        keys.add("image_height");
        keys.add("scale_type");
        keys.add("tint_color");
        keys.add("image_alpha");
        return keys;
    }
    
    @Override
    protected void updateAppearance(ThemeConfig newTheme) {
        Log.d(TAG, "更新ImageView外观: " + getThemeKey());
        
        // 更新图片资源
        updateImageSource(newTheme);
        
        // 更新图片尺寸
        updateImageSize(newTheme);
        
        // 更新缩放类型
        updateScaleType(newTheme);
        
        // 更新色调
        updateTintColor(newTheme);
        
        // 更新透明度
        updateImageAlpha(newTheme);
        
        // 请求重绘
        invalidate();
        
        Log.v(TAG, "ImageView外观更新完成: " + getThemeKey());
    }
    
    private void updateImageSource(ThemeConfig theme) {
        String imagePath = theme.getResourcePath("image_src");
        if (imagePath != null && !imagePath.equals(mImagePath)) {
            mImagePath = imagePath;
            loadImageAsync(imagePath);
            setThemeAttribute("image_src", imagePath);
            Log.v(TAG, "图片源更新: " + imagePath);
        }
    }
    
    private void updateImageSize(ThemeConfig theme) {
        Object widthObj = theme.getResources().get("image_width");
        Object heightObj = theme.getResources().get("image_height");
        
        int newWidth = mImageWidth;
        int newHeight = mImageHeight;
        
        if (widthObj instanceof Number) {
            newWidth = ((Number) widthObj).intValue();
        } else if (widthObj instanceof String) {
            try {
                newWidth = Integer.parseInt((String) widthObj);
            } catch (NumberFormatException e) {
                Log.w(TAG, "无效的图片宽度: " + widthObj);
            }
        }
        
        if (heightObj instanceof Number) {
            newHeight = ((Number) heightObj).intValue();
        } else if (heightObj instanceof String) {
            try {
                newHeight = Integer.parseInt((String) heightObj);
            } catch (NumberFormatException e) {
                Log.w(TAG, "无效的图片高度: " + heightObj);
            }
        }
        
        if (newWidth != mImageWidth || newHeight != mImageHeight) {
            mImageWidth = newWidth;
            mImageHeight = newHeight;
            setThemeAttribute("image_width", mImageWidth);
            setThemeAttribute("image_height", mImageHeight);
            Log.v(TAG, "图片尺寸更新: " + mImageWidth + "x" + mImageHeight);
            
            // 重新加载图片
            if (mImagePath != null) {
                loadImageAsync(mImagePath);
            }
        }
    }
    
    private void updateScaleType(ThemeConfig theme) {
        Object scaleTypeObj = theme.getResources().get("scale_type");
        if (scaleTypeObj instanceof String) {
            String scaleType = (String) scaleTypeObj;
            ScaleType newScaleType = parseScaleType(scaleType);
            
            if (newScaleType != mScaleType) {
                mScaleType = newScaleType;
                setThemeAttribute("scale_type", mScaleType);
                Log.v(TAG, "缩放类型更新: " + mScaleType);
                invalidate();
            }
        }
    }
    
    private void updateTintColor(ThemeConfig theme) {
        Object tintColorObj = theme.getResources().get("tint_color");
        if (tintColorObj instanceof String) {
            try {
                int newTintColor = Color.parseColor((String) tintColorObj);
                if (mTintColor != newTintColor) {
                    mTintColor = newTintColor;
                    mTintPaint.setColor(mTintColor);
                    setThemeAttribute("tint_color", mTintColor);
                    Log.v(TAG, "色调颜色更新: " + Integer.toHexString(mTintColor));
                    invalidate();
                }
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "无效的色调颜色: " + tintColorObj);
            }
        }
        
        // 更新色调透明度
        Object tintAlphaObj = theme.getResources().get("tint_alpha");
        if (tintAlphaObj instanceof Number) {
            int alpha = ((Number) tintAlphaObj).intValue();
            mTintPaint.setAlpha(alpha);
        }
    }
    
    private void updateImageAlpha(ThemeConfig theme) {
        Object alphaObj = theme.getResources().get("image_alpha");
        if (alphaObj instanceof Number) {
            int alpha = ((Number) alphaObj).intValue();
            setAlpha(alpha / 255.0f);
        }
    }
    
    private ScaleType parseScaleType(String scaleType) {
        if (scaleType == null) return ScaleType.FIT_CENTER;
        
        switch (scaleType.toLowerCase()) {
            case "fit_xy":
                return ScaleType.FIT_XY;
            case "center":
                return ScaleType.CENTER;
            case "center_crop":
                return ScaleType.CENTER_CROP;
            case "center_inside":
                return ScaleType.CENTER_INSIDE;
            case "fit_center":
            default:
                return ScaleType.FIT_CENTER;
        }
    }
    
    private void loadImageAsync(String imagePath) {
        // 在实际项目中，这里应该使用ThemeResourceManager
        // 这里简化实现，直接加载图片
        
        new Thread(() -> {
            try {
                Bitmap bitmap = loadBitmapFromPath(imagePath);
                if (bitmap != null) {
                    // 缩放图片到指定尺寸
                    Bitmap scaledBitmap = scaleBitmap(bitmap, mImageWidth, mImageHeight);
                    bitmap.recycle(); // 回收原始bitmap
                    
                    MainThread.post(() -> {
                        mBitmap = scaledBitmap;
                        requestLayout();
                        invalidate();
                        Log.v(TAG, "图片加载完成: " + imagePath);
                    });
                } else {
                    Log.e(TAG, "图片加载失败: " + imagePath);
                    // 创建占位图片
                    createPlaceholderBitmap();
                }
            } catch (Exception e) {
                Log.e(TAG, "加载图片异常: " + imagePath, e);
                createPlaceholderBitmap();
            }
        }).start();
    }
    
    private Bitmap loadBitmapFromPath(String path) {
        try {
            File imageFile = new File(path);
            if (imageFile.exists()) {
                return BitmapFactory.decodeFile(path);
            } else {
                // 如果文件不存在，创建测试图片
                return createTestBitmap();
            }
        } catch (Exception e) {
            Log.e(TAG, "从路径加载图片失败: " + path, e);
            return createTestBitmap();
        }
    }
    
    private Bitmap createTestBitmap() {
        // 创建简单的测试图片
        Bitmap bitmap = Bitmap.createBitmap(mImageWidth, mImageHeight, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        
        Paint paint = new Paint();
        paint.setColor(Color.BLUE);
        canvas.drawRect(0, 0, mImageWidth, mImageHeight, paint);
        
        paint.setColor(Color.WHITE);
        paint.setTextSize(20);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText("测试图片", mImageWidth / 2f, mImageHeight / 2f, paint);
        
        return bitmap;
    }
    
    private void createPlaceholderBitmap() {
        MainThread.post(() -> {
            mBitmap = createTestBitmap();
            invalidate();
        });
    }
    
    private Bitmap scaleBitmap(Bitmap bitmap, int targetWidth, int targetHeight) {
        if (bitmap == null) return null;
        
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        
        // 如果尺寸相同，直接返回
        if (width == targetWidth && height == targetHeight) {
            return bitmap;
        }
        
        // 计算缩放比例
        float scaleX = (float) targetWidth / width;
        float scaleY = (float) targetHeight / height;
        
        Matrix matrix = new Matrix();
        matrix.postScale(scaleX, scaleY);
        
        try {
            return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true);
        } catch (OutOfMemoryError e) {
            Log.e(TAG, "缩放图片时内存不足");
            return bitmap; // 返回原始bitmap
        }
    }
    
    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int widthMode = MeasureSpec.getMode(widthMeasureSpec);
        int heightMode = MeasureSpec.getMode(heightMeasureSpec);
        int widthSize = MeasureSpec.getSize(widthMeasureSpec);
        int heightSize = MeasureSpec.getSize(heightMeasureSpec);
        
        int width = getSuggestedMinimumWidth();
        int height = getSuggestedMinimumHeight();
        
        // 如果有图片，根据图片尺寸计算
        if (mBitmap != null) {
            width = mBitmap.getWidth() + getPaddingLeft() + getPaddingRight();
            height = mBitmap.getHeight() + getPaddingTop() + getPaddingBottom();
        } else {
            // 没有图片时使用预设尺寸
            width = mImageWidth + getPaddingLeft() + getPaddingRight();
            height = mImageHeight + getPaddingTop() + getPaddingBottom();
        }
        
        // 处理测量规格
        if (widthMode == MeasureSpec.EXACTLY) {
            width = widthSize;
        } else if (widthMode == MeasureSpec.AT_MOST) {
            width = Math.min(width, widthSize);
        }
        
        if (heightMode == MeasureSpec.EXACTLY) {
            height = heightSize;
        } else if (heightMode == MeasureSpec.AT_MOST) {
            height = Math.min(height, heightSize);
        }
        
        setMeasuredDimension(width, height);
    }
    
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        
        if (mBitmap != null && !mBitmap.isRecycled()) {
            canvas.save();
            
            // 应用内边距
            canvas.translate(getPaddingLeft(), getPaddingTop());
            
            // 计算绘制区域
            int drawWidth = getWidth() - getPaddingLeft() - getPaddingRight();
            int drawHeight = getHeight() - getPaddingTop() - getPaddingBottom();
            
            // 根据缩放类型计算绘制矩形
            Rect srcRect = new Rect(0, 0, mBitmap.getWidth(), mBitmap.getHeight());
            Rect dstRect = calculateDstRect(srcRect, drawWidth, drawHeight);
            
            // 绘制图片
            canvas.drawBitmap(mBitmap, srcRect, dstRect, null);
            
            // 绘制色调覆盖层（如果有色调）
            if (mTintPaint.getAlpha() > 0) {
                canvas.drawRect(dstRect, mTintPaint);
            }
            
            canvas.restore();
        } else {
            // 绘制占位背景
            Paint backgroundPaint = new Paint();
            backgroundPaint.setColor(Color.LTGRAY);
            canvas.drawRect(0, 0, getWidth(), getHeight(), backgroundPaint);
            
            // 绘制占位文字
            Paint textPaint = new Paint();
            textPaint.setColor(Color.DKGRAY);
            textPaint.setTextSize(16);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("无图片", getWidth() / 2f, getHeight() / 2f, textPaint);
        }
    }
    
    private Rect calculateDstRect(Rect srcRect, int drawWidth, int drawHeight) {
        int bitmapWidth = srcRect.width();
        int bitmapHeight = srcRect.height();
        
        switch (mScaleType) {
            case FIT_XY:
                return new Rect(0, 0, drawWidth, drawHeight);
                
            case CENTER:
                int left = (drawWidth - bitmapWidth) / 2;
                int top = (drawHeight - bitmapHeight) / 2;
                return new Rect(left, top, left + bitmapWidth, top + bitmapHeight);
                
            case CENTER_CROP:
                float scale = Math.max((float) drawWidth / bitmapWidth, 
                                      (float) drawHeight / bitmapHeight);
                int scaledWidth = (int) (bitmapWidth * scale);
                int scaledHeight = (int) (bitmapHeight * scale);
                int cropLeft = (scaledWidth - drawWidth) / 2;
                int cropTop = (scaledHeight - drawHeight) / 2;
                return new Rect(-cropLeft, -cropTop, scaledWidth - cropLeft, scaledHeight - cropTop);
                
            case CENTER_INSIDE:
                float insideScale = Math.min((float) drawWidth / bitmapWidth, 
                                           (float) drawHeight / bitmapHeight);
                int insideWidth = (int) (bitmapWidth * insideScale);
                int insideHeight = (int) (bitmapHeight * insideScale);
                int insideLeft = (drawWidth - insideWidth) / 2;
                int insideTop = (drawHeight - insideHeight) / 2;
                return new Rect(insideLeft, insideTop, insideLeft + insideWidth, insideTop + insideHeight);
                
            case FIT_CENTER:
            default:
                float fitScale = Math.min((float) drawWidth / bitmapWidth, 
                                        (float) drawHeight / bitmapHeight);
                int fitWidth = (int) (bitmapWidth * fitScale);
                int fitHeight = (int) (bitmapHeight * fitScale);
                int fitLeft = (drawWidth - fitWidth) / 2;
                int fitTop = (drawHeight - fitHeight) / 2;
                return new Rect(fitLeft, fitTop, fitLeft + fitWidth, fitTop + fitHeight);
        }
    }
    
    @Override
    protected void applyDefaultAppearance() {
        super.applyDefaultAppearance();
        
        // 清理资源
        if (mBitmap != null && !mBitmap.isRecycled()) {
            mBitmap.recycle();
            mBitmap = null;
        }
        
        mImagePath = null;
        mImageWidth = 200;
        mImageHeight = 200;
        mScaleType = ScaleType.FIT_CENTER;
        mTintColor = Color.TRANSPARENT;
        mTintPaint.setAlpha(0);
        
        setAlpha(1.0f);
        
        Log.d(TAG, "应用默认外观: " + getThemeKey());
    }
    
    // 公共方法
    public void setImagePath(String imagePath) {
        if (!Objects.equals(mImagePath, imagePath)) {
            mImagePath = imagePath;
            loadImageAsync(imagePath);
        }
    }
    
    public String getImagePath() {
        return mImagePath;
    }
    
    public void setImageSize(int width, int height) {
        if (mImageWidth != width || mImageHeight != height) {
            mImageWidth = width;
            mImageHeight = height;
            if (mImagePath != null) {
                loadImageAsync(mImagePath);
            } else {
                invalidate();
            }
        }
    }
    
    public void setScaleType(ScaleType scaleType) {
        if (mScaleType != scaleType) {
            mScaleType = scaleType;
            invalidate();
        }
    }
    
    public ScaleType getScaleType() {
        return mScaleType;
    }
    
    public void setTintColor(int color) {
        if (mTintColor != color) {
            mTintColor = color;
            mTintPaint.setColor(color);
            invalidate();
        }
    }
    
    public void setTintAlpha(int alpha) {
        mTintPaint.setAlpha(alpha);
        invalidate();
    }
}