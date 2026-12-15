package com.vulpine;

public class Main {
    public static void main(String[] args) {
        if (args.length > 0) {
            String sourceFile = args[0];
            String outputPath = (args.length > 1) ? args[1] : null;

            Compiler compiler = new Compiler();
            compiler.run(sourceFile, outputPath);
        } else {
            LanguageServer lsp = new LanguageServer();
            lsp.run();
        }
    }
}