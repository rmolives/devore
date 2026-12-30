package org.devore;

import org.devore.exception.DevoreParseException;
import org.devore.exception.DevoreRuntimeException;
import org.devore.lang.Env;
import org.devore.lang.Evaluator;
import org.devore.lang.token.DToken;
import org.devore.lang.token.DWord;
import org.devore.parser.Ast;
import org.devore.parser.Lexer;
import org.devore.parser.Parse;
import org.devore.utils.FormatUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Devore 交互式解释器（REPL）
 */
public class Repl {
    /**
     * REPL 选项
     */
    public static class Options {
        public boolean quiet = false;              // 是否隐藏欢迎信息和提示符
        public boolean noHistory = false;          // 是否禁用历史记录
        public Path historyFile = null;            // 自定义历史记录文件
    }

    private static final int HISTORY_LIMIT = 1000;
    private static final int PREVIEW_LIMIT = 100;
    private static final Set<String> CORE_BINDINGS = Collections.unmodifiableSet(Env.newEnv().keySet());

    private final InputStream in;
    private final PrintStream out;
    private final PrintStream err;
    private final Options options;
    private final List<String> history = new ArrayList<>();
    private final Deque<DToken> recentResults = new ArrayDeque<>();
    private final Path historyPath;
    private Env env;
    private String lastLoadedFile = null;

    /**
     * 创建 REPL
     *
     * @param env     环境
     * @param in      输入流
     * @param out     输出流
     * @param err     错误流
     * @param options 选项
     */
    public Repl(Env env, InputStream in, PrintStream out, PrintStream err, Options options) {
        this.env = env;
        this.in = in;
        this.out = out;
        this.err = err;
        this.options = options == null ? new Options() : options;
        this.historyPath = resolveHistoryPath(this.options);
    }

    /**
     * 启动 REPL 主循环
     */
    public void run() {
        loadHistory();
        if (!this.options.quiet)
            printBanner();
        try {
            loop();
        } finally {
            saveHistory();
        }
    }

    /**
     * 主循环
     */
    private void loop() {
        List<String> bufferLines = new ArrayList<>();
        boolean continuation = false;
        while (true) {
            if (!this.options.quiet) {
                this.out.print(continuation ? "... " : "devore> ");
                this.out.flush();
            }
            String line;
            try {
                line = readLine();
            } catch (IOException e) {
                this.err.println("读取输入失败: " + message(e));
                break;
            }
            if (line == null) {
                if (continuation)
                    this.err.println("输入未完成 (遇到文件结尾).");
                if (!this.options.quiet)
                    this.out.println();
                break;
            }
            String trimmed = line.trim();
            if (continuation && (":abort".equals(trimmed) || ":cancel".equals(trimmed))) {
                bufferLines.clear();
                continuation = false;
                this.out.println("已取消当前输入.");
                continue;
            }
            if (!continuation) {
                if (trimmed.isEmpty() || trimmed.startsWith(";"))
                    continue;
                if (trimmed.startsWith(":")) {
                    addHistory(trimmed);
                    if (handleCommand(trimmed))
                        break;
                    continue;
                }
            }
            bufferLines.add(line);
            String code = String.join("\n", bufferLines);
            if (isIncomplete(code)) {
                continuation = true;
                continue;
            }
            bufferLines.clear();
            continuation = false;
            String input = code.trim();
            if (input.isEmpty())
                continue;
            addHistory(input);
            evaluate(input);
        }
    }

