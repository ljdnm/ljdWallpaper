package com.android.launcher3.wallpaper;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.AssetManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.ImageView;

import androidx.annotation.Nullable;

//import com.bumptech.glide.Glide;
//import com.lion.themeshop.Constants;
//import com.lion.themeshop.R;
//import com.lion.themeshop.entity.ExitAppEntity;
//import com.lion.themeshop.entity.SystemInfo;
//import com.lion.themeshop.entity.SystemItem;
//import com.lion.themeshop.tools.CommonUtils;
//import com.lion.themeshop.tools.FullscreenUtils;
//import com.lion.themeshop.tools.GsonUtil;
//import com.lion.themeshop.tools.LionLog;
//import com.lion.themeshop.ui.BaseActivity;
//import org.greenrobot.eventbus.Subscribe;
//import org.greenrobot.eventbus.ThreadMode;
//import org.libpag.PAGFile;
//import org.libpag.PAGImageView;
//
//import java.io.File;
//import java.io.FileOutputStream;
//import java.io.InputStream;
//import java.util.ArrayList;
//import java.util.List;

public class TestActivity extends Activity {
//    public static final String TAG = "TestActivity";
//
//    public static void start(Context context) {
//        Intent intent = new Intent(context, TestActivity.class);
//        context.startActivity(intent);
//    }
//
//    @Subscribe(threadMode = ThreadMode.MAIN)
//    public void onMessageEvent(ExitAppEntity event) {
//        finish();
//    }
//
//    @Override
//    protected void onCreate(@Nullable Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_test);
//        FullscreenUtils.setFullscreen(this.getWindow(), true, true);
//        copyFile();
//        init();
//    }
//
//    private void init() {
//        Uri uri = Uri.parse("file:///sdcard/LionWallpaper/108.png");
//        Glide.with(TestActivity.this)
//                .load(uri)
//                .into((ImageView) findViewById(R.id.img1));
//
//        PAGImageView pagImageView = findViewById(R.id.img2);
//        PAGFile pagFile = PAGFile.Load(getAssets(), "1260.pag");
//        pagImageView.setComposition(pagFile);
//        pagImageView.setRepeatCount(-1);
//        pagImageView.play();
//
//        //测试设置内置壁纸
//        findViewById(R.id.set_default1).setOnClickListener(v -> {
//            if (CommonUtils.isFastDoubleClick()) return;
//            setWallpaper("/example/path1", 1, 0);
//        });
//
//        //测试设置内置壁纸
//        findViewById(R.id.set_default2).setOnClickListener(v -> {
//            if (CommonUtils.isFastDoubleClick()) return;
//            setWallpaper("/example/path2", 2, 0);
//        });
//
//        //测试设置内置壁纸
//        findViewById(R.id.set_default3).setOnClickListener(v -> {
//            if (CommonUtils.isFastDoubleClick()) return;
//            setWallpaper("/example/path3", 3, 0);
//        });
//
//        //测试设置在线静态壁纸
//        findViewById(R.id.set_png).setOnClickListener(v -> {
//            if (CommonUtils.isFastDoubleClick()) return;
//            setWallpaper("/sdcard/LionWallpaper/108.png", 0, 0);
//        });
//
//        //测试设置在线动态壁纸
//        findViewById(R.id.set_pag).setOnClickListener(v -> {
//            if (CommonUtils.isFastDoubleClick()) return;
//            setWallpaper("/sdcard/LionWallpaper/1260.pag", 0, 1);
//        });
//
//        //测试删除在线静态壁纸
//        findViewById(R.id.delete_png).setOnClickListener(v -> {
//            if (CommonUtils.isFastDoubleClick()) return;
//            deleteWallpaper("/sdcard/LionWallpaper/108.png", 0);
//        });
//
//        //测试删除在线动态壁纸
//        findViewById(R.id.delete_pag).setOnClickListener(v -> {
//            if (CommonUtils.isFastDoubleClick()) return;
//            deleteWallpaper("/sdcard/LionWallpaper/1260.pag", 1);
//        });
//    }
//
//    //初始化，将asset下面的图片和pag动图拷贝到sdcard中，模拟商城下载后的流程
//    private void copyFile() {
//        File desktopPath = new File("/sdcard/LionWallpaper");
//        if (!desktopPath.exists()) {
//            desktopPath.mkdir();
//        }
//
//        try {
//            File file = new File("/sdcard/LionWallpaper/" + "108.png");
//            if (!file.exists()) {
//                AssetManager manager = this.getAssets();
//                if (manager == null) return;
//                InputStream is = manager.open("108.png");
//                FileOutputStream fos = new FileOutputStream(file);
//                byte[] buffer = new byte[1024];
//                int byteCount;
//                while ((byteCount = is.read(buffer)) != -1) {
//                    fos.write(buffer, 0, byteCount);
//                }
//                fos.flush();
//                is.close();
//                fos.close();
//            }
//
//
//            File file2 = new File("/sdcard/LionWallpaper/" + "1260.pag");
//            if (!file2.exists()) {
//                AssetManager manager2 = this.getAssets();
//                if (manager2 == null) return;
//                InputStream is2 = manager2.open("1260.pag");
//                FileOutputStream fos2 = new FileOutputStream(file2);
//                byte[] buffer2 = new byte[1024];
//                int byteCount2;
//                while ((byteCount2 = is2.read(buffer2)) != -1) {
//                    fos2.write(buffer2, 0, byteCount2);
//                }
//                fos2.flush();
//                is2.close();
//                fos2.close();
//            }
//        } catch (Exception e) {
//            e.printStackTrace();
//        }
//    }
//
//    private void setWallpaper(String path, int type, int format) {
//        String content = Settings.Global.getString(this.getContentResolver(), Constants.KEY_WALLPAPER);
//        LionLog.e(TAG, "set_pag old data :  " + content);
//        if (TextUtils.isEmpty(content)) {
//            SystemInfo saver = new SystemInfo();
//            List<SystemItem> list = new ArrayList<>();
//            SystemItem item = new SystemItem();
//            item.setPath(path);
//            item.setType(type);
//            item.setFormat(format);
//            list.add(item);
//            saver.setList(list);
//            String saverData = GsonUtil.BeanToJson(saver);
//            LionLog.e(TAG, "set_pag save item :  " + saverData);
//            Settings.Global.putString(getContentResolver(), Constants.KEY_WALLPAPER, saverData);
//        } else {
//            SystemInfo oldList = GsonUtil.GsonToBean(content, SystemInfo.class);
//            List<SystemItem> list = oldList.getList();
//            LionLog.e(TAG, "set_png list size :  " + list.size());
//            boolean isExist = false;
//            SystemItem tmp = null;
//            for (int i = 0; i < list.size(); i++) {
//                SystemItem item = list.get(i);
//                if (item != null && path.equals(item.getPath())) {
//                    isExist = true;
//                    tmp = list.remove(i);
//                    break;
//                }
//            }
//            if (isExist) {
//                list.add(0, tmp);
//            } else {
//                SystemItem item = new SystemItem();
//                item.setPath(path);
//                item.setType(type);
//                item.setFormat(format);
//                list.add(0, item);
//            }
//            SystemInfo backInfo = new SystemInfo();
//            backInfo.setList(list);
//            String saverData = GsonUtil.BeanToJson(backInfo);
//            LionLog.e(TAG, "saverOnlineSaver save new :  " + saverData);
//            Settings.Global.putString(getContentResolver(), Constants.KEY_WALLPAPER, saverData);
//        }
//
//        //发送广播
//        Intent intent = new Intent();
//        intent.setAction("com.lion.themeshop.action.set_wallpaper");
//        intent.putExtra("path", path);
//        intent.putExtra("type", type);
//        intent.putExtra("format", format);
//        sendBroadcast(intent);
//    }
//
//    private void deleteWallpaper(String path, int format) {
//        String content = Settings.Global.getString(this.getContentResolver(), Constants.KEY_WALLPAPER);
//        LionLog.e(TAG, "delete_pag old data :  " + content);
//        if (!TextUtils.isEmpty(content)) {
//            SystemInfo oldList = GsonUtil.GsonToBean(content, SystemInfo.class);
//            List<SystemItem> list = oldList.getList();
//            LionLog.e(TAG, "delete_pag list size :  " + list.size());
//            boolean isExist = false;
//            for (int i = 0; i < list.size(); i++) {
//                SystemItem item = list.get(i);
//                if (item != null && path.equals(item.getPath())) {
//                    isExist = true;
//                    list.remove(i);
//                    break;
//                }
//            }
//            if (isExist) {
//                SystemInfo backInfo = new SystemInfo();
//                backInfo.setList(list);
//                String saverData = GsonUtil.BeanToJson(backInfo);
//                LionLog.e(TAG, "delete_pag save new :  " + saverData);
//                Settings.Global.putString(getContentResolver(), Constants.KEY_WALLPAPER, saverData);
//            }
//        }
//
//        //发送删除广播
//        Intent intent = new Intent();
//        intent.setAction("com.lion.themeshop.action.delete_wallpaper");
//        intent.putExtra("path", path);
//        intent.putExtra("type", 0);
//        intent.putExtra("format", format);
//        sendBroadcast(intent);
//    }
//
//    @Override
//    public void onDestroy() {
//        super.onDestroy();
//    }
}
