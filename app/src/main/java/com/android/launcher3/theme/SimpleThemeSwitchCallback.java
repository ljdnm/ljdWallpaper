package com.android.launcher3.theme;

/**
 * 简单的主题切换回调适配器
 */
public abstract class SimpleThemeSwitchCallback implements ThemeSwitchCallback {
    @Override
    public void onSwitchProgress(int progress, String message) {
        // 空实现
    }
    
    @Override
    public void onSwitchStart() {
        // 空实现
    }
}