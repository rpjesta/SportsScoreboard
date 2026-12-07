package MicroProject1;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class SportsScoreboard {
    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equalsIgnoreCase("--console")) {
            runConsole();
        } else {
            startWebServer();
        }
    }

    private static void startWebServer() throws IOException {
        String configuredPort = System.getenv("PORT");
        int port = configuredPort == null ? 8080 : Integer.parseInt(configuredPort);
        HttpServer server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        server.createContext("/api/score", SportsScoreboard::handleScoreRequest);
        server.createContext("/", SportsScoreboard::servePage);
        server.start();
        String localUrl = "http://localhost:" + port;
        if (configuredPort == null) {
            System.out.println("Sports Scoreboard is running at " + localUrl);
            System.out.println("Keep this window open while using the page. Press Ctrl+C to stop.");
        } else {
            System.out.println("Sports Scoreboard is listening on cloud port " + port);
        }
        openScoreboardInBrowser(localUrl);
    }

    private static void openScoreboardInBrowser(String url) {
        try {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().browse(URI.create(url));
            } else {
                System.out.println("Open " + url + " in your browser.");
            }
        } catch (Exception exception) {
            System.out.println("Open " + url + " in your browser.");
        }
    }

    private static void servePage(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET") ||
                !(exchange.getRequestURI().getPath().equals("/") ||
                  exchange.getRequestURI().getPath().equals("/index.html"))) {
            sendText(exchange, 404, "Not found");
            return;
        }

        Path page = Path.of("index.html");
        if (!Files.isRegularFile(page)) {
            sendText(exchange, 404, "index.html was not found. Run SportsScoreboard from the project folder.");
            return;
        }
        byte[] content = Files.readAllBytes(page);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(200, content.length);
        exchange.getResponseBody().write(content);
        exchange.close();
    }

    private static void handleScoreRequest(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("POST")) {
            sendText(exchange, 405, "Use POST");
            return;
        }
        try {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            Map<String, String> fields = parseForm(body);
            int teamCount = parseCount(fields, "teamCount", 2, 50);
            String[] names = new String[teamCount];
            int[] totals = new int[teamCount];
            String[] topNames = new String[teamCount];
            int[] topScores = new int[teamCount];

            for (int team = 0; team < teamCount; team++) {
                String suffix = "_" + team;
                names[team] = requiredText(fields, "teamName" + suffix);
                int playerCount = parseCount(fields, "playerCount" + suffix, 1, 100);
                String[] playerNames = new String[playerCount];
                int[] playerScores = new int[playerCount];
                for (int player = 0; player < playerCount; player++) {
                    String playerSuffix = suffix + "_" + player;
                    playerNames[player] = requiredText(fields, "playerName" + playerSuffix);
                    playerScores[player] = parseScore(fields, "playerScore" + playerSuffix);
                    totals[team] = Math.addExact(totals[team], playerScores[player]);
                }
                int best = findHighestScore(playerScores);
                topNames[team] = playerNames[best];
                topScores[team] = playerScores[best];
            }

            sendJson(exchange, 200, buildResultsJson(names, totals, topNames, topScores));
        } catch (IllegalArgumentException | ArithmeticException exception) {
            sendJson(exchange, 400, "{\"error\":" + jsonString(exception.getMessage()) + "}");
        }
    }

    private static Map<String, String> parseForm(String body) {
        Map<String, String> fields = new HashMap<>();
        if (body.isEmpty()) return fields;
        for (String pair : body.split("&")) {
            String[] parts = pair.split("=", 2);
            String key = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
            String value = parts.length == 2 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "";
            fields.put(key, value);
        }
        return fields;
    }

    private static int parseCount(Map<String, String> fields, String key, int min, int max) {
        int value = parseScore(fields, key);
        if (value < min || value > max) {
            throw new IllegalArgumentException("Invalid number of teams or players.");
        }
        return value;
    }

    private static int parseScore(Map<String, String> fields, String key) {
        String raw = fields.get(key);
        if (raw == null || !raw.matches("\\d{1,9}")) {
            throw new IllegalArgumentException("Scores must be whole, non-negative numbers.");
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("The score is too large.");
        }
    }

    private static String requiredText(Map<String, String> fields, String key) {
        String value = fields.get(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException("Team and player names cannot be empty.");
        }
        return value.trim();
    }

    private static String buildResultsJson(String[] names, int[] totals,
                                           String[] topNames, int[] topScores) {
        int[] ranking = new int[names.length];
        for (int i = 0; i < ranking.length; i++) ranking[i] = i;
        for (int i = 0; i < ranking.length - 1; i++) {
            for (int j = i + 1; j < ranking.length; j++) {
                if (totals[ranking[j]] > totals[ranking[i]]) {
                    int temp = ranking[i];
                    ranking[i] = ranking[j];
                    ranking[j] = temp;
                }
            }
        }

        StringBuilder json = new StringBuilder("{\"teams\":[");
        for (int place = 0; place < ranking.length; place++) {
            int team = ranking[place];
            if (place > 0) json.append(',');
            json.append("{\"name\":").append(jsonString(names[team]))
                    .append(",\"total\":").append(totals[team])
                    .append(",\"topPlayer\":{\"name\":").append(jsonString(topNames[team]))
                    .append(",\"score\":").append(topScores[team]).append("}}");
        }
        return json.append("]}").toString();
    }

    private static String jsonString(String value) {
        StringBuilder escaped = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"': escaped.append("\\\""); break;
                case '\\': escaped.append("\\\\"); break;
                case '\n': escaped.append("\\n"); break;
                case '\r': escaped.append("\\r"); break;
                case '\t': escaped.append("\\t"); break;
                default:
                    if (ch < 0x20) escaped.append(String.format("\\u%04x", (int) ch));
                    else escaped.append(ch);
            }
        }
        return escaped.append('"').toString();
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void sendText(HttpExchange exchange, int status, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void runConsole() {
        Scanner input = new Scanner(System.in);
        System.out.print("How many teams are playing? ");
        int teamCount = readPositiveInt(input);
        String[] teamNames = new String[teamCount];
        int[] teamScores = new int[teamCount];
        String[] topPlayerNames = new String[teamCount];
        int[] topPlayerScores = new int[teamCount];

        for (int team = 0; team < teamCount; team++) {
            System.out.print("\nEnter team " + (team + 1) + " name: ");
            teamNames[team] = readName(input, "Team");
            System.out.print("How many players are on " + teamNames[team] + "? ");
            int playerCount = readPositiveInt(input);
            String[] playerNames = new String[playerCount];
            int[] playerScores = new int[playerCount];
            for (int player = 0; player < playerCount; player++) {
                System.out.print("Player " + (player + 1) + " name: ");
                playerNames[player] = readName(input, "Player");
                System.out.print("Score for " + playerNames[player] + ": ");
                playerScores[player] = readNonNegativeInt(input);
                teamScores[team] += playerScores[player];
            }
            int best = findHighestScore(playerScores);
            topPlayerNames[team] = playerNames[best];
            topPlayerScores[team] = playerScores[best];
        }
        displayResults(teamNames, teamScores, topPlayerNames, topPlayerScores);
    }

    private static String readName(Scanner input, String type) {
        String name = input.nextLine().trim();
        while (name.isEmpty()) {
            System.out.print(type + " name cannot be empty. Enter it again: ");
            name = input.nextLine().trim();
        }
        return name;
    }

    private static int readPositiveInt(Scanner input) {
        int value;
        do {
            while (!input.hasNextInt()) {
                System.out.print("Please enter a whole number: ");
                input.nextLine();
            }
            value = input.nextInt();
            input.nextLine();
            if (value <= 0) System.out.print("Please enter a number greater than 0: ");
        } while (value <= 0);
        return value;
    }

    private static int readNonNegativeInt(Scanner input) {
        int value;
        do {
            while (!input.hasNextInt()) {
                System.out.print("Please enter a whole number: ");
                input.nextLine();
            }
            value = input.nextInt();
            input.nextLine();
            if (value < 0) System.out.print("Score cannot be negative. Enter it again: ");
        } while (value < 0);
        return value;
    }

    private static int findHighestScore(int[] scores) {
        int highest = 0;
        for (int i = 1; i < scores.length; i++) {
            if (scores[i] > scores[highest]) highest = i;
        }
        return highest;
    }

    private static void displayResults(String[] names, int[] scores,
                                       String[] topPlayers, int[] topScores) {
        int[] ranking = new int[names.length];
        for (int i = 0; i < ranking.length; i++) ranking[i] = i;
        for (int i = 0; i < ranking.length - 1; i++) {
            for (int j = i + 1; j < ranking.length; j++) {
                if (scores[ranking[j]] > scores[ranking[i]]) {
                    int temp = ranking[i]; ranking[i] = ranking[j]; ranking[j] = temp;
                }
            }
        }
        System.out.println("\n=== Final Scoreboard ===");
        for (int place = 0; place < ranking.length; place++) {
            int team = ranking[place];
            System.out.println((place + 1) + ". " + names[team] + " - " + scores[team]
                    + " points | Top player: " + topPlayers[team]
                    + " (" + topScores[team] + " points)");
        }
        System.out.println("Winner: " + names[ranking[0]] + "!");
    }
}
