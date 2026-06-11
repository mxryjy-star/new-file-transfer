package com.example.filetransfer.config;

import com.example.filetransfer.websocket.ProgressWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 配置类
 * 注册 WebSocket 处理器，用于实时推送传输进度
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    /** WebSocket 端点路径 */
    private static final String WS_ENDPOINT = "/ws/progress";

    /** 允许的源地址（* 表示允许所有来源） */
    private static final String ALLOWED_ORIGINS = "*";

    private final ProgressWebSocketHandler progressWebSocketHandler;

    public WebSocketConfig(ProgressWebSocketHandler progressWebSocketHandler) {
        this.progressWebSocketHandler = progressWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(progressWebSocketHandler, WS_ENDPOINT)
                .setAllowedOrigins(ALLOWED_ORIGINS);
    }
}
