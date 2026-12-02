package territory.core;

import java.util.*;

/** Pure planning followed by a single-threaded commit; no UI or networking dependencies. */
public final class TerritoryManager {
    public record Change(Position position, Owner before, Owner after) { }

    public List<Change> capture(GameMap map, Owner player, List<Position> path) {
        requirePlayer(player);
        validatePath(map, player, path);
        Set<Position> trail = new HashSet<>(path);
        Set<Position> before = exterior(map, player, Set.of());
        Set<Position> after = exterior(map, player, trail);
        List<Change> result = new ArrayList<>();
        for (Position p : map.cells()) {
            boolean newlyEnclosed = before.contains(p) && !after.contains(p);
            if ((trail.contains(p) || newlyEnclosed) && map.passable(p)
                    && map.ownerAt(p) != player
                    && (map.coreAt(p) == Owner.NONE || map.coreAt(p) == player))
                result.add(new Change(p, map.ownerAt(p), player));
        }
        return commit(map, result);
    }

    // Path includes the departure and return cells, both owned by the player.
    private void validatePath(GameMap map, Owner player, List<Position> path) {
        if (path.size() < 3 || map.ownerAt(path.get(0)) != player
                || map.ownerAt(path.get(path.size()-1)) != player)
            throw new IllegalArgumentException("Trail must depart and return to own territory");
        Set<Position> seen = new HashSet<>();
        for (int i = 0; i < path.size(); i++) {
            Position p = path.get(i);
            if (!map.passable(p) || (map.coreAt(p) != Owner.NONE && map.coreAt(p) != player))
                throw new IllegalArgumentException("Invalid trail cell");
            if (i > 0) {
                Position prev = path.get(i-1);
                if (Math.abs(p.x()-prev.x()) + Math.abs(p.y()-prev.y()) != 1)
                    throw new IllegalArgumentException("Non-adjacent trail");
            }
            if (i > 0 && i < path.size()-1 && map.ownerAt(p) == player)
                throw new IllegalArgumentException("Trail already returned earlier");
            if (!seen.add(p) && !(i == path.size()-1 && p.equals(path.get(0))))
                throw new IllegalArgumentException("Self-intersecting trail");
        }
    }

    private Set<Position> exterior(GameMap map, Owner player, Set<Position> trail) {
        Set<Position> visited = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        for (Position p : map.cells()) {
            if (p.x() == 0 || p.y() == 0 || p.x() == map.width()-1 || p.y() == map.height()-1)
                visit(map, player, trail, p, visited, queue);
        }
        while (!queue.isEmpty()) {
            for (Position n : map.neighbors(queue.removeFirst()))
                visit(map, player, trail, n, visited, queue);
        }
        return visited;
    }
    private void visit(GameMap map, Owner player, Set<Position> trail, Position p,
                       Set<Position> visited, Deque<Position> queue) {
        if (map.passable(p) && map.ownerAt(p) != player && !trail.contains(p) && visited.add(p))
            queue.addLast(p);
    }

    public List<Change> erode(GameMap map, Owner player) {
        requirePlayer(player);
        int target = (map.count(player) + 9) / 10;
        Set<Position> visited = new HashSet<>();
        Deque<Position> queue = new ArrayDeque<>();
        for (Position p : map.cells()) {
            if (map.ownerAt(p) == player && map.neighbors(p).stream()
                    .anyMatch(n -> !map.contains(n) || map.ownerAt(n) != player)) {
                visited.add(p); queue.addLast(p);
            }
        }
        List<Change> result = new ArrayList<>();
        while (!queue.isEmpty() && result.size() < target) {
            Position p = queue.removeFirst();
            if (map.coreAt(p) == Owner.NONE) result.add(new Change(p, player, Owner.NONE));
            for (Position n : map.neighbors(p)) {
                if (map.contains(n) && map.ownerAt(n) == player && visited.add(n)) queue.addLast(n);
            }
        }
        return commit(map, result);
    }
    private List<Change> commit(GameMap map, List<Change> changes) {
        for (Change c : changes) map.setOwner(c.position(), c.after());
        return List.copyOf(changes);
    }
    private void requirePlayer(Owner player) {
        if (player == null || player == Owner.NONE) throw new IllegalArgumentException("Invalid player");
    }
}
