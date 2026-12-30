package org.devore;

import org.devore.exception.DevoreRuntimeException;
import org.devore.lang.Env;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        Repl.Options options = new Repl.Options();
        List<String> files = new ArrayList<>();
        boolean replRequested = args.length == 0;
        boolean interactive = false;
        for (int i = 0; i < args.length; ++i) {
            String arg = args[i];
            switch (arg) {
                case "-h":
                case "--help":
                    printUsage();
                    return;
                case "-v":
                case "--version":
                    System.out.println(Devore.VERSION_MESSAGE);
                    return;
                case "-r":
                case "--repl":
                case "repl":
                    replRequested = true;
                    break;
                case "-i":
                case "--interactive":
                    interactive = true;
                    break;
                case "-q":
                case "--quiet":
                    options.quiet = true;
                    break;
                case "--no-history":
                    options.noHistory = true;
                    break;
                case "--history":
                    if (i + 1 >= args.length) {
                        System.err.println("选项 --history 需要一个文件路径");
                        System.exit(1);
                    }
                    options.historyFile = Paths.get(args[++i]);
                    break;
                default:
                    if (arg.startsWith("-") && !"-".equals(arg)) {
                        System.err.println("未知选项: " + arg);
                        printUsage();
                        System.exit(1);
                    }
                    files.add(arg);
                    break;
            }
        }
        Env env = Env.newEnv();
        try {
            for (String arg : files) {
                Path path = Paths.get(arg);
                if (!Files.exists(path)) {
                    System.err.println("文件不存在: " + arg);
                    continue;
                }
                try {
                    Devore.call(env, new String(Files.readAllBytes(path), StandardCharsets.UTF_8), arg);
                } catch (DevoreRuntimeException e) {
                    System.err.println(Devore.formatError(e));
                    System.exit(1);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        } catch (UncheckedIOException e) {
            throw e.getCause();
        }
        if (replRequested || interactive || files.isEmpty())
            new Repl(env, System.in, System.out, System.err, options).run();
    }

    private static void printUsage() {
        System.out.println("用法: devore [选项] [文件...]");
        System.out.println();
        System.out.println("不带文件启动 REPL，或使用以下选项:");
        System.out.println("  -h, --help            显示帮助信息");
        System.out.println("  -v, --version         显示版本信息");
        System.out.println("  -r, --repl            启动 REPL");
        System.out.println("  -i, --interactive     执行文件后进入 REPL");
        System.out.println("  -q, --quiet           REPL 中不显示欢迎信息和提示符");
        System.out.println("      --no-history      禁用 REPL 历史记录");
        System.out.println("      --history <文件>  指定 REPL 历史记录文件");
    }
}
