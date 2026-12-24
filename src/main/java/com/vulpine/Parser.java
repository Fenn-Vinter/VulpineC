package com.vulpine;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

import com.vulpine.node.*;
import jdk.jshell.Diag;

public class Parser {
    public List<Page> pages;

    Token funcSignatureRequired;
    String currentPath;
    List<FuncNode> funcScopeDepth;
    ProjectNode currentProject;
    private static final String IMPORT_EXTENSION = ".vlp";

    int index;

    public Parser() {
        pages = new ArrayList<>();
        funcSignatureRequired = null;
        index = 0;
        currentPath = null;
        funcScopeDepth = new ArrayList<>();
    }

    ////////////////////////////////////////////////////////////////////////////////////
    ///                                   T O O L S                                  ///
    ////////////////////////////////////////////////////////////////////////////////////

    private Page activePage() {
        return this.pages.getFirst();
    }

    private List<Node> currentSignatures() {
        return activePage().signatures;
    }


    boolean isAtEnd() {
        Page page = activePage();
        return page == null
                || page.tokens == null
                || index >= page.tokens.size();
    }

    Token current() {
        return activePage().tokens.get(index);
    }

    Token peek() {
        return activePage().tokens.get(index + 1);
    }

    Token previous() {
        Page page = activePage();
        if (page == null || page.tokens == null || index <= 0) {
            return null;
        }
        return page.tokens.get(index - 1);
    }

    Token advance() {
        if (!isAtEnd()) {
            index++;
        }
        return previous();
    }

    boolean match(TokenType type) {
        if (isAtEnd()) return false;
        if (current().type == type) {
            advance();
            return true;
        }
        return false;
    }

    private void expectSemicolon() {
        if (match(TokenType.Semicolon)) return;

        Token offending = isAtEnd() ? previous() : current();
        Diagnostics.error(currentPath, "Expected ';'", offending);
    }

    private int OperatorPrecedence(TokenType op) {
        if (op == null) return -1;
        return switch (op) {
            case Or -> 10;
            case Xor -> 20;
            case And -> 30;
            case BitOr -> 40;
            case BitXor -> 50;
            case BitAnd -> 60;
            case Equal, NotEqual -> 70;
            case LessThan, LessThanOrEqual,
                 GreaterThan, GreaterThanOrEqual -> 80;
            case Add, Sub -> 100;
            case Mul, Div, Mod -> 110;
            default -> -1;
        };
    }

    ////////////////////////////////////////////////////////////////////////////////////
    ///                                 H A N D L E S                                ///
    ////////////////////////////////////////////////////////////////////////////////////

    ProjectNode projectHandle() {
        if (current().type == TokenType.Decl_project) advance();

        Token idToken = advance();
        if (idToken.type != TokenType.Identifier) {
            Diagnostics.error(currentPath, "", idToken);
        } else if (lookupSignature(idToken.lexeme) != null) {
            Diagnostics.error(currentPath, "Naming collision", idToken);
        }

        ProjectNode projNode = new ProjectNode(idToken.lexeme);
        if (match(TokenType.Open_Brace)) {
            while (!isAtEnd() && current().type != TokenType.Closed_Brace) {
                String define = advance().lexeme;
                switch (define) {
                    case "entry":
                        if (match(TokenType.Assign)) {
                            Token signature = advance();
                            if (signature.type != TokenType.Identifier) {
                                Diagnostics.error(currentPath, "entry property must be an identifier", signature);
                            }
                            funcSignatureRequired = signature;
                        } else {
                            Diagnostics.error(currentPath, "Expected = after: " + current().lexeme, current());
                        }
                        expectSemicolon();
                        break;
                    case "includes": {
                        if (match(TokenType.Assign)) {
                            if (match(TokenType.Open_Bracket)) {
                                while (isAtEnd() || current().type != TokenType.Closed_Bracket) {
                                    Token strTok = advance();
                                    if (!strTok.type.match(TokenType.Str)) {
                                        Diagnostics.error(currentPath, "String expected \"...\", got " + current().lexeme, current());
                                    }
                                    projNode.includes.add(strTok.lexeme);
                                    if (!match(TokenType.Comma)) {
                                        break;
                                    }
                                }
                                if (!match(TokenType.Closed_Bracket)) {
                                    Diagnostics.error(currentPath, "Expected a closing bracket ] after " + current().lexeme, current());
                                }
                            } else {
                                Diagnostics.error(currentPath, "Expected [ .,. ] after " + current().lexeme, current());
                            }
                        } else {
                            Diagnostics.error(currentPath, "Expected = after" + current().lexeme, current());
                        }
                    }
                    default:
                        if (match(TokenType.Assign)) {
                            String value = advance().lexeme;
                            projNode.defines.add(new DefineNode(define, value));
                        }
                        expectSemicolon();
                        break;
                }
            }
            match(TokenType.Closed_Brace);

            return projNode;
        }

        return null;
    }

    private Path applyPath(Path main, Path input) {
        Path base = main.normalize();

        if (!input.isAbsolute()) {
            return base.resolve(input).normalize();
        }

        Path strippedInput = input.getRoot().relativize(input).normalize();
        Path baseWithoutRoot = base.isAbsolute()
                ? base.getRoot().relativize(base)
                : base;

        if (baseWithoutRoot.startsWith(strippedInput)) {
            Path remainder = strippedInput.relativize(baseWithoutRoot);
            return base.getRoot() != null ? base.getRoot().resolve(remainder) : remainder;
        }

        Path result = base;
        for (int i = 0; i < strippedInput.getNameCount(); i++) {
            Path parent = result.getParent();
            if (parent == null) break;
            result = parent;
        }
        return result;
    }

    private Path resolveBaseDir(String currentPath) {
        if (currentPath == null || currentPath.isBlank()) {
            return Path.of("").toAbsolutePath().normalize();
        }
        Path currentFile = Path.of(currentPath).normalize();
        if (Files.isRegularFile(currentFile)) {
            return currentFile.getParent() != null ? currentFile.getParent() : Path.of(".");
        }
        return currentFile.getParent() != null ? currentFile.getParent() : currentFile;
    }

