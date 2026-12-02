package com.demo.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.Authenticator;

@Service
public class Service2Client {
    private final RestTemplate rest;
    private final OAuth2AuthorizedClientManager manager;

    @Value("${service2.url}")
    String service2Url;

    public Service2Client(RestTemplate rest, OAuth2AuthorizedClientManager manager) {
        this.rest = rest;
        this.manager = manager;
    }

    public String fetchData() {
     /*   var authRequest = OAuth2AuthorizeRequest
                .withClientRegistrationId("keycloak-client")
                .principal("machine")
                .build();

        var client = manager.authorize(authRequest);

        if (client == null) {
            throw new IllegalStateException(
                    "OAuth2 authorization returned null"
            );
        }

        System.out.println("OAuth2 authorization successful");
        System.out.println("Access token obtained successfully");

        String token = client.getAccessToken().getTokenValue();

        System.out.println("Service 2 URL: " + service2Url);
        System.out.println("Calling endpoint: " + service2Url + "/data");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        System.out.println("Calling Service 2: " + service2Url + "/data");

        var resp = rest.exchange(
                service2Url + "/data",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class
        );
        return resp.getBody();*/

        //Code to reuse tokens
        Authentication auth = SecurityContextHolder.getContext()
                .getAuthentication();
        String incomingToken = null;

        if (auth instanceof JwtAuthenticationToken jwtAuthenticationToken)
            incomingToken = jwtAuthenticationToken.getToken().getTokenValue();

        System.out.println("Token Value:" + incomingToken);
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(incomingToken);
        System.out.println("Calling Service 2: " + service2Url + "/data");

        var resp = rest.exchange(
                service2Url + "/data",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                String.class
        );
        return resp.getBody();
    }
}