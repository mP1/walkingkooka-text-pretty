/*
 * Copyright 2019 Miroslav Pokorny (github.com/mP1)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package walkingkooka.text.pretty;

import walkingkooka.collect.list.Lists;
import walkingkooka.collect.map.Maps;
import walkingkooka.collect.set.Sets;
import walkingkooka.naming.Path;
import walkingkooka.naming.PathName;
import walkingkooka.text.printer.IndentingPrinter;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * An individual request to print a {@link Set} of {@link Path paths}.
 */
final class TreePrintingBiConsumerRequest<P extends Path<P, N> & Comparable<P>,
    N extends PathName & Comparable<N>> {

    static <P extends Path<P, N> & Comparable<P>,
        N extends PathName & Comparable<N>> void handle(final Set<P> paths,
                                                        final IndentingPrinter printer,
                                                        final TreePrinting<P, N> printing) {
        Objects.requireNonNull(paths, "paths");
        Objects.requireNonNull(printer, "printer");
        Objects.requireNonNull(printing, "printing");

        final TreePrintingBiConsumerRequest<P, N> request = new TreePrintingBiConsumerRequest<>(printer, printing);
        request.buildTree(paths);
        request.printRoot();
    }

    private TreePrintingBiConsumerRequest(final IndentingPrinter printer,
                                          final TreePrinting<P, N> printing) {
        super();
        this.printer = printer;
        this.printing = printing;
    }

    private void buildTree(final Set<P> paths) {
        // An explicit ancestor is printed with its descendants. Only leaf paths start visits.
        for (final P path : paths) {
            P parent = path;
            while (false == parent.isRoot()) {
                parent = parent.parent().get();
                if (this.branches.containsKey(parent)) {
                    break;
                }
                this.branches.put(parent, this.printing.branches(parent));
            }
        }

        for (final P path : paths) {
            if (false == path.isRoot() && false == this.branches.containsKey(path)) {
                this.visit(path);
            }
        }
    }

    private final Map<P, TreePrintingBranches> branches = Maps.sorted();

    private Node visit(final P path) {
        if (path.isRoot()) {
            if (null == this.root) {
                this.root = new Node(path);
            }
            return this.root;
        }

        return this.visit(path.parent().get())
            .child(path);
    }

    /**
     * A sorted parent shares each child across all visits. A visited parent can
     * only extend its last child, so returning to a branch starts a new group.
     */
    private final class Node {

        private Node(final P path) {
            this.path = path;
            this.order = branches.get(path);
            this.sorted = TreePrintingBranches.SORTED == this.order ? Maps.sorted() : null;
            this.visited = TreePrintingBranches.VISITED == this.order ? Lists.array() : null;
        }

        private Node child(final P path) {
            if (null != this.sorted) {
                Node child = this.sorted.get(path);
                if (null == child) {
                    child = new Node(path);
                    this.sorted.put(path, child);
                }
                return child;
            }

            if (false == this.visited.isEmpty()) {
                final Node last = this.visited.get(this.visited.size() - 1);
                if (last.path.equals(path)) {
                    return last;
                }
            }

            final Node child = new Node(path);
            this.visited.add(child);
            return child;
        }

        private boolean isLeaf() {
            return null == this.order;
        }

        private Collection<Node> children() {
            return null != this.sorted ? this.sorted.values() : this.visited;
        }

        private final P path;
        private final TreePrintingBranches order;
        private final Map<P, Node> sorted;
        private final List<Node> visited;
    }

    private Node root;

    private void printRoot() {
        if (null != this.root) {
            this.printBranch(this.root, this.namesList());
        }
    }

    private void printBranch(final Node parent,
                             final TreePrintingBiConsumerRequestList<N> names) {
        final Collection<Node> children = parent.children();
        names.append(parent.path.name());

        final Node onlyChild = children.size() == 1 ? children.iterator().next() : null;
        if (null != onlyChild && false == onlyChild.isLeaf()) {
            this.printBranch(onlyChild, names);
        } else {
            final TreePrinting<P, N> printing = this.printing;
            final IndentingPrinter printer = this.printer;
            printing.branchBegin(names, printer);

            final TreePrintingBiConsumerRequestList<N> names2 = this.namesList();
            Set<P> leaves = parent.order.emptyChildrenSet();
            boolean printedLeaves = false;
            for (final Node child : children) {
                if (child.isLeaf()) {
                    leaves.add(child.path);
                } else {
                    // Sorted branches precede all leaves. In visit order, print each run of leaves in place.
                    if (TreePrintingBranches.VISITED == parent.order && false == leaves.isEmpty()) {
                        printing.children(Sets.readOnly(leaves), printer);
                        printedLeaves = true;
                        leaves = parent.order.emptyChildrenSet();
                    }
                    this.printBranch(child, names2);
                }
            }

            if (false == printedLeaves || false == leaves.isEmpty()) {
                printing.children(Sets.readOnly(leaves), printer);
            }
            printing.branchEnd(names, printer);
        }

        names.pop();
    }

    private final IndentingPrinter printer;
    private final TreePrinting<P, N> printing;

    private TreePrintingBiConsumerRequestList<N> namesList() {
        return TreePrintingBiConsumerRequestList.empty();
    }


    // Object...........................................................................................................

    @Override
    public String toString() {
        return this.branches.toString();
    }
}
