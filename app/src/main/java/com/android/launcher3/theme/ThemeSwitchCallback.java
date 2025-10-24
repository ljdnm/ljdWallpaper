package com.android.launcher3.theme;

/**
 * 主题切换回调接口
 */
public interface ThemeSwitchCallback {
    /**
     * 主题切换成功
     */
    void onSwitchSuccess();
    
    /**
     * 主题切换失败
     * @param error 错误信息
     */
    void onSwitchFailed(String error);
    
    /**
     * 主题切换进度更新
     * @param progress 进度 0-100
     * @param message 进度信息
     */
    default void onSwitchProgress(int progress, String message) {
        // 默认空实现，子类可选择重写
    }
    
    /**
     * 主题切换开始
     */
    default void onSwitchStart() {
        // 默认空实现，子类可选择重写
    }
}

