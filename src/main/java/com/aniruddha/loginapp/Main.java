package com.aniruddha.loginapp;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executors;

/**
 * Entry point of the three-tier demo login application.
 *
 * Uses only the JDK's built-in com.sun.net.httpserver, so the app compiles
 * with a plain `javac` and runs with `java` - no servlet container, no build
 * tool, no external dependencies. That keeps the EC2 user-data script and
 * the Dockerfile trivial.
 *
 * Routes:
 *   GET  /          redirect to /dashboard or /login depending on session
 *   GET  /login     login form
 *   POST /login     check credentials, set session cookie
 *   GET  /dashboard protected page (shows which instance served it)
 *   POST /logout    clear the session
 *   GET  /health    JSON health check for the ALB target group
 */
public class Main {

    private static final String SESSION_COOKIE = "SESSION";
    private final AuthService auth = new AuthService();

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(envOrDefault("PORT", "8080"));
        Main app = new Main();

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", app::handleRoot);
        server.createContext("/login", app::handleLogin);
        server.createContext("/dashboard", app::handleDashboard);
        server.createContext("/logout", app::handleLogout);
        server.createContext("/health", app::handleHealth);
        server.setExecutor(Executors.newFixedThreadPool(16));
        server.start();
        System.out.println("Login app listening on port " + port);
    }

    private void handleRoot(HttpExchange exchange) throws IOException {
        String username = auth.usernameForToken(sessionToken(exchange));
        redirect(exchange, username == null ? "/login" : "/dashboard");
    }

    private void handleLogin(HttpExchange exchange) throws IOException {
        if ("GET".equals(exchange.getRequestMethod())) {
            sendHtml(exchange, 200, Pages.loginPage(null));
            return;
        }
        if (!"POST".equals(exchange.getRequestMethod())) {
            sendHtml(exchange, 405, Pages.loginPage("Method not allowed."));
            return;
        }
        Map<String, String> form = parseForm(
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        String token = auth.login(form.get("username"), form.get("password"));
        if (token == null) {
            sendHtml(exchange, 401, Pages.loginPage("Invalid username or password."));
            return;
        }
        exchange.getResponseHeaders().add("Set-Cookie",
                SESSION_COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Lax");
        redirect(exchange, "/dashboard");
    }

    private void handleDashboard(HttpExchange exchange) throws IOException {
        String username = auth.usernameForToken(sessionToken(exchange));
        if (username == null) {
            redirect(exchange, "/login");
            return;
        }
        String hostname = InetAddress.getLocalHost().getHostName();
        sendHtml(exchange, 200, Pages.dashboardPage(username, hostname));
    }

    private void handleLogout(HttpExchange exchange) throws IOException {
        auth.logout(sessionToken(exchange));
        exchange.getResponseHeaders().add("Set-Cookie",
                SESSION_COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0");
        redirect(exchange, "/login");
    }

    private void handleHealth(HttpExchange exchange) throws IOException {
        byte[] body = "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private String sessionToken(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        if (cookieHeader == null) {
            return null;
        }
        for (String cookie : cookieHeader.split(";")) {
            String[] parts = cookie.trim().split("=", 2);
            if (parts.length == 2 && SESSION_COOKIE.equals(parts[0])) {
                return parts[1];
            }
        }
        return null;
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> fields = new HashMap<>();
        if (body == null || body.isEmpty()) {
            return fields;
        }
        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length == 2
                    ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8)
                    : "";
            fields.put(key, value);
        }
        return fields;
    }

    private static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static String envOrDefault(String name, String fallback) {
        String value = System.getenv(name);
        return (value == null || value.isBlank()) ? fallback : value;
    }
}
