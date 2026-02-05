package com.snap.util;

import java.util.*;

/**
 * Simple JSON parser and builder without external dependencies.
 * Handles basic JSON structures needed for SnapHub API communication.
 */
public class JsonUtil {
    
    /**
     * Parse a JSON string into a Map
     */
    public static Map<String, Object> parseObject(String json) {
        Map<String, Object> result = new HashMap<>();
        if (json == null || json.isEmpty()) return result;
        
        json = json.trim();
        if (!json.startsWith("{") || !json.endsWith("}")) {
            return result;
        }
        
        json = json.substring(1, json.length() - 1).trim();
        if (json.isEmpty()) return result;
        
        int pos = 0;
        while (pos < json.length()) {
            while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) pos++;
            if (pos >= json.length()) break;
            
            if (json.charAt(pos) != '"') break;
            int keyStart = pos + 1;
            int keyEnd = findClosingQuote(json, keyStart);
            if (keyEnd < 0) break;
            String key = json.substring(keyStart, keyEnd);
            pos = keyEnd + 1;
            
            while (pos < json.length() && json.charAt(pos) != ':') pos++;
            pos++;
            
            while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) pos++;
            if (pos >= json.length()) break;
            
            Object value;
            char c = json.charAt(pos);
            
            if (c == '"') {
                int valueStart = pos + 1;
                int valueEnd = findClosingQuote(json, valueStart);
                if (valueEnd < 0) break;
                value = unescapeJson(json.substring(valueStart, valueEnd));
                pos = valueEnd + 1;
            } else if (c == '{') {
                int objectEnd = findClosingBrace(json, pos);
                if (objectEnd < 0) break;
                value = parseObject(json.substring(pos, objectEnd + 1));
                pos = objectEnd + 1;
            } else if (c == '[') {
                int arrayEnd = findClosingBracket(json, pos);
                if (arrayEnd < 0) break;
                value = parseArray(json.substring(pos, arrayEnd + 1));
                pos = arrayEnd + 1;
            } else if (c == 't' || c == 'f') {
                if (json.substring(pos).startsWith("true")) {
                    value = true;
                    pos += 4;
                } else if (json.substring(pos).startsWith("false")) {
                    value = false;
                    pos += 5;
                } else {
                    break;
                }
            } else if (c == 'n') {
                if (json.substring(pos).startsWith("null")) {
                    value = null;
                    pos += 4;
                } else {
                    break;
                }
            } else if (Character.isDigit(c) || c == '-') {
                int numEnd = pos;
                while (numEnd < json.length() && 
                       (Character.isDigit(json.charAt(numEnd)) || 
                        json.charAt(numEnd) == '.' || 
                        json.charAt(numEnd) == '-' ||
                        json.charAt(numEnd) == 'e' ||
                        json.charAt(numEnd) == 'E')) {
                    numEnd++;
                }
                String numStr = json.substring(pos, numEnd);
                if (numStr.contains(".") || numStr.contains("e") || numStr.contains("E")) {
                    value = Double.parseDouble(numStr);
                } else {
                    value = Long.parseLong(numStr);
                }
                pos = numEnd;
            } else {
                break;
            }
            
            result.put(key, value);
            
