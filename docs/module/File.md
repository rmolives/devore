# 文件

需要导入模块：file

所有文件操作均受 `file` 安全限制控制。

## file-exists?

* 作用：判断文件或目录是否存在
* 参数数量：1
* 参数作用：路径
* 参数类型：string
* 返回值：文件或目录是否存在
* 返回类型：bool
* 示例：(file-exists? "test.txt")

## file-directory?

* 作用：判断路径是否为目录
* 参数数量：1
* 参数作用：路径
* 参数类型：string
* 返回值：是否为目录
* 返回类型：bool
* 示例：(file-directory? "docs")

## file-regular?

* 作用：判断路径是否为普通文件
* 参数数量：1
* 参数作用：路径
* 参数类型：string
* 返回值：是否为普通文件
* 返回类型：bool
* 示例：(file-regular? "test.txt")

## file-readable?

* 作用：判断文件或目录是否可读
* 参数数量：1
* 参数作用：路径
* 参数类型：string
* 返回值：是否可读
* 返回类型：bool
* 示例：(file-readable? "test.txt")

## file-writable?

* 作用：判断文件或目录是否可写
* 参数数量：1
* 参数作用：路径
* 参数类型：string
* 返回值：是否可写
* 返回类型：bool
* 示例：(file-writable? "test.txt")

## file-absolute

* 作用：获取路径对应的绝对路径
* 参数数量：1
* 参数作用：路径
* 参数类型：string
* 返回值：规范化后的绝对路径
* 返回类型：string
* 示例：(file-absolute "test.txt")

## file-size

* 作用：获取文件大小
* 参数数量：1
* 参数作用：文件路径
* 参数类型：string
* 返回值：文件字节数
* 返回类型：int
* 示例：(file-size "test.txt")

## file-modified-time

* 作用：获取文件最后修改时间
* 参数数量：1
* 参数作用：文件路径
* 参数类型：string
* 返回值：最后修改时间戳（毫秒）
* 返回类型：int
* 示例：(file-modified-time "test.txt")

## file-read

* 作用：读取文件文本，默认使用UTF-8编码
* 参数数量：1
* 参数作用：文件路径
* 参数类型：string
* 返回值：文件文本内容
* 返回类型：string
* 示例：(file-read "test.txt")

## file-read

* 作用：按指定编码格式读取文件文本
* 参数数量：2
* 参数作用：文件路径、编码格式
* 参数类型：string、string
* 返回值：文件文本内容
* 返回类型：string
* 示例：(file-read "test.txt" "GBK")

## file-read-binary

* 作用：读取文件二进制内容
* 参数数量：1
* 参数作用：文件路径
* 参数类型：string
* 返回值：文件二进制内容
* 返回类型：list
* 示例：(file-read-binary "test.bin")

## file-write!

* 作用：写入文件，存在时覆盖原内容；string按UTF-8编码，list作为binary直接写入
* 参数数量：2
* 参数作用：文件路径、写入内容
* 参数类型：string、\[string|list\]
* 返回值：nil
* 返回类型：word
* 示例：(file-write! "test.txt" "abc")

## file-write!

* 作用：按指定编码格式写入文件，存在时覆盖原内容；string按指定编码格式编码，list作为binary直接写入
* 参数数量：3
* 参数作用：文件路径、写入内容、编码格式
* 参数类型：string、\[string|list\]、string
* 返回值：nil
* 返回类型：word
* 示例：(file-write! "test.txt" "中文" "UTF-8")

## file-append!

* 作用：追加写入文件，文件不存在时创建；string按UTF-8编码，list作为binary直接写入
* 参数数量：2
* 参数作用：文件路径、追加内容
* 参数类型：string、\[string|list\]
* 返回值：nil
* 返回类型：word
* 示例：(file-append! "test.txt" "abc")

## file-append!

* 作用：按指定编码格式追加写入文件，文件不存在时创建；string按指定编码格式编码，list作为binary直接写入
* 参数数量：3
* 参数作用：文件路径、追加内容、编码格式
* 参数类型：string、\[string|list\]、string
* 返回值：nil
* 返回类型：word
* 示例：(file-append! "test.txt" "中文" "UTF-8")

## file-mkdir!

* 作用：创建目录，父目录不存在时一并创建
* 参数数量：1
* 参数作用：目录路径
* 参数类型：string
* 返回值：nil
* 返回类型：word
* 示例：(file-mkdir! "tmp/a")

## file-list

* 作用：列出目录下的文件和子目录名称，结果按名称排序
* 参数数量：1
* 参数作用：目录路径
* 参数类型：string
* 返回值：目录项名称列表
* 返回类型：list
* 示例：(file-list "docs")

## file-copy!

* 作用：复制文件或目录，目标存在时覆盖；目录会递归复制全部内容
* 参数数量：2
* 参数作用：源路径、目标路径
* 参数类型：string、string
* 返回值：nil
* 返回类型：word
* 示例：(file-copy! "test.txt" "copy.txt")

## file-move!

* 作用：移动文件或目录，目标存在时覆盖
* 参数数量：2
* 参数作用：源路径、目标路径
* 参数类型：string、string
* 返回值：nil
* 返回类型：word
* 示例：(file-move! "test.txt" "moved.txt")

## file-delete!

* 作用：删除文件或空目录，路径不存在时不做任何操作
* 参数数量：1
* 参数作用：路径
* 参数类型：string
* 返回值：是否实际删除了文件或目录
* 返回类型：bool
* 示例：(file-delete! "test.txt")
