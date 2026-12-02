package territory.core;

/** Observers run on the simulation thread; implementations must not perform blocking I/O. */
public interface GameObserver {
    default void onEvent(double time,Owner actor,String type,String detail){}
    default void onMove(Owner actor,Position position){}
    default void onSample(double time,int blueArea,int orangeArea){}
}