            while (pos < json.length() && json.charAt(pos) != ',' && json.charAt(pos) != '}') pos++;
            if (pos < json.length() && json.charAt(pos) == ',') pos++;
        }
        
        return result;
    }
    
    @SuppressWarnings("unchecked")
    public static List<Object> parseArray(String json) {
        List<Object> result = new ArrayList<>();
        if (json == null || json.isEmpty()) return result;
        
        json = json.trim();
        if (!json.startsWith("[") || !json.endsWith("]")) {
            return result;
        }
        
        json = json.substring(1, json.length() - 1).trim();
        if (json.isEmpty()) return result;
        
        int pos = 0;
        while (pos < json.length()) {
            while (pos < json.length() && Character.isWhitespace(json.charAt(pos))) pos++;
            if (pos >= json.length()) break;
            
            char c = json.charAt(pos);
            Object value;
            
            if (c == '"') {
                int valueStart = pos + 1;
                int valueEnd = findClosingQuote(json, valueStart);
                if (valueEnd < 0) break;
                value = unescapeJson(json.substring(valueStart, valueEnd));
                pos = valueEnd + 1;
            } else if (c == '{') {
                int objectEnd = findClosingBrace(json, pos);
                if (objectEnd < 0) break;
                value = parseObject(json.substring(pos, objectEnd + 1));
                pos = objectEnd + 1;
            } else if (c == '[') {
                int arrayEnd = findClosingBracket(json, pos);
                if (arrayEnd < 0) break;
                value = parseArray(json.substring(pos, arrayEnd + 1));
                pos = arrayEnd + 1;
            } else {
                break;
            }
            
            result.add(value);
            
            while (pos < json.length() && json.charAt(pos) != ',' && json.charAt(pos) != ']') pos++;
            if (pos < json.length() && json.charAt(pos) == ',') pos++;
        }
        
        return result;
    }
    
    public static String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }
    
    public static long getLong(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return 0;
    }
    
    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> getObjectArray(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof List) {
            return (List<Map<String, Object>>) value;
        }
        return new ArrayList<>();
    }
    
    private static int findClosingQuote(String str, int start) {
        for (int i = start; i < str.length(); i++) {
            if (str.charAt(i) == '"' && (i == start || str.charAt(i - 1) != '\\')) {
                return i;
            }
        }
        return -1;
    }
    
    private static int findClosingBrace(String str, int start) {
        int depth = 0;
        boolean inString = false;
        for (int i = start; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '"' && (i == 0 || str.charAt(i - 1) != '\\')) {
                inString = !inString;
            } else if (!inString) {
                if (c == '{') depth++;
                else if (c == '}') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }
    
    private static int findClosingBracket(String str, int start) {
        int depth = 0;
        boolean inString = false;
        for (int i = start; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '"' && (i == 0 || str.charAt(i - 1) != '\\')) {
                inString = !inString;
            } else if (!inString) {
                if (c == '[') depth++;
                else if (c == ']') {
                    depth--;
                    if (depth == 0) return i;
                }
            }
        }
        return -1;
    }
    
    private static String unescapeJson(String str) {
        return str.replace("\\\"", "\"")
                  .replace("\\\\", "\\")
                  .replace("\\n", "\n")
                  .replace("\\r", "\r")
                  .replace("\\t", "\t");
    }
    
    /**
     * Build a simple JSON object from key-value pairs
     */
    public static String buildObject(Object... keyValues) {
        StringBuilder sb = new StringBuilder("{");
        for (int i = 0; i < keyValues.length; i += 2) {
            if (i > 0) sb.append(",");
            String key = keyValues[i].toString();
            Object value = keyValues[i + 1];
            sb.append("\"").append(HttpUtil.escapeJson(key)).append("\":");
            appendValue(sb, value);
        }
        sb.append("}");
        return sb.toString();
    }
    
    /**
     * Build a JSON array from a list of objects
     */
    public static String buildArray(List<?> items) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            appendValue(sb, items.get(i));
        }
        sb.append("]");
        return sb.toString();
    }
    
    @SuppressWarnings("unchecked")
    private static void appendValue(StringBuilder sb, Object value) {
        if (value == null) {
            sb.append("null");
        } else if (value instanceof String) {
            sb.append("\"").append(HttpUtil.escapeJson((String) value)).append("\"");
        } else if (value instanceof Number || value instanceof Boolean) {
            sb.append(value);
        } else if (value instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) value;
            sb.append("{");
            boolean first = true;
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                if (!first) sb.append(",");
                first = false;
                sb.append("\"").append(HttpUtil.escapeJson(entry.getKey())).append("\":");
                appendValue(sb, entry.getValue());
            }
            sb.append("}");
        } else if (value instanceof List) {
            sb.append(buildArray((List<?>) value));
        } else {
            sb.append("\"").append(HttpUtil.escapeJson(value.toString())).append("\"");
        }
    }
}
