package com.android.launcher3.theme;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.android.launcher3.MyApplication;
import com.google.android.material.snackbar.Snackbar;

/**
 * 消息显示工具类
 */
public class MessageUtils {
    private static final String TAG = "MessageUtils";

    public static void showSuccessMessage( String message) {
        if (message == null) {
            return;
        }
        showSuccessMessage(MyApplication.getInstance(), message);
    }
    /**
     * 显示成功消息
     */
    public static void showSuccessMessage(Context context, String message) {
        if (context == null || message == null) {
            return;
        }
        
        MainThread.post(() -> {
            try {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
                Log.i(TAG, "成功消息: " + message);
            } catch (Exception e) {
                Log.e(TAG, "显示成功消息失败", e);
            }
        });
    }
    public static void showErrorMessage( String message) {
        if (message == null) {
            return;
        }
        showErrorMessage(MyApplication.getInstance(), message);
    }
    /**
     * 显示错误消息
     */
    public static void showErrorMessage(Context context, String message) {
        if (context == null || message == null) {
            return;
        }
        
        MainThread.post(() -> {
            try {
                // 使用更醒目的Toast样式
                Toast toast = Toast.makeText(context, message, Toast.LENGTH_LONG);
                
                // 可以设置Toast的背景颜色（可选）
                try {
                    View view = toast.getView();
                    if (view != null) {
                        view.setBackgroundColor(0xCCFF4444); // 半透明红色背景
                        TextView textView = view.findViewById(android.R.id.message);
                        if (textView != null) {
                            textView.setTextColor(Color.WHITE);
                        }
                    }
                } catch (Exception e) {
                    // 忽略样式设置异常，使用默认Toast
                }
                
                toast.show();
                Log.e(TAG, "错误消息: " + message);
            } catch (Exception e) {
                Log.e(TAG, "显示错误消息失败", e);
            }
        });
    }
    
    /**
     * 显示进度消息
     */
    public static void showProgressMessage(Context context, String message) {
        if (context == null || message == null) {
            return;
        }
        
        MainThread.post(() -> {
            try {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
                Log.d(TAG, "进度消息: " + message);
            } catch (Exception e) {
                Log.e(TAG, "显示进度消息失败", e);
            }
        });
    }
    
    /**
     * 显示Snackbar消息（需要CoordinatorLayout）
     */
    public static void showSnackbar(View view, String message) {
        if (view == null || message == null) {
            return;
        }
        
        MainThread.post(() -> {
            try {
                Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG);
                snackbar.show();
            } catch (Exception e) {
                Log.e(TAG, "显示Snackbar失败", e);
                // 回退到Toast
                showErrorMessage(view.getContext(), message);
            }
        });
    }
    
    /**
     * 显示带动作的Snackbar
     */
    public static void showSnackbarWithAction(View view, String message, String actionText, 
                                             View.OnClickListener actionListener) {
        if (view == null || message == null) {
            return;
        }
        
        MainThread.post(() -> {
            try {
                Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG);
                if (actionText != null && actionListener != null) {
                    snackbar.setAction(actionText, actionListener);
                }
                snackbar.show();
            } catch (Exception e) {
                Log.e(TAG, "显示带动作的Snackbar失败", e);
            }
        });
    }
    
    /**
     * 显示对话框消息
     */
    public static void showDialogMessage(Context context, String title, String message) {
        if (context == null || message == null) {
            return;
        }
        
        MainThread.post(() -> {
            try {
                AlertDialog.Builder builder = new AlertDialog.Builder(context);
                if (title != null) {
                    builder.setTitle(title);
                }
                builder.setMessage(message);
                builder.setPositiveButton("确定", null);
                builder.show();
            } catch (Exception e) {
                Log.e(TAG, "显示对话框失败", e);
                showErrorMessage(context, message);
            }
        });
    }
}