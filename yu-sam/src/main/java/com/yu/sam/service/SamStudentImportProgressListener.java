package com.yu.sam.service;

/**
 * 学籍导入逐行进度回调。同步入口使用 NOOP，异步入口接入通用任务进度。
 */
@FunctionalInterface
public interface SamStudentImportProgressListener
{
    SamStudentImportProgressListener NOOP = (processed, total) ->
    {
    };

    void onProgress(int processed, int total);
}
