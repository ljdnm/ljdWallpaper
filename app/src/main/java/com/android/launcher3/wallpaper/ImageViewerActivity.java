package com.android.launcher3.wallpaper;

import static com.android.launcher3.wallpaper.PermissionHelper.STORAGE_PERMISSION_REQUEST_CODE;

import android.content.DialogInterface;
import android.content.res.Resources;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.android.launcher3.R;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class ImageViewerActivity extends AppCompatActivity {
    private static final String TAG = "ImageViewerActivity";
    
    private ViewPager2 viewPager;
    private ImagePagerAdapter adapter;
    private List<ImageItem> imageList;
    
    private TextView tvCurrentPosition;
    private TextView tvFileName;
    private TextView tvFileInfo;
    private Button btnDelete;
    
    private int currentPosition = 0;
    
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_image_viewer);
//
//        initViews();
//        initData();
//        setupViewPager();
//        setupListeners();
//    }
@Override
protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    setContentView(R.layout.activity_image_viewer);

    initViews();

    // 检查权限
    if (PermissionHelper.hasStoragePermissions(this)) {
        initData();
        setupViewPager();
    } else {
        requestStoragePermission();
    }

    setupListeners();
    testSpecificDirectory();
}
    private void testSpecificDirectory() {
        String testPath = "/storage/emulated/0/LionWallpaper/111.png";
        File testFile = FileAccessHelper.safeCreateFile(testPath);

        if (testFile != null) {
            Log.d(TAG, "测试文件存在: " + testPath);
            Log.d(TAG, "文件可读: " + testFile.canRead());
            Log.d(TAG, "文件大小: " + testFile.length());
        } else {
            Log.e(TAG, "测试文件不存在或不可访问: " + testPath);
        }
    }
    /**
     * 请求存储权限
     */
    private void requestStoragePermission() {
        PermissionHelper.requestStoragePermissions(this);
    }

    /**
     * 处理权限请求结果
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == STORAGE_PERMISSION_REQUEST_CODE) {
            if (PermissionHelper.allPermissionsGranted(grantResults)) {
                // 权限 granted，初始化数据
                initData();
                setupViewPager();
                Toast.makeText(this, "权限获取成功", Toast.LENGTH_SHORT).show();
            } else {
                // 权限 denied
                Toast.makeText(this, "需要存储权限才能显示SDCard图片", Toast.LENGTH_LONG).show();
                Log.e(TAG, "存储权限被拒绝");
                // 只显示资源图片
                initResourceImagesOnly();
                setupViewPager();
            }
        }
    }

    /**
     * 只初始化资源图片（当没有权限时）
     */
    private void initResourceImagesOnly() {
        imageList = new ArrayList<>();
        addResourceImages();
        Log.d(TAG, "只加载资源图片，共 " + imageList.size() + " 个");
    }
    private void initViews() {
        viewPager = findViewById(R.id.viewPager);
        tvCurrentPosition = findViewById(R.id.tvCurrentPosition);
        tvFileName = findViewById(R.id.tvFileName);
        tvFileInfo = findViewById(R.id.tvFileInfo);
        btnDelete = findViewById(R.id.btnDelete);
    }
    
