package com.zkcarl.zhitang

internal fun pythonExecutable(): String =
    if (System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)) "python" else "python3"
