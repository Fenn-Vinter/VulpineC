package com.vulpine;

import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Lexer {
    public Lexer() {}

    public Page process(String path) {
        if (path == null || path.isEmpty()) return null;

        List<Token> tokens = new ArrayList<>();

        try {
            String sourceCode = Files.readString(Path.of(path));
            char[] chars = sourceCode.toCharArray();
            int cursor = 0;

            int line = 1;
            int column = 1;

            while (cursor < chars.length) {
                char c = chars[cursor];

                if (Character.isWhitespace(c)) {
                    if (c == '\n') {
                        line++;
                        column = 1;
                    } else {
                        column++;
                    }
                    cursor++;
                    continue;
                }

                int tokenStartLine = line;
                int tokenStartCol = column;

                if (c == '"') {
                    cursor++;
                    column++;

                    StringBuilder sb = new StringBuilder();
                    boolean closed = false;

                    while (cursor < chars.length) {
                        char current = chars[cursor];

                        if (current == '"') {
                            cursor++;
                            column++;
                            closed = true;
                            break;
                        }

                        if (current == '\\') {
                            if (cursor + 1 >= chars.length) {
                                break;
                            }
                            char escaped = chars[cursor + 1];
                            sb.append('\\').append(escaped);
                            cursor += 2;
                            column += 2;
                            if (escaped == '\n') {
                                line++;
                                column = 1;
                            }
                            continue;
                        }

                        sb.append(current);
                        cursor++;
                        if (current == '\n') {
                            line++;
                            column = 1;
                        } else {
                            column++;
                        }
                    }

                    if (!closed) {
                        System.err.println("Lexer Error: Unclosed string literal starting at line "
                                + tokenStartLine + ", column " + tokenStartCol);
                    }

                    tokens.add(createToken(
                            TokenType.Str,
                            sb.toString(),
                            tokenStartLine,
                            tokenStartCol,
                            line,
                            column
                    ));
                    continue;
                }

                if (c == '-' && chars.length > cursor + 1) {
                    if (chars[cursor + 1] == '/' && chars.length > cursor + 2 && chars[cursor + 2] == '-') {
                        StringBuilder sb = new StringBuilder();
                        while (cursor < chars.length && chars[cursor] != '\n') {
                            sb.append(chars[cursor]);
                            cursor++;
                            column++;
                        }

                        tokens.add(createToken(
                                TokenType.DescriptiveComment,
                                sb.toString(),
                                tokenStartLine,
                                tokenStartCol,
                                line,
                                column
                        ));
                        continue;
                    } else if (chars[cursor + 1] == '-') {
                        StringBuilder sb = new StringBuilder();
                        while (cursor < chars.length && chars[cursor] != '\n') {
                            sb.append(chars[cursor]);
                            cursor++;
                            column++;
                        }

                        tokens.add(createToken(
                                TokenType.FreestandComment,
                                sb.toString(),
                                tokenStartLine,
                                tokenStartCol,
                                line,
                                column
                        ));
                        continue;
                    } else if (chars[cursor + 1] == '/') {
                        StringBuilder sb = new StringBuilder();
                        sb.append(chars[cursor]).append(chars[cursor + 1]);
                        cursor += 2;
                        column += 2;

                        boolean closed = false;
                        while (cursor < chars.length) {
                            if (chars[cursor] == '-' && cursor + 1 < chars.length && chars[cursor + 1] == '/') {
                                sb.append('-').append('/');
                                cursor += 2;
                                column += 2;
                                closed = true;
                                break;
                            }

                            char current = chars[cursor];
                            sb.append(current);
                            cursor++;
                            if (current == '\n') {
                                line++;
                                column = 1;
                            } else {
                                column++;
                            }
                        }

                        if (!closed) {
                            System.err.println("Lexer Warning: Unclosed block comment starting at line "
                                    + tokenStartLine + ", column " + tokenStartCol);
                        }

                        tokens.add(createToken(
                                TokenType.BlockComment,
                                sb.toString(),
                                tokenStartLine,
                                tokenStartCol,
                                line,
                                column
                        ));
                        continue;
                    }
                }

                boolean startsNegativeNumber = c == '-'
                        && cursor + 1 < chars.length
                        && Character.isDigit(chars[cursor + 1])
                        && canStartSignedLiteral(tokens);

                if (Character.isDigit(c) || startsNegativeNumber) {
                    boolean negative = false;
                    if (startsNegativeNumber) {
                        negative = true;
                        cursor++;
                        column++;
                    }

                    if (chars[cursor] == '0' && cursor + 1 < chars.length) {
                        char prefix = chars[cursor + 1];
                        if (prefix == 'b' || prefix == 'B') {
                            cursor += 2;
                            column += 2;

                            StringBuilder digits = new StringBuilder();
                            boolean lastWasSeparator = false;
                            while (cursor < chars.length && (isBinaryDigit(chars[cursor]) || chars[cursor] == '\'')) {
                                if (chars[cursor] == '\'') {
                                    lastWasSeparator = true;
                                } else {
                                    digits.append(chars[cursor]);
                                    lastWasSeparator = false;
                                }
                                cursor++;
                                column++;
                            }

                            if (digits.isEmpty() || lastWasSeparator) {
                                System.err.println("Lexer Error: Invalid binary literal at line "
                                        + tokenStartLine + ", column " + tokenStartCol);
                                continue;
                            }

                            BigInteger value = new BigInteger(digits.toString(), 2);
                            if (negative) {
                                value = value.negate();
                            }

                            tokens.add(createToken(
                                    TokenType.LiteralInteger,
                                    value.toString(),
                                    tokenStartLine,
                                    tokenStartCol,
                                    line,
                                    column
                            ));
                            continue;
                        } else if (prefix == 'x' || prefix == 'X') {
                            cursor += 2;
                            column += 2;

                            StringBuilder digits = new StringBuilder();
                            boolean lastWasSeparator = false;
                            while (cursor < chars.length && (isHexDigit(chars[cursor]) || chars[cursor] == '\'')) {
                                if (chars[cursor] == '\'') {
                                    lastWasSeparator = true;
                                } else {
                                    digits.append(chars[cursor]);
                                    lastWasSeparator = false;
                                }
                                cursor++;
                                column++;
                            }

                            if (digits.isEmpty() || lastWasSeparator) {
                                System.err.println("Lexer Error: Invalid hexadecimal literal at line "
                                        + tokenStartLine + ", column " + tokenStartCol);
                                continue;
                            }

                            BigInteger value = new BigInteger(digits.toString(), 16);
                            if (negative) {
                                value = value.negate();
                            }

                            tokens.add(createToken(
                                    TokenType.LiteralInteger,
                                    value.toString(),
                                    tokenStartLine,
                                    tokenStartCol,
                                    line,
                                    column
                            ));
                            continue;
                        }
                    }

                    StringBuilder numSb = new StringBuilder();
                    if (negative) {
                        numSb.append('-');
                    }

                    boolean lastWasSeparator = false;
                    while (cursor < chars.length && (Character.isDigit(chars[cursor]) || chars[cursor] == '\'')) {
                        if (chars[cursor] == '\'') {
                            lastWasSeparator = true;
                        } else {
                            numSb.append(chars[cursor]);
                            lastWasSeparator = false;
                        }
                        cursor++;
                        column++;
                    }

                    boolean isFloat = false;
                    if (cursor + 1 < chars.length
                            && chars[cursor] == '.'
                            && Character.isDigit(chars[cursor + 1])) {
                        if (lastWasSeparator) {
                            System.err.println("Lexer Error: Invalid numeric literal before '.' at line "
                                    + tokenStartLine + ", column " + tokenStartCol);
                            continue;
                        }
                        isFloat = true;
                        numSb.append('.');
                        cursor++;
                        column++;

                        while (cursor < chars.length && (Character.isDigit(chars[cursor]) || chars[cursor] == '\'')) {
                            if (chars[cursor] == '\'') {
                                lastWasSeparator = true;
                            } else {
                                numSb.append(chars[cursor]);
                                lastWasSeparator = false;
                            }
                            cursor++;
                            column++;
                        }
                    }

                    if (lastWasSeparator) {
                        System.err.println("Lexer Error: Trailing digit separator in literal at line "
                                + tokenStartLine + ", column " + tokenStartCol);
                        continue;
                    }

                    tokens.add(createToken(
                            isFloat ? TokenType.LiteralFloating : TokenType.LiteralInteger,
                            numSb.toString(),
                            tokenStartLine,
                            tokenStartCol,
                            line,
                            column
                    ));
                    continue;
                }

                if (Character.isLetter(c) || c == '_') {
                    StringBuilder sb = new StringBuilder();

                    while (cursor < chars.length
                            && (Character.isLetterOrDigit(chars[cursor]) || chars[cursor] == '_')) {
                        sb.append(chars[cursor]);
                        cursor++;
                        column++;
                    }

                    String word = sb.toString();
                    TokenType matchedType = TokenType.fromValue(word);

                    tokens.add(createToken(
                            (matchedType != null) ? matchedType : TokenType.Identifier,
                            word,
                            tokenStartLine,
                            tokenStartCol,
                            line,
                            column
                    ));
                    continue;
                }

                TokenType matchedSymbol = null;
                int matchedLen = 0;

                if (cursor + 1 < chars.length) {
                    String twoChar = "" + c + chars[cursor + 1];
                    TokenType twoType = TokenType.fromValue(twoChar);
                    if (twoType != null) {
                        matchedSymbol = twoType;
                        matchedLen = 2;
                    }
                }

                if (matchedSymbol == null) {
                    String oneChar = String.valueOf(c);
                    TokenType oneType = TokenType.fromValue(oneChar);
                    if (oneType != null) {
                        matchedSymbol = oneType;
                        matchedLen = 1;
                    }
                }

                if (matchedSymbol != null) {
                    String lexeme = new String(chars, cursor, matchedLen);
                    tokens.add(createToken(
                            matchedSymbol,
                            lexeme,
                            tokenStartLine,
                            tokenStartCol,
                            line,
                            column + matchedLen
                    ));

                    cursor += matchedLen;
                    column += matchedLen;
                    continue;
                }

                System.err.println("Lexer Error: Unrecognized character '" + c + "' at line " + line + ", column " + column);
                cursor++;
                column++;
            }

            for (Token t : tokens) {
                System.out.println(t);
            }

        } catch (IOException e) {
            System.err.println("An error occurred while reading the file.");
            e.printStackTrace();
        }

        return new Page(path, tokens);
    }

    private Token createToken(TokenType type, String lexeme, int lineStart, int colStart, int lineEnd, int colEnd) {
        Token token = new Token();
        token.type = type;
        token.lexeme = lexeme;
        token.line_start = lineStart;
        token.column_start = colStart;
        token.line_end = lineEnd;
        token.column_end = colEnd;
        return token;
    }

    private boolean canStartSignedLiteral(List<Token> tokens) {
        if (tokens.isEmpty()) return true;
        Token prev = tokens.getLast();
        return prev.type != TokenType.Identifier
                && prev.type != TokenType.LiteralInteger
                && prev.type != TokenType.LiteralFloating
                && prev.type != TokenType.Closed_Paren
                && prev.type != TokenType.Caret;
    }

    private boolean isBinaryDigit(char ch) {
        return ch == '0' || ch == '1';
    }

    private boolean isHexDigit(char ch) {
        return Character.isDigit(ch)
                || (ch >= 'a' && ch <= 'f')
                || (ch >= 'A' && ch <= 'F');
    }
}