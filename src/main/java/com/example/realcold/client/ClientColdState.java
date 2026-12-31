package com.example.realcold.client;

import com.example.realcold.ColdModel;

/** Последнее состояние с сервера и сглаживание для отрисовки. Классов клиента Minecraft здесь нет. */
public final class ClientColdState {
    /** Зоны в порядке ColdModel.Zone: голова, руки, ступни. */
    public static final int ZONES = ColdModel.Zone.values().length;

    private static float target, shown, previous, protection;
    private static final float[] ZONE_TARGET = new float[ZONES];
    private static final float[] ZONE_SHOWN = new float[ZONES];
    private static final int[] ZONE_STAGE = new int[ZONES];
    private static boolean nearHeat;
    private static boolean snap = true;

    private ClientColdState() { }

    public static void receive(float cold, float newProtection, boolean heat, float[] frost, byte[] stage) {
        target = cold;
        protection = newProtection;
        nearHeat = heat;
        for (int i = 0; i < ZONES; i++) {
            ZONE_TARGET[i] = frost[i];
            ZONE_STAGE[i] = stage[i];
        }
        if (snap) { // первое значение берём сразу, без разгона
            shown = cold;
            previous = cold;
            System.arraycopy(ZONE_TARGET, 0, ZONE_SHOWN, 0, ZONES);
            snap = false;
        }
    }

    /** Каждый клиентский тик отображаемое значение проходит пятую часть пути до серверного. */
    public static void tick() {
        previous = shown;
        shown += (target - shown) * 0.2F;
        for (int i = 0; i < ZONES; i++) ZONE_SHOWN[i] += (ZONE_TARGET[i] - ZONE_SHOWN[i]) * 0.2F;
    }

    /** Значение 0..100, плавное и между тиками. */
    public static float cold(float partialTick) {
        return previous + (shown - previous) * partialTick;
    }

    public static float protection() {
        return protection;
    }

    public static boolean nearHeat() {
        return nearHeat;
    }

    /** Обморожение зоны, 0..100. */
    public static float zone(int zone) {
        return ZONE_SHOWN[zone];
    }

    /** Стадия зоны по расчёту сервера: 0 нет, 1 озноб, 2 поверхностное, 3 глубокое. */
    public static int stage(int zone) {
        return ZONE_STAGE[zone];
    }

    /** После смерти, смены измерения и выхода с сервера старые значения не показываем. */
    public static void reset() {
        target = 0;
        shown = 0;
        previous = 0;
        protection = 0;
        nearHeat = false;
        snap = true;
        java.util.Arrays.fill(ZONE_TARGET, 0);
        java.util.Arrays.fill(ZONE_SHOWN, 0);
        java.util.Arrays.fill(ZONE_STAGE, 0);
    }
}
