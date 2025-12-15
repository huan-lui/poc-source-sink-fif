
package com.example.sink;

import java.io.*;

public class SinkApp {
    public static void main(String[] args) throws Exception {
        File outFile = new File("/output/output.jsonl");
        outFile.getParentFile().mkdirs();

        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(System.in));
            BufferedWriter out = new BufferedWriter(new FileWriter(outFile))
        ) {
            String line;
            long count = 0;
            while ((line = in.readLine()) != null) {
                out.write(line);
                out.newLine();
                count++;
                if (count % 1000 == 0) out.flush();
            }
            out.flush();
            System.out.println("Written records: " + count);
        }
    }
}
