package banking;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Minimal built-in Java HTTP server connecting the 3 HTML pages to the real
 * Account, AccountService, ClientController, and TransactionProcessor classes.
 *
 * Run main() to start at http://127.0.0.1:8080/login.html
 */
public class BankingWebServer {

    private static final Path WEB_ROOT = Path.of("src/main/resources/web").toAbsolutePath();
    private static final double DAILY_LIMIT = 1000.0;
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter FULL_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // DOCX State Transition Matrix (Closed is terminal)
    private static final Map<String, Map<String, String>> TRANSITIONS = Map.of(
            "Unverified", Map.of("AdminVerify", "Verified", "AdminReject", "Closed"),
            "Verified",   Map.of("Violation", "Suspended", "AdminClose", "Closed"),
            "Suspended",  Map.of("Appeal", "Verified", "AdminClose", "Closed"),
            "Closed",     Map.of()
    );

    private final HttpServer server;
    private AccountService service;
    private ClientController controller;

    // UI metadata not stored inside Account.java
    private final Map<String, String> owners = new LinkedHashMap<>();
    private final Map<String, Integer> scores = new HashMap<>();
    private final Map<String, Double> dailyUsed = new HashMap<>();
    private LocalDate dailyDate = LocalDate.now();
    private final List<String[]> statements = new ArrayList<>();
    private final List<String[]> auditLog = new ArrayList<>();

    public BankingWebServer(int port) throws IOException {
        resetData();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/state",      this::handleState);
        server.createContext("/api/login",      this::handleLogin);
        server.createContext("/api/deposit",    this::handleDeposit);
        server.createContext("/api/withdraw",   this::handleWithdraw);
        server.createContext("/api/transfer",   this::handleTransfer);
        server.createContext("/api/transition", this::handleTransition);
        server.createContext("/api/reset",      this::handleReset);
        server.createContext("/",               this::serveStatic);
    }

    public static void main(String[] args) throws IOException {
        BankingWebServer app = new BankingWebServer(8080);
        app.start();
        System.out.println("Banking web app running at " + app.getBaseUrl() + "/login.html");
    }

    public void start() { server.start(); }
    public void stop()  { server.stop(0); }
    public String getBaseUrl() { return "http://127.0.0.1:" + server.getAddress().getPort(); }

    public synchronized void resetData() {
        service = new AccountService();
        controller = new ClientController(service);
        owners.clear(); scores.clear(); dailyUsed.clear();
        statements.clear(); auditLog.clear();
        dailyDate = LocalDate.now();

        seed("ACC-1001", "John Doe",     1000.0, "Verified",   720);
        seed("ACC-1002", "Sara Mansour", 2500.0, "Verified",   550);
        seed("ACC-1003", "Omar Hassan",   650.0, "Suspended",  680);
        seed("ACC-1004", "Nadia Karim",   300.0, "Unverified", 700);
        seed("ACC-1005", "Tarek Ali",       0.0, "Closed",     620);
        addAudit("SYSTEM", "ALL", "Seed", "OK", "Loaded 5 demo accounts in AccountService.");
    }

    private void seed(String id, String owner, double balance, String status, int score) {
        service.addAccount(new Account(id, balance, status));
        owners.put(id, owner);
        scores.put(id, score);
        dailyUsed.put(id, 0.0);
        if (balance > 0) addStatement(id, "Deposit", format(balance), "-", format(balance));
    }

    // --- API Handlers ---

