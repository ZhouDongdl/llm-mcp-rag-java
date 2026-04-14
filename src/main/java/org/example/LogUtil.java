package org.example;

import org.fusesource.jansi.Ansi;

import static org.fusesource.jansi.Ansi.ansi;

public class LogUtil {
    public static final int TOTAL_LENGTH = 80;

    public static void LogTitle(String message) {
        int messageLength = message.length();

        // 计算需要的 padding（4 表示两个空格和两个等号）
        int padding = Math.max(0, TOTAL_LENGTH - messageLength - 4);

        // 计算左右两边的等号数量
        int leftPadding = padding / 2;
        int rightPadding = padding - leftPadding;

        // 构建带等号的标题
        String paddedMessage = String.format("%s %s %s",
                "=".repeat(leftPadding),
                message,
                "=".repeat(rightPadding)
        );

        // 使用 cyan 青色 + bold 粗体输出
        System.out.println(
                ansi()
                        .bold()
                        .fg(Ansi.Color.CYAN)
                        .a(paddedMessage)
                        .reset()
        );
    }
}
