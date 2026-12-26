package tessych.veyr.mobile;

final class DragLimit {
    /** Linear near the resting point, with diminishing travel on long gestures. */
    static float offset(float pixels,float cap){
        return cap*(float)Math.tanh(.38*pixels/cap);
    }
}
