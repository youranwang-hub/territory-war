package territory.core;

public enum Direction {
    UP(0,-1), RIGHT(1,0), DOWN(0,1), LEFT(-1,0);
    public final int dx, dy;
    Direction(int dx, int dy) { this.dx=dx; this.dy=dy; }
    public Direction clockwise() { return values()[(ordinal()+1)%4]; }
    public Direction counterclockwise() { return values()[(ordinal()+3)%4]; }
    public Direction opposite() { return values()[(ordinal()+2)%4]; }
    public Position move(Position p) { return new Position(p.x()+dx,p.y()+dy); }
}
