package tessych.veyr.mobile;

import java.io.*;
import java.util.zip.*;

/** Expand the pinned zipapp once so Python can reuse compiled modules across requests. */
final class ExtractorFiles {
    static synchronized File entryPoint(File root) {
        File script = new File(root,"yt-dlp");
        File modules = new File(root,"modules-v1");
        File marker = new File(modules,".complete");
        if (marker.isFile()) return modules;
        if (root.getUsableSpace() < 32L*1024*1024) return script;
        try (BufferedInputStream in = new BufferedInputStream(new FileInputStream(script))) {
            // The executable archive starts with a single Python shebang line.
            for (int n=0; n<128; n++) {
                if (in.read()=='\n') break;
                if (n==127) return script;
            }
            try (ZipInputStream zip = new ZipInputStream(in)) {
                byte[] buffer = new byte[16384];
                String prefix = modules.getCanonicalPath()+"/";
                ZipEntry entry;
                while ((entry=zip.getNextEntry())!=null) {
                    if (entry.isDirectory()) continue;
                    File file = new File(modules,entry.getName());
                    if (!file.getCanonicalPath().startsWith(prefix)) throw new IOException();
                    File dir = file.getParentFile();
                    if (!dir.isDirectory() && !dir.mkdirs()) throw new IOException();
                    try (FileOutputStream out = new FileOutputStream(file)) {
                        int size;
                        while ((size=zip.read(buffer))!=-1) out.write(buffer,0,size);
                    }
                }
            }
            if (!new File(modules,"__main__.py").isFile() ||
                    !new File(modules,"yt_dlp/__init__.py").isFile()) return script;
            if (marker.createNewFile()) return modules;
        } catch (IOException ignored) {
            // Low storage or interrupted extraction: the signed zipapp is still usable.
        }
        return script;
    }
}
