package com.trae.pinguan;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class PinguanBackendApplication {
    public static void main(String[] args) {
        // 业务时间统一为北京时间，避免服务器默认 UTC 时 LocalDateTime.now() 少 8 小时
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
        SpringApplication.run(PinguanBackendApplication.class, args);
    }
}