    private synchronized void handleState(HttpExchange ex) throws IOException {
        if (!LocalDate.now().equals(dailyDate)) {
            dailyDate = LocalDate.now();
            dailyUsed.replaceAll((k, v) -> 0.0);
        }

        List<String> accJson = new ArrayList<>();
        for (String id : owners.keySet()) {
            Account a = service.findAccount(id);
            accJson.add(String.format(Locale.US,
                    "{\"accountNumber\":\"%s\",\"ownerName\":\"%s\",\"balance\":%.2f,\"status\":\"%s\",\"creditScore\":%d,\"dailyTransferred\":%.2f}",
                    esc(id), esc(owners.get(id)), a.getBalance(), esc(a.getStatus()),
                    scores.getOrDefault(id, 650), dailyUsed.getOrDefault(id, 0.0)));
        }
        List<String> stJson = statements.stream().map(s -> String.format(
                "{\"accountNumber\":\"%s\",\"type\":\"%s\",\"amount\":\"%s\",\"counterparty\":\"%s\",\"balanceAfter\":\"%s\",\"timestamp\":\"%s\"}",
                esc(s[0]), esc(s[1]), esc(s[2]), esc(s[3]), esc(s[4]), esc(s[5]))).toList();
        List<String> logJson = auditLog.stream().map(l -> String.format(
                "{\"time\":\"%s\",\"actor\":\"%s\",\"accountNumber\":\"%s\",\"action\":\"%s\",\"outcome\":\"%s\",\"message\":\"%s\"}",
                esc(l[0]), esc(l[1]), esc(l[2]), esc(l[3]), esc(l[4]), esc(l[5]))).toList();

        sendJson(ex, 200, "{\"accounts\":[" + String.join(",", accJson)
                + "],\"statements\":[" + String.join(",", stJson)
                + "],\"auditLog\":[" + String.join(",", logJson) + "]}");
    }

    private synchronized void handleLogin(HttpExchange ex) throws IOException {
        Map<String, String> p = readParams(ex);
        String id = p.getOrDefault("clientId", "").trim();
        String pw = p.getOrDefault("password", "");
        String role = p.getOrDefault("role", "");

        String idErr = id.isEmpty() ? "Client ID cannot be blank."
                : !id.matches("^ACC-\\d{4}$") ? "Invalid format. Expected format: ACC-XXXX." : "";
        String pwErr = pw.isEmpty() ? "Password cannot be blank."
                : pw.length() < 4 ? "Password must be at least 4 characters long."
                : pw.length() > 8 ? "Password cannot exceed 8 characters."
                : !pw.matches("^[A-Za-z0-9]+$") ? "Password must contain alphanumeric characters only." : "";
        String roleErr = (!role.equals("Client") && !role.equals("Administrator")) ? "Please select a user role." : "";

        if (!idErr.isEmpty() || !pwErr.isEmpty() || !roleErr.isEmpty()) {
            sendJson(ex, 400, String.format(
                    "{\"ok\":false,\"clientIdError\":\"%s\",\"passwordError\":\"%s\",\"roleError\":\"%s\"}",
                    esc(idErr), esc(pwErr), esc(roleErr)));
            return;
        }
        if (role.equals("Client")) {
            if (service.findAccount(id) == null) {
                seed(id, "Client " + id.substring(4), 0.0, "Unverified", 650);
                addAudit(id, id, "Register", "OK", "Registered as Unverified.");
            }
            addAudit(id, id, "Login", "OK", "Signed in as Client.");
        } else {
            addAudit(id, "ADMIN", "Login", "OK", "Signed in as Administrator.");
        }
        sendJson(ex, 200, String.format("{\"ok\":true,\"clientId\":\"%s\",\"role\":\"%s\"}", esc(id), esc(role)));
    }

    private synchronized void handleDeposit(HttpExchange ex) throws IOException {
        Map<String, String> p = readParams(ex);
        String id = p.getOrDefault("accountNumber", "");
        String raw = p.getOrDefault("amount", "");
        Double amount = parseAmount(raw);
        if (amount == null) { sendResult(ex, false, amountError(raw)); return; }

        Account acc = service.findAccount(id);
        if (acc == null) { sendResult(ex, false, "Deposit failed: Account not found."); return; }
        if (acc.getStatus().equals("Unverified")) { fail(ex, id, "Deposit", "Deposit failed: Account is Unverified."); return; }

        // Calls ClientController -> AccountService -> Account.deposit()
        String result = controller.handleDeposit(id, amount);
        if (!result.equals("Deposit successful")) { fail(ex, id, "Deposit", result); return; }

        String bal = format(acc.getBalance());
        addStatement(id, "Deposit", format(amount), "-", bal);
        addAudit(id, id, "Deposit", "OK", "Deposited " + format(amount));
        sendResult(ex, true, result + ". New balance: " + bal);
    }

