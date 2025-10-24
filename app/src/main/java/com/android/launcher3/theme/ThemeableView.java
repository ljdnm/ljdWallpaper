package com.android.launcher3.theme;

/**
 * 主题化视图接口 - 所有支持主题切换的View都应该实现此接口
 */
public interface ThemeableView {
    
    /**
     * 当主题发生变化时调用
     * 
     * @param newTheme 新的主题配置
     */
    void onThemeChanged(ThemeConfig newTheme);
    
    /**
     * 获取视图的主题键（用于标识和调试）
     * 
     * @return 主题键
     */
    default String getThemeKey() {
        return getClass().getSimpleName() + "_" + System.identityHashCode(this);
    }
    
    /**
     * 检查主题是否已应用
     * 
     * @return true如果主题已应用，false否则
     */
    default boolean isThemeApplied() {
        return false;
    }
    
    /**
     * 应用当前主题（手动触发）
     */
    default void applyCurrentTheme() {
        ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
        if (currentTheme != null) {
            onThemeChanged(currentTheme);
        }
    }
    
    /**
     * 重置主题应用状态
     */
    default void resetThemeApplied() {
        // 默认空实现
    }
}