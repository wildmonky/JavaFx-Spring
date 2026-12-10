package com.zhuofan.validator.javafx;

import javafx.application.Platform;

public class JavaFxToolKitInit {

    public static void initToolkits() {
        try {
            Platform.startup(() -> { });
        } catch (IllegalStateException ignored) {
            // 已被其它测试启动
        }
        Platform.setImplicitExit(false);
    }

}
