package com.android.launcher3.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.android.launcher3.R;

public class ImageGroupPagerAdapter extends RecyclerView.Adapter<ImageGroupPagerAdapter.ViewHolder> {
    
    private int[] imageResources;
    
    public ImageGroupPagerAdapter(int[] imageResources) {
        this.imageResources = imageResources;
    }
    
    public void updateImages(int[] newImageResources) {
        this.imageResources = newImageResources;
        notifyDataSetChanged();
    }
    
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_pager, parent, false);
        return new ViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(imageResources[position], position);
    }
    
    @Override
    public int getItemCount() {
        return imageResources.length;
    }
    
    static class ViewHolder extends RecyclerView.ViewHolder {
        private ImageView ivBackground;
        private TextView tvTitle;
        
        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivBackground = itemView.findViewById(R.id.ivBackground);
            tvTitle = itemView.findViewById(R.id.tvTitle);
        }
        
        public void bind(int imageResource, int position) {
            ivBackground.setImageResource(imageResource);
            tvTitle.setText("图片 " + (position + 1));
        }
    }
}