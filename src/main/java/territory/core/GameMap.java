package territory.core;

import java.util.*;

/** Authoritative grid model. Coordinates and all ownership changes are validated here. */
public final class GameMap {
    private final int width, height;
    private final Owner[][] owners, cores;
    private final boolean[][] obstacles;

    public GameMap(int width, int height) {
        if (width < 1 || height < 1) throw new IllegalArgumentException("Invalid map size");
        this.width = width; this.height = height;
        owners = new Owner[height][width]; cores = new Owner[height][width];
        obstacles = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            Arrays.fill(owners[y], Owner.NONE); Arrays.fill(cores[y], Owner.NONE);
        }
    }
    public int width() { return width; }
    public int height() { return height; }
    public boolean contains(Position p) {
        return p.x() >= 0 && p.x() < width && p.y() >= 0 && p.y() < height;
    }
    private void check(Position p) {
        if (!contains(p)) throw new IllegalArgumentException("Outside map: " + p);
    }
    public Owner ownerAt(Position p) { check(p); return owners[p.y()][p.x()]; }
    public Owner coreAt(Position p) { check(p); return cores[p.y()][p.x()]; }
    public boolean passable(Position p) { return contains(p) && !obstacles[p.y()][p.x()]; }
    public void setOwner(Position p, Owner owner) {
        check(p); Objects.requireNonNull(owner);
        if (!passable(p)) throw new IllegalArgumentException("Obstacle cannot be owned");
        if (coreAt(p) != Owner.NONE && coreAt(p) != owner)
            throw new IllegalArgumentException("Protected core");
        owners[p.y()][p.x()] = owner;
    }
    public void setCore(Position p, Owner owner) {
        check(p); Objects.requireNonNull(owner);
        if (owner == Owner.NONE || !passable(p) || coreAt(p) != Owner.NONE)
            throw new IllegalArgumentException("Invalid core");
        cores[p.y()][p.x()] = owner; owners[p.y()][p.x()] = owner;
    }
    public void setObstacle(Position p) {
        check(p);
        if (ownerAt(p) != Owner.NONE) throw new IllegalArgumentException("Occupied cell");
        obstacles[p.y()][p.x()] = true;
    }
    public List<Position> cells() {
        List<Position> result = new ArrayList<>();
        for (int y = 0; y < height; y++) for (int x = 0; x < width; x++)
            result.add(new Position(x, y));
        return result;
    }
    public List<Position> neighbors(Position p) {
        return List.of(new Position(p.x(), p.y()-1), new Position(p.x()+1, p.y()),
                new Position(p.x(), p.y()+1), new Position(p.x()-1, p.y()));
    }
    public int count(Owner owner) {
        return (int) cells().stream().filter(p -> ownerAt(p) == owner).count();
    }
}