    private Path tryApplyPath(Path baseDir, String target) {
        if (baseDir == null) return null;
        try {
            return applyPath(baseDir, Path.of(target));
        } catch (InvalidPathException e) {
            return null;
        }
    }

    private Path findExistingInclude(Path resolved, Path projectRoot) {
        Path normalized = resolved.normalize();
        if (Files.isRegularFile(normalized)) {
            return normalized;
        }
        if (projectRoot != null) {
            Path rootCandidate = projectRoot.normalize().resolve(normalized.getFileName() != null ? normalized.getFileName() : normalized).normalize();
            if (Files.isRegularFile(rootCandidate)) {
                return rootCandidate;
            }
        }
        return null;
    }

    private Path resolveImportFile(Path resolved, Path projectRoot) {
        if (resolved == null) {
            return null;
        }

        Path normalized = resolved.normalize();

        if (Files.isRegularFile(normalized)) {
            return normalized;
        }

        Path withExt = findWithExtensions(normalized);
        if (withExt != null) {
            return withExt;
        }

        Path byFirstName = findByFirstName(normalized);
        if (byFirstName != null) {
            return byFirstName;
        }

        if (projectRoot != null) {
            Path rootCandidate = projectRoot.normalize().resolve(
                    normalized.getFileName() != null ? normalized.getFileName() : normalized
            ).normalize();

            if (Files.isRegularFile(rootCandidate)) {
                return rootCandidate;
            }
            withExt = findWithExtensions(rootCandidate);
            if (withExt != null) {
                return withExt;
            }
            byFirstName = findByFirstName(rootCandidate);
            if (byFirstName != null) {
                return byFirstName;
            }
        }

        return null;
    }

    private Path findWithExtensions(Path candidate) {
        String fileName = candidate.getFileName() != null ? candidate.getFileName().toString() : "";
        if (fileName.isEmpty() || fileName.contains(".")) {
            return null;
        }
        Path withExt = candidate.resolveSibling(fileName + IMPORT_EXTENSION).normalize();
        return Files.isRegularFile(withExt) ? withExt : null;
    }

    private boolean hasAllowedExtension(Path path) {
        Path fileName = path.getFileName();
        return fileName != null && fileName.toString().toLowerCase(Locale.ROOT).endsWith(IMPORT_EXTENSION);
    }

    private Path findByFirstName(Path candidate) {
        Path parent = candidate.getParent();
        Path fileNamePath = candidate.getFileName();
        if (parent == null || fileNamePath == null || !Files.isDirectory(parent)) {
            return null;
        }

        String targetFirstName = firstDotSegment(fileNamePath.toString()).toLowerCase(Locale.ROOT);
        if (targetFirstName.isEmpty()) {
            return null;
        }

        try (Stream<Path> entries = Files.list(parent)) {
            Optional<Path> match = entries
                    .filter(Files::isRegularFile)
                    .filter(this::hasAllowedExtension)
                    .filter(p -> firstDotSegment(p.getFileName().toString())
                            .toLowerCase(Locale.ROOT)
                            .equals(targetFirstName)).min(Comparator.comparing(p -> p.getFileName().toString()));
            return match.orElse(null);
        } catch (IOException e) {
            return null;
        }
    }

    private String firstDotSegment(String fileName) {
        int dot = fileName.indexOf('.');
        return dot >= 0 ? fileName.substring(0, dot) : fileName;
    }

    Page importHandle() {
        List<Token> tokens = activePage().tokens;
        if (isAtEnd() || current().type != TokenType.PtrSymbol) {
            return null;
        }
        if (index + 1 >= tokens.size() || peek().type != TokenType.Import) {
            return null;
        }

        Token anchor = current();
        int startLine = anchor.line_start;
        int startCol = anchor.column_start;
        advance(); // @
        advance(); // import

        List<Token> filter = new ArrayList<>();
        if (!isAtEnd() && current().type == TokenType.Open_Brace) {
            advance(); // '{'
            while (!isAtEnd() && current().type != TokenType.Closed_Brace) {
                filter.add(advance());
                if (!match(TokenType.Comma)) {
                    break;
                }
            }
            if (!match(TokenType.Closed_Brace)) {
                Diagnostics.error(currentPath, "Expected '}' after import list", current());
            }
        }

        StringBuilder pathBuilder = new StringBuilder();
        int endLine = previous() != null ? previous().line_end : startLine;
        int endCol = previous() != null ? previous().column_end : startCol;

        while (!isAtEnd()
                && current().type != TokenType.Colon
                && current().type != TokenType.Semicolon) {
            Token seg = advance();
            pathBuilder.append(seg.lexeme);
            endLine = seg.line_end;
            endCol = seg.column_end;
            if (match(TokenType.Dot)) {
                pathBuilder.append('/');
                endLine = previous().line_end;
                endCol = previous().column_end;
            }
        }

        String namespaceAlias = "";
        if (match(TokenType.Colon)) {
            if (!isAtEnd() && current().type == TokenType.Identifier) {
                namespaceAlias = advance().lexeme;
            } else {
                Diagnostics.error(currentPath, "Expected alias identifier after ':'", current());
            }
        }

        if (!match(TokenType.Semicolon)) {
            Diagnostics.error(currentPath, "Semicolon expected", isAtEnd() ? previous() : current());
        }

        Path baseDir = resolveBaseDir(currentPath);
        Path projectRoot = currentProject != null ? baseDir : null;
        Path candidate = tryApplyPath(baseDir, pathBuilder.toString());
        Path resolvedFile = resolveImportFile(candidate, projectRoot);
        if (resolvedFile == null) {
            Diagnostics.error(
                    currentPath,
                    "Could not resolve import '" + pathBuilder + "'",
                    startLine, startCol, endLine, endCol
            );
            return null;
        }

        Page imported = new Page();
        imported.path = resolvedFile.toString();
        return imported;
    }


