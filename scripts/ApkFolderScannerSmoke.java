import java.io.File;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import javax.tools.ToolProvider;

/** From the repository root: java scripts/ApkFolderScannerSmoke.java */
public class ApkFolderScannerSmoke {
    public static void main(String[] args) throws Exception {
        Path temp = Files.createTempDirectory("inure-scan-test");
        try (var loader = new URLClassLoader(new java.net.URL[] {temp.toUri().toURL()})) {
            var compiler = ToolProvider.getSystemJavaCompiler();
            int compile = compiler.run(null, null, null, "-d", temp.toString(),
                "app/src/main/java/app/simple/inure/util/ApkFolderScanner.java");
            check(compile == 0, "scanner compiles on the JVM");
            Class<?> scanner = loader.loadClass("app.simple.inure.util.ApkFolderScanner");
            Class<?> observer = loader.loadClass(scanner.getName() + "$Observer");
            var scan = scanner.getMethod("scan", Iterable.class, observer);
            Path download = Files.createDirectories(temp.resolve("Download"));
            Path nested = Files.createDirectories(download.resolve("nested"));
            Path hidden = Files.createDirectories(nested.resolve(".hidden"));
            Path elsewhere = Files.createDirectories(temp.resolve("elsewhere"));
            for (Path path : List.of(download.resolve("a.APK"), nested.resolve("b.apks"),
                    nested.resolve("c.apkm"), hidden.resolve("d.XaPk"), elsewhere.resolve("outside.apk"),
                    nested.resolve("ignore.zip"), nested.resolve("ignore.jpeg"))) Files.createFile(path);
            Files.createDirectory(nested.resolve("directory.apk"));
            Files.createSymbolicLink(nested.resolve("loop"), download);
            Files.createSymbolicLink(nested.resolve("link-out"), elsewhere);
            Files.createSymbolicLink(nested.resolve("linked.apk"), elsewhere.resolve("outside.apk"));
            var directories = new java.util.HashSet<File>();
            Object progress = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{observer},
                (proxy, method, values) -> {
                    if (method.getName().equals("onDirectory"))
                        check(directories.add((File) values[0]), "directory scanned once");
                    return null;
                });
            @SuppressWarnings("unchecked")
            List<File> files = (List<File>) scan.invoke(null, List.of(nested.toFile(), download.toFile(),
                temp.resolve("absent").toFile()), progress);
            var names = files.stream().map(File::getName).sorted().toList();
            check(names.equals(List.of("a.APK", "b.apks", "c.apkm", "d.XaPk")),
                    "nested roots are deduplicated; only allowed formats; links stay out: " + names);
            check(directories.size() == 4, "only directories inside selected roots are listed");
            check((boolean) scanner.getMethod("isHidden", File.class).invoke(null, hidden.resolve("d.XaPk").toFile()),
                    "dot-prefixed ancestors are treated as hidden");
            check(((List<?>) scan.invoke(null, List.of(), progress)).isEmpty(), "empty selection has no fallback");
            Object cancelled = java.lang.reflect.Proxy.newProxyInstance(loader, new Class<?>[]{observer},
                (proxy, method, values) -> { throw new java.util.concurrent.CancellationException(); });
            try {
                scan.invoke(null, List.of(download.toFile()), cancelled);
                throw new AssertionError("expected cancellation");
            } catch (java.lang.reflect.InvocationTargetException e) {
                check(e.getCause() instanceof java.util.concurrent.CancellationException, "cancellation propagates");
            }
            System.out.println("PASS: formats, nested roots, duplicates, hidden paths, symlink escape/cycle, empty roots, cancellation");
        } finally {
            try (var all = Files.walk(temp)) {
                for (var path : all.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }
    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
