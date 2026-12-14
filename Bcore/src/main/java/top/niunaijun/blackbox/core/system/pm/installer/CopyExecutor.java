package top.niunaijun.blackbox.core.system.pm.installer;


import java.io.File;
import java.io.IOException;

import top.niunaijun.blackbox.core.env.BEnvironment;
import top.niunaijun.blackbox.core.system.pm.BPackageSettings;
import top.niunaijun.blackbox.entity.pm.InstallOption;
import top.niunaijun.blackbox.utils.FileUtils;
import top.niunaijun.blackbox.utils.NativeUtils;
import top.niunaijun.blackbox.utils.Slog;


public class CopyExecutor implements Executor {

    @Override
    public int exec(BPackageSettings ps, InstallOption option, int userId) {
        try {
            if (!option.isFlag(InstallOption.FLAG_SYSTEM)) {
                NativeUtils.copyNativeLib(new File(ps.pkg.baseCodePath), BEnvironment.getAppLibDir(ps.pkg.packageName));
            }
        } catch (Throwable e) {
            // so 拷贝失败不再中止整次安装：装进去后由启动阶段暴露具体缺哪个 so，
            // 否则上层只能拿到 install apk error. 这一句，根本分不清是哪一步挂的
            Slog.w("BPackageInstallerService", "CopyExecutor copyNativeLib failed: " + e);
            e.printStackTrace();
        }
        if (option.isFlag(InstallOption.FLAG_STORAGE)) {
            
            File origFile = new File(ps.pkg.baseCodePath);
            File newFile = BEnvironment.getBaseApkDir(ps.pkg.packageName);
            try {
                // 上一次安装残留的 base.apk 是 setReadOnly 过的，直接覆盖写会抛 FileNotFoundException
                if (newFile.exists()) {
                    newFile.setWritable(true);
                    if (!newFile.delete()) {
                        Slog.w("BPackageInstallerService", "CopyExecutor stale base.apk delete failed: " + newFile);
                    }
                }
                if (option.isFlag(InstallOption.FLAG_URI_FILE)) {
                    boolean b = FileUtils.renameTo(origFile, newFile);
                    if (!b) {
                        FileUtils.copyFile(origFile, newFile);
                    }
                } else {
                    FileUtils.copyFile(origFile, newFile);
                }
                newFile.setReadOnly();
                
                ps.pkg.baseCodePath = newFile.getAbsolutePath();
            } catch (Throwable e) {
                Slog.w("BPackageInstallerService", "CopyExecutor copy base.apk failed: " + e
                        + " src=" + origFile + " dst=" + newFile
                        + " srcReadable=" + origFile.canRead() + " dstParentWritable="
                        + (newFile.getParentFile() != null && newFile.getParentFile().canWrite()));
                e.printStackTrace();
                return -1;
            }
        } else if (option.isFlag(InstallOption.FLAG_SYSTEM)) {
            
        }
        return 0;
    }
}