    TypeNode handleType() {
        TypeNode typeNode = new TypeNode();

        while (match(TokenType.PtrSymbol)) {
            boolean isConst = match(TokenType.Decl_const);
            typeNode.ptrList.add(isConst);
        }

        if (match(TokenType.Unsigned)) {
            typeNode.isSigned = false;
        } else if (match(TokenType.Signed)) {
            typeNode.isSigned = true;
        } else {
            typeNode.isSigned = true;
        }

        switch (current().type) {
            case T_w1:
            case T_w8:
            case T_w16:
            case T_w32:
            case T_w64:
            case T_w128:
            case T_w256:
            case T_w512:
            case T_f16:
            case T_bf16:
            case T_f32:
            case T_f64:
            case T_f80:
            case T_wildptr:
            case Type:
                typeNode.type = current().type;
                advance();
                break;
            default:
                Diagnostics.error(currentPath, "Expected a valid type, got " + current().lexeme, current());
                return null;
        }
        return typeNode;
    }

    private void copyTypedefInto(TypedefNode source, TypedefNode dest) {
        if (source == null || dest == null) return;

        if (source.isTupleType() && source.getTupleType() != null) {
            TupleTypeNode copiedTuple = new TupleTypeNode();
            for (TypedefNode child : source.getTupleType().children) {
                TypedefNode childCopy = new TypedefNode();
                copyTypedefInto(child, childCopy);
                copiedTuple.children.add(childCopy);
            }
            dest.setTupleType(copiedTuple);
        } else if (source.getTypeNode() != null) {
            dest.setTypeNode(source.getTypeNode());
        }
    }

    TypedefNode typedefHandle() {
        return typedefHandle(new TypedefNode(), currentSignatures());
    }

    TypedefNode typedefHandle(TypedefNode typedefNode, List<Node> signatures) {
        if (match(TokenType.Open_Paren)) {
            TupleTypeNode tupleTypeNode = new TupleTypeNode();

            while (!isAtEnd() && current().type != TokenType.Closed_Paren) {
                TypedefNode elementType = typedefHandle(new TypedefNode(), signatures);
                tupleTypeNode.children.add(elementType);

                if (!match(TokenType.Comma)) {
                    break;
                }
                if (current().type == TokenType.Closed_Paren) {
                    break;
                }
            }

            typedefNode.setTupleType(tupleTypeNode);
            if (!match(TokenType.Closed_Paren)) {
                Diagnostics.error(currentPath, "Expected a closing parentheses )", current());
            }
            return typedefNode;
        }

        if (!isAtEnd() && current().type == TokenType.Identifier && signatures != null) {
            String name = current().lexeme;
            for (Node signature : signatures) {
                if (signature instanceof AliasNode aliasNode && name.equals(aliasNode.identifier)) {
                    advance();
                    copyTypedefInto(aliasNode.typedef, typedefNode);
                    return typedefNode;
                }
                if (signature instanceof FuncNode funcNode && name.equals(funcNode.identifier)) {
                    advance();
                    copyTypedefInto(funcNode.type, typedefNode);
                    return typedefNode;
                }
                if (signature instanceof VariableNode varNode && name.equals(varNode.identifier)) {
                    advance();
                    copyTypedefInto(varNode.type, typedefNode);
                    return typedefNode;
                }
            }
        }

        typedefNode.setTypeNode(handleType());
        return typedefNode;
    }

    private Node ExpressionHandle() {
        Deque<Node> values = new ArrayDeque<>();
        Deque<Token> ops = new ArrayDeque<>();

        while (!isAtEnd()
                && current().type != TokenType.Semicolon
                && current().type != TokenType.Comma
                && current().type != TokenType.Closed_Paren) {
            int precedence = OperatorPrecedence(current().type);
            if (precedence > 0) {
                while (!ops.isEmpty() && OperatorPrecedence(ops.peek().type) >= precedence) {
                    reduceTopOperator(values, ops.pop());
                }
                ops.push(current());
                advance();
                continue;
            }
            switch (current().type) {
                case LiteralInteger, LiteralFloating, Str:
                    values.push(new LiteralNode(current()));
                    advance();
                    break;

                case Identifier:
                    Token idToken = current();
                    advance();

                    if (match(TokenType.LessThan) || match(TokenType.Open_Paren)) {
                        // handle callNode, struct and class here
                        break;
                    }

                    VariableNode varRef = new VariableNode();
                    varRef.identifier = idToken.lexeme;
                    TypedefNode foundType = getType(lookupSignature(idToken.lexeme));
                    if (foundType != null) {
                        varRef.type = new TypedefNode();
                        copyTypedefInto(foundType, varRef.type);
                    }
                    values.push(varRef);
                    break;

                default:
                    advance();
                    break;
            }
        }

        while (!ops.isEmpty() && values.size() >= 2)
            reduceTopOperator(values, ops.pop());

        return values.isEmpty() ? new VariableNode() : values.peek();
    }

    private void reduceTopOperator(Deque<Node> values, Token op) {
        if (values.size() < 2) {
            Diagnostics.error(currentPath, "Missing operand for operator '" + op.lexeme + "'", op);
            return;
        }

        Node right = values.pop();
        Node left = values.pop();
        values.push(new ExpressionNode(left, op, right));
    }

    private boolean hasInvalidTypeKeyword(List<TypedefNode> children) {
        if (children == null) return false;
        for (TypedefNode child : children) {
            if (child.isTupleType() && hasInvalidTypeKeyword(child.getTupleType().children)) {
                return true;
            }
            if (!child.isTupleType()
                    && child.getTypeNode() != null
                    && child.getTypeNode().type == TokenType.Type) {
                return true;
            }
        }
        return false;
    }

    VariableNode variableHandle() {
        return variableHandle(currentSignatures());
    }

