package sample;

import io.restassured.path.json.JsonPath;
import io.restassured.response.Response;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validates that JSON paths from the response are present in an expected list (e.g., from Excel)
 * and emits a simple CSV report with result per response node. Does not store node values.
 */
public class ResponseValidator {

    public static class CheckResult {
        public String path;
        public boolean present;

        public CheckResult(String p, boolean pres) {
            this.path = p;
            this.present = pres;
        }
    }

    // Public API: validate response nodes against expected Excel paths (simple comparison)
    public static List<CheckResult> validateResponseNodesAgainstExcel(Response resp, List<String> expectedPaths, String reportPath) {
        List<CheckResult> results = new ArrayList<CheckResult>();

        if (resp == null) return results;
        String body = resp.getBody().asString();
        if (body == null || body.trim().isEmpty()) return results;

        // prepare expected set (cleaned)
        Set<String> expectedClean = new HashSet<String>();
        if (expectedPaths != null) {
            for (String e : expectedPaths) {
                if (e == null) continue;
                String c = cleanPathForComparison(e.trim());
                if (c.length() > 0) expectedClean.add(c);
            }
        }

        // extract response leaf paths
        List<String> responsePaths = new ArrayList<String>();
        JsonPath jp = JsonPath.from(body);
        Object root;
        try {
            root = jp.get("$");
        } catch (Exception ex) {
            try { root = jp.getMap("$"); } catch (Exception ex2) { return results; }
        }

        traverseNode(root, "", responsePaths);

        // compare cleaned paths
        for (int i = 0; i < responsePaths.size(); i++) {
            String rp = responsePaths.get(i);
            String cleaned = cleanPathForComparison(rp);
            if (cleaned.length() == 0) continue; // skip pure index nodes
            boolean present = expectedClean.contains(cleaned);
            results.add(new CheckResult(rp, present));
        }

        // write CSV report
        writeCsvReport(results, reportPath);

        return results;
    }

    // Simple traversal: emit only leaf property paths (e.g., data.color)
    @SuppressWarnings("unchecked")
    private static void traverseNode(Object node, String currentPath, List<String> out) {
        if (node == null) {
            if (currentPath != null && currentPath.length() > 0) out.add(currentPath);
            return;
        }

        if (node instanceof Map) {
            Map map = (Map) node;
            if (map.isEmpty()) {
                if (currentPath != null && currentPath.length() > 0) out.add(currentPath);
                return;
            }
            for (Object k : map.keySet()) {
                String key = k == null ? "" : k.toString();
                String next = (currentPath == null || currentPath.length() == 0) ? key : currentPath + "." + key;
                traverseNode(map.get(k), next, out);
            }
        } else if (node instanceof List) {
            List list = (List) node;
            if (list.isEmpty()) {
                if (currentPath != null && currentPath.length() > 0) out.add(currentPath);
                return;
            }
            for (int i = 0; i < list.size(); i++) {
                String next = currentPath + "[" + i + "]";
                traverseNode(list.get(i), next, out);
            }
        } else {
            if (currentPath != null && currentPath.length() > 0) out.add(currentPath);
        }
    }

    // Clean a path before comparison: remove numeric indices and empty placeholders
    private static String cleanPathForComparison(String p) {
        if (p == null) return "";
        // remove [0], [12], etc.
        String cleaned = p.replaceAll("\\[\\d+\\]", "");
        // remove [] placeholders
        cleaned = cleaned.replaceAll("\\[\\]", "");
        // remove duplicate dots
        cleaned = cleaned.replaceAll("\\.{2,}", ".");
        // trim leading/trailing dots
        if (cleaned.startsWith(".")) cleaned = cleaned.substring(1);
        if (cleaned.endsWith(".")) cleaned = cleaned.substring(0, cleaned.length()-1);
        return cleaned.trim();
    }

    // Simple CSV writer with fallback if target is locked
    private static void writeCsvReport(List<CheckResult> results, String reportPath) {
        if (reportPath == null || reportPath.trim().length() == 0) return;
        java.io.File outFile = new java.io.File(reportPath);
        java.io.File parent = outFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();

        boolean written = false;
        try {
            BufferedWriter bw = new BufferedWriter(new FileWriter(outFile));
            try {
                bw.write("Path,Present\n");
                for (int i = 0; i < results.size(); i++) {
                    CheckResult r = results.get(i);
                    String line = "\"" + r.path.replace('"', '\'') + "\"," + (r.present ? "PASS" : "FAIL") + "\n";
                    bw.write(line);
                }
                written = true;
            } finally {
                try { bw.close(); } catch (IOException ignored) {}
            }
        } catch (IOException e) {
            // fallback to alternate file
            String alt = reportPath + "." + System.currentTimeMillis() + ".csv";
            try {
                BufferedWriter bw2 = new BufferedWriter(new FileWriter(new java.io.File(alt)));
                try {
                    bw2.write("Path,Present\n");
                    for (int i = 0; i < results.size(); i++) {
                        CheckResult r = results.get(i);
                        String line = "\"" + r.path.replace('"', '\'') + "\"," + (r.present ? "PASS" : "FAIL") + "\n";
                        bw2.write(line);
                    }
                    written = true;
                    System.err.println("Could not write to " + reportPath + ". Wrote to " + alt);
                } finally {
                    try { bw2.close(); } catch (IOException ignored) {}
                }
            } catch (IOException ex) {
                throw new RuntimeException("Unable to write report: " + ex.getMessage(), ex);
            }
        }
    }
}