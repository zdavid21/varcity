package hack.skate.client.features.settings.impl;

import hack.skate.client.features.settings.Setting;

import java.util.Random;

public class MinMaxSetting extends Setting {
    private int min;
    private int max;
    private final int absMin;
    private final int absMax;
    private final int step;
    private static final Random RNG = new Random();

    public MinMaxSetting(String name, int absMin, int absMax, int step, int defaultMin, int defaultMax) {
        super(name);
        this.absMin = absMin;
        this.absMax = absMax;
        this.step   = step;
        this.min    = defaultMin;
        this.max    = defaultMax;
    }

    public int getMin()    { return min; }
    public int getMax()    { return max; }
    public int getAbsMin() { return absMin; }
    public int getAbsMax() { return absMax; }
    public int getStep()   { return step; }

    public void setMin(int min) { this.min = Math.max(absMin, Math.min(min, max)); }
    public void setMax(int max) { this.max = Math.min(absMax, Math.max(max, min)); }

    public int getRandomValueInt() {
        if (min >= max) return min;
        return min + RNG.nextInt(max - min + 1);
    }
}
