package com.vulpine;

public class Token {
    public TokenType type;
    public String lexeme;

    public int column_start;
    public int column_end;

    public int line_start;
    public int line_end;

    public Token(TokenType type, String lexeme) {
        this.type = type;
        this.lexeme = lexeme;
    }

    public Token() {
        this.type = TokenType.Undefined;
        this.lexeme = null;

        this.column_start = 0;
        this.column_end = 0;
        
        this.line_start = 0;
        this.line_end = 0;
    }

    @Override
    public String toString() {
        return String.format("Token{ type=%s, lexeme='%s', line=%d:%d }", 
            type, lexeme, line_start, column_start);
    }
}