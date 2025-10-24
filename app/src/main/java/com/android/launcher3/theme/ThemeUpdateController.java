package com.android.launcher3.theme;

import android.os.Handler;
import android.os.Looper;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class ThemeUpdateController {
    private List<WeakReference<ThemeableTextView>> mRegisteredViews = new ArrayList<>();
    private Handler mMainHandler = new Handler(Looper.getMainLooper());
    private Runnable mUpdateRunnable;
    
    public void notifyThemeChanged(ThemeConfig newTheme) {
        // 取消未执行的更新
        if (mUpdateRunnable != null) {
            mMainHandler.removeCallbacks(mUpdateRunnable);
        }
        
        mUpdateRunnable = () -> {
            Iterator<WeakReference<ThemeableTextView>> iterator = mRegisteredViews.iterator();
            while (iterator.hasNext()) {
                ThemeableTextView view = iterator.next().get();
                if (view != null) {
                    view.onThemeChanged(newTheme);
                } else {
                    iterator.remove();
                }
            }
        };
        
        // 延迟批量更新，避免卡顿
        mMainHandler.postDelayed(mUpdateRunnable, 16); // 一帧后执行
    }
}