    VariableNode variableHandle(List<Node> signatures) {
        VariableNode target = new VariableNode();
        boolean isConst = false;
        boolean isConstexpr = false;
        switch (current().type) {
            case Decl_let -> advance();
            case Decl_const -> {
                isConst = true;
                advance();
            }
            case Decl_constexpr -> {
                isConstexpr = true;
                advance();
            }
            default -> {
                return null;
            }
        }

        Token idToken = advance();
        if (idToken.type != TokenType.Identifier) {
            Diagnostics.error(currentPath, "Expected a variable identifier", idToken);
            return target;
        }

        target.identifier = idToken.lexeme;

        if (match(TokenType.Colon)) {
            target.type = typedefHandle();

            if (target.type.isTupleType()) {
                var tupleType = target.type.getTupleType();

                if (tupleType.isVoid()) {
                    Diagnostics.error(currentPath, "Tuple cannot be void", idToken);
                } else if (hasInvalidTypeKeyword(tupleType.children)) {
                    Diagnostics.error(currentPath, "Tuple cannot be 'type', it is ambiguous", idToken);
                }
            } else if (target.type.getTypeNode() != null
                    && target.type.getTypeNode().type == TokenType.Type) {
                Diagnostics.error(currentPath, "Type cannot be 'type', it is ambiguous", idToken);
            }
        }

        if (match(TokenType.Assign)) {
            target.value = ExpressionHandle();
        }

        if (!match(TokenType.Semicolon)) {
            Diagnostics.error(currentPath, "Expected a semicolon after the variable declaration", current());
        }

        if (target.type != null) {
            target.type.isConst = isConst;
            target.type.isConstexpr = isConstexpr;
        }
        if (signatures != null) {
            signatures.add(target);
        }
        return target;
    }

    FuncNode funcHandle() {
        List<Node> pageSignatures = currentSignatures();
        if (current().type == TokenType.Decl_function) advance();

        List<ParameterNode> templateParams = new ArrayList<>();
        if (match(TokenType.LessThan)) {
            while (!isAtEnd() && current().type != TokenType.GreaterThan) {
                ParameterNode paramNode = new ParameterNode();

                if (match(TokenType.Ellipsis)) {
                    paramNode.isVariadic = true;
                }

                if (match(TokenType.Identifier)) {
                    paramNode.identifier = previous().lexeme;
                } else {
                    Diagnostics.error(currentPath, "Expected a template parameter name", current());
                    if (current().type != TokenType.Comma && current().type != TokenType.GreaterThan) {
                        advance();
                    }
                    continue;
                }

                if (!match(TokenType.Colon)) {
                    Diagnostics.error(currentPath, "Expected ':' after template parameter name", current());
                }

                switch (current().type) {
                    case T_w1, T_w8, T_w16, T_w32, T_w64, T_w128, T_w256, T_w512,
                         T_f16, T_bf16, T_f32, T_f64, Type, Open_Paren -> {
                        paramNode.type = typedefHandle();
                    }

                    case Identifier -> {
                        String targetName = current().lexeme;
                        TypedefNode resolved = null;
                        if (pageSignatures != null) {
                            for (Node signature : pageSignatures) {
                                if (signature instanceof AliasNode aliasNode && targetName.equals(aliasNode.identifier)) {
                                    resolved = aliasNode.typedef;
                                } else if (signature instanceof FuncNode funcNode && targetName.equals(funcNode.identifier)) {
                                    resolved = funcNode.type;
                                } else if (signature instanceof VariableNode varNode && targetName.equals(varNode.identifier)) {
                                    resolved = varNode.type;
                                }
                            }
                        }
                        if (resolved == null) {
                            Diagnostics.error(currentPath, "Unknown identifier '" + targetName + "' in template parameter type", current());
                        }
                        paramNode.type = resolved;
                        advance();
                    }

                    default -> {
                        Diagnostics.error(currentPath, "Expected a type, tuple type, or constexpr identifier", current());
                        if (current().type != TokenType.Comma && current().type != TokenType.GreaterThan) {
                            advance();
                        }
                    }
                }

                templateParams.add(paramNode);

                if (match(TokenType.Comma)) {
                    if (current().type == TokenType.GreaterThan) {
                        break;
                    }
                } else if (current().type != TokenType.GreaterThan) {
                    Diagnostics.error(currentPath, "Expected '>' after template parameters", current());
                    advance();
                }
            }

            if (!match(TokenType.GreaterThan)) {
                Diagnostics.error(currentPath, "Expected a closing >", current());
            }
        }

        Token idToken = advance();
        if (idToken.type != TokenType.Identifier)
            Diagnostics.error(currentPath, "Expected a function identifier", idToken);

        FuncNode funcNode = new FuncNode(idToken.lexeme);
        funcNode.templateParameters = templateParams;

        if (match(TokenType.Open_Paren)) {
            while (!isAtEnd() && current().type != TokenType.Closed_Paren) {
                boolean isConst;
                boolean isConstexpr;

                if (match(TokenType.Decl_const)) {
                    isConst = true;
                    isConstexpr = false;
                } else if (match(TokenType.Decl_constexpr)) {
                    isConst = false;
                    isConstexpr = true;
                } else {
                    match(TokenType.Decl_let);
                    isConst = false;
                    isConstexpr = false;
                }

                boolean isVariadic = match(TokenType.Ellipsis);
                boolean borrowing = match(TokenType.Apostrophe);
                if (!isVariadic && match(TokenType.Ellipsis)) {
                    isVariadic = true;
                }

                Token name = advance();
                if (name.type != TokenType.Identifier) {
                    Diagnostics.error(currentPath, "Expected an identifier '[_a-zA-Z0-9]'", name);
                }

                ParameterNode paramNode = new ParameterNode();
                paramNode.isVariadic = isVariadic;
                paramNode.borrowing = borrowing;
                paramNode.identifier = name.lexeme;

                TypedefNode resolvedType = null;
                if (match(TokenType.Colon)) {
                    if (current().type == TokenType.Type && !isConstexpr) {
                        Diagnostics.error(
                                currentPath,
                                "The 'type' keyword is only allowed in parameters declared as 'constexpr'",
                                current()
                        );
                    }
                    resolvedType = typedefHandle();
                }

                if (match(TokenType.Assign)) {
                    paramNode.defaultValue = ExpressionHandle();
                    if (resolvedType == null) {
                        resolvedType = new TypedefNode();
                    }
                }

                if (resolvedType != null) {
                    resolvedType.isConst = isConst;
                    resolvedType.isConstexpr = isConstexpr;
                    paramNode.type = resolvedType;
                }

                funcNode.parameters.add(paramNode);

                if (!match(TokenType.Comma)) {
                    break;
                }
                if (current().type == TokenType.Closed_Paren) {
                    break;
                }
            }
        }

        if (!match(TokenType.Closed_Paren)) {
            Diagnostics.error(currentPath, "Expected a closing parentheses ')'", current());
        }

        if (match(TokenType.Colon)) {
            funcNode.type = typedefHandle();
        }

        boolean hasReturn = false;

        if (match(TokenType.Open_Brace)) {
            funcScopeDepth.add(funcNode);
            while (!isAtEnd() && current().type != TokenType.Closed_Brace) {
                switch (current().type) {
                    case Decl_let, Decl_const, Decl_constexpr:
                        VariableNode variableNode = variableHandle(funcNode.signatures);
                        funcNode.body.add(variableNode);
                        break;

                    case Type:
                        AliasNode aliasNode = new AliasNode();
                        funcNode.signatures.add(aliasNode);
                        break;

                    case TokenType.Return:
                        ReturnNode retNode = returnHandle(funcNode);
                        funcNode.body.add(retNode);
                        hasReturn = true;
                        break;

                    case TokenType.Identifier:
                        if (peek().type == TokenType.Open_Paren || peek().type == TokenType.LessThan) {
                            funcNode.body.add(callHandle());
                            expectSemicolon();
                            break;
                        }
                        funcNode.body.add(assignmentHandle());
                        break;

                    case TokenType.Closed_Brace, TokenType.Closed_Paren, TokenType.Closed_Bracket, TokenType.GreaterThan:
                        Diagnostics.error(currentPath, "Unexpected closing delimiter '" + current().lexeme + "'", current());
                        advance();
                        break;

                    case TokenType.Semicolon:
                        Diagnostics.warning(currentPath, "Unnecessary semicolon ';'", current());
                        advance();
                        break;

                    case TokenType.Open_Brace, TokenType.Open_Paren, TokenType.Open_Bracket, TokenType.LessThan:
                        Diagnostics.error(currentPath, "Expected closing delimiter '" + current().lexeme + "'", current());
                        advance();
                        break;

                    default:
                        advance();
                        break;
                }
            }
            funcScopeDepth.removeLast();
            if (!match(TokenType.Closed_Brace)) {
                Diagnostics.error(currentPath, "Expected a closing brace '}'", current());
            }
        } else if (match(TokenType.Semicolon)) {
            // Forward declaration / signature-only declaration
        } else {
            Diagnostics.error(currentPath, "Expected a body {} or semicolon ';' after declaration", current());
        }

        if (pageSignatures != null) {
            for (Node signature : pageSignatures) {
                if (signature instanceof FuncNode existing) {
                    if (existing.identifier.equals(funcNode.identifier)
                            && existing.type != null
                            && !existing.type.equals(funcNode.type)) {
                        Diagnostics.error(
                                currentPath,
                                "Return type mismatch for function '" + funcNode.identifier
                                        + "': expected '" + existing.type + "', found '" + funcNode.type + "'",
                                current()
                        );
                    }
                }
            }
        }

        boolean nonVoidReturn = funcNode.type != null && (
                funcNode.type.isTypeNode()
                        || (funcNode.type.isTupleType() && !funcNode.type.getTupleType().isVoid())
        );

        if (!hasReturn && nonVoidReturn) {
            Diagnostics.error(currentPath, "Function is not void aka (), return value required", idToken);
        }

        if (pageSignatures != null) {
            pageSignatures.add(funcNode);
        }
        return funcNode;
    }

