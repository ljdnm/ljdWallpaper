package com.android.launcher3.theme;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.Collection;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 主线程工具类，用于在UI线程执行任务
 */
public class MainThread {
    private static final String TAG = "MainThread";
    private static Handler sMainHandler;
    private static volatile boolean sIsMainThreadInitialized = false;
    
    // 初始化主线程Handler
    private static void ensureInitialized() {
        if (!sIsMainThreadInitialized) {
            synchronized (MainThread.class) {
                if (!sIsMainThreadInitialized) {
                    sMainHandler = new Handler(Looper.getMainLooper());
                    sIsMainThreadInitialized = true;
                }
            }
        }
    }
    
    /**
     * 在主线程执行任务
     */
    public static void post(Runnable runnable) {
        if (runnable == null) return;
        
        ensureInitialized();
        
        if (isMainThread()) {
            // 如果已经在主线程，直接执行
            try {
                runnable.run();
            } catch (Exception e) {
                Log.e(TAG, "执行主线程任务时发生异常", e);
            }
        } else {
            // 在子线程，post到主线程
            sMainHandler.post(runnable);
        }
    }
    
    /**
     * 在主线程延迟执行任务
     */
    public static void postDelayed(Runnable runnable, long delayMillis) {
        if (runnable == null) return;
        
        ensureInitialized();
        sMainHandler.postDelayed(runnable, delayMillis);
    }
    
    /**
     * 在主线程执行任务并等待完成
     */
    public static void postAndWait(final Runnable runnable) {
        if (runnable == null) return;
        
        if (isMainThread()) {
            // 如果已经在主线程，直接执行
            runnable.run();
        } else {
            // 在子线程，使用CountDownLatch等待
            final CountDownLatch latch = new CountDownLatch(1);
            
            post(() -> {
                try {
                    runnable.run();
                } finally {
                    latch.countDown();
                }
            });
            
            try {
                latch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Log.e(TAG, "等待主线程任务时被中断", e);
            }
        }
    }
    
    /**
     * 在主线程执行任务并返回结果
     */
    public static <T> T postAndWait(final Callable<T> callable) {
        if (callable == null) return null;
        
        if (isMainThread()) {
            // 如果已经在主线程，直接执行
            try {
                return callable.call();
            } catch (Exception e) {
                Log.e(TAG, "执行主线程Callable时发生异常", e);
                return null;
            }
        } else {
            // 在子线程，使用FutureTask等待结果
            final FutureTask<T> futureTask = new FutureTask<>(callable);
            
            post(futureTask);
            
            try {
                return futureTask.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Log.e(TAG, "等待主线程任务结果时被中断", e);
                return null;
            } catch (ExecutionException e) {
                Log.e(TAG, "执行主线程任务时发生异常", e);
                return null;
            }
        }
    }
    
    /**
     * 移除未执行的任务
     */
    public static void removeCallbacks(Runnable runnable) {
        if (runnable == null || !sIsMainThreadInitialized) return;
        
        sMainHandler.removeCallbacks(runnable);
    }
    
    /**
     * 检查当前是否在主线程
     */
    public static boolean isMainThread() {
        return Looper.myLooper() == Looper.getMainLooper();
    }
    
    /**
     * 在主线程执行任务，带异常处理
     */
    public static void postSafe(Runnable runnable) {
        post(() -> {
            try {
                runnable.run();
            } catch (Exception e) {
                Log.e(TAG, "执行主线程任务时发生异常", e);
            }
        });
    }
    
    /**
     * 批量提交任务到主线程
     */
    public static void postAll(Collection<Runnable> runnables) {
        if (runnables == null || runnables.isEmpty()) return;
        
        for (Runnable runnable : runnables) {
            post(runnable);
        }
    }
    
    /**
     * 在主线程执行任务，带超时控制
     */
    public static boolean postAndWaitWithTimeout(final Runnable runnable, long timeout, TimeUnit unit) {
        if (runnable == null) return false;
        
        if (isMainThread()) {
            runnable.run();
            return true;
        } else {
            final CountDownLatch latch = new CountDownLatch(1);
            final AtomicBoolean success = new AtomicBoolean(false);
            
            post(() -> {
                try {
                    runnable.run();
                    success.set(true);
                } finally {
                    latch.countDown();
                }
            });
            
            try {
                return latch.await(timeout, unit) && success.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Log.e(TAG, "等待主线程任务时被中断", e);
                return false;
            }
        }
    }
    
    /**
     * 获取主线程Handler
     */
    public static Handler getHandler() {
        ensureInitialized();
        return sMainHandler;
    }
    
    /**
     * 在主线程执行周期性任务
     */
    public static void postPeriodically(Runnable runnable, long intervalMillis) {
        if (runnable == null) return;
        
        ensureInitialized();
        
        Runnable periodicTask = new Runnable() {
            @Override
            public void run() {
                try {
                    runnable.run();
                } catch (Exception e) {
                    Log.e(TAG, "执行周期性任务时发生异常", e);
                }
                // 继续下一次执行
                sMainHandler.postDelayed(this, intervalMillis);
            }
        };
        
        sMainHandler.postDelayed(periodicTask, intervalMillis);
    }
}