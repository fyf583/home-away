package com.fyf.config;

import org.apache.http.HttpHost;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EsConfig {

    @Value("${spring.elasticsearch.uris}")
    private String uris;

    @Bean(destroyMethod = "close")
    public RestHighLevelClient restHighLevelClient() {
        String realUri = uris.replace("http://", "");
        String[] arr = realUri.split(":");
        String host = arr[0];
        int port = Integer.parseInt(arr[1]);
        System.out.println("===ES客户端连接地址：" + host + ":" + port);
        return new RestHighLevelClient(
                RestClient.builder(new HttpHost(host, port, "http"))
        );
    }
}
