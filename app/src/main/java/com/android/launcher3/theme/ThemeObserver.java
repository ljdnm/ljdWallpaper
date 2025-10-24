package com.android.launcher3.theme;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;

import java.lang.ref.WeakReference;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class ThemeObserver {
    private static volatile ThemeObserver instance;
    
    private final List<WeakReference<ThemeableView>> mRegisteredViews;
    private final Handler mMainHandler;
    private ThemeConfig mCurrentTheme;
    private boolean mIsNotifying = false;
    
    public static ThemeObserver getInstance() {
        if (instance == null) {
            synchronized (ThemeObserver.class) {
                if (instance == null) {
                    instance = new ThemeObserver();
                }
            }
        }
        return instance;
    }
    
    private ThemeObserver() {
        mRegisteredViews = new CopyOnWriteArrayList<>();
        mMainHandler = new Handler(Looper.getMainLooper());
        mCurrentTheme = ThemeManager.getInstance().getCurrentTheme();
    }
    
    public void register(ThemeableView view) {
        if (view == null) return;
        
        // 检查是否已经注册
        for (WeakReference<ThemeableView> ref : mRegisteredViews) {
            if (ref.get() == view) {
                return;
            }
        }
        
        mRegisteredViews.add(new WeakReference<>(view));
        
        // 如果当前有主题，立即应用
        if (mCurrentTheme != null) {
            view.onThemeChanged(mCurrentTheme);
        }
    }
    
    public void unregister(ThemeableView view) {
        if (view == null) return;
        
        Iterator<WeakReference<ThemeableView>> iterator = mRegisteredViews.iterator();
        while (iterator.hasNext()) {
            ThemeableView registeredView = iterator.next().get();
            if (registeredView == null || registeredView == view) {
                iterator.remove();
            }
        }
    }
    
    public void notifyThemeChanged(ThemeConfig newTheme) {
        if (mIsNotifying) {
            Log.w("ThemeObserver", "主题变更通知正在进行中，跳过重复通知");
            return;
        }
        
        mCurrentTheme = newTheme;
        mIsNotifying = true;
        
        // 延迟执行，避免在布局测量期间更新UI
        mMainHandler.postDelayed(() -> {
            performThemeUpdate(newTheme);
            mIsNotifying = false;
        }, 16); // 一帧后执行
    }
    
    private void performThemeUpdate(ThemeConfig newTheme) {
        Iterator<WeakReference<ThemeableView>> iterator = mRegisteredViews.iterator();
        int updatedCount = 0;
        int removedCount = 0;
        
        while (iterator.hasNext()) {
            WeakReference<ThemeableView> ref = iterator.next();
            ThemeableView view = ref.get();
            
            if (view == null) {
                iterator.remove();
                removedCount++;
                continue;
            }
            
            // 检查View是否还附加在窗口上
            if (isViewAttached(view)) {
                try {
                    view.onThemeChanged(newTheme);
                    updatedCount++;
                } catch (Exception e) {
                    Log.e("ThemeObserver", "更新主题时发生异常: " + view.getClass().getSimpleName(), e);
                    iterator.remove();
                }
            } else {
                // View已分离，移除引用
                iterator.remove();
                removedCount++;
            }
        }
        
        Log.d("ThemeObserver", String.format("主题更新完成: 更新%d个视图, 移除%d个无效引用", 
            updatedCount, removedCount));
        
        // 如果无效引用过多，触发垃圾回收
        if (removedCount > 10) {
            System.gc();
        }
    }
    
    private boolean isViewAttached(ThemeableView view) {
        if (view instanceof View) {
            View v = (View) view;
            return v.getContext() != null && v.isAttachedToWindow();
        }
        return true;
    }
    
    public void clear() {
        mRegisteredViews.clear();
    }
    
    public int getRegisteredViewCount() {
        int count = 0;
        for (WeakReference<ThemeableView> ref : mRegisteredViews) {
            if (ref.get() != null) {
                count++;
            }
        }
        return count;
    }
    
    // 批量注册多个视图
    public void registerAll(List<ThemeableView> views) {
        if (views == null || views.isEmpty()) return;
        
        for (ThemeableView view : views) {
            register(view);
        }
    }
    
    // 批量取消注册多个视图
    public void unregisterAll(List<ThemeableView> views) {
        if (views == null || views.isEmpty()) return;
        
        for (ThemeableView view : views) {
            unregister(view);
        }
    }
    
    // 获取当前主题
    public ThemeConfig getCurrentTheme() {
        return mCurrentTheme;
    }
}