    private Node resolveExpr(Node expr) {
        List<Node> pageSignatures = currentSignatures();
        switch (expr) {
            case null -> {
                return null;
            }
            case LiteralNode litNode -> {
                return litNode;
            }
            case CallNode callNode -> {
                if (pageSignatures != null) {
                    for (Node signature : pageSignatures) {
                        if (signature instanceof FuncNode funcNode && funcNode.identifier.equals(callNode.identifier)) {
                            return funcNode;
                        }
                    }
                }
                return null;
            }
            case VariableNode varExpr -> {
                String name = varExpr.identifier;
                if (pageSignatures != null) {
                    for (Node signature : pageSignatures) {
                        if (signature instanceof VariableNode varNode && name.equals(varNode.identifier)) {
                            return varNode;
                        }
                        if (signature instanceof FuncNode funcNode && name.equals(funcNode.identifier)) {
                            return funcNode;
                        }
                    }
                }
                return null;
            }
            default -> {}
        }

        return null;
    }

    private TypedefNode getType(Node node) {
        if (node instanceof VariableNode varNode) {
            return varNode.type;
        } else if (node instanceof AliasNode aliasNode) {
            return aliasNode.typedef;
        } else if (node instanceof LiteralNode literalNode) {
            return literalNode.getTypedef();
        } else if (node instanceof CallNode callNode) {
            return callNode.type;
        } else if (node instanceof FuncNode funcNode) {
            return funcNode.type;
        } else if (node instanceof RefNode refNode) {
            return getType(lookupSignature(refNode.identifier));
        } else if (node instanceof AssignmentNode assignNode) {
            return getType(assignNode.dest);
        }
        return null;
    }

    private Node lookupSignature(String identifier) {
        if (identifier == null) return null;

        if (funcScopeDepth != null && !funcScopeDepth.isEmpty()) {
            FuncNode currentFunc = funcScopeDepth.getLast();
            if (currentFunc != null && currentFunc.signatures != null) {
                for (Node signature : currentFunc.signatures) {
                    if (signature instanceof VariableNode varNode && identifier.equals(varNode.identifier)) {
                        return varNode;
                    }
                }
            }
        }

        List<Node> pageSignatures = currentSignatures();
        if (pageSignatures != null) {
            for (Node signature : pageSignatures) {
                if (signature instanceof AliasNode aliasNode && identifier.equals(aliasNode.identifier)) {
                    return aliasNode;
                }
                if (signature instanceof VariableNode varNode && identifier.equals(varNode.identifier)) {
                    return varNode;
                }
                if (signature instanceof FuncNode funcNode && identifier.equals(funcNode.identifier)) {
                    return funcNode;
                }
            }
        }

        return null;
    }