//    private void initData() {
//        // 模拟数据 - 实际应用中可以从 Intent 获取或扫描目录
//        imageList = new ArrayList<>();
//
////          <item>@drawable/jtbz_zrsg_alphelia</item>
////                <item>@drawable/jtbz_zrsg_crimsono</item>
////                <item>@drawable/jtbz_zrsg_equinoxis</item>
////                <item>@drawable/jtbz_zrsg_harmonia</item>
////                <item>@drawable/jtbz_zrsg_thalassa</item>
////                <item>@drawable/jtbz_zrsg_zephyria</item>
//        // 添加一些示例图片路径
//        String[] sampleImages = {
//            "/sdcard/Pictures/image1.jpg",
//            "/sdcard/Pictures/image2.png",
//            "/sdcard/Pictures/animation1.pag",
//            "/sdcard/Pictures/image3.jpg"
//        };
//
//        for (String path : sampleImages) {
//            int type = ImageItem.getFileType(path);
//            String title = new File(path).getName();
//            imageList.add(new ImageItem(path, type, title));
//        }
//
//        Log.d(TAG, "初始化数据完成，共 " + imageList.size() + " 个文件");
//    }
private void initData() {
    imageList = new ArrayList<>();

    // 添加本地资源图片
    addResourceImages();

    // 添加SDCard图片（使用新的安全方法）
    addSdcardImagesSafely();

    Log.d(TAG, "初始化数据完成，共 " + imageList.size() + " 个文件");
}

    /**
     * 安全地添加SDCard图片
     */
    private void addSdcardImagesSafely() {
        if (!PermissionHelper.hasStoragePermissions(this)) {
            Log.w(TAG, "没有存储权限，跳过SDCard图片加载");
            return;
        }

        List<String> imagePaths = FileAccessHelper.getImageFiles(this);

        int addedCount = 0;
        for (String path : imagePaths) {
            if (FileAccessHelper.isFileAccessible(path)) {
                int type = ImageItem.getFileType(path);
                String title = new File(path).getName();
                ImageItem item = new ImageItem(path, type, title);
                imageList.add(item);
                addedCount++;
                Log.d(TAG, "成功添加SDCard图片: " + title);
            } else {
                Log.w(TAG, "文件不可访问，跳过: " + path);
            }
        }

        Log.d(TAG, "成功添加了 " + addedCount + " 个SDCard图片");
    }

    /**
     * 添加本地资源图片
     */
    private void addResourceImages() {
        // 方法1: 直接添加资源ID
        int[] resourceIds = {
                R.drawable.jtbz_zrsg_alphelia,
                R.drawable.jtbz_zrsg_crimsono,
                R.drawable.jtbz_zrsg_equinoxis,
                R.drawable.jtbz_zrsg_harmonia,
                R.drawable.jtbz_zrsg_thalassa,
                R.drawable.jtbz_zrsg_zephyria
        };

        String[] resourceNames = {
                "阿尔菲莉亚",
                "克里姆森",
                "伊奎诺克西斯",
                "哈莫尼亚",
                "塔拉萨",
                "泽菲莉亚"
        };

        for (int i = 0; i < resourceIds.length; i++) {
            ImageItem item = new ImageItem(resourceIds[i], resourceNames[i]);
            imageList.add(item);
        }

        Log.d(TAG, "添加了 " + resourceIds.length + " 个资源图片");
    }


    private void addResourceImages1() {
        // 如果资源在mipmap目录中，使用R.mipmap
        int[] resourceIds = {
//                R.mipmap.jtbz_zrsg_alphelia,      // 如果在mipmap目录
//                R.mipmap.jtbz_zrsg_crimsono,      // 如果在mipmap目录
                R.drawable.jtbz_zrsg_equinoxis,   // 如果在drawable目录
                R.drawable.jtbz_zrsg_harmonia,
                R.drawable.jtbz_zrsg_thalassa,
                R.drawable.jtbz_zrsg_zephyria
        };

        String[] resourceNames = {
                "阿尔菲莉亚",
                "克里姆森",
                "伊奎诺克西斯",
                "哈莫尼亚",
                "塔拉萨",
                "泽菲莉亚"
        };

        for (int i = 0; i < resourceIds.length; i++) {
            // 检查资源ID是否有效（不为0）
            if (resourceIds[i] != 0) {
                ImageItem item = new ImageItem(resourceIds[i], resourceNames[i]);
                imageList.add(item);
            }
        }

        Log.d(TAG, "添加了 " + imageList.size() + " 个资源图片");
    }
    /**
     * 添加SDCard图片
     */
    private void addSdcardImages() {
//        String[] sdcardPaths = {
//                "/sdcard/Pictures/image1.jpg",
//                "/sdcard/Pictures/image2.png",
//                "/sdcard/Pictures/animation1.pag",
//                "/sdcard/Pictures/image3.jpg"
//        };
        String[] sdcardPaths = {
                "/sdcard/LionWallpaper/222.jpg",
                "/sdcard/LionWallpaper/111.png",
                "/sdcard/LionWallpaper/red_bmp.pag",
                "/sdcard/LionWallpaper/blue_bmp.pag",
                "/sdcard/LionWallpaper/white_bmp.pag",
                "/sdcard/LionWallpaper/test.jpg"
        };
        int addedCount = 0;
        for (String path : sdcardPaths) {
            // 添加路径空检查
            if (path != null && !path.isEmpty()) {
                File file = new File(path);
                if (file.exists()) {
                    int type = ImageItem.getFileType(path);
                    String title = file.getName();
                    ImageItem item = new ImageItem(path, type, title);
                    imageList.add(item);
                    addedCount++;
                    Log.d(TAG, "添加SDCard图片: " + title);
                } else {
                    Log.d(TAG, "SDCard图片不存在: " + path);
                }
            }
        }

        Log.d(TAG, "成功添加了 " + addedCount + " 个SDCard图片");
    }

    private void setupViewPager() {
        adapter = new ImagePagerAdapter(this, imageList);

        // 设置适配器空回调
        adapter.setOnAdapterEmptyListener(() -> {
            Log.d(TAG, "所有图片已被删除");
            showEmptyMessage();
        });

        // 设置点击监听
        adapter.setOnItemClickListener(new ImagePagerAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(int position) {
                toggleInfoVisibility();
            }

            @Override
            public void onItemLongClick(int position) {
                // 添加位置检查
                if (position >= 0 && position < imageList.size()) {
                    showDeleteConfirmDialog(position);
                } else {
                    Log.e(TAG, "长按位置无效: " + position);
                }
            }
        });

        viewPager.setAdapter(adapter);

        // 页面变化监听（添加异常处理）
        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                try {
                    // 添加边界检查
                    if (position >= 0 && position < imageList.size()) {
                        currentPosition = position;
                        updatePositionInfo();
                        safeUpdateFileInfo();
                    } else {
                        Log.e(TAG, "页面选择位置无效: " + position);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "页面选择回调异常: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        });

        // 初始化显示
        updatePositionInfo();
        safeUpdateFileInfo();
    }
    private void showCacheInfo() {
        String cacheInfo = GlideCacheCleaner.getCacheInfo(this);
        Log.d(TAG, "Glide缓存信息: " + cacheInfo);
    }

    private void showEmptyMessage() {
        runOnUiThread(() -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            builder.setTitle("提示")
                    .setMessage("所有图片已被删除")
                    .setPositiveButton("确定", (dialog, which) -> finish())
                    .setCancelable(false)
                    .show();
        });
    }

    /**
     * 测试缓存清理功能
     */
    private void testCacheFunction() {
        if (!imageList.isEmpty()) {
            String testImage = imageList.get(0).getFilePath();

            // 测试单个缓存清理
            SimpleCacheManager.clearImageCache(this, testImage);

            // 显示缓存信息变化
            new Handler().postDelayed(() -> {
                String cacheInfo = GlideCacheCleaner.getCacheInfo(this);
                Log.d(TAG, "清理后缓存信息: " + cacheInfo);
                Toast.makeText(this, "缓存清理测试完成", Toast.LENGTH_SHORT).show();
            }, 1000);
        }
    }
    private void setupListeners() {
        btnDelete.setOnClickListener(v -> {
            showDeleteConfirmDialog(currentPosition);
        });
    }
    
    private void updatePositionInfo() {
        String positionText = (currentPosition + 1) + " / " + imageList.size();
        tvCurrentPosition.setText(positionText);
    }
    