    private synchronized void handleWithdraw(HttpExchange ex) throws IOException {
        Map<String, String> p = readParams(ex);
        String id = p.getOrDefault("accountNumber", "");
        String raw = p.getOrDefault("amount", "");
        Double amount = parseAmount(raw);
        if (amount == null) { sendResult(ex, false, amountError(raw)); return; }

        Account acc = service.findAccount(id);
        if (acc == null) { sendResult(ex, false, "Withdrawal failed: Account not found."); return; }
        if (!acc.getStatus().equals("Verified")) { fail(ex, id, "Withdraw", "Withdrawal failed: Account is " + acc.getStatus() + "."); return; }

        int score = scores.getOrDefault(id, 650);
        if (score < 300 || score > 850) { fail(ex, id, "Withdraw", "Invalid credit score. Score must be between 300 and 850."); return; }
        if (!TransactionProcessor.validateTransactionMetrics(amount, acc.getBalance(), acc.getStatus(), score)) {
            fail(ex, id, "Withdraw", "Transaction denied: Credit score below 600 threshold for high-value requests.");
            return;
        }

        // Calls ClientController -> AccountService -> Account.withdraw()
        String result = controller.handleWithdrawal(id, amount);
        if (!result.equals("Withdrawal successful")) { fail(ex, id, "Withdraw", result); return; }

        String bal = format(acc.getBalance());
        addStatement(id, "Withdrawal", format(amount), "-", bal);
        addAudit(id, id, "Withdraw", "OK", "Withdrew " + format(amount));
        sendResult(ex, true, result + ". New balance: " + bal);
    }

    private synchronized void handleTransfer(HttpExchange ex) throws IOException {
        Map<String, String> p = readParams(ex);
        String fromId = p.getOrDefault("fromAccount", "").trim();
        String toId = p.getOrDefault("toAccount", "").trim();
        String raw = p.getOrDefault("amount", "");
        Double amount = parseAmount(raw);
        if (amount == null) { sendResult(ex, false, amountError(raw)); return; }
        if (!toId.matches("^ACC-\\d{4}$")) { sendResult(ex, false, "Invalid format. Expected format: ACC-XXXX."); return; }
        if (fromId.equals(toId)) { sendResult(ex, false, "Transfer failed: Source and target must differ."); return; }

        Account from = service.findAccount(fromId);
        Account to = service.findAccount(toId);
        if (from == null || to == null) { sendResult(ex, false, "Transfer failed: Account not found."); return; }

        String limitMsg = "Transfer failed: Check status, balance, or transfer limit ($1,000.00)";
        double used = dailyUsed.getOrDefault(fromId, 0.0);
        if (!from.getStatus().equals("Verified") || to.getStatus().equals("Closed") || to.getStatus().equals("Unverified")
                || amount > from.getBalance() || amount > DAILY_LIMIT || used + amount > DAILY_LIMIT) {
            fail(ex, fromId, "Transfer", limitMsg);
            return;
        }

        int score = scores.getOrDefault(fromId, 650);
        if (!TransactionProcessor.validateTransactionMetrics(amount, from.getBalance(), from.getStatus(), score)) {
            fail(ex, fromId, "Transfer", "Transaction denied: Credit score below 600 threshold for high-value requests.");
            return;
        }

        // Calls ClientController -> Account.transfer()
        if (!controller.handleTransfer(fromId, toId, amount).equals("Transfer successful")) {
            fail(ex, fromId, "Transfer", limitMsg);
            return;
        }
        dailyUsed.put(fromId, Math.round((used + amount) * 100.0) / 100.0);
        addStatement(fromId, "Transfer Out", format(amount), toId, format(from.getBalance()));
        addStatement(toId, "Transfer In", format(amount), fromId, format(to.getBalance()));
        addAudit(fromId, fromId, "Transfer", "OK", "Sent " + format(amount) + " to " + toId);
        sendResult(ex, true, "Transfer successful: " + format(amount) + " sent to " + toId + ".");
    }

