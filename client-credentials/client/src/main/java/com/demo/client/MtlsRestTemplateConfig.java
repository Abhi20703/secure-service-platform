package com.demo.client;

import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import javax.net.ssl.SSLContext;
import java.net.http.HttpClient;

@Configuration
@Profile("mtls")
public class MtlsRestTemplateConfig {

    @Bean
    @Primary
    public RestTemplate mtlsRestTemplate(SslBundles sslBundles) {
        SSLContext sslContext = sslBundles.getBundle("mtls-client").createSslContext();
        HttpClient httpClient = HttpClient.newBuilder().sslContext(sslContext).build();
        return new RestTemplate(new JdkClientHttpRequestFactory(httpClient));
    }
}