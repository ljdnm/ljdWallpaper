package com.android.launcher3.theme;

import android.os.Parcel;
import android.os.Parcelable;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ThemeItem {
        private String themeId;
        private String themeName;
        private String themePath;
        private String previewImagePath;
        private String author;
        private String version;
        private long fileSize;
        private long downloadTime;
        private boolean isDownloaded;
        private boolean isApplied;
        private boolean isLocal;
        private float rating;
        private int downloadCount;
        private String description;
        private String category;
        private Map<String, Object> themeProperties;
        private ThemeConfig themeConfig;

        public ThemeItem() {
            themeProperties = new HashMap<>();
        }

        // Getters and Setters
        public String getThemeId() { return themeId; }
        public void setThemeId(String themeId) { this.themeId = themeId; }

        public String getThemeName() { return themeName; }
        public void setThemeName(String themeName) { this.themeName = themeName; }

        public String getThemePath() { return themePath; }
        public void setThemePath(String themePath) { this.themePath = themePath; }

        public String getPreviewImagePath() { return previewImagePath; }
        public void setPreviewImagePath(String previewImagePath) { this.previewImagePath = previewImagePath; }

        public String getAuthor() { return author; }
        public void setAuthor(String author) { this.author = author; }

        public String getVersion() { return version; }
        public void setVersion(String version) { this.version = version; }

        public long getFileSize() { return fileSize; }
        public void setFileSize(long fileSize) { this.fileSize = fileSize; }

        public long getDownloadTime() { return downloadTime; }
        public void setDownloadTime(long downloadTime) { this.downloadTime = downloadTime; }

        public boolean isDownloaded() { return isDownloaded; }
        public void setDownloaded(boolean downloaded) { isDownloaded = downloaded; }

        public boolean isApplied() { return isApplied; }
        public void setApplied(boolean applied) { isApplied = applied; }

        public boolean isLocal() { return isLocal; }
        public void setLocal(boolean local) { isLocal = local; }

        public float getRating() { return rating; }
        public void setRating(float rating) { this.rating = rating; }

        public int getDownloadCount() { return downloadCount; }
        public void setDownloadCount(int downloadCount) { this.downloadCount = downloadCount; }

        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }

        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }

        public Map<String, Object> getThemeProperties() { return themeProperties; }
        public void setThemeProperties(Map<String, Object> themeProperties) {
            this.themeProperties = themeProperties;
        }

        public ThemeConfig getThemeConfig() { return themeConfig; }
        public void setThemeConfig(ThemeConfig themeConfig) { this.themeConfig = themeConfig; }

        // 实用方法
        public String getFormattedFileSize() {
            if (fileSize < 1024) {
                return fileSize + " B";
            } else if (fileSize < 1024 * 1024) {
                return String.format("%.1f KB", fileSize / 1024.0);
            } else {
                return String.format("%.1f MB", fileSize / (1024.0 * 1024.0));
            }
        }

        public String getFormattedDownloadTime() {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            return sdf.format(new Date(downloadTime));
        }

        public boolean isValid() {
            return themeId != null && !themeId.isEmpty() &&
                    themeName != null && !themeName.isEmpty() &&
                    themePath != null && new File(themePath).exists();
        }

        public void loadThemeConfig() {
            if (themeConfig == null && themePath != null) {
                themeConfig = ThemeConfig.loadFromPath(themePath);
            }
        }

        public void updateAppliedStatus() {
            ThemeConfig currentTheme = ThemeManager.getInstance().getCurrentTheme();
            isApplied = currentTheme != null && currentTheme.getThemeId().equals(themeId);
        }

        // Parcelable 实现（用于Activity间传递）
        public  final Parcelable.Creator<ThemeItem> CREATOR = new Parcelable.Creator<ThemeItem>() {
            @Override
            public ThemeItem createFromParcel(Parcel in) {
                return new ThemeItem(in);
            }

            @Override
            public ThemeItem[] newArray(int size) {
                return new ThemeItem[size];
            }
        };

        protected ThemeItem(Parcel in) {
            themeId = in.readString();
            themeName = in.readString();
            themePath = in.readString();
            previewImagePath = in.readString();
            author = in.readString();
            version = in.readString();
            fileSize = in.readLong();
            downloadTime = in.readLong();
            isDownloaded = in.readByte() != 0;
            isApplied = in.readByte() != 0;
            isLocal = in.readByte() != 0;
            rating = in.readFloat();
            downloadCount = in.readInt();
            description = in.readString();
            category = in.readString();
            themeProperties = in.readHashMap(getClass().getClassLoader());
        }

        public void writeToParcel(Parcel dest, int flags) {
            dest.writeString(themeId);
            dest.writeString(themeName);
            dest.writeString(themePath);
            dest.writeString(previewImagePath);
            dest.writeString(author);
            dest.writeString(version);
            dest.writeLong(fileSize);
            dest.writeLong(downloadTime);
            dest.writeByte((byte) (isDownloaded ? 1 : 0));
            dest.writeByte((byte) (isApplied ? 1 : 0));
            dest.writeByte((byte) (isLocal ? 1 : 0));
            dest.writeFloat(rating);
            dest.writeInt(downloadCount);
            dest.writeString(description);
            dest.writeString(category);
            dest.writeMap(themeProperties);
        }

        public int describeContents() {
            return 0;
        }
    }