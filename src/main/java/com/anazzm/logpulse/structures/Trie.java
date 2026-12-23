package com.anazzm.logpulse.structures;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Prefix tree. Finding the matches costs O(prefix length + size of the matching subtree), however many names exist. */
public final class Trie {

    private static final class Node {
        private final Map<Character, Node> children = new TreeMap<>();
        private boolean word;
    }

    private final Node root = new Node();

    public void insert(String word) {
        Node node = root;
        for (int i = 0; i < word.length(); i++) {
            node = node.children.computeIfAbsent(word.charAt(i), c -> new Node());
        }
        node.word = true;
    }

    /** Up to {@code limit} words that start with the prefix, in alphabetical order. */
    public List<String> withPrefix(String prefix, int limit) {
        Node node = root;
        for (int i = 0; i < prefix.length(); i++) {
            node = node.children.get(prefix.charAt(i));
            if (node == null) {
                return List.of();
            }
        }
        List<String> found = new ArrayList<>();
        collect(node, new StringBuilder(prefix), limit, found);
        return found;
    }

    private void collect(Node node, StringBuilder path, int limit, List<String> found) {
        if (found.size() >= limit) {
            return;
        }
        if (node.word) {
            found.add(path.toString());
        }
        for (Map.Entry<Character, Node> child : node.children.entrySet()) {
            if (found.size() >= limit) {
                return;
            }
            path.append(child.getKey().charValue());
            collect(child.getValue(), path, limit, found);
            path.setLength(path.length() - 1);
        }
    }
}
