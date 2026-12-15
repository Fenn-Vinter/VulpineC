package com.vulpine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Diagnostics {
    public enum Severity {
        FORMATTING,
        INFO,
        OPTIMIZATION,
        WARNING,
        ERROR,
        CRITICAL
    }

    public static class Entry {
        public final Severity severity;
        public final String filePath;
        public final String message;
        public final int lineStart;
        public final int columnStart;
        public final int lineEnd;
        public final int columnEnd;

        public Entry(
                Severity severity,
                String filePath,
                String message,
                int lineStart,
                int columnStart,
                int lineEnd,
                int columnEnd
        ) {
            this.severity = severity;
            this.filePath = filePath;
            this.message = message;
            this.lineStart = lineStart;
            this.columnStart = columnStart;
            this.lineEnd = lineEnd;
            this.columnEnd = columnEnd;
        }

        public boolean isBlocking() {
            return severity == Severity.ERROR || severity == Severity.CRITICAL;
        }

        @Override
        public String toString() {
            String location = (filePath != null && !filePath.isEmpty())
                    ? filePath + ":" + lineStart + ":" + columnStart
                    : lineStart + ":" + columnStart;
            return "[" + severity + "] " + location + " -> " + message;
        }
    }

    private static final List<Entry> entries = new ArrayList<>();

    private Diagnostics() {}

    public static void add(
            Severity severity,
            String filePath,
            String message,
            int lineStart,
            int columnStart,
            int lineEnd,
            int columnEnd
    ) {
        entries.add(new Entry(severity, filePath, message, lineStart, columnStart, lineEnd, columnEnd));
    }

    public static void add(Severity severity, String filePath, String message, Token token) {
        if (token == null) {
            add(severity, filePath, message, 0, 0, 0, 0);
            return;
        }
        add(severity, filePath, message, token.line_start, token.column_start, token.line_end, token.column_end);
    }

    public static void formatting(String filePath, String message, int lineStart, int columnStart, int lineEnd, int columnEnd) {
        add(Severity.FORMATTING, filePath, message, lineStart, columnStart, lineEnd, columnEnd);
    }

    public static void formatting(String filePath, String message, Token token) {
        add(Severity.FORMATTING, filePath, message, token);
    }

    public static void info(String filePath, String message, int lineStart, int columnStart, int lineEnd, int columnEnd) {
        add(Severity.INFO, filePath, message, lineStart, columnStart, lineEnd, columnEnd);
    }

    public static void info(String filePath, String message, Token token) {
        add(Severity.INFO, filePath, message, token);
    }

    public static void optimization(String filePath, String message, int lineStart, int columnStart, int lineEnd, int columnEnd) {
        add(Severity.OPTIMIZATION, filePath, message, lineStart, columnStart, lineEnd, columnEnd);
    }

    public static void optimization(String filePath, String message, Token token) {
        add(Severity.OPTIMIZATION, filePath, message, token);
    }

    public static void warning(String filePath, String message, int lineStart, int columnStart, int lineEnd, int columnEnd) {
        add(Severity.WARNING, filePath, message, lineStart, columnStart, lineEnd, columnEnd);
    }

    public static void warning(String filePath, String message, Token token) {
        add(Severity.WARNING, filePath, message, token);
    }

    public static void error(String filePath, String message, int lineStart, int columnStart, int lineEnd, int columnEnd) {
        add(Severity.ERROR, filePath, message, lineStart, columnStart, lineEnd, columnEnd);
    }

    public static void error(String filePath, String message, Token token) {
        add(Severity.ERROR, filePath, message, token);
    }

    public static void critical(String filePath, String message, int lineStart, int columnStart, int lineEnd, int columnEnd) {
        add(Severity.CRITICAL, filePath, message, lineStart, columnStart, lineEnd, columnEnd);
    }

    public static void critical(String filePath, String message, Token token) {
        add(Severity.CRITICAL, filePath, message, token);
    }

    public static boolean hasErrors() {
        for (Entry entry : entries) {
            if (entry.isBlocking()) {
                return true;
            }
        }
        return false;
    }

    public static int count(Severity severity) {
        int total = 0;
        for (Entry entry : entries) {
            if (entry.severity == severity) {
                total++;
            }
        }
        return total;
    }

    public static int errorCount() {
        return count(Severity.ERROR) + count(Severity.CRITICAL);
    }

    public static int warningCount() {
        return count(Severity.WARNING);
    }

    public static List<Entry> all() {
        return Collections.unmodifiableList(entries);
    }

    public static void clear() {
        entries.clear();
    }

    public static void printAll() {
        for (Entry entry : entries) {
            if (entry.isBlocking()) {
                System.err.println(entry);
            } else {
                System.out.println(entry);
            }
        }
    }
}