    /**
     * 按照字节读取一行，避免提前缓冲污染 Devore 的共享输入流
     *
     * @return 一行输入，EOF 时返回 null
     * @throws IOException 读取失败
     */
    private String readLine() throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        int b;
        boolean readAny = false;
        while ((b = this.in.read()) != -1) {
            readAny = true;
            if (b == '\n')
                break;
            buffer.write(b);
        }
        if (!readAny)
            return null;
        String line = buffer.toString();
        if (line.endsWith("\r"))
            line = line.substring(0, line.length() - 1);
        return line;
    }

    /**
     * 判断输入是否尚未闭合，需要继续读取后续行
     *
     * @param code 输入内容
     * @return 是否需要继续输入
     */
    private boolean isIncomplete(String code) {
        Deque<Character> brackets = new ArrayDeque<>();
        boolean inString = false;
        boolean escaped = false;
        boolean inComment = false;
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (inComment) {
                if (c == '\n' || c == '\r')
                    inComment = false;
                continue;
            }
            if (inString) {
                if (escaped)
                    escaped = false;
                else if (c == '\\')
                    escaped = true;
                else if (c == '"')
                    inString = false;
                continue;
            }
            if (c == ';') {
                inComment = true;
            } else if (c == '"') {
                inString = true;
            } else if (c == '(' || c == '[') {
                brackets.push(c);
            } else if (c == ')' || c == ']') {
                if (brackets.isEmpty())
                    return false;
                char left = brackets.pop();
                if (!(left == '(' && c == ')' || left == '[' && c == ']'))
                    return false;
            }
        }
        return inString || !brackets.isEmpty();
    }

    /**
     * 求值并输出结果
     *
     * @param code 代码
     */
    private void evaluate(String code) {
        try {
            DToken result = evalCode(code);
            rememberResult(result);
            this.out.println("=> " + format(result));
        } catch (DevoreRuntimeException e) {
            this.err.println(Devore.formatError(e));
        } catch (RuntimeException e) {
            this.err.println("错误: " + message(e));
        }
    }

    /**
     * 对一个或多个顶层表达式求值，支持单独的符号、字面量和带括号的表达式
     *
     * @param code 输入内容
     * @return 最后一个表达式的结果
     */
    private DToken evalCode(String code) {
        String stripped = stripComments(code);
        List<Form> forms;
        try {
            forms = splitForms(stripped);
        } catch (DevoreParseException e) {
            int index = Math.max(e.index(), 0);
            throw new DevoreRuntimeException(message(e), code, index, "<repl>", code);
        }
        DToken result = DWord.NIL;
        for (Form form : forms)
            result = evalForm(form, code);
        return result;
    }

    /**
     * 对单个顶层表达式求值
     *
     * @param form 表达式
     * @param code 完整输入
     * @return 结果
     */
    private DToken evalForm(Form form, String code) {
        String source = "<repl>";
        try {
            if (form.text.charAt(0) == '(' || form.text.charAt(0) == '[') {
                Ast ast = Parse.parse(Lexer.lexer(form.text, form.start));
                ast.setSource(source, code);
                return Evaluator.eval(this.env, ast);
            }
            List<Lexer.SourceToken> tokens = Lexer.lexer(form.text, form.start);
            if (tokens.isEmpty())
                return DWord.NIL;
            if (tokens.size() != 1)
                throw new DevoreRuntimeException("无法解析表达式: " + form.text,
                        form.text, form.start, source, code);
            Ast ast = new Ast(tokens.get(0).token);
            ast.index = tokens.get(0).index;
            ast.setSource(source, code);
            return Evaluator.eval(this.env, ast);
        } catch (StackOverflowError e) {
            throw new DevoreRuntimeException("栈溢出，可能存在无限递归或递归宏展开.",
                    form.text, form.start, source, code);
        } catch (DevoreParseException e) {
            int index = e.index() >= 0 ? e.index() : form.start;
            throw new DevoreRuntimeException(message(e), form.text, index, source, code);
        } catch (DevoreRuntimeException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new DevoreRuntimeException(message(e), form.text, form.start, source, code);
        }
    }

    /**
     * 分割顶层表达式，支持带括号表达式、字符串和单个原子
     *
     * @param code 已去除注释的代码
     * @return 表达式列表
     */
    private List<Form> splitForms(String code) {
        List<Form> forms = new ArrayList<>();
        int i = 0;
        int n = code.length();
        while (i < n) {
            while (i < n && Character.isWhitespace(code.charAt(i)))
                ++i;
            if (i >= n)
                break;
            int start = i;
            char c = code.charAt(i);
            if (c == '(' || c == '[') {
                i = scanBracketed(code, i);
            } else if (c == ')' || c == ']') {
                throw new DevoreParseException("多余的右括号: " + c, i);
            } else if (c == '"') {
                i = scanString(code, i);
            } else {
                while (i < n) {
                    char ch = code.charAt(i);
                    if (Character.isWhitespace(ch) || ch == '(' || ch == '[' || ch == ')'
                            || ch == ']' || ch == ';' || ch == '"')
                        break;
                    ++i;
                }
                if (i == start)
                    ++i;
            }
            forms.add(new Form(code.substring(start, i), start));
        }
        return forms;
    }

    /**
     * 扫描带括号的表达式
     *
     * @param code  代码
     * @param start 起始位置
     * @return 表达式结束位置（不含）
     */
    private int scanBracketed(String code, int start) {
        Deque<Character> stack = new ArrayDeque<>();
        boolean inString = false;
        boolean escaped = false;
        int i = start;
        int n = code.length();
        while (i < n) {
            char c = code.charAt(i);
            if (inString) {
                if (escaped)
                    escaped = false;
                else if (c == '\\')
                    escaped = true;
                else if (c == '"')
                    inString = false;
                ++i;
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '(' || c == '[') {
                stack.push(c);
            } else if (c == ')' || c == ']') {
                if (stack.isEmpty())
                    throw new DevoreParseException("多余的右括号: " + c, i);
                char left = stack.pop();
                if (!(left == '(' && c == ')' || left == '[' && c == ']'))
                    throw new DevoreParseException("括号不匹配: " + left + " 与 " + c, i);
                if (stack.isEmpty())
                    return i + 1;
            }
            ++i;
        }
        if (inString)
            throw new DevoreParseException("字符串未闭合.", start);
        throw new DevoreParseException("括号未闭合: " + stack.peek(), start);
    }

    /**
     * 扫描字符串
     *
     * @param code  代码
     * @param start 起始位置
     * @return 字符串结束位置（不含）
     */
    private int scanString(String code, int start) {
        boolean escaped = false;
        for (int i = start + 1; i < code.length(); ++i) {
            char c = code.charAt(i);
            if (escaped)
                escaped = false;
            else if (c == '\\')
                escaped = true;
            else if (c == '"')
                return i + 1;
        }
        throw new DevoreParseException("字符串未闭合.", start);
    }

    /**
     * 将注释替换为空格，保持源码位置不变
     *
     * @param code 代码
     * @return 去除注释后的代码
     */
    private String stripComments(String code) {
        StringBuilder builder = new StringBuilder(code.length());
        boolean inString = false;
        boolean escaped = false;
        boolean inComment = false;
        for (int i = 0; i < code.length(); ++i) {
            char c = code.charAt(i);
            if (inComment) {
                if (c == '\n' || c == '\r') {
                    inComment = false;
                    builder.append(c);
                } else {
                    builder.append(' ');
                }
            } else if (inString) {
                builder.append(c);
                if (escaped)
                    escaped = false;
                else if (c == '\\')
                    escaped = true;
                else if (c == '"')
                    inString = false;
            } else if (c == ';') {
                inComment = true;
                builder.append(' ');
            } else {
                if (c == '"')
                    inString = true;
                builder.append(c);
            }
        }
        return builder.toString();
    }

    /**
     * 保存最近三次求值结果到 *1、*2、*3
     *
     * @param result 结果
     */
    private void rememberResult(DToken result) {
        this.recentResults.addFirst(result);
        while (this.recentResults.size() > 3)
            this.recentResults.removeLast();
        int index = 1;
        for (DToken token : this.recentResults) {
            this.env.set("*" + index, token);
            ++index;
        }
    }

    /**
     * 处理 REPL 命令
     *
     * @param line 命令行
     * @return 是否退出 REPL
     */
    private boolean handleCommand(String line) {
        int split = 0;
        while (split < line.length() && !Character.isWhitespace(line.charAt(split)))
            ++split;
        String command = line.substring(0, split).toLowerCase(Locale.ROOT);
        String args = split < line.length() ? line.substring(split).trim() : "";
        switch (command) {
            case ":help":
            case ":h":
            case ":?":
                printHelp();
                return false;
            case ":quit":
            case ":q":
            case ":exit":
                return true;
            case ":reset":
            case ":clear":
                resetEnvironment();
                return false;
            case ":load":
            case ":source":
                loadFile(args);
                return false;
            case ":reload":
                if (this.lastLoadedFile == null)
                    this.err.println("尚未加载任何文件.");
                else
                    loadFile(this.lastLoadedFile);
                return false;
            case ":env":
            case ":bindings":
                printBindings(args);
                return false;
            case ":type":
                printType(args);
                return false;
            case ":time":
                printTimedEval(args);
                return false;
            case ":ast":
                printAst(args);
                return false;
            case ":modules":
                this.out.println("可用模块: " + String.join(", ", new TreeSet<>(this.env.modules.keySet())));
                return false;
            case ":history":
                handleHistory(args);
                return false;
            case ":version":
                this.out.println(Devore.VERSION_MESSAGE);
                return false;
            case ":abort":
            case ":cancel":
                this.err.println("当前没有未完成的输入.");
                return false;
            default:
                this.err.println("未知命令: " + command + "，输入 :help 查看帮助.");
                return false;
        }
    }

    /**
     * 打印欢迎信息
     */
    private void printBanner() {
        this.out.println("Devore v" + Devore.VERSION + " REPL");
        this.out.println("输入 :help 查看帮助，:quit 退出。");
    }

    /**
     * 打印帮助
     */
    private void printHelp() {
        this.out.println("可用命令:");
        this.out.println("  :help, :h, :?              显示本帮助");
        this.out.println("  :quit, :q, :exit           退出 REPL");
        this.out.println("  :reset, :clear             重置当前环境");
        this.out.println("  :load <文件>, :source <文件> 加载并执行 Devore 文件");
        this.out.println("  :reload                    重新加载上一次加载的文件");
        this.out.println("  :env [过滤], :bindings [过滤] 列出绑定（-a 包含内置绑定）");
        this.out.println("  :type <表达式>             求值并显示结果类型");
        this.out.println("  :time <表达式>             求值并显示耗时");
        this.out.println("  :ast <表达式>              显示表达式的语法树");
        this.out.println("  :modules                   列出可用模块");
        this.out.println("  :history [clear]           显示或清空历史记录");
        this.out.println("  :version                   显示版本信息");
        this.out.println("输入提示:");
        this.out.println("  - 支持多行输入，括号或字符串未闭合时自动续行，:abort 可取消当前输入");
        this.out.println("  - *1、*2、*3 保存最近三次成功求值的结果");
    }

    /**
     * 重置环境
     */
    private void resetEnvironment() {
        this.env = Env.newEnv(this.env.io);
        this.recentResults.clear();
        this.out.println("环境已重置.");
    }

    /**
     * 列出环境绑定
     *
     * @param args 参数
     */
    private void printBindings(String args) {
        boolean all = false;
        String filter = args;
        if (filter.equals("-a") || filter.equals("--all")) {
            all = true;
            filter = "";
        } else if (filter.startsWith("-a ")) {
            all = true;
            filter = filter.substring(3).trim();
        } else if (filter.startsWith("--all ")) {
            all = true;
            filter = filter.substring(6).trim();
        }
        List<String> keys = new ArrayList<>(this.env.keySet());
        Collections.sort(keys);
        int count = 0;
        for (String key : keys) {
            if (!all && CORE_BINDINGS.contains(key))
                continue;
            if (!filter.isEmpty() && !key.contains(filter))
                continue;
            DToken value = this.env.get(key);
            this.out.println(key + " = " + preview(value) + " : " + value.type());
            ++count;
        }
        if (count == 0)
            this.out.println("(无匹配绑定)");
    }

    /**
     * 求值并输出结果类型
     *
     * @param code 表达式
     */
    private void printType(String code) {
        if (code.isEmpty()) {
            this.err.println("用法: :type <表达式>");
            return;
        }
        try {
            DToken result = evalCode(code);
            this.out.println("类型: " + result.type() + "，值: " + preview(result));
        } catch (DevoreRuntimeException e) {
            this.err.println(Devore.formatError(e));
        } catch (RuntimeException e) {
            this.err.println("错误: " + message(e));
        }
    }

    /**
     * 求值并输出耗时
     *
     * @param code 表达式
     */
    private void printTimedEval(String code) {
        if (code.isEmpty()) {
            this.err.println("用法: :time <表达式>");
            return;
        }
        long start = System.nanoTime();
        try {
            DToken result = evalCode(code);
            long elapsed = System.nanoTime() - start;
            rememberResult(result);
            this.out.println("=> " + format(result)
                    + String.format(Locale.ROOT, "  (耗时 %.3f ms)", elapsed / 1_000_000.0));
        } catch (DevoreRuntimeException e) {
            this.err.println(Devore.formatError(e));
        } catch (RuntimeException e) {
            this.err.println("错误: " + message(e));
        }
    }

    /**
     * 输出表达式的语法树
     *
     * @param code 表达式
     */
    private void printAst(String code) {
        if (code.isEmpty()) {
            this.err.println("用法: :ast <表达式>");
            return;
        }
        try {
            List<Form> forms = splitForms(stripComments(code));
            if (forms.isEmpty()) {
                this.out.println("(空)");
                return;
            }
            for (Form form : forms) {
                if (form.text.charAt(0) == '(' || form.text.charAt(0) == '[') {
                    Ast ast = Parse.parse(Lexer.lexer(form.text, form.start));
                    this.out.println(ast);
                } else {
                    List<Lexer.SourceToken> tokens = Lexer.lexer(form.text, form.start);
                    for (Lexer.SourceToken token : tokens)
                        this.out.println(format(token.token));
                }
            }
        } catch (DevoreRuntimeException e) {
            this.err.println(Devore.formatError(e));
        } catch (DevoreParseException e) {
            this.err.println("解析错误: " + e.getMessage());
        } catch (RuntimeException e) {
            this.err.println("错误: " + message(e));
        }
    }

    /**
     * 加载并执行文件
     *
     * @param rawPath 文件路径
     */
    private void loadFile(String rawPath) {
        String pathString = unquote(rawPath.trim());
        if (pathString.isEmpty()) {
            this.err.println("用法: :load <文件>");
            return;
        }
        Path path = Paths.get(pathString);
        if (!Files.exists(path) || Files.isDirectory(path)) {
            this.err.println("文件不存在: " + pathString);
            return;
        }
        try {
            String code = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
            Devore.call(this.env, code, path.toString());
            this.lastLoadedFile = path.toString();
            this.out.println("已加载: " + path);
        } catch (DevoreRuntimeException e) {
            this.err.println(Devore.formatError(e));
        } catch (IOException e) {
            this.err.println("读取文件失败: " + pathString + ", " + message(e));
        }
    }

    /**
     * 处理历史记录命令
     *
     * @param args 参数
     */
    private void handleHistory(String args) {
        if ("clear".equalsIgnoreCase(args) || "-c".equals(args)) {
            this.history.clear();
            this.out.println("历史记录已清空.");
            return;
        }
        if (this.history.isEmpty()) {
            this.out.println("(无历史记录)");
            return;
        }
        for (int i = 0; i < this.history.size(); ++i) {
            String entry = this.history.get(i).replace("\n", "\n      ");
            this.out.printf("%4d  %s%n", i + 1, entry);
        }
    }

    /**
     * 添加历史记录
     *
     * @param entry 输入内容
     */
    private void addHistory(String entry) {
        if (entry.isEmpty())
            return;
        if (!this.history.isEmpty() && this.history.get(this.history.size() - 1).equals(entry))
            return;
        this.history.add(entry);
        while (this.history.size() > HISTORY_LIMIT)
            this.history.remove(0);
    }

    /**
     * 解析历史记录文件路径
     *
     * @param options 选项
     * @return 历史记录路径，禁用时返回 null
     */
    private static Path resolveHistoryPath(Options options) {
        if (options.noHistory)
            return null;
        if (options.historyFile != null)
            return options.historyFile;
        String home = System.getProperty("user.home");
        if (home == null || home.isEmpty())
            return null;
        return Paths.get(home, ".devore_history");
    }

    /**
     * 读取历史记录
     */
    private void loadHistory() {
        if (this.historyPath == null || !Files.isRegularFile(this.historyPath))
            return;
        try {
            List<String> lines = Files.readAllLines(this.historyPath, StandardCharsets.UTF_8);
            int start = Math.max(0, lines.size() - HISTORY_LIMIT);
            for (int i = start; i < lines.size(); ++i) {
                String entry = unescapeHistory(lines.get(i));
                if (!entry.isEmpty())
                    this.history.add(entry);
            }
        } catch (IOException ignored) {
            // 历史记录读取失败不影响 REPL 使用
        }
    }

    /**
     * 保存历史记录
     */
    private void saveHistory() {
        if (this.historyPath == null)
            return;
        try {
            Path parent = this.historyPath.toAbsolutePath().getParent();
            if (parent != null)
                Files.createDirectories(parent);
            List<String> lines = this.history.stream()
                    .map(Repl::escapeHistory)
                    .collect(Collectors.toList());
            Files.write(this.historyPath, lines, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
        } catch (IOException ignored) {
            // 历史记录保存失败不影响退出
        }
    }

    /**
     * 转义单条历史记录
     *
     * @param entry 历史记录
     * @return 单行文本
     */
    private static String escapeHistory(String entry) {
        return entry.replace("\\", "\\\\")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }

    /**
     * 还原单条历史记录
     *
     * @param line 单行文本
     * @return 历史记录
     */
    private static String unescapeHistory(String line) {
        StringBuilder builder = new StringBuilder();
        boolean escaped = false;
        for (int i = 0; i < line.length(); ++i) {
            char c = line.charAt(i);
            if (escaped) {
                switch (c) {
                    case 'n':
                        builder.append('\n');
                        break;
                    case 'r':
                        builder.append('\r');
                        break;
                    case '\\':
                        builder.append('\\');
                        break;
                    default:
                        builder.append(c);
                        break;
                }
                escaped = false;
            } else if (c == '\\') {
                escaped = true;
            } else {
                builder.append(c);
            }
        }
        if (escaped)
            builder.append('\\');
        return builder.toString();
    }

    /**
     * 格式化 Token 用于展示
     *
     * @param token Token
     * @return 可读字符串
     */
    private static String format(DToken token) {
        return FormatUtils.formatToken(token);
    }

    /**
     * 生成值的简短预览
     *
     * @param token Token
     * @return 预览
     */
    private static String preview(DToken token) {
        String text = format(token)
                .replace("\r", "\\r")
                .replace("\n", "\\n");
        if (text.length() <= PREVIEW_LIMIT)
            return text;
        return text.substring(0, PREVIEW_LIMIT - 3) + "...";
    }

    /**
     * 去除路径两端的引号
     *
     * @param path 路径
     * @return 处理后的路径
     */
    private static String unquote(String path) {
        if (path.length() >= 2) {
            char first = path.charAt(0);
            char last = path.charAt(path.length() - 1);
            if ((first == '"' && last == '"') || (first == '\'' && last == '\''))
                return path.substring(1, path.length() - 1);
        }
        return path;
    }

    /**
     * 顶层表达式
     */
    private static class Form {
        private final String text;
        private final int start;

        private Form(String text, int start) {
            this.text = text;
            this.start = start;
        }
    }

    /**
     * 获取异常消息
     *
     * @param e 异常
     * @return 消息
     */
    private static String message(Throwable e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
