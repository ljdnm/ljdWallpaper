package com.android.launcher3.theme;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.Log;

import java.io.File;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.AttributeSet;
import android.util.Log;

import java.io.File;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * 具体的主题化TextView实现
 */
public class ThemeableTextView extends BaseThemeableView {
    private static final String TAG = "ThemeableTextView";

    // 文本属性
    private String mText;
    private int mTextColor = Color.BLACK;
    private float mTextSize = 16f;
    private Typeface mTypeface = Typeface.DEFAULT;
    private int mBackgroundColor = Color.TRANSPARENT;
    private TextPaint mTextPaint;

    // 文本对齐
    private Layout.Alignment mTextAlignment = Layout.Alignment.ALIGN_NORMAL;

    // 文本布局（用于多行文本）
    private StaticLayout mTextLayout;

    public ThemeableTextView(Context context) {
        super(context);
        initTextView();
    }

    public ThemeableTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        initTextView();
    }

    public ThemeableTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        initTextView();
    }

    /**
     * 初始化TextView
     */
    private void initTextView() {
        mTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        mTextPaint.setColor(mTextColor);
        mTextPaint.setTextSize(mTextSize);
        mTextPaint.setTypeface(mTypeface);

        // 设置默认文本
        mText = "主题化文本视图";

        Log.v(TAG, "ThemeableTextView初始化: " + getThemeKey());
    }

    @Override
    protected Set<String> getWatchedThemeKeys() {
        // 指定关注的主题属性
        Set<String> keys = new HashSet<>();
        keys.add("text_color");
        keys.add("text_size");
        keys.add("font");
        keys.add("background_color");
        keys.add("text_alignment");
        return keys;
    }

    @Override
    protected void updateAppearance(ThemeConfig newTheme) {
        Log.d(TAG, "更新TextView外观: " + getThemeKey());

        // 更新文本颜色
        updateTextColor(newTheme);

        // 更新文本大小
        updateTextSize(newTheme);

        // 更新字体
        updateFont(newTheme);

        // 更新背景颜色
        updateBackgroundColor(newTheme);

        // 更新文本对齐
        updateTextAlignment(newTheme);

        // 重新计算文本布局
        updateTextLayout();

        // 请求重绘
        invalidate();

        Log.v(TAG, "TextView外观更新完成: " + getThemeKey());
    }

    /**
     * 更新文本颜色
     */
    private void updateTextColor(ThemeConfig theme) {
        Object colorValue = theme.getResources().get("text_color");
        if (colorValue instanceof String) {
            try {
                int newColor = Color.parseColor((String) colorValue);
                if (mTextColor != newColor) {
                    mTextColor = newColor;
                    mTextPaint.setColor(mTextColor);
                    setThemeAttribute("text_color", mTextColor);
                    Log.v(TAG, "文本颜色更新: " + Integer.toHexString(mTextColor));
                }
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "无效的文本颜色: " + colorValue);
            }
        }
    }

    /**
     * 更新文本大小
     */
    private void updateTextSize(ThemeConfig theme) {
        Object sizeValue = theme.getResources().get("text_size");
        float newSize = mTextSize;

        if (sizeValue instanceof Number) {
            newSize = ((Number) sizeValue).floatValue();
        } else if (sizeValue instanceof String) {
            try {
                newSize = Float.parseFloat((String) sizeValue);
            } catch (NumberFormatException e) {
                Log.w(TAG, "无效的文本大小: " + sizeValue);
            }
        }

        if (mTextSize != newSize) {
            mTextSize = newSize;
            mTextPaint.setTextSize(mTextSize);
            setThemeAttribute("text_size", mTextSize);
            Log.v(TAG, "文本大小更新: " + mTextSize);
        }
    }

    /**
     * 更新字体
     */
    private void updateFont(ThemeConfig theme) {
        String fontPath = theme.getResourcePath("font");
        Typeface newTypeface = mTypeface;

        if (fontPath != null && new File(fontPath).exists()) {
            try {
                newTypeface = Typeface.createFromFile(fontPath);
                Log.v(TAG, "字体加载成功: " + fontPath);
            } catch (Exception e) {
                Log.w(TAG, "加载字体失败: " + fontPath);
                newTypeface = Typeface.DEFAULT;
            }
        } else {
            // 使用系统字体
            String fontName = (String) theme.getResources().get("font");
            if (fontName != null) {
                switch (fontName.toLowerCase()) {
                    case "bold":
                        newTypeface = Typeface.DEFAULT_BOLD;
                        break;
                    case "monospace":
                        newTypeface = Typeface.MONOSPACE;
                        break;
                    case "serif":
                        newTypeface = Typeface.SERIF;
                        break;
                    case "sans_serif":
                        newTypeface = Typeface.SANS_SERIF;
                        break;
                    default:
                        newTypeface = Typeface.DEFAULT;
                }
            }
        }

        if (newTypeface != mTypeface) {
            mTypeface = newTypeface;
            mTextPaint.setTypeface(mTypeface);
            setThemeAttribute("font", mTypeface);
            Log.v(TAG, "字体更新");
        }
    }

    /**
     * 更新背景颜色
     */
    private void updateBackgroundColor(ThemeConfig theme) {
        Object bgColorValue = theme.getResources().get("background_color");
        if (bgColorValue instanceof String) {
            try {
                int newColor = Color.parseColor((String) bgColorValue);
                if (mBackgroundColor != newColor) {
                    mBackgroundColor = newColor;
                    setThemeAttribute("background_color", mBackgroundColor);
                    Log.v(TAG, "背景颜色更新: " + Integer.toHexString(mBackgroundColor));
                }
            } catch (IllegalArgumentException e) {
                Log.w(TAG, "无效的背景颜色: " + bgColorValue);
            }
        }
    }

    /**
     * 更新文本对齐
     */
    private void updateTextAlignment(ThemeConfig theme) {
        Object alignmentValue = theme.getResources().get("text_alignment");
        if (alignmentValue instanceof String) {
            String alignment = (String) alignmentValue;
            Layout.Alignment newAlignment = mTextAlignment;

            switch (alignment.toLowerCase()) {
                case "center":
                    newAlignment = Layout.Alignment.ALIGN_CENTER;
                    break;
                case "opposite":
                case "right":
                    newAlignment = Layout.Alignment.ALIGN_OPPOSITE;
                    break;
                case "normal":
                case "left":
                default:
                    newAlignment = Layout.Alignment.ALIGN_NORMAL;
            }

            if (newAlignment != mTextAlignment) {
                mTextAlignment = newAlignment;
                setThemeAttribute("text_alignment", mTextAlignment);
                Log.v(TAG, "文本对齐更新: " + mTextAlignment);
            }
        }
    }

    /**
     * 更新文本布局（用于多行文本）
     */
    private void updateTextLayout() {
        if (mText != null && !mText.isEmpty()) {
            int availableWidth = getWidth() - getPaddingLeft() - getPaddingRight();
            if (availableWidth > 0) {
                mTextLayout = new StaticLayout(mText, mTextPaint, availableWidth,
                        mTextAlignment, 1.0f, 0.0f, false);
            } else {
                mTextLayout = null;
            }
        } else {
            mTextLayout = null;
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

        // 测量文本宽度
        if (mText != null && !mText.isEmpty()) {
            float textWidth = mTextPaint.measureText(mText);
            width = Math.max(width, (int) Math.ceil(textWidth) + getPaddingLeft() + getPaddingRight());
        }

        // 测量文本高度
        if (mText != null && !mText.isEmpty()) {
            Paint.FontMetrics fm = mTextPaint.getFontMetrics();
            float textHeight = fm.bottom - fm.top;
            height = Math.max(height, (int) Math.ceil(textHeight) + getPaddingTop() + getPaddingBottom());

            // 如果有多行布局，使用布局高度
            if (mTextLayout != null) {
                height = Math.max(height, mTextLayout.getHeight() + getPaddingTop() + getPaddingBottom());
            }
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

        Log.v(TAG, "测量完成: " + width + "x" + height + " - " + getThemeKey());
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // 尺寸变化时更新文本布局
        updateTextLayout();
        Log.v(TAG, "尺寸变化: " + w + "x" + h + " - " + getThemeKey());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // 绘制背景
        if (mBackgroundColor != Color.TRANSPARENT) {
            canvas.drawColor(mBackgroundColor);
        }

        // 绘制文本
        if (mText != null && !mText.isEmpty()) {
            canvas.save();
            canvas.translate(getPaddingLeft(), getPaddingTop());

            if (mTextLayout != null && mTextLayout.getLineCount() > 1) {
                // 多行文本
                mTextLayout.draw(canvas);
            } else {
                // 单行文本
                float x = 0;
                float y = -mTextPaint.ascent(); // 基线位置

                // 处理文本对齐
                if (mTextAlignment == Layout.Alignment.ALIGN_CENTER) {
                    float textWidth = mTextPaint.measureText(mText);
                    int availableWidth = getWidth() - getPaddingLeft() - getPaddingRight();
                    x = (availableWidth - textWidth) / 2;
                } else if (mTextAlignment == Layout.Alignment.ALIGN_OPPOSITE) {
                    float textWidth = mTextPaint.measureText(mText);
                    int availableWidth = getWidth() - getPaddingLeft() - getPaddingRight();
                    x = availableWidth - textWidth;
                }

                canvas.drawText(mText, x, y, mTextPaint);
            }

            canvas.restore();
        }
    }

    @Override
    protected void applyDefaultAppearance() {
        super.applyDefaultAppearance();

        // 重置为默认外观
        mTextColor = Color.BLACK;
        mTextSize = 16f;
        mTypeface = Typeface.DEFAULT;
        mBackgroundColor = Color.TRANSPARENT;
        mTextAlignment = Layout.Alignment.ALIGN_NORMAL;

        // 更新Paint
        mTextPaint.setColor(mTextColor);
        mTextPaint.setTextSize(mTextSize);
        mTextPaint.setTypeface(mTypeface);

        // 更新文本布局
        updateTextLayout();

        Log.d(TAG, "应用默认外观: " + getThemeKey());
    }

    // 公共方法

    /**
     * 设置文本
     */
    public void setText(String text) {
        if (!Objects.equals(mText, text)) {
            mText = text;
            updateTextLayout();
            requestLayout();
            invalidate();
            Log.v(TAG, "文本设置: " + text);
        }
    }

    /**
     * 设置文本大小
     */
    public void setTextSize(float size) {
        if (mTextSize != size) {
            mTextSize = size;
            mTextPaint.setTextSize(mTextSize);
            updateTextLayout();
            requestLayout();
            invalidate();
            Log.v(TAG, "文本大小设置: " + size);
        }
    }

    /**
     * 设置文本颜色
     */
    public void setTextColor(int color) {
        if (mTextColor != color) {
            mTextColor = color;
            mTextPaint.setColor(mTextColor);
            invalidate();
            Log.v(TAG, "文本颜色设置: " + Integer.toHexString(color));
        }
    }

    /**
     * 设置字体
     */
    public void setTypeface(Typeface typeface) {
        if (mTypeface != typeface) {
            mTypeface = typeface;
            mTextPaint.setTypeface(mTypeface);
            updateTextLayout();
            requestLayout();
            invalidate();
            Log.v(TAG, "字体设置");
        }
    }

    /**
     * 设置背景颜色
     */
    public void setBackgroundColor(int color) {
        if (mBackgroundColor != color) {
            mBackgroundColor = color;
            invalidate();
            Log.v(TAG, "背景颜色设置: " + Integer.toHexString(color));
        }
    }

    /**
     * 设置文本对齐
     */
    public void setTextAlignment(Layout.Alignment alignment) {
        if (mTextAlignment != alignment) {
            mTextAlignment = alignment;
            updateTextLayout();
            invalidate();
            Log.v(TAG, "文本对齐设置: " + alignment);
        }
    }

    // Getter 方法

    public String getText() {
        return mText;
    }

    public int getTextColor() {
        return mTextColor;
    }

    public float getTextSize() {
        return mTextSize;
    }

    public Typeface getTypeface() {
        return mTypeface;
    }

    public int getBackgroundColor() {
        return mBackgroundColor;
    }
    /**
     * 获取文本对齐方式（枚举形式）
     */
    public Layout.Alignment getTextAlignmentEnum() {
        return mTextAlignment;
    }
//    public Layout.Alignment getTextAlignment() {
//        return mTextAlignment;
//    }

    /**
     * 获取文本对齐方式（字符串形式）
     */
//    public String getTextAlignment() {
//        if (mTextAlignment == Layout.Alignment.ALIGN_CENTER) {
//            return "center";
//        } else if (mTextAlignment == Layout.Alignment.ALIGN_OPPOSITE) {
//            return "right";
//        } else {
//            return "left";
//        }
//    }


//    private String mText;
//    private int mTextColor = Color.BLACK;
//    private float mTextSize = 16f;
//    private Typeface mTypeface = Typeface.DEFAULT;
//    private int mBackgroundColor = Color.TRANSPARENT;
//
//    public ThemeableTextView(Context context) {
//        super(context);
//    }
//
//    public ThemeableTextView(Context context, AttributeSet attrs) {
//        super(context, attrs);
//    }
//
//    @Override
//    protected Set<String> getWatchedThemeKeys() {
//        // 指定关注的主题属性
//        Set<String> keys = new HashSet<>();
//        keys.add("text_color");
//        keys.add("text_size");
//        keys.add("font");
//        keys.add("background_color");
//        return keys;
//    }
//
//    @Override
//    protected void updateAppearance(ThemeConfig newTheme) {
//        // 更新文本颜色
//        Object colorValue = newTheme.getResources().get("text_color");
//        if (colorValue instanceof String) {
//            try {
//                mTextColor = Color.parseColor((String) colorValue);
//            } catch (IllegalArgumentException e) {
//                Log.w("ThemeableTextView", "无效的文本颜色: " + colorValue);
//            }
//        }
//
//        // 更新文本大小
//        Object sizeValue = newTheme.getResources().get("text_size");
//        if (sizeValue instanceof Number) {
//            mTextSize = ((Number) sizeValue).floatValue();
//        } else if (sizeValue instanceof String) {
//            try {
//                mTextSize = Float.parseFloat((String) sizeValue);
//            } catch (NumberFormatException e) {
//                Log.w("ThemeableTextView", "无效的文本大小: " + sizeValue);
//            }
//        }
//
//        // 更新字体
//        String fontPath = newTheme.getResourcePath("font");
//        if (fontPath != null && new File(fontPath).exists()) {
//            try {
//                mTypeface = Typeface.createFromFile(fontPath);
//            } catch (Exception e) {
//                Log.w("ThemeableTextView", "加载字体失败: " + fontPath);
//                mTypeface = Typeface.DEFAULT;
//            }
//        }
//
//        // 更新背景颜色
//        Object bgColorValue = newTheme.getResources().get("background_color");
//        if (bgColorValue instanceof String) {
//            try {
//                mBackgroundColor = Color.parseColor((String) bgColorValue);
//            } catch (IllegalArgumentException e) {
//                Log.w("ThemeableTextView", "无效的背景颜色: " + bgColorValue);
//            }
//        }
//
//        // 请求重绘
//        invalidate();
//    }
//
//    @Override
//    protected void applyDefaultAppearance() {
//        mTextColor = Color.BLACK;
//        mTextSize = 16f;
//        mTypeface = Typeface.DEFAULT;
//        mBackgroundColor = Color.TRANSPARENT;
//        invalidate();
//    }
//
//    @Override
//    protected void onDraw(Canvas canvas) {
//        // 绘制背景
//        canvas.drawColor(mBackgroundColor);
//
//        // 绘制文本
//        if (mText != null && !mText.isEmpty()) {
//            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
//            paint.setColor(mTextColor);
//            paint.setTextSize(mTextSize);
//            paint.setTypeface(mTypeface);
//
//            float x = getPaddingLeft();
//            float y = getHeight() / 2f - (paint.descent() + paint.ascent()) / 2f;
//            canvas.drawText(mText, x, y, paint);
//        }
//    }
//
//
//
//
//
//    /**
//     * 设置文本大小
//     */
//    public void setTextSize(float size) {
//        if (mTextSize != size) {
//            mTextSize = size;
//            mTextPaint.setTextSize(mTextSize);
//            updateTextLayout();
//            requestLayout();
//            invalidate();
//        }
//    }
//
//    /**
//     * 设置文本
//     */
//    public void setText(String text) {
//        if (!Objects.equals(mText, text)) {
//            mText = text;
//            updateTextLayout();
//            requestLayout();
//            invalidate();
//        }
//    }
//
//    /**
//     * 设置文本颜色
//     */
//    public void setTextColor(int color) {
//        if (mTextColor != color) {
//            mTextColor = color;
//            mTextPaint.setColor(mTextColor);
//            invalidate();
//        }
//    }
//
//    /**
//     * 设置字体
//     */
//    public void setTypeface(Typeface typeface) {
//        if (mTypeface != typeface) {
//            mTypeface = typeface;
//            mTextPaint.setTypeface(mTypeface);
//            updateTextLayout();
//            requestLayout();
//            invalidate();
//        }
//    }
//
//    /**
//     * 设置背景颜色
//     */
//    public void setBackgroundColor(int color) {
//        if (mBackgroundColor != color) {
//            mBackgroundColor = color;
//            invalidate();
//        }
//    }
//
//    // Getter 方法
//    public String getText() {
//        return mText;
//    }
//
//    public int getTextColor() {
//        return mTextColor;
//    }
//
//    public float getTextSize() {
//        return mTextSize;
//    }
//
//    public Typeface getTypeface() {
//        return mTypeface;
//    }
//
//    public int getBackgroundColor() {
//        return mBackgroundColor;
//    }
}