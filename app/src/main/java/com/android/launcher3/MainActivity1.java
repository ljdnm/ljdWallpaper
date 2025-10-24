package com.android.launcher3;

import android.content.res.TypedArray;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.android.launcher3.adapter.ImageGroupPagerAdapter;


public class MainActivity1 extends AppCompatActivity {
    private ViewPager2 viewPager2;
    private LinearLayout indicatorLayout;
    private ImageGroupPagerAdapter adapter;

    // 当前显示的图片组索引
    private int currentGroupIndex = 0;
    // 当前组内的图片索引
    private int currentImageIndex = 0;

    // 图片组资源ID数组
    private final int[] imageGroupResources = {
            R.array.image_group_1,
            R.array.image_group_2,
            R.array.image_group_3
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main1);

        initViews();
        setupViewPager();
        setupIndicators();
    }

    private void initViews() {
        viewPager2 = findViewById(R.id.viewPager2);
        indicatorLayout = findViewById(R.id.indicatorLayout);
    }

    private void setupViewPager() {
        // 获取第一组图片
        TypedArray firstGroupImages = getResources().obtainTypedArray(imageGroupResources[0]);
        int[] currentImageResources = new int[firstGroupImages.length()];
        for (int i = 0; i < firstGroupImages.length(); i++) {
            currentImageResources[i] = firstGroupImages.getResourceId(i, 0);
        }
        firstGroupImages.recycle();

        adapter = new ImageGroupPagerAdapter(currentImageResources);
        viewPager2.setAdapter(adapter);

        // 设置页面变换效果，增强滑动反馈
        viewPager2.setPageTransformer(new DepthPageTransformer());

        // 监听页面切换
        viewPager2.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicators(position);
                currentImageIndex = position;
            }

            @Override
            public void onPageScrollStateChanged(int state) {
                if (state == ViewPager2.SCROLL_STATE_IDLE) {
                    // 滑动结束后检查是否需要切换到下一组图片
                    checkGroupSwitch();
                }
            }
        });
    }

    private void setupIndicators() {
        indicatorLayout.removeAllViews();

        int groupCount = imageGroupResources.length;
        for (int i = 0; i < groupCount; i++) {
            ImageView indicator = new ImageView(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    16, 16
            );
            params.setMargins(8, 0, 8, 0);
            indicator.setLayoutParams(params);
            indicator.setBackgroundResource(R.drawable.indicator_selector);
            indicator.setSelected(i == currentGroupIndex);
            indicator.setTag(i);

            // 点击指示器切换图片组
            indicator.setOnClickListener(v -> {
                int groupIndex = (int) v.getTag();
                switchToImageGroup(groupIndex);
            });

            indicatorLayout.addView(indicator);
        }
    }

    private void updateIndicators(int position) {
        for (int i = 0; i < indicatorLayout.getChildCount(); i++) {
            View indicator = indicatorLayout.getChildAt(i);
            indicator.setSelected(i == currentGroupIndex);
        }
    }

    private void checkGroupSwitch() {
        // 如果滑动到最后一页，准备切换到下一组
        if (currentImageIndex == adapter.getItemCount() - 1) {
            // 这里可以添加一些逻辑来判断是否真的需要切换组
            // 例如根据滑动速度、位置等
            switchToNextGroup();
        }
    }

    private void switchToNextGroup() {
        currentGroupIndex = (currentGroupIndex + 1) % imageGroupResources.length;
        switchToImageGroup(currentGroupIndex);
    }

    private void switchToImageGroup(int groupIndex) {
        currentGroupIndex = groupIndex;
        currentImageIndex = 0;

        // 获取新组的图片资源
        TypedArray newGroupImages = getResources().obtainTypedArray(imageGroupResources[groupIndex]);
        int[] newImageResources = new int[newGroupImages.length()];
        for (int i = 0; i < newGroupImages.length(); i++) {
            newImageResources[i] = newGroupImages.getResourceId(i, 0);
        }
        newGroupImages.recycle();

        // 更新适配器
        adapter.updateImages(newImageResources);
        viewPager2.setCurrentItem(0, true);
        updateIndicators(0);
    }

    // 自定义页面变换效果
    private static class DepthPageTransformer implements ViewPager2.PageTransformer {
        private static final float MIN_SCALE = 0.75f;

        @Override
        public void transformPage(@NonNull View page, float position) {
            int pageWidth = page.getWidth();

            if (position < -1) { // [-Infinity,-1)
                page.setAlpha(0f);
            } else if (position <= 0) { // [-1,0]
                page.setAlpha(1f);
                page.setTranslationX(0f);
                page.setScaleX(1f);
                page.setScaleY(1f);
            } else if (position <= 1) { // (0,1]
                page.setAlpha(1 - position);
                page.setTranslationX(pageWidth * -position);

                float scaleFactor = MIN_SCALE + (1 - MIN_SCALE) * (1 - Math.abs(position));
                page.setScaleX(scaleFactor);
                page.setScaleY(scaleFactor);
            } else { // (1,+Infinity]
                page.setAlpha(0f);
            }
        }
    }
//    private AppBarConfiguration appBarConfiguration;
//    private ActivityMainBinding binding;
//
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//
//        binding = ActivityMainBinding.inflate(getLayoutInflater());
//        setContentView(binding.getRoot());
//
//        setSupportActionBar(binding.toolbar);
//
//        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
//        appBarConfiguration = new AppBarConfiguration.Builder(navController.getGraph()).build();
//        NavigationUI.setupActionBarWithNavController(this, navController, appBarConfiguration);
//
//        binding.fab.setOnClickListener(new View.OnClickListener() {
//            @Override
//            public void onClick(View view) {
//                Snackbar.make(view, "Replace with your own action", Snackbar.LENGTH_LONG)
//                        .setAnchorView(R.id.fab)
//                        .setAction("Action", null).show();
//            }
//        });
//    }
//
//    @Override
//    public boolean onSupportNavigateUp() {
//        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_content_main);
//        return NavigationUI.navigateUp(navController, appBarConfiguration)
//                || super.onSupportNavigateUp();
//    }
}