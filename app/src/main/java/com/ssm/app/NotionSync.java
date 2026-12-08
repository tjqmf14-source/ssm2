package com.ssm.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

public final class NotionSync {
    public static final String TARGET = "notion";
    private static final String API_ROOT = "https://api.notion.com/v1";
    private static final String API_VERSION = "2026-03-11";
    private static final String TRANSACTION_ID = "transaction_id";
    private static final ConcurrentHashMap<Thread, HttpURLConnection> REQUESTS = new ConcurrentHashMap<>();
    private static volatile DataSourceSchema lastSchema;

    private NotionSync() {}

    public static String validateConnection(Context context) throws Exception {
        return validateConnection(SecretStore.getNotionToken(context), IntegrationSettings.notionDataSource(context));
    }

    public static String validateConnection(String token, String dataSourceId) throws Exception {
        DataSourceSchema schema = retrieveSchema(requireToken(token), normalizeId(dataSourceId));
        return schema.displayName;
    }

    static String upsert(Context context, Transaction transaction, String remoteId) throws Exception {
        String token = requireToken(SecretStore.getNotionToken(context));
        String sourceId = normalizeId(IntegrationSettings.notionDataSource(context));
        DataSourceSchema schema = lastSchema;
        if (schema == null || !sourceId.equals(schema.id) || System.currentTimeMillis() >= schema.expiresAt) {
            schema = retrieveSchema(token, sourceId);
        }

        JSONObject page = findOwnedPage(token, sourceId, transaction.transactionId, remoteId);
        JSONObject body = new JSONObject().put("properties", properties(transaction, schema.titleProperty));
        try {
            if (page == null) {
                body.put("parent", new JSONObject().put("type", "data_source_id").put("data_source_id", sourceId));
                JSONObject created = request("POST", "/pages", token, body);
                return normalizeId(created.getString("id"));
            }

            String pageId = normalizeId(page.getString("id"));
            if (page.optBoolean("in_trash")) body.put("in_trash", false);
            request("PATCH", "/pages/" + pageId, token, body);
            return pageId;
        } catch (HttpFailure failure) {
            if (failure.status == 400) lastSchema = null;
            throw failure;
        }
    }

    static void trash(Context context, String transactionId, String remoteId) throws Exception {
        String token = requireToken(SecretStore.getNotionToken(context));
        String sourceId = normalizeId(IntegrationSettings.notionDataSource(context));
        JSONObject page = findOwnedPage(token, sourceId, transactionId, remoteId);
        if (page == null || page.optBoolean("in_trash")) return;
        request("PATCH", "/pages/" + normalizeId(page.getString("id")), token,
                new JSONObject().put("in_trash", true));
    }

    private static JSONObject findOwnedPage(String token, String sourceId, String transactionId, String remoteId)
            throws Exception {
        String pageId = remoteId == null ? "" : remoteId;
        if (validId(pageId)) {
            try {
                JSONObject saved = request("GET", "/pages/" + normalizeId(pageId), token, null);
                if (ownedPage(saved, sourceId, transactionId)) return saved;
            } catch (HttpFailure failure) {
                if (failure.status != 404) throw failure;
            }
        }

        JSONObject filter = new JSONObject().put("property", TRANSACTION_ID)
                .put("rich_text", new JSONObject().put("equals", transactionId));
        JSONObject response = request("POST", "/data_sources/" + sourceId + "/query", token,
                new JSONObject().put("filter", filter).put("page_size", 2));
        JSONArray pages = response.getJSONArray("results");
        if (pages.length() == 0) return null;
        if (pages.length() != 1 || !ownedPage(pages.getJSONObject(0), sourceId, transactionId)) {
            throw new AmbiguousPage();
        }
        return pages.getJSONObject(0);
    }

    static boolean ownedPage(JSONObject page, String sourceId, String transactionId) {
        JSONObject parent = page.optJSONObject("parent");
        if (!"page".equals(page.optString("object")) || parent == null
                || !sourceId.equals(parent.optString("data_source_id"))) return false;
        JSONObject properties = page.optJSONObject("properties");
        if (properties == null) return false;
        JSONObject marker = properties.optJSONObject(TRANSACTION_ID);
        return marker != null && transactionId.equals(plainText(marker.optJSONArray("rich_text")));
    }

    private static DataSourceSchema retrieveSchema(String token, String sourceId) throws Exception {
        JSONObject source = request("GET", "/data_sources/" + sourceId, token, null);
        if (source.optBoolean("in_trash") || source.optBoolean("is_archived")) {
            throw new IllegalStateException("사용 가능한 Notion 데이터 소스를 선택해 주세요.");
        }
        String titleProperty = validateSchema(source.optJSONObject("properties"));
        String displayName = plainText(source.optJSONArray("title"));
        DataSourceSchema schema = new DataSourceSchema(sourceId, titleProperty,
                displayName.isEmpty() ? sourceId : displayName);
        lastSchema = schema;
        return schema;
    }

    static String validateSchema(JSONObject properties) {
        if (properties == null) throw new IllegalStateException("Notion 데이터 소스의 속성을 찾을 수 없습니다.");
        requireProperty(properties, "금액", "number");
        requireProperty(properties, "결제일", "date");
        requireProperty(properties, "카테고리", "select");
        requireProperty(properties, "결제수단", "select");
        requireProperty(properties, TRANSACTION_ID, "rich_text");

        Iterator<String> names = properties.keys();
        while (names.hasNext()) {
            String name = names.next();
            JSONObject property = properties.optJSONObject(name);
            if (property != null && "title".equals(property.optString("type"))) return name;
        }
        throw new IllegalStateException("Notion 데이터 소스에 제목 속성이 필요합니다.");
    }