//    private void updateFileInfo() {
//        if (imageList.isEmpty()) return;
//
//        ImageItem currentItem = imageList.get(currentPosition);
//        tvFileName.setText(currentItem.getTitle());
//
//        String fileInfo = "类型: " + (currentItem.getType() == ImageItem.TYPE_PAG ? "PAG动画" : "图片");
//        File file = new File(currentItem.getFilePath());
//        if (file.exists()) {
//            fileInfo += " | 大小: " + (file.length() / 1024) + "KB";
//        }
//        tvFileInfo.setText(fileInfo);
//    }

    private void safeUpdateFileInfo() {
        try {
            if (imageList == null || imageList.isEmpty()) {
                tvFileName.setText("无图片");
                tvFileInfo.setText("");
                return;
            }

            if (currentPosition < 0 || currentPosition >= imageList.size()) {
                Log.e(TAG, "当前位置无效: " + currentPosition);
                return;
            }

            updateFileInfo();
        } catch (Exception e) {
            Log.e(TAG, "更新文件信息失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
private void updateFileInfo() {
    if (imageList.isEmpty()) {
        tvFileName.setText("无图片");
        tvFileInfo.setText("");
        return;
    }

    ImageItem currentItem = imageList.get(currentPosition);
    tvFileName.setText(currentItem.getTitle());

    if (currentItem.isResource()) {
        // 处理资源图片
        updateResourceFileInfo(currentItem);
    } else {
        // 处理文件图片
        updateLocalFileInfo(currentItem);
    }
}

    /**
     * 更新资源图片信息
     */
    private void updateResourceFileInfo(ImageItem item) {
        String fileInfo = "类型: 资源图片";

        // 尝试获取资源信息
        try {
            Resources resources = getResources();
            String resourceType = resources.getResourceTypeName(item.getResourceId());
            String resourceName = resources.getResourceEntryName(item.getResourceId());
            fileInfo += " | 资源类型: " + resourceType;
            fileInfo += " | 资源名: " + resourceName;
        } catch (Exception e) {
            Log.e(TAG, "获取资源信息失败: " + e.getMessage());
        }

        tvFileInfo.setText(fileInfo);
    }

    /**
     * 更新本地文件信息
     */
    private void updateLocalFileInfo(ImageItem item) {
        String fileInfo = "类型: " + (item.getType() == ImageItem.TYPE_PAG ? "PAG动画" : "图片文件");

        try {
            File file = new File(item.getFilePath());
            if (file.exists()) {
                fileInfo += " | 大小: " + formatFileSize(file.length());
                fileInfo += " | 路径: " + file.getParent();
            } else {
                fileInfo += " | 文件不存在";
            }
        } catch (Exception e) {
            Log.e(TAG, "获取文件信息失败: " + e.getMessage());
            fileInfo += " | 获取信息失败";
        }

        tvFileInfo.setText(fileInfo);
    }

    /**
     * 格式化文件大小
     */
    private String formatFileSize(long size) {
        if (size <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(size) / Math.log10(1024));
        return String.format("%.1f %s", size / Math.pow(1024, digitGroups), units[digitGroups]);
    }
    private void toggleInfoVisibility() {
        View topInfo = findViewById(R.id.topInfoLayout);
        View bottomInfo = findViewById(R.id.bottomIndicator);
        
        if (topInfo.getVisibility() == View.VISIBLE) {
            topInfo.setVisibility(View.GONE);
            bottomInfo.setVisibility(View.GONE);
        } else {
            topInfo.setVisibility(View.VISIBLE);
            bottomInfo.setVisibility(View.VISIBLE);
        }
    }
    
    private void showDeleteConfirmDialog(int position) {
        if (position < 0 || position >= imageList.size()) return;
        
        ImageItem item = imageList.get(position);
        String message = "确定要删除 \"" + item.getTitle() + "\" 的缓存吗？\n\n" +
                        "注意：这只会删除Glide缓存，不会删除原始文件。";
        
        new AlertDialog.Builder(this)
                .setTitle("确认删除")
                .setMessage(message)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        deleteItem(position);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }
    
    private void deleteItem(int position) {
        if (position < 0 || position >= imageList.size()) return;
        
        // 记录删除前的信息
        int oldSize = imageList.size();
        String deletedFileName = imageList.get(position).getTitle();
        
        // 通过适配器删除项目（会自动清理缓存）
        adapter.removeItem(position);
        
        // 更新UI
        if (imageList.isEmpty()) {
            // 所有图片都已删除
            finish();
        } else {
            // 调整当前位置
            if (currentPosition >= imageList.size()) {
                currentPosition = imageList.size() - 1;
            }
            updatePositionInfo();
            updateFileInfo();
            
            Log.d(TAG, "删除成功: " + deletedFileName + 
                      ", 剩余: " + imageList.size() + "/" + oldSize);
        }
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (viewPager != null) {
            viewPager.setAdapter(null);
        }
    }
    
    // 获取当前显示位置（供其他组件使用）
    public int getCurrentPosition() {
        return currentPosition;
    }
    
    // 获取当前显示的图片项
    public ImageItem getCurrentImageItem() {
        if (imageList.isEmpty() || currentPosition < 0 || currentPosition >= imageList.size()) {
            return null;
        }
        return imageList.get(currentPosition);
    }

    private void setupDebugTools() {
        // 在onCreate中调用此方法进行调试
        CacheTestUtil.checkGlideCacheSystem(this);

        // 显示缓存信息
        String cacheSize = SimpleGlideCacheCleaner.getCacheSizeInfo(this);
        Log.d(TAG, "当前Glide缓存大小: " + cacheSize);
    }

    /**
     * 测试缓存清理功能
     */
    private void testCacheCleaning() {
        if (!imageList.isEmpty()) {
            String testFilePath = imageList.get(0).getFilePath();

            // 测试清理单个文件缓存
            SimpleGlideCacheCleaner.clearSingleImageCache(this, testFilePath);

            // 显示清理后的缓存大小
            new Handler().postDelayed(() -> {
                String newCacheSize = SimpleGlideCacheCleaner.getCacheSizeInfo(this);
                Log.d(TAG, "清理后缓存大小: " + newCacheSize);
                Toast.makeText(this, "缓存清理测试完成", Toast.LENGTH_SHORT).show();
            }, 1000);
        }
    }
}