package com.aniruddha.loginapp;

/** HTML pages for the login app, rendered as plain strings (no template engine). */
public final class Pages {

    private Pages() {
    }

    private static String layout(String title, String body) {
        return "<!DOCTYPE html>\n"
                + "<html lang=\"en\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<title>" + title + " - Three-Tier Login App</title>"
                + "<style>"
                + "body{font-family:system-ui,sans-serif;margin:0;background:#f4f6f8;color:#16202a}"
                + "main{max-width:420px;margin:56px auto;background:#fff;padding:28px;"
                + "border-radius:12px;box-shadow:0 4px 24px rgba(0,0,0,.08)}"
                + "label{display:block;margin:14px 0 4px;font-weight:600;font-size:.9rem}"
                + "input{width:100%;padding:10px;box-sizing:border-box;border:1px solid #c9d2da;border-radius:8px}"
                + "button{margin-top:20px;width:100%;padding:12px;border:0;border-radius:8px;"
                + "background:#14532d;color:#fff;font-size:1rem;cursor:pointer}"
                + ".error{background:#fdeeee;padding:12px;border-radius:8px}"
                + "</style></head><body><main>" + body + "</main></body></html>";
    }

    public static String loginPage(String errorMessage) {
        String error = (errorMessage == null || errorMessage.isEmpty())
                ? ""
                : "<p class=\"error\">" + escapeHtml(errorMessage) + "</p>";
        return layout("Login",
                "<h1>Welcome back</h1>"
                + "<p>Sign in to the three-tier demo application.</p>"
                + error
                + "<form method=\"post\" action=\"/login\">"
                + "<label for=\"username\">Username</label>"
                + "<input id=\"username\" name=\"username\" autocomplete=\"username\" required>"
                + "<label for=\"password\">Password</label>"
                + "<input id=\"password\" name=\"password\" type=\"password\" "
                + "autocomplete=\"current-password\" required>"
                + "<button type=\"submit\">Log in</button>"
                + "</form>");
    }

    public static String dashboardPage(String username, String hostname) {
        return layout("Dashboard",
                "<h1>Hello, " + escapeHtml(username) + "</h1>"
                + "<p>You are logged in. This response was served by instance "
                + "<strong>" + escapeHtml(hostname) + "</strong> behind the "
                + "Application Load Balancer.</p>"
                + "<form method=\"post\" action=\"/logout\">"
                + "<button type=\"submit\">Log out</button>"
                + "</form>");
    }

    static String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