    private static void requireProperty(JSONObject properties, String name, String type) {
        JSONObject property = properties.optJSONObject(name);
        if (property == null || !type.equals(property.optString("type"))) {
            throw new IllegalStateException("Notion 데이터 소스에 " + name + " (" + type + ") 속성이 필요합니다.");
        }
    }

    static JSONObject properties(Transaction transaction, String titleProperty) throws Exception {
        return new JSONObject()
                .put(titleProperty, new JSONObject().put("title", text(SyncCoordinator.normalizedField(transaction.merchant, 180))))
                .put("금액", new JSONObject().put("number", transaction.amount))
                .put("결제일", new JSONObject().put("date",
                        new JSONObject().put("start", Instant.ofEpochMilli(transaction.occurredAt).toString())))
                .put("카테고리", select(transaction.category))
                .put("결제수단", select(transaction.paymentMethod))
                .put(TRANSACTION_ID, new JSONObject().put("rich_text", text(transaction.transactionId)));
    }

    private static JSONArray text(String value) throws Exception {
        JSONArray content = new JSONArray();
        if (!value.isEmpty()) {
            content.put(new JSONObject().put("type", "text")
                    .put("text", new JSONObject().put("content", value)));
        }
        return content;
    }

    private static JSONObject select(String value) throws Exception {
        String name = SyncCoordinator.normalizedField(value, 100).replace(',', '，');
        return new JSONObject().put("select", name.isEmpty() ? JSONObject.NULL : new JSONObject().put("name", name));
    }

    private static String plainText(JSONArray content) {
        if (content == null) return "";
        StringBuilder joined = new StringBuilder();
        for (int i = 0; i < content.length(); i++) {
            JSONObject fragment = content.optJSONObject(i);
            if (fragment == null) continue;
            JSONObject text = fragment.optJSONObject("text");
            joined.append(fragment.optString("plain_text", text == null ? "" : text.optString("content")));
        }
        return joined.toString();
    }

    static String normalizeId(String id) {
        String value = id == null ? "" : id.trim().toLowerCase(Locale.ROOT);
        if (!validId(value)) throw new IllegalArgumentException("Notion 데이터 소스 ID를 확인해 주세요.");
        String compact = value.replace("-", "");
        return compact.substring(0, 8) + "-" + compact.substring(8, 12) + "-" + compact.substring(12, 16)
                + "-" + compact.substring(16, 20) + "-" + compact.substring(20);
    }

    private static boolean validId(String id) {
        return id.matches("(?i)[a-f0-9]{32}|[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}");
    }

    private static String requireToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            throw new IllegalStateException("Notion 연동 토큰을 입력해 주세요.");
        }
        return token.trim();
    }

    private static JSONObject request(String method, String path, String token, JSONObject body) throws Exception {
        checkInterrupted();
        HttpURLConnection connection = (HttpURLConnection) new URL(API_ROOT + path).openConnection();
        Thread thread = Thread.currentThread();
        REQUESTS.put(thread, connection);
        try {
            checkInterrupted();
            connection.setRequestMethod(method);
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(8_000);
            connection.setReadTimeout(10_000);
            connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setRequestProperty("Notion-Version", API_VERSION);
            connection.setRequestProperty("Content-Type", "application/json");
            if (body != null) {
                byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
                connection.setDoOutput(true);
                connection.setFixedLengthStreamingMode(payload.length);
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(payload);
                }
            }

            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new HttpFailure(status);
            try (InputStream input = connection.getInputStream();
                 InputStreamReader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
                StringBuilder answer = new StringBuilder();
                char[] buffer = new char[4096];
                int count;
                while ((count = reader.read(buffer)) != -1) {
                    if (answer.length() + count > 1_000_000) throw new IOException("Notion 응답이 너무 큽니다.");
                    answer.append(buffer, 0, count);
                    checkInterrupted();
                }
                return new JSONObject(answer.toString());
            }
        } finally {
            REQUESTS.remove(thread, connection);
            connection.disconnect();
        }
    }

    static void cancelRequest(Thread worker) {
        HttpURLConnection connection = REQUESTS.get(worker);
        if (connection != null) new Thread(connection::disconnect, "ssm-notion-cancel").start();
    }

    private static void checkInterrupted() throws InterruptedException {
        if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
    }

    static boolean isTemporaryHttpFailure(int status) {
        return status == 408 || status == 409 || status == 429 || status >= 500;
    }

    static final class AmbiguousPage extends Exception {
        AmbiguousPage() { super("Notion에서 이 거래의 원격 항목을 구분할 수 없습니다."); }
    }

    static final class HttpFailure extends IOException {
        final int status;
        HttpFailure(int status) {
            super(describe(status));
            this.status = status;
        }

        private static String describe(int status) {
            if (status == 401) return "Notion 토큰이 유효하지 않습니다.";
            if (status == 403 || status == 404) return "Notion 데이터 소스의 ID와 연동 권한을 확인해 주세요.";
            if (status == 400) return "Notion에서 해당 데이터 소스의 속성을 처리할 수 없습니다.";
            if (status == 429) return "Notion 요청 한도를 초과했습니다.";
            return "Notion 요청 오류 (" + status + ")";
        }
    }

    private static final class DataSourceSchema {
        final String id;
        final String titleProperty;
        final String displayName;
        final long expiresAt = System.currentTimeMillis() + 10 * 60_000L;

        DataSourceSchema(String id, String titleProperty, String displayName) {
            this.id = id;
            this.titleProperty = titleProperty;
            this.displayName = displayName;
        }
    }
}