    private TypedefNode resolveExprType(Node expr) {
        List<Node> pageSignatures = currentSignatures();
        switch (expr) {
            case null -> {
                return null;
            }
            case LiteralNode litNode -> {
                return litNode.getTypedef();
            }
            case CallNode callNode -> {
                if (pageSignatures != null) {
                    for (Node signature : pageSignatures) {
                        if (signature instanceof FuncNode funcNode && funcNode.identifier.equals(callNode.identifier)) {
                            return funcNode.type;
                        }
                    }
                }
                return null;
            }
            case VariableNode varExpr -> {
                String name = varExpr.identifier;
                if (pageSignatures != null) {
                    for (Node signature : pageSignatures) {
                        if (signature instanceof VariableNode varNode && name.equals(varNode.identifier)) {
                            return varNode.type;
                        }
                        if (signature instanceof FuncNode funcNode && name.equals(funcNode.identifier)) {
                            return funcNode.type;
                        }
                    }
                }
                return null;
            }
            default -> {}
        }

        return null;
    }

    private AssignmentNode assignmentHandle() {
        Token idToken = advance();
        AssignmentNode assignmentHandle = new AssignmentNode();

        match(TokenType.Assign);

        assignmentHandle.dest = lookupSignature(idToken.lexeme);
        assignmentHandle.value = ExpressionHandle();

        if (!match(TokenType.Semicolon)) {
            Diagnostics.error(currentPath, "Semicolon expected", idToken);
        }

        return assignmentHandle;
    }

    public ReturnNode returnHandle(FuncNode funcNodeRef) {
        match(TokenType.Return);

        if (match(TokenType.Semicolon)) {
            return new ReturnNode(new TypedefNode());
        }

        Node value = ExpressionHandle();
        ReturnNode returnNode = new ReturnNode(value);

        TypedefNode valueType = resolveExprType(value);
        if (valueType != null && (valueType.isTypeNode() || valueType.isTupleType())) {
            if (funcNodeRef.type == null) {
                funcNodeRef.type = valueType;
            } else if (!funcNodeRef.type.equals(valueType)) {
                Diagnostics.error(
                        currentPath,
                        "Return type does not match function return type",
                        previous()
                );
            }
        }

        if (!match(TokenType.Semicolon)) {
            Diagnostics.error(currentPath, "Expected semicolon ';' after return", current());
        }

        return returnNode;
    }

    private List<FuncNode> findFuncCandidates(String identifier) {
        List<FuncNode> matches = new ArrayList<>();
        if (identifier == null) return matches;

        if (funcScopeDepth != null && !funcScopeDepth.isEmpty()) {
            FuncNode currentFunc = funcScopeDepth.getLast();
            if (currentFunc != null && currentFunc.signatures != null) {
                for (Node sig : currentFunc.signatures) {
                    if (sig instanceof FuncNode fn && identifier.equals(fn.identifier)) {
                        matches.add(fn);
                    }
                }
            }
        }

        List<Node> pageSignatures = currentSignatures();
        if (pageSignatures != null) {
            for (Node sig : pageSignatures) {
                if (sig instanceof FuncNode fn && identifier.equals(fn.identifier) && !matches.contains(fn)) {
                    matches.add(fn);
                }
            }
        }

        return matches;
    }

    private FuncNode selectBestFuncCandidate(List<FuncNode> candidates, boolean hasTemplateArgs, int namedCount, int positionalCount) {
        if (candidates == null || candidates.isEmpty()) return null;

        if (!hasTemplateArgs) {
            for (FuncNode fn : candidates) {
                if (fn.templateParameters == null || fn.templateParameters.isEmpty()) {
                    return fn;
                }
            }
            return candidates.getFirst();
        }

        int totalProvided = namedCount + positionalCount;
        for (FuncNode fn : candidates) {
            int paramCount = (fn.templateParameters == null) ? 0 : fn.templateParameters.size();
            if (paramCount >= totalProvided) {
                return fn;
            }
        }

        return candidates.getFirst();
    }

    private boolean isTypeStartToken(TokenType type) {
        return switch (type) {
            case T_w1, T_w8, T_w16, T_w32, T_w64, T_w128, T_w256, T_w512,
                 T_f16, T_bf16, T_f32, T_f64, Type, Open_Paren -> true;
            default -> false;
        };
    }

