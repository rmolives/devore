# Devore Language

[![MIT License](https://img.shields.io/badge/License-MIT-green.svg)](https://opensource.org/licenses/MIT)

[文档](docs/README.md)

## 关于

这是Devore语言（一种Lisp方言）的解释器，运行于JVM平台。


## REPL

直接运行程序即可进入交互式解释器（也可以通过 `--repl` 显式启动）：

```bash
./gradlew run
# 或者构建后
java -jar build/libs/devore-0.1-alpha.jar
```

REPL 支持多行输入、错误定位、历史记录（`~/.devore_history`）、最近三次求值结果（`*1`、`*2`、`*3`）以及常用命令：

```text
:help                显示帮助
:load <文件>          加载并执行 Devore 文件
:reload              重新加载上一次加载的文件
:env [-a] [过滤]      列出绑定
:type <表达式>        显示结果类型
:time <表达式>        显示求值耗时
:ast <表达式>         显示语法树
:modules             列出可用模块
:history [clear]     查看或清空历史记录
:reset               重置当前环境
:quit                退出 REPL
```

执行文件后进入 REPL 可使用 `devore <文件...> --interactive`。

## 示例

### Sqrt

```scheme
(import "math")

(def (mysqrt x)
    (def (good-enough guess)
        (< (abs (- (pow guess 2) x)) 0.001))
    (def (improve guess)
        (average guess (/ x guess)))
    (def (sqrt-iter guess)
        (if (good-enough guess)
            guess
            (sqrt-iter (improve guess))))
    (sqrt-iter 1.0))
(println (mysqrt 81))
```

### Prime?

```scheme
(import "math")

(def (myprime? n)
    (def (divides? a b)
        (= (mod b a) 0))
    (def (find-divisor n test-divisor)
        (cond [(> (sqrt test-divisor) n) n]
              [(divides? test-divisor n) test-divisor]
              [else (find-divisor n (+ test-divisor 1))]))
    (def (smallest-divisor n)
        (find-divisor n 2))
    (= n (smallest-divisor n)))
(println (myprime? 17))
```

### Fibonacci

```scheme
(def (fib n)
    (cond [(= n 0) 0]
          [(= n 1) 1]
          [else (+ (fib (- n 1)) (fib (- n 2)))]))
(println (fib 10))
```

### Quicksort

```scheme
(def (qsort xs)
    (if (<= (length xs) 1)
        xs
        (++ (qsort (filter
                (lambda (x) (< x (head xs))) (tail xs)))
            (list (head xs))
            (qsort (filter
                (lambda (x) (>= x (head xs))) (tail xs))))))
(println (qsort (list 3 1 4 1 5 9 2 6)))
```
