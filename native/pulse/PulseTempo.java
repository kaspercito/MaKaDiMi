package com.kaspercito.makadimi.ui.screen.home;

public final class PulseTempo {
    private native int measure(byte[] sample);

    public static void main(String[] args) {
        System.loadLibrary("makadimi_pulse");
        PulseTempo engine = new PulseTempo();
        byte[] audio = new byte[256000];
        if (engine.measure(audio) != 0 || engine.measure(new byte[16]) != 0) throw new AssertionError("silence or length");
        for (int i = 1; i < audio.length; i += 16000) audio[i] = 64;
        if (engine.measure(audio) != 120) throw new AssertionError("tempo");
    }
}
