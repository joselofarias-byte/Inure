package app.simple.inure.util;

import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** File-only scanner; Android grants and selection of roots are handled by its caller. */
public final class ApkFolderScanner {
    private ApkFolderScanner() {}

    public interface Observer {
        void checkCancelled();
        void onDirectory(File directory);
    }

    public static String extension(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean isApkExtension(String extension) {
        return "apk".equals(extension) || "apks".equals(extension)
                || "apkm".equals(extension) || "xapk".equals(extension);
    }

    public static boolean isHidden(File file) {
        for (File part = file; part != null; part = part.getParentFile()) {
            if (part.getName().startsWith(".")) return true;
        }
        return false;
    }

    public static List<File> scan(Iterable<File> configuredRoots, Observer observer) {
        List<File> apks = new ArrayList<>();
        Set<File> visited = new HashSet<>();
        ArrayDeque<File> pending = new ArrayDeque<>();
        for (File root : configuredRoots) {
            observer.checkCancelled();
            File canonical = canonicalOrNull(root);
            if (canonical != null && canonical.isDirectory()) pending.addLast(canonical);
        }
        while (!pending.isEmpty()) {
            observer.checkCancelled();
            File directory = pending.removeFirst();
            if (!visited.add(directory)) continue;
            observer.onDirectory(directory);
            File[] children;
            try {
                children = directory.listFiles();
            } catch (SecurityException ignored) {
                continue;
            }
            if (children == null) continue;
            for (File child : children) {
                observer.checkCancelled();
                // Resolve only candidates and directories. Do not follow symlinks out
                // of selected folders (or into loops); keep all four formats.
                boolean apk = isApkExtension(extension(child));
                if (apk && child.isFile()) {
                    if (child.equals(canonicalOrNull(child))) apks.add(child);
                } else if (child.isDirectory() && child.equals(canonicalOrNull(child))) {
                    pending.addFirst(child);
                }
            }
        }
        return apks;
    }

    private static File canonicalOrNull(File file) {
        try {
            return file.getCanonicalFile();
        } catch (IOException | SecurityException ignored) {
            return null;
        }
    }
}
