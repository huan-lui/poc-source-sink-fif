
package com.example.source;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.util.*;

public class SourceApp {
    public static void main(String[] args) throws Exception {
        ObjectMapper om = new ObjectMapper();
        try (BufferedWriter out = new BufferedWriter(new OutputStreamWriter(System.out))) {
            int page = 1;
            while (true) {
                List<Map<String, Object>> pageData = fetchPage(page);
                if (pageData.isEmpty()) break;
                for (Map<String, Object> r : pageData) {
                    out.write(om.writeValueAsString(r));
                    out.newLine();
                }
                out.flush();
                page++;
            }
        }
    }

    private static List<Map<String, Object>> fetchPage(int page) throws InterruptedException {
        if (page > 3) return Collections.emptyList();
        List<Map<String, Object>> out = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            Map<String, Object> r = new HashMap<>();
            r.put("page", page);
            r.put("id", UUID.randomUUID().toString());
            r.put("ts", System.currentTimeMillis());
            out.add(r);
        }
        Thread.sleep(200);
        return out;
    }
}
