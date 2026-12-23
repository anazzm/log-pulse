package com.anazzm.logpulse.structures;

import java.util.HashMap;
import java.util.Map;

/** Least-recently-used cache: a hash map for lookup plus a doubly linked list for age. Both get and put are O(1). */
public final class LruCache<K, V> {

    private static final class Node<K, V> {
        private final K key;
        private V value;
        private Node<K, V> previous;
        private Node<K, V> next;

        private Node(K key, V value) {
            this.key = key;
            this.value = value;
        }
    }

    private final int capacity;
    private final Map<K, Node<K, V>> nodes = new HashMap<>();
    /** Sentinels: the newest entry follows head, the oldest precedes tail. */
    private final Node<K, V> head = new Node<>(null, null);
    private final Node<K, V> tail = new Node<>(null, null);

    public LruCache(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        this.capacity = capacity;
        head.next = tail;
        tail.previous = head;
    }

    /** Returns null if the key is not cached. */
    public V get(K key) {
        Node<K, V> node = nodes.get(key);
        if (node == null) {
            return null;
        }
        unlink(node);
        linkFirst(node);
        return node.value;
    }

    public void put(K key, V value) {
        Node<K, V> node = nodes.get(key);
        if (node != null) {
            node.value = value;
            unlink(node);
        } else {
            if (nodes.size() == capacity) {
                Node<K, V> oldest = tail.previous;
                unlink(oldest);
                nodes.remove(oldest.key);
            }
            node = new Node<>(key, value);
            nodes.put(key, node);
        }
        linkFirst(node);
    }

    public int size() {
        return nodes.size();
    }

    private void unlink(Node<K, V> node) {
        node.previous.next = node.next;
        node.next.previous = node.previous;
    }

    private void linkFirst(Node<K, V> node) {
        node.previous = head;
        node.next = head.next;
        head.next.previous = node;
        head.next = node;
    }
}
