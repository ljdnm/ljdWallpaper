package com.android.launcher3.wallpaper;

public class ImageItem {
    public static final int TYPE_IMAGE = 0;
    public static final int TYPE_PAG = 1;
    public static final int TYPE_RESOURCE = 2; // 新增资源类型
    
    private String filePath;
    private int type;
    private String title;
    private Integer resourceId; // 新增资源ID字段
    
    // 文件构造方法
    public ImageItem(String filePath, int type, String title) {
        this.filePath = filePath;
        this.type = type;
        this.title = title;
        this.resourceId = null;
    }
    
    // 资源构造方法
    public ImageItem(int resourceId, String title) {
        this.resourceId = resourceId;
        this.type = TYPE_RESOURCE;
        this.title = title;
        this.filePath = null;
    }
    
    public static int getFileType(String filePath) {
        if (filePath.toLowerCase().endsWith(".pag")) {
            return TYPE_PAG;
        } else {
            return TYPE_IMAGE;
        }
    }
    
    // Getter方法
    public String getFilePath() { return filePath; }
    public int getType() { return type; }
    public String getTitle() { return title; }
    public Integer getResourceId() { return resourceId; }
    public boolean isResource() { return resourceId != null; }
}