    private CallNode callHandle() {
        Token token = advance();
        String tokenId = token.lexeme;

        CallNode callNode = new CallNode();
        callNode.identifier = tokenId;

        List<FuncNode> candidates = findFuncCandidates(tokenId);
        if (candidates.isEmpty()) {
            Diagnostics.error(currentPath, "Unknown function '" + tokenId + "'", token);
            return callNode;
        }

        // Track parsed entries before binding slots once the candidate is chosen
        record ParsedArg(boolean isNamed, String name, boolean isType, Node node, Token anchor) {}
        List<ParsedArg> parsedArgs = new ArrayList<>();
        int namedCount = 0;
        int positionalCount = 0;
        boolean hasTemplateBlock = false;
        List<Token> tokens = activePage().tokens;

        if (match(TokenType.LessThan)) {
            hasTemplateBlock = true;
            while (!isAtEnd() && current().type != TokenType.GreaterThan) {
                boolean isNamed = false;
                String argName = null;
                Token anchor = current();

                if (match(TokenType.Dot)) {
                    Token nameTok = advance();
                    if (nameTok.type != TokenType.Identifier) {
                        Diagnostics.error(currentPath, "Expected parameter name after '.'", nameTok);
                        break;
                    }
                    argName = nameTok.lexeme;
                    isNamed = true;
                } else if (current().type == TokenType.Identifier
                        && index + 1 < tokens.size()
                        && (peek().type == TokenType.Assign
                        || (peek().type == TokenType.Colon
                        && index + 2 < tokens.size()
                        && tokens.get(index + 2).type == TokenType.Assign))) {
                    argName = advance().lexeme;
                    isNamed = true;
                }

                boolean hasColonAssign = current().type == TokenType.Colon
                        && index + 1 < tokens.size()
                        && peek().type == TokenType.Assign;

                if (hasColonAssign) {
                    advance(); // ':'
                    advance(); // '='
                    TypedefNode typeArg = typedefHandle();
                    parsedArgs.add(new ParsedArg(isNamed, argName, true, typeArg, anchor));
                } else if (match(TokenType.Assign)) {
                    Node exprArg = ExpressionHandle();
                    parsedArgs.add(new ParsedArg(isNamed, argName, false, exprArg, anchor));
                } else if (isNamed) {
                    Diagnostics.error(currentPath, "Expected ':=' or '=' after parameter '" + argName + "'", current());
                    advance();
                } else if (isTypeStartToken(current().type)) {
                    TypedefNode typeArg = typedefHandle();
                    parsedArgs.add(new ParsedArg(false, null, true, typeArg, anchor));
                } else {
                    Node exprArg = ExpressionHandle();
                    parsedArgs.add(new ParsedArg(false, null, false, exprArg, anchor));
                }

                if (isNamed) {
                    namedCount++;
                } else {
                    positionalCount++;
                }

                if (match(TokenType.Comma)) {
                    if (current().type == TokenType.GreaterThan) {
                        break;
                    }
                } else if (current().type != TokenType.GreaterThan) {
                    Diagnostics.error(currentPath, "Expected ',' or '>' after template argument", current());
                    advance();
                }
            }

            if (!match(TokenType.GreaterThan)) {
                Diagnostics.error(currentPath, "Expected '>' after template arguments", current());
            }
        }

        FuncNode chosen = selectBestFuncCandidate(candidates, hasTemplateBlock, namedCount, positionalCount);
        callNode.type = getType(chosen);

        if (hasTemplateBlock) {
            if (chosen.templateParameters == null || chosen.templateParameters.isEmpty()) {
                Diagnostics.error(
                        currentPath,
                        "Function '" + tokenId + "' does not have any template parameters",
                        token
                );
            } else {
                List<ParameterNode> params = chosen.templateParameters;
                boolean[] filled = new boolean[params.size()];
                int nextPositional = 0;

                for (ParsedArg arg : parsedArgs) {
                    int slotIdx = -1;

                    if (arg.isNamed) {
                        for (int i = 0; i < params.size(); i++) {
                            if (arg.name.equals(params.get(i).identifier)) {
                                slotIdx = i;
                                break;
                            }
                        }
                        if (slotIdx == -1) {
                            Diagnostics.error(
                                    currentPath,
                                    "Unknown template parameter '" + arg.name + "' on '" + tokenId + "'",
                                    arg.anchor
                            );
                            continue;
                        }
                        if (filled[slotIdx]) {
                            Diagnostics.error(
                                    currentPath,
                                    "Template parameter '" + arg.name + "' is already specified",
                                    arg.anchor
                            );
                            continue;
                        }
                    } else {
                        while (nextPositional < params.size() && filled[nextPositional]) {
                            nextPositional++;
                        }
                        if (nextPositional >= params.size()) {
                            Diagnostics.error(
                                    currentPath,
                                    "Too many positional template arguments for '" + tokenId + "'",
                                    arg.anchor
                            );
                            continue;
                        }
                        slotIdx = nextPositional;
                    }

                    ParameterNode targetParam = params.get(slotIdx);
                    boolean expectsType = targetParam.type != null
                            && !targetParam.type.isTupleType()
                            && targetParam.type.getTypeNode() != null
                            && targetParam.type.getTypeNode().type == TokenType.Type;

                    if (expectsType && !arg.isType) {
                        Diagnostics.error(
                                currentPath,
                                "Expected a type argument (using ':=') for '" + targetParam.identifier + "'",
                                arg.anchor
                        );
                        continue;
                    }
                    if (!expectsType && arg.isType) {
                        Diagnostics.error(
                                currentPath,
                                "Parameter '" + targetParam.identifier + "' does not accept a type argument",
                                arg.anchor
                        );
                        continue;
                    }

                    filled[slotIdx] = true;
                    callNode.templateArgs.add(arg.node);
                }
            }
        }

        if (match(TokenType.Open_Paren)) {
            List<ParsedArg> callParsedArgs = new ArrayList<>();

            while (!isAtEnd() && current().type != TokenType.Closed_Paren) {
                boolean isNamed = false;
                String argName = null;
                Token anchor = current();

                if (match(TokenType.Dot)) {
                    Token nameTok = advance();
                    if (nameTok.type != TokenType.Identifier) {
                        Diagnostics.error(currentPath, "Expected parameter name after '.'", nameTok);
                        break;
                    }
                    argName = nameTok.lexeme;
                    isNamed = true;
                }

                boolean hasColonAssign = current().type == TokenType.Colon
                        && index + 1 < tokens.size()
                        && peek().type == TokenType.Assign;

                if (hasColonAssign) {
                    advance(); // ':'
                    advance(); // '='
                    TypedefNode typeArg = typedefHandle();
                    callParsedArgs.add(new ParsedArg(isNamed, argName, true, typeArg, anchor));
                } else if (match(TokenType.Assign)) {
                    Node exprArg = ExpressionHandle();
                    callParsedArgs.add(new ParsedArg(isNamed, argName, false, exprArg, anchor));
                } else if (isNamed) {
                    Diagnostics.error(currentPath, "Expected ':=' or '=' after parameter '." + argName + "'", current());
                    advance();
                } else if (isTypeStartToken(current().type)) {
                    TypedefNode typeArg = typedefHandle();
                    callParsedArgs.add(new ParsedArg(false, null, true, typeArg, anchor));
                } else {
                    Node exprArg = ExpressionHandle();
                    callParsedArgs.add(new ParsedArg(false, null, false, exprArg, anchor));
                }

                if (match(TokenType.Comma)) {
                    if (current().type == TokenType.Closed_Paren) {
                        break;
                    }
                } else if (current().type != TokenType.Closed_Paren) {
                    Diagnostics.error(currentPath, "Expected ',' or ')' after call argument", current());
                    advance();
                }
            }

            if (!match(TokenType.Closed_Paren)) {
                Diagnostics.error(currentPath, "Expected ')' after call arguments", current());
            }

            if (chosen != null && chosen.parameters != null && !callParsedArgs.isEmpty()) {
                List<ParameterNode> params = chosen.parameters;
                boolean[] filled = new boolean[params.size()];
                Node[] orderedSlots = new Node[params.size()];
                int nextPositional = 0;

                for (ParsedArg arg : callParsedArgs) {
                    int slotIdx = -1;

                    if (arg.isNamed) {
                        for (int i = 0; i < params.size(); i++) {
                            if (arg.name.equals(params.get(i).identifier)) {
                                slotIdx = i;
                                break;
                            }
                        }
                        if (slotIdx == -1) {
                            Diagnostics.error(
                                    currentPath,
                                    "Unknown parameter '." + arg.name + "' on '" + tokenId + "'",
                                    arg.anchor
                            );
                            continue;
                        }
                        if (filled[slotIdx]) {
                            Diagnostics.error(
                                    currentPath,
                                    "Parameter '." + arg.name + "' is already specified",
                                    arg.anchor
                            );
                            continue;
                        }
                    } else {
                        while (nextPositional < params.size() && filled[nextPositional]) {
                            nextPositional++;
                        }
                        if (nextPositional >= params.size()) {
                            Diagnostics.error(
                                    currentPath,
                                    "Too many positional arguments for '" + tokenId + "'",
                                    arg.anchor
                            );
                            continue;
                        }
                        slotIdx = nextPositional;
                    }

                    ParameterNode targetParam = params.get(slotIdx);
                    boolean expectsType = targetParam.type != null
                            && !targetParam.type.isTupleType()
                            && targetParam.type.getTypeNode() != null
                            && targetParam.type.getTypeNode().type == TokenType.Type;

                    if (expectsType && !arg.isType) {
                        Diagnostics.error(
                                currentPath,
                                "Expected a type argument (using ':=') for '" + targetParam.identifier + "'",
                                arg.anchor
                        );
                        continue;
                    }
                    if (!expectsType && arg.isType) {
                        Diagnostics.error(
                                currentPath,
                                "Parameter '" + targetParam.identifier + "' does not expect a type argument",
                                arg.anchor
                        );
                        continue;
                    }

                    filled[slotIdx] = true;
                    orderedSlots[slotIdx] = arg.node;
                }

                for (Node slotNode : orderedSlots) {
                    if (slotNode != null) {
                        callNode.args.add(slotNode);
                    }
                }
            }
        }

        return callNode;
    }

