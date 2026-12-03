package com.ptit.integration.portal.config;

import io.netty.channel.ChannelOption;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;

@Configuration
public class WebClientConfig {

    @Bean
    public WebClient academicClient(@Value("${academic.url}") String url) {
        return build(url);
    }

    @Bean
    public WebClient financeClient(@Value("${finance.url}") String url) {
        return build(url);
    }

    private WebClient build(String baseUrl) {
        HttpClient http = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 1000) // kết nối: tối đa 1s
                .responseTimeout(Duration.ofSeconds(3)); // phản hồi: tối đa 3s
        return WebClient.builder()
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(http))
                .build();
    }
}