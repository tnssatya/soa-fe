package com.gridpulse.ui;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class GridPulseClient {
    private final RestClient client;
    public GridPulseClient(RestClient.Builder builder,
                           @Value("${gridpulse.gateway.url:http://localhost:8080}") String gatewayUrl) {
        this.client = builder.baseUrl(gatewayUrl).build();
    }
    public Map<String,Object> register(String username, String password) {
        return client.post().uri("/auth/register").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", username, "password", password))
                .retrieve().body(new ParameterizedTypeReference<Map<String,Object>>() {});
    }
    public Map<String,Object> login(String username, String password) {
        return client.post().uri("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", username, "password", password))
                .retrieve().body(new ParameterizedTypeReference<Map<String,Object>>() {});
    }
    public List<Map<String,Object>> meters(String token) { return getList("/meters", token); }
    public Map<String,Object> createMeter(String token, String number, String location, double threshold) {
        return post("/meters", token, Map.of("meterNumber",number,"location",location,"threshold",threshold));
    }
    public List<Map<String,Object>> usage(String token) { return getList("/usage", token); }
    public Map<String,Object> createUsage(String token, long meterId, double consumption, double voltage, double current) {
        return post("/usage", token, Map.of("meterId",meterId,"consumptionKwh",consumption,"voltage",voltage,"current",current));
    }
    public List<Map<String,Object>> alerts(String token) { return getList("/alerts", token); }
    public Map<String,Object> checkAlert(String token, long meterId, double consumption, double threshold) {
        return post("/alerts/check", token, Map.of("meterId",meterId,"consumptionKwh",consumption,"threshold",threshold));
    }
    private List<Map<String,Object>> getList(String uri, String token) {
        return client.get().uri(uri).headers(h -> h.setBearerAuth(token)).retrieve()
                .body(new ParameterizedTypeReference<List<Map<String,Object>>>() {});
    }
    private Map<String,Object> post(String uri, String token, Map<String,Object> body) {
        return client.post().uri(uri).headers(h -> h.setBearerAuth(token)).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(new ParameterizedTypeReference<Map<String,Object>>() {});
    }
}
