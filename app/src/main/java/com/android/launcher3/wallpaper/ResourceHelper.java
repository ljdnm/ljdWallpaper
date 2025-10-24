package com.android.launcher3.wallpaper;

import android.content.Context;

public class ResourceHelper {
    
    /**
     * 自动检测资源ID，优先mipmap后drawable
     */
    public static int findResourceId(Context context, String resourceName) {
        // 先尝试在mipmap中查找
        int mipmapId = context.getResources().getIdentifier(resourceName, "mipmap", context.getPackageName());
        if (mipmapId != 0) {
            return mipmapId;
        }
        
        // 再尝试在drawable中查找
        int drawableId = context.getResources().getIdentifier(resourceName, "drawable", context.getPackageName());
        if (drawableId != 0) {
            return drawableId;
        }
        
        return 0; // 未找到
    }
}