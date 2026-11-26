package dev.algorithms.tree;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * An unbalanced binary search tree with unique, non-null keys under a comparator.
 *
 * <p>Keys are retained by reference. The caller must keep their comparator ordering
 * consistent while stored and synchronize shared mutable access.
 *
 * @param <T> the key type
 */
public final class BinarySearchTree<T> {
    private final Comparator<? super T> comparator;
    private Node<T> root;
    private int size;

    /**
     * Creates an empty tree.
     *
     * @param comparator the non-null total ordering of keys
     */
    public BinarySearchTree(Comparator<? super T> comparator) {
        this.comparator = Objects.requireNonNull(comparator, "comparator");
    }

    /**
     * Inserts a non-null key if no comparator-equivalent key exists.
     *
     * @param key the key to insert
     * @return whether the tree changed
     */
    public boolean add(T key) {
        Objects.requireNonNull(key, "key");
        if (root == null) {
            root = new Node<>(key);
            size = 1;
            return true;
        }

        Node<T> current = root;
        while (true) {
            int order = comparator.compare(key, current.key);
            if (order == 0) {
                return false;
            }
            Node<T> next = order < 0 ? current.left : current.right;
            if (next == null) {
                Node<T> inserted = new Node<>(key);
                if (order < 0) {
                    current.left = inserted;
                } else {
                    current.right = inserted;
                }
                size++;
                return true;
            }
            current = next;
        }
    }

    /**
     * Checks for a non-null, comparator-equivalent key.
     *
     * @param key the key to find
     * @return whether the key exists
     */
    public boolean contains(T key) {
        Objects.requireNonNull(key, "key");
        Node<T> current = root;
        while (current != null) {
            int order = comparator.compare(key, current.key);
            if (order == 0) {
                return true;
            }
            current = order < 0 ? current.left : current.right;
        }
        return false;
    }

    /**
     * Removes the stored key equivalent to the given non-null key.
     *
     * @param key the key to remove
     * @return whether the tree changed
     */
    public boolean remove(T key) {
        Objects.requireNonNull(key, "key");
        Node<T> parent = null;
        Node<T> current = root;
        while (current != null) {
            int order = comparator.compare(key, current.key);
            if (order == 0) {
                unlink(parent, current);
                size--;
                return true;
            }
            parent = current;
            current = order < 0 ? current.left : current.right;
        }
        return false;
    }

    /**
     * Returns the current number of keys.
     *
     * @return the tree size
     */
    public int size() {
        return size;
    }

    /**
     * Traverses the tree iteratively in comparator order.
     *
     * @return a read-only snapshot, including the stored key references
     */
    public List<T> inOrder() {
        List<T> keys = new ArrayList<>(size);
        Deque<Node<T>> pending = new ArrayDeque<>();
        Node<T> current = root;
        while (current != null || !pending.isEmpty()) {
            while (current != null) {
                pending.push(current);
                current = current.left;
            }
            current = pending.pop();
            keys.add(current.key);
            current = current.right;
        }
        return Collections.unmodifiableList(keys);
    }

    private void unlink(Node<T> parent, Node<T> current) {
        if (current.left != null && current.right != null) {
            // Move the next key in comparator order and unlink its original node.
            Node<T> successorParent = current;
            Node<T> successor = current.right;
            while (successor.left != null) {
                successorParent = successor;
                successor = successor.left;
            }
            current.key = successor.key;
            replaceChild(successorParent, successor, successor.right);
        } else {
            replaceChild(parent, current, current.left != null ? current.left : current.right);
        }
    }

    private void replaceChild(Node<T> parent, Node<T> child, Node<T> replacement) {
        if (parent == null) {
            root = replacement;
        } else if (parent.left == child) {
            parent.left = replacement;
        } else {
            parent.right = replacement;
        }
    }

    private static final class Node<T> {
        private T key;
        private Node<T> left;
        private Node<T> right;

        private Node(T key) {
            this.key = key;
        }
    }
}
