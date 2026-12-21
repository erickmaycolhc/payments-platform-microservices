package com.service.transaction.service.support;


import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class FakeAccountService {
    private static final String PATH = "/api/v1/accounts/";

    private final HttpServer server;
    private final Map<String, Integer> statusByAccount = new ConcurrentHashMap<>();
    private final List<String> authorizationHeaders = new CopyOnWriteArrayList<>();

    public FakeAccountService() {
        try {
            server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        server.createContext(PATH, exchange -> {
            String accountNumber = exchange.getRequestURI().getPath().substring(PATH.length());
            authorizationHeaders.add(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.sendResponseHeaders(statusByAccount.getOrDefault(accountNumber, 404), -1);
            exchange.close();
        });
        server.start();
    }

    public int port() {
        return server.getAddress().getPort();
    }

    // Status the fake returns for GET /api/v1/accounts/{accountNumber}. Unknown accounts return 404.
    public void respond(String accountNumber, int status) {
        statusByAccount.put(accountNumber, status);
    }

    public List<String> authorizationHeaders() {
        return authorizationHeaders;
    }

}
