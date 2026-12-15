package com.vulpine;

public class Compiler {
    void run(String sourcePath, String outPath) {
        
        Lexer lexer = new Lexer();
        Page page = lexer.process(sourcePath);

        Parser parser = new Parser();
        parser.process(page);

        Diagnostics.printAll();

        int x = 5;

        System.exit(0);
    }
}
