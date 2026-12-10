package com.zhuofan.validator.spring.service;

import com.zhuofan.validator.javafx.JavaFxToolKitInit;
import com.zhuofan.validator.spring.MainApplication;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = MainApplication.class)
class SignalServiceTest {

    @Resource
    private DeviceInfoService service;

    @BeforeAll
    public static void init() {
        JavaFxToolKitInit.initToolkits();
    }

    @Test
    void recalcSortIndex() {
        service.recalcSortIndex();
    }
}