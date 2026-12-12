package com.yu.common.utils.poi;

import java.io.File;
import java.util.UUID;

import com.yu.common.config.RuoYiConfig;
import com.yu.common.utils.file.DownloadOwnershipRegistry;

/**
 * Excel 下载文件工具（A-9：从 {@link ExcelUtil} 拆出的文件名/落盘路径逻辑）。
 *
 * @author yu
 */
final class ExcelDownloadUtils
{
    private ExcelDownloadUtils()
    {
    }

    /**
     * 编码文件名
     */
    static String encodingFilename(String filename)
    {
        return UUID.randomUUID() + "_" + filename + ".xlsx";
    }

    /**
     * 获取下载路径，并登记导出件归属（S-3）。
     *
     * @param filename 文件名称
     */
    static String getAbsoluteFile(String filename)
    {
        String downloadPath = RuoYiConfig.getDownloadPath() + filename;
        File desc = new File(downloadPath);
        if (!desc.getParentFile().exists())
        {
            desc.getParentFile().mkdirs();
        }
        // S-3：下载目录是全局共享区，文件一旦落盘就与请求无关了，必须在这里登记归属，
        // 下载时（CommonController#fileDownload）才能校验“这个文件是不是你导出的”
        DownloadOwnershipRegistry.register(filename);
        return downloadPath;
    }
}
