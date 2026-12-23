package com.vulpine;

import java.util.ArrayList;
import java.util.List;

import com.vulpine.node.Node;

public class Page {
    public String path;
    public List<Token> tokens;
    public List<Node> nodes;
    List<Node> signatures;

    public Page() {
        this.path = "";
        this.tokens = new ArrayList<>();
        this.nodes = new ArrayList<>();
        this.signatures = new ArrayList<>();
    }

    public Page(String path, List<Token> tokens) {
        this.path = path;
        this.tokens = tokens;
        this.nodes = new ArrayList<>();
        this.signatures = new ArrayList<>();
    }
}
