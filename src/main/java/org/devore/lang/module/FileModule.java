package org.devore.lang.module;

import org.devore.exception.DevoreCastException;
import org.devore.exception.DevoreRuntimeException;
import org.devore.lang.DSecurity;
import org.devore.lang.Env;
import org.devore.lang.token.*;
import org.devore.utils.DByteUtils;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 文件操作
 */
public class FileModule extends DModule {
    /**
     * 创建File模块实例
     */
    public FileModule() {
        super("file");
    }

    /**
     * 初始化文件模块，注册文件查询、读写和目录管理过程
     */
    @Override
    public void init(Env dEnv) {
        initQueryProcedures(dEnv);     // 文件属性查询
        initReadProcedures(dEnv);      // 文件读取
        initWriteProcedures(dEnv);     // 文件写入
        initDirectoryProcedures(dEnv); // 目录操作
        initManageProcedures(dEnv);    // 文件复制、移动和删除
    }

    /**
     * 注册文件属性查询过程
     */
    private void initQueryProcedures(Env dEnv) {
        dEnv.addTokenProcedure("file-exists?", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return DBool.valueOf(Files.exists(pathArg(args.get(0))));
        }, 1, false);
        dEnv.addTokenProcedure("file-directory?", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return DBool.valueOf(Files.isDirectory(pathArg(args.get(0))));
        }, 1, false);
        dEnv.addTokenProcedure("file-regular?", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return DBool.valueOf(Files.isRegularFile(pathArg(args.get(0))));
        }, 1, false);
        dEnv.addTokenProcedure("file-readable?", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return DBool.valueOf(Files.isReadable(pathArg(args.get(0))));
        }, 1, false);
        dEnv.addTokenProcedure("file-writable?", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return DBool.valueOf(Files.isWritable(pathArg(args.get(0))));
        }, 1, false);
        dEnv.addTokenProcedure("file-absolute", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return DString.valueOf(pathArg(args.get(0)).toAbsolutePath().normalize().toString());
        }, 1, false);
        dEnv.addTokenProcedure("file-size", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path path = pathArg(args.get(0));
            try {
                return DInt.valueOf(Files.size(path));
            } catch (IOException e) {
                throw new DevoreRuntimeException("获取文件大小失败: " + path + ", " + e.getMessage());
            }
        }, 1, false);
        dEnv.addTokenProcedure("file-modified-time", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path path = pathArg(args.get(0));
            try {
                return DInt.valueOf(Files.getLastModifiedTime(path).toMillis());
            } catch (IOException e) {
                throw new DevoreRuntimeException("获取文件修改时间失败: " + path + ", " + e.getMessage());
            }
        }, 1, false);
    }

    /**
     * 注册文件读取过程
     */
    private void initReadProcedures(Env dEnv) {
        dEnv.addTokenProcedure("file-read", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return readText(pathArg(args.get(0)), StandardCharsets.UTF_8);
        }, 1, false);
        dEnv.addTokenProcedure("file-read", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return readText(pathArg(args.get(0)), charsetArg(args.get(1)));
        }, 2, false);
        dEnv.addTokenProcedure("file-read-binary", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path path = pathArg(args.get(0));
            try {
                return DByteUtils.toList(Files.readAllBytes(path));
            } catch (IOException e) {
                throw new DevoreRuntimeException("读取文件失败: " + path + ", " + e.getMessage());
            }
        }, 1, false);
    }

    /**
     * 注册文件写入过程
     */
    private void initWriteProcedures(Env dEnv) {
        dEnv.addTokenProcedure("file-write!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return writeFile(pathArg(args.get(0)), args.get(1), StandardCharsets.UTF_8, false);
        }, 2, false);
        dEnv.addTokenProcedure("file-write!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return writeFile(pathArg(args.get(0)), args.get(1), charsetArg(args.get(2)), false);
        }, 3, false);
        dEnv.addTokenProcedure("file-append!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return writeFile(pathArg(args.get(0)), args.get(1), StandardCharsets.UTF_8, true);
        }, 2, false);
        dEnv.addTokenProcedure("file-append!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            return writeFile(pathArg(args.get(0)), args.get(1), charsetArg(args.get(2)), true);
        }, 3, false);
    }

    /**
     * 注册目录创建和列举过程
     */
    private void initDirectoryProcedures(Env dEnv) {
        dEnv.addTokenProcedure("file-mkdir!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path path = pathArg(args.get(0));
            try {
                Files.createDirectories(path);
                return DWord.NIL;
            } catch (IOException e) {
                throw new DevoreRuntimeException("创建目录失败: " + path + ", " + e.getMessage());
            }
        }, 1, false);
        dEnv.addTokenProcedure("file-list", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path directory = pathArg(args.get(0));
            try (Stream<Path> stream = Files.list(directory)) {
                List<DToken> entries = stream
                        .map(path -> path.getFileName().toString())
                        .sorted()
                        .map(DString::valueOf)
                        .collect(Collectors.toList());
                return DList.valueOf(entries);
            } catch (IOException e) {
                throw new DevoreRuntimeException("读取目录失败: " + directory + ", " + e.getMessage());
            }
        }, 1, false);
    }

    /**
     * 注册文件复制、移动和删除过程
     */
    private void initManageProcedures(Env dEnv) {
        dEnv.addTokenProcedure("file-copy!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path source = pathArg(args.get(0));
            Path target = pathArg(args.get(1));
            try {
                copy(source, target);
                return DWord.NIL;
            } catch (IOException e) {
                throw new DevoreRuntimeException("复制失败: " + source + " -> " + target
                        + ", " + e.getMessage());
            }
        }, 2, false);
        dEnv.addTokenProcedure("file-move!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path source = pathArg(args.get(0));
            Path target = pathArg(args.get(1));
            try {
                Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
                return DWord.NIL;
            } catch (IOException e) {
                throw new DevoreRuntimeException("移动失败: " + source + " -> " + target
                        + ", " + e.getMessage());
            }
        }, 2, false);
        dEnv.addTokenProcedure("file-delete!", (args, env) -> {
            DSecurity.checkRestrictFile(env);
            Path path = pathArg(args.get(0));
            try {
                return DBool.valueOf(Files.deleteIfExists(path));
            } catch (IOException e) {
                throw new DevoreRuntimeException("删除失败: " + path + ", " + e.getMessage());
            }
        }, 1, false);
    }

    /**
     * 校验并取得路径参数
     */
    private static Path pathArg(DToken token) {
        if (!(token instanceof DString))
            throw new DevoreCastException(token.type(), "string");
        try {
            return Paths.get(token.toString());
        } catch (InvalidPathException e) {
            throw new DevoreRuntimeException("路径格式错误: " + token);
        }
    }

    /**
     * 校验并取得字符集参数
     */
    private static Charset charsetArg(DToken token) {
        if (!(token instanceof DString))
            throw new DevoreCastException(token.type(), "string");
        try {
            return Charset.forName(token.toString());
        } catch (RuntimeException e) {
            throw new DevoreRuntimeException("字符集不存在: " + token);
        }
    }

    /**
     * 将字符串或二进制参数转换为字节数组
     */
    private static byte[] bytesArg(DToken token, Charset charset) {
        if (token instanceof DString)
            return token.toString().getBytes(charset);
        if (token instanceof DList)
            return DByteUtils.toBytes((DList) token);
        throw new DevoreCastException(token.type(), "string|list");
    }

    /**
     * 读取文件文本
     */
    private static DToken readText(Path path, Charset charset) {
        try {
            return DString.valueOf(new String(Files.readAllBytes(path), charset));
        } catch (IOException e) {
            throw new DevoreRuntimeException("读取文件失败: " + path + ", " + e.getMessage());
        }
    }

    /**
     * 写入或追加文件内容
     */
    private static DToken writeFile(Path path, DToken content, Charset charset, boolean append) {
        byte[] bytes = bytesArg(content, charset);
        try {
            if (append)
                Files.write(path, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            else
                Files.write(path, bytes, StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            return DWord.NIL;
        } catch (IOException e) {
            throw new DevoreRuntimeException((append ? "追加写入文件失败: " : "写入文件失败: ")
                    + path + ", " + e.getMessage());
        }
    }

    /**
     * 复制文件或递归复制目录
     */
    private static void copy(Path source, Path target) throws IOException {
        if (!Files.isDirectory(source)) {
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            return;
        }
        Files.walkFileTree(source, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes)
                    throws IOException {
                Files.createDirectories(target.resolve(source.relativize(directory)));
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes)
                    throws IOException {
                Files.copy(file, target.resolve(source.relativize(file)),
                        StandardCopyOption.REPLACE_EXISTING);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
