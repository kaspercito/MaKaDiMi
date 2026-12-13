package com.kaspercito.media3.audio;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class PulseEq {
    private native boolean render(ByteBuffer src, int start, ByteBuffer dst, int len,
                                  int channels, double gain, double[] coeff, double[] state);

    public static void main(String[] args) {
        System.loadLibrary("makadimi_pulse");
        var engine = new PulseEq();
        var src = ByteBuffer.allocateDirect(4100).order(ByteOrder.LITTLE_ENDIAN);
        var dst = ByteBuffer.allocateDirect(4096).order(ByteOrder.LITTLE_ENDIAN);
        var k = new double[50];
        var history = new double[80];
        for (int i = 0; i < 50; i += 5) k[i] = 1;
        k[1] = .25;
        src.putShort(4, (short) 400);
        if (!engine.render(src,4,dst,4096,2,1,k,history) || dst.getShort(0)!=400 ||
            dst.getShort(2)!=0 || dst.getShort(4)!=100) throw new AssertionError("PCM mismatch");
        if (engine.render(src,5,dst,4096,2,1,k,history)) throw new AssertionError("bounds");
        if (engine.render(src,0,src,4096,2,1,k,history)) throw new AssertionError("overlap");
    }
}
