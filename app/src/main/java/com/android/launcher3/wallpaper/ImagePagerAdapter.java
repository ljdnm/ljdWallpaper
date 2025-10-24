package com.android.launcher3.wallpaper;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.android.launcher3.R;
import com.bumptech.glide.Glide;
import com.bumptech.glide.request.RequestOptions;
import java.io.File;
import java.util.List;

public class ImagePagerAdapter extends RecyclerView.Adapter<ImagePagerAdapter.ViewHolder> {
    private Context context;
    private List<ImageItem> imageList;
    private OnItemClickListener onItemClickListener;
    
    public interface OnItemClickListener {
        void onItemClick(int position);
        void onItemLongClick(int position);
    }
    
    public ImagePagerAdapter(Context context, List<ImageItem> imageList) {
        this.context = context;
        this.imageList = imageList;
    }
    
    public void setOnItemClickListener(OnItemClickListener listener) {
        this.onItemClickListener = listener;
    }
    
    public void updateData(List<ImageItem> newImageList) {
        this.imageList = newImageList;
        notifyDataSetChanged();
    }

    public void removeItem(int position) {
        if (position >= 0 && position < imageList.size()) {
            ImageItem item = imageList.get(position);
            String itemName = item.getTitle();

            Log.d("ImagePagerAdapter", "开始删除项目: " + itemName + ", 位置: " + position);

            // 清理缓存 - 使用新的方法
            SimpleCacheManager.clearImageCache(context, item);

            // 从数据列表中移除
            imageList.remove(position);
            notifyItemRemoved(position);

            // 更新后续项目的位置
            if (position < imageList.size()) {
                notifyItemRangeChanged(position, imageList.size() - position);
            }

            Log.d("ImagePagerAdapter", "删除完成，剩余项目: " + imageList.size());

            // 如果列表为空，通知Activity
            if (imageList.isEmpty() && onAdapterEmptyListener != null) {
                onAdapterEmptyListener.onAdapterEmpty();
            }
        }
    }

    // 添加适配器空回调接口
    public interface OnAdapterEmptyListener {
        void onAdapterEmpty();
    }

    private OnAdapterEmptyListener onAdapterEmptyListener;

    public void setOnAdapterEmptyListener(OnAdapterEmptyListener listener) {
        this.onAdapterEmptyListener = listener;
    }


    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_image_pager, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ImageItem item = imageList.get(position);
        holder.bind(item, position);
    }
    
    @Override
    public int getItemCount() {
        return imageList.size();
    }

    public class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;
        TextView tvTitle;
        TextView tvType;
        View pagContainer;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.imageView);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvType = itemView.findViewById(R.id.tvType);
            pagContainer = itemView.findViewById(R.id.pagContainer);

            itemView.setOnClickListener(v -> {
                if (onItemClickListener != null) {
                    onItemClickListener.onItemClick(getAdapterPosition());
                }
            });

            itemView.setOnLongClickListener(v -> {
                if (onItemClickListener != null) {
                    onItemClickListener.onItemLongClick(getAdapterPosition());
                    return true;
                }
                return false;
            });
        }

        public void bind(ImageItem item, int position) {
            // 设置基本信息
            tvTitle.setText(item.getTitle());

            if (item.isResource()) {
                // 处理资源图片
                bindResourceItem(item);
            } else if (item.getType() == ImageItem.TYPE_PAG) {
                // 处理PAG文件
                bindPagItem(item);
            } else {
                // 处理普通图片文件
                bindImageItem(item);
            }
        }

        /**
         * 绑定资源图片
         */
        private void bindResourceItem(ImageItem item) {
            tvType.setText("资源图片");
            pagContainer.setVisibility(View.GONE);
            imageView.setVisibility(View.VISIBLE);

            // 使用Glide加载资源图片
            loadResourceWithGlide(item.getResourceId());
        }

        /**
         * 绑定普通图片文件
         */
        private void bindImageItem(ImageItem item) {
            tvType.setText("图片文件");
            pagContainer.setVisibility(View.GONE);
            imageView.setVisibility(View.VISIBLE);

            // 使用Glide加载文件图片
            loadImageWithGlide(item.getFilePath());
        }

        /**
         * 绑定PAG文件
         */
        private void bindPagItem(ImageItem item) {
            tvType.setText("PAG动画");
            pagContainer.setVisibility(View.VISIBLE);
            imageView.setVisibility(View.GONE);

            // 加载PAG动画
            loadPagAnimation(item.getFilePath());
        }

        /**
         * 使用Glide加载资源图片
         */
        private void loadResourceWithGlide(int resourceId) {
            RequestOptions options = new RequestOptions()
                    .override(1080, 1920)
                    .centerInside();

            Glide.with(context)
                    .load(resourceId)
                    .apply(options)
                    .into(imageView);
        }

        /**
         * 安全地加载文件图片
         */
        private void loadImageWithGlide(String filePath) {
            if (!FileAccessHelper.isFileAccessible(filePath)) {
                Log.e("ImagePagerAdapter", "文件不可访问: " + filePath);
                imageView.setImageResource(android.R.drawable.ic_menu_report_image);
                return;
            }

            RequestOptions options = new RequestOptions()
                    .override(1080, 1920)
                    .centerInside()
                    .error(android.R.drawable.ic_menu_report_image); // 添加错误处理

            try {
                Glide.with(context)
                        .load(new File(filePath))
                        .apply(options)
                        .into(imageView);
            } catch (Exception e) {
                Log.e("ImagePagerAdapter", "Glide加载失败: " + e.getMessage());
                imageView.setImageResource(android.R.drawable.ic_menu_report_image);
            }
        }

        /**
         * 安全地加载PAG动画
         */
        private void loadPagAnimation(String filePath) {
            if (!FileAccessHelper.isFileAccessible(filePath)) {
                Log.e("ImagePagerAdapter", "PAG文件不可访问: " + filePath);
                tvType.setText("PAG动画 - 文件不可访问");
                return;
            }

            try {
                File file = new File(filePath);
                tvType.setText("PAG动画 - " + file.getName());
                // 这里添加实际的PAG加载逻辑
                // 需要集成libpag库
            } catch (Exception e) {
                Log.e("ImagePagerAdapter", "加载PAG失败: " + e.getMessage());
                tvType.setText("PAG动画 - 加载失败");
            }
        }

    }
}