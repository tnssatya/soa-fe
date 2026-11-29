package com.gridpulse.ui;

import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.HttpClientErrorException;

/** Tests the web pages. The gateway client is mocked, so no other service is needed. */
@WebMvcTest(UiController.class)
class UiControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private GridPulseClient client;

    @Test
    void loginPageLoads() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
    }

    @Test
    void protectedPageRedirectsToLoginWhenNotLoggedIn() throws Exception {
        mvc.perform(get("/meters")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/usage")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/alerts")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void successfulLoginStoresTokenInSession() throws Exception {
        when(client.login("alice", "pw")).thenReturn(Map.of("token", "jwt-123", "username", "alice"));

        mvc.perform(post("/login").param("username", "alice").param("password", "pw"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(request().sessionAttribute("token", "jwt-123"));
    }

    @Test
    void failedLoginShowsErrorMessage() throws Exception {
        when(client.login("alice", "bad")).thenThrow(new RuntimeException("401"));

        mvc.perform(post("/login").param("username", "alice").param("password", "bad"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"))
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void metersPageShowsMetersWhenLoggedIn() throws Exception {
        when(client.meters("jwt-123")).thenReturn(List.of(Map.of("id", 1, "meterNumber", "M-1", "location", "X", "threshold", 10.0)));

        mvc.perform(get("/meters").sessionAttr("token", "jwt-123"))
                .andExpect(status().isOk())
                .andExpect(view().name("meters"))
                .andExpect(model().attributeExists("meters"));
    }

    @Test
    void loggingUsageDoesNotCallAlertCheckAnymore() throws Exception {
        mvc.perform(post("/usage").sessionAttr("token", "jwt-123")
                        .param("meterId", "1").param("consumptionKwh", "5")
                        .param("voltage", "230").param("current", "4"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/alerts"));

        verify(client).createUsage("jwt-123", 1L, 5.0, 230.0, 4.0);
        verify(client, never()).checkAlert(anyString(), anyLong(), anyDouble(), anyDouble());
    }

    @Test
    void expiredTokenSendsUserBackToLogin() throws Exception {
        when(client.meters("old")).thenThrow(HttpClientErrorException.create(
                HttpStatus.UNAUTHORIZED, "Unauthorized", HttpHeaders.EMPTY, new byte[0], null));

        mvc.perform(get("/meters").sessionAttr("token", "old"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void otherBackendErrorShowsErrorPage() throws Exception {
        when(client.alerts("jwt-123")).thenThrow(new RuntimeException("boom"));

        mvc.perform(get("/alerts").sessionAttr("token", "jwt-123"))
                .andExpect(status().isOk())
                .andExpect(view().name("error"));
    }
}
