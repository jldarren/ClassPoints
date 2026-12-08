package top.ligoudaner.classpoints.util;

import com.google.gson.Gson;
import fi.iki.elonen.NanoHTTPD;
import java.io.IOException;
import java.util.HashMap;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import top.ligoudaner.classpoints.db.AppDatabase;
import top.ligoudaner.classpoints.model.Student;
import top.ligoudaner.classpoints.model.Rule;

public class SyncServer extends NanoHTTPD {
    private final AppDatabase db;
    private final PokemonRewards rewards;
    private final Gson gson = new Gson();
    private OnDataChangeListener listener;

    public interface OnDataChangeListener {
        void onDataChanged();
    }

    public void setOnDataChangeListener(OnDataChangeListener listener) {
        this.listener = listener;
    }

    public SyncServer(int port, AppDatabase db, PokemonRewards rewards) {
        super(port);
        this.db = db;
        this.rewards = rewards;
    }

    @Override
    public Response serve(IHTTPSession session) {
        // 处理 OPTIONS 请求解决跨域预检
        if (session.getMethod() == Method.OPTIONS) {
            Response response = newFixedLengthResponse(Response.Status.OK, "text/plain", "");
            response.addHeader("Access-Control-Allow-Origin", "*");
            response.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            response.addHeader("Access-Control-Allow-Headers", "Content-Type");
            return response;
        }

        String uri = session.getUri();

        // 允许跨域 (CORS)
        Response response;
        if (uri.equals("/api/sync")) {
            List<Student> students = db.studentDao().getAllStudents();
            Map<String, Object> data = new HashMap<>();
            data.put("students", students);
            String json = gson.toJson(data);
            response = newFixedLengthResponse(Response.Status.OK, "application/json", json);
        } else if (uri.equals("/api/rules")) {
            List<String> categories = RuleManager.getCategories();
            Map<String, List<top.ligoudaner.classpoints.model.Rule>> rules = new HashMap<>();
            for (String cat : categories) {
                rules.put(cat, RuleManager.getRulesByCategory(cat));
            }
            String json = gson.toJson(rules);
            response = newFixedLengthResponse(Response.Status.OK, "application/json", json);
        } else if (uri.equals("/api/apply_rule") && (session.getMethod() == Method.POST || session.getMethod() == Method.PUT)) {
            try {
                Map<String, String> files = new HashMap<>();
                session.parseBody(files);
                String postData = files.get("postData");
                if (postData == null) {
                    // Try to get from parameters if not in body (some clients might send as query params)
                    postData = session.getParms().get("postData");
                }

                if (postData == null) {
                    throw new Exception("Missing postData");
                }

                Map<String, Object> params = gson.fromJson(postData, Map.class);

                Object sIdObj = params.get("studentId");
                int studentId = (sIdObj instanceof Number) ? ((Number) sIdObj).intValue() : Integer.parseInt(sIdObj.toString());

                String category = (String) params.get("category");
                String description = (String) params.get("description");

                Object scoreObj = params.get("score");
                double score = (scoreObj instanceof Number) ? ((Number) scoreObj).doubleValue() : Double.parseDouble(scoreObj.toString());

                if (rewards.score(Collections.singletonList(studentId), new Rule(category, description, score), true) > 0) {

                    // 通知 UI 刷新
                    if (listener != null) {
                        listener.onDataChanged();
                    }

                    response = newFixedLengthResponse(Response.Status.OK, "application/json", "{\"status\":\"success\"}");
                } else {
                    response = newFixedLengthResponse(Response.Status.NOT_FOUND, "application/json", "{\"error\":\"Student not found\"}");
                }
            } catch (Exception e) {
                response = newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "application/json", "{\"error\":\"" + e.getMessage() + "\"}");
            }
        } else if (uri.equals("/api/batch_apply_rule") && (session.getMethod() == Method.POST || session.getMethod() == Method.PUT)) {
            try {
                Map<String, String> files = new HashMap<>();
                session.parseBody(files);
                String postData = files.get("postData");
                if (postData == null) postData = session.getParms().get("postData");

                if (postData == null) throw new Exception("Missing postData");

                Map<String, Object> params = gson.fromJson(postData, Map.class);
                List<Double> studentIdsRaw = (List<Double>) params.get("studentIds");
                String category = (String) params.get("category");
                String description = (String) params.get("description");
                Object scoreObj = params.get("score");
                double score = (scoreObj instanceof Number) ? ((Number) scoreObj).doubleValue() : Double.parseDouble(scoreObj.toString());

                LinkedHashSet<Integer> ids = new LinkedHashSet<>();
                for (Double id : studentIdsRaw) {
                    ids.add(id.intValue());
                }
                rewards.score(new ArrayList<>(ids), new Rule(category, description, score), true);

                if (listener != null) listener.onDataChanged();
                response = newFixedLengthResponse(Response.Status.OK, "application/json", "{\"status\":\"success\"}");

            } catch (Exception e) {
                response = newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "application/json", "{\"error\":\"" + e.getMessage() + "\"}");
            }
        } else if (uri.equals("/api/student_details")) {
            String idStr = session.getParms().get("id");
            if (idStr != null) {
                int studentId = Integer.parseInt(idStr);
                String currentWeek = DateUtils.getWeekIdentifier();
                List<top.ligoudaner.classpoints.model.PointRecord> records = db.pointRecordDao().getRecordsByStudentAndWeek(studentId, currentWeek);
                String json = gson.toJson(records);
                response = newFixedLengthResponse(Response.Status.OK, "application/json", json);
            } else {
                response = newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Missing id");
            }
        } else {
            response = newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not Found");
        }

        response.addHeader("Access-Control-Allow-Origin", "*");
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        response.addHeader("Access-Control-Allow-Headers", "Content-Type");

        return response;
    }
}
