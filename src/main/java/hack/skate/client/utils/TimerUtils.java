package hack.skate.client.utils;

public class TimerUtils {
    private long lastTime = System.currentTimeMillis();

    public boolean delay(long ms) {
        return System.currentTimeMillis() - lastTime >= ms;
    }

    public void reset() {
        lastTime = System.currentTimeMillis();
    }

    public long getPassedTime() {
        return System.currentTimeMillis() - lastTime;
    }
}
