package mchorse.mappet.api.utils;

import java.util.ArrayList;
import java.util.List;

/** Shared identity, position and ordered outputs of a node in an editor graph. */
public abstract class GraphNode {
    public String id = "";
    public String title = "";
    public int x;
    public int y;
    public final List<String> children = new ArrayList<>();
}