    private synchronized void handleTransition(HttpExchange ex) throws IOException {
        Map<String, String> p = readParams(ex);
        String id = p.getOrDefault("accountNumber", "");
        String trigger = p.getOrDefault("trigger", "");
        String actor = p.getOrDefault("actor", "ADMIN");

        Account acc = service.findAccount(id);
        if (acc == null) { sendResult(ex, false, "Account not found."); return; }

        String oldStatus = acc.getStatus();
        if (!TRANSITIONS.getOrDefault(oldStatus, Map.of()).containsKey(trigger)) {
            String msg = "Blocked illegal transition: " + trigger + " from " + oldStatus + ".";
            addAudit(actor, id, trigger, "BLOCKED", msg);
            sendResult(ex, false, msg);
            return;
        }

        // Map DOCX triggers to Account.updateStatus() (AdminReject uses setStatus — see DEF-02)
        switch (trigger) {
            case "AdminVerify" -> acc.updateStatus("Verify");
            case "Violation"   -> acc.updateStatus("Violation");
            case "Appeal"      -> acc.updateStatus("Appeal");
            case "AdminClose"  -> acc.updateStatus("AdminAction");
            case "AdminReject" -> acc.setStatus("Closed");
        }
        addAudit(actor, id, trigger, "OK", oldStatus + " -> " + acc.getStatus());
        sendResult(ex, true, id + " updated: " + oldStatus + " -> " + acc.getStatus() + ".");
    }

    private synchronized void handleReset(HttpExchange ex) throws IOException {
        resetData();
        sendResult(ex, true, "Demo data reset.");
    }

    // --- Static Files & Small Helpers ---

    private void serveStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/login.html";
        Path file = WEB_ROOT.resolve(path.substring(1)).normalize();
        if (!file.startsWith(WEB_ROOT) || !Files.isRegularFile(file)) {
            ex.sendResponseHeaders(404, 0);
            ex.close();
            return;
        }
        String type = path.endsWith(".css") ? "text/css; charset=UTF-8"
                : path.endsWith(".js") ? "application/javascript; charset=UTF-8"
                : "text/html; charset=UTF-8";
        byte[] bytes = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(200, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    private void fail(HttpExchange ex, String accNo, String action, String message) throws IOException {
        addAudit(accNo, accNo, action, "BLOCKED", message);
        sendResult(ex, false, message);
    }

    private void addAudit(String actor, String accNo, String action, String outcome, String message) {
        auditLog.add(0, new String[]{LocalDateTime.now().format(TIME_FMT), actor, accNo, action, outcome, message});
    }

    private void addStatement(String accNo, String type, String amount, String other, String balAfter) {
        statements.add(0, new String[]{accNo, type, amount, other, balAfter, LocalDateTime.now().format(FULL_FMT)});
    }

    private static Double parseAmount(String raw) {
        String s = raw.trim();
        if (!s.matches("^-?\\d+(\\.\\d{1,2})?$")) return null;
        double v = Double.parseDouble(s);
        return v > 0 ? v : null;
    }

    private static String amountError(String raw) {
        String s = raw.trim();
        if (s.isEmpty()) return "Amount is required. Enter a positive number.";
        return s.matches("^-?\\d+(\\.\\d{1,2})?$")
                ? "Invalid amount: Amount must be greater than zero."
                : "Invalid amount: Enter numeric values only.";
    }

    private static Map<String, String> readParams(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        if (body.isEmpty()) return map;
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            map.put(URLDecoder.decode(kv[0], StandardCharsets.UTF_8),
                    kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "");
        }
        return map;
    }

    private static void sendResult(HttpExchange ex, boolean ok, String message) throws IOException {
        sendJson(ex, ok ? 200 : 400, "{\"ok\":" + ok + ",\"message\":\"" + esc(message) + "\"}");
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }

    private static String format(double v) { return String.format(Locale.US, "$%,.2f", v); }
    private static String esc(String s)    { return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " "); }
}
