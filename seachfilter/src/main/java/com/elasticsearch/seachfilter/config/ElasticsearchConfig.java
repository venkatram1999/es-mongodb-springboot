package com.example.esdemo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.elasticsearch.client.ClientConfiguration;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchConfiguration;

@Configuration
public class ElasticsearchConfig extends ElasticsearchConfiguration {

    // This reads "http://localhost:9200" from yaml
    @Value("${spring.elasticsearch.uris}")
    private String elasticsearchUri;

    @Override
    public ClientConfiguration clientConfiguration() {

        // connectedTo() needs "localhost:9200" NOT "http://localhost:9200"
        // So we strip the http:// part here
        String host = elasticsearchUri
                .replace("https://", "")
                .replace("http://", "");

        return ClientConfiguration.builder()
                .connectedTo(host)   // "localhost:9200"
                .withConnectTimeout(5000)
                .withSocketTimeout(30000)
                .build();
    }
}