    private AliasNode AliasHandle() {
        match(TokenType.Type);

        Token idToken = advance();
        if (idToken.type != TokenType.Identifier) {
            Diagnostics.error(currentPath, "Expected identifier", idToken);
        } else if (lookupSignature(idToken.lexeme) != null) {
            Diagnostics.error(currentPath, "Naming collision", idToken);
        }

        AliasNode aliasNode = new AliasNode();
        aliasNode.identifier = idToken.lexeme;

        if (!match(TokenType.Colon)) {
            Diagnostics.error(currentPath, "Expected colon", idToken);
        }

        aliasNode.typedef = typedefHandle();

        if (match(TokenType.Assign)) {
            aliasNode.defaultInitializerValue = ExpressionHandle();
        }

        if (!match(TokenType.Semicolon)) {
            Diagnostics.error(currentPath, "Expected semicolon ';'", idToken);
        }

        return aliasNode;
    }

    public List<Page> process(Page page) {
        this.pages.add(page);
        this.index = 0;
        Page targetPage = activePage();
        currentPath = targetPage.path;

        while (index < targetPage.tokens.size()) {
            switch (current().type) {
                case TokenType.Decl_project:
                    ProjectNode projNode = projectHandle();
                    targetPage.nodes.add(projNode);
                    break;

                case TokenType.Decl_function:
                    FuncNode funcNode = funcHandle();
                    targetPage.nodes.add(funcNode);
                    break;

                case TokenType.Decl_let, Decl_const, Decl_constexpr:
                    VariableNode variableNode = variableHandle();
                    targetPage.nodes.add(variableNode);
                    break;

                case TokenType.Type:
                    AliasNode aliasNode = AliasHandle();
                    this.activePage().signatures.add(aliasNode);
                    break;

                case TokenType.Closed_Brace, TokenType.Closed_Paren, TokenType.Closed_Bracket, TokenType.GreaterThan:
                    Diagnostics.error(currentPath, "Unexpected closing delimiter '" + current().lexeme + "'", current());
                    advance();
                    break;

                case TokenType.Semicolon:
                    Diagnostics.warning(currentPath, "Unnecessary semicolon ';'", current());
                    advance();
                    break;

                case TokenType.Open_Brace, TokenType.Open_Paren, TokenType.Open_Bracket, TokenType.LessThan:
                    Diagnostics.error(currentPath, "Expected closing delimiter '" + current().lexeme + "'", current());
                    advance();
                    break;

                default:
                    advance();
                    break;
            }
        }

        if (funcSignatureRequired != null && targetPage.signatures != null) {
            boolean found = false;
            for (Node signature : targetPage.signatures) {
                if (signature instanceof FuncNode funcNode) {
                    if (Objects.equals(funcSignatureRequired.lexeme, funcNode.identifier)) {
                        found = true;
                        break;
                    }
                }
            }
            if (!found) {
                Diagnostics.error(currentPath, "Could not find a function with a matching identifier", funcSignatureRequired);
            }
        }

        return pages;
    }
}
