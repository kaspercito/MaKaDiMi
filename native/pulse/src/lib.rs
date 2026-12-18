use jni::{objects::{JByteBuffer, JDoubleArray, JObject}, sys::jboolean, JNIEnv};

// Process both sides of a frame together. Keep the JNI state layout so Kotlin
// can take over between blocks without losing the two delays per band.
#[inline(always)]
fn stage(x: f64, k: &[f64], s: &mut [f64]) -> f64 {
    let y = k[0]*x + k[1]*s[0] + k[2]*s[1] - k[3]*s[2] - k[4]*s[3];
    s[1] = s[0];
    s[0] = x;
    s[3] = s[2];
    s[2] = y;
    y
}

fn filter(input: &[u8], output: &mut [u8], gain: f64, coeff: &[f64; 50], state: &mut [f64]) {
    if state.len() != 80 {
        return filter_interleaved(input, output, gain, coeff, state);
    }
    let (left, right) = state.split_at_mut(40);
    for (src, dst) in input.chunks_exact(4).zip(output.chunks_exact_mut(4)) {
        let mut l = i16::from_le_bytes([src[0], src[1]]) as f64 * gain;
        let mut r = i16::from_le_bytes([src[2], src[3]]) as f64 * gain;
        for ((k, ls), rs) in coeff.chunks_exact(5).zip(left.chunks_exact_mut(4)).zip(right.chunks_exact_mut(4)) {
            l = stage(l, k, ls);
            r = stage(r, k, rs);
        }
        dst[..2].copy_from_slice(&(l as i16).to_le_bytes());
        dst[2..].copy_from_slice(&(r as i16).to_le_bytes());
    }
}

fn filter_interleaved(input: &[u8], output: &mut [u8], gain: f64, coeff: &[f64; 50], state: &mut [f64]) {
    let channels = state.len() / 40;
    for (i, (src, dst)) in input.chunks_exact(2).zip(output.chunks_exact_mut(2)).enumerate() {
        let ch = i % channels;
        let mut x = i16::from_le_bytes([src[0], src[1]]) as f64 * gain;
        for (k, s) in coeff.chunks_exact(5).zip(state[ch*40..(ch+1)*40].chunks_exact_mut(4)) {
            let y = k[0]*x + k[1]*s[0] + k[2]*s[1] - k[3]*s[2] - k[4]*s[3];
            s[1] = s[0];
            s[0] = x;
            s[3] = s[2];
            s[2] = y;
            x = y;
        }
        dst.copy_from_slice(&(x as i16).to_le_bytes());
    }
}

// Each call owns one complete PCM block. No retained JVM pointers or shared player state.
#[no_mangle]
pub extern "system" fn Java_com_kaspercito_media3_audio_PulseEq_render(
    env: JNIEnv, _: JObject, src: JByteBuffer, offset: i32, dst: JByteBuffer,
    len: i32, channels: i32, gain: f64, curve: JDoubleArray, history: JDoubleArray,
) -> jboolean {
    if !(1..=8).contains(&channels) || offset < 0 || len <= 0 || len % (2*channels) != 0 || !gain.is_finite() {
        return 0;
    }
    let n = len as usize;
    let end = offset as usize + n;
    let size = channels as usize * 40;
    if env.get_direct_buffer_capacity(&src).unwrap_or(0) < end
        || env.get_direct_buffer_capacity(&dst).unwrap_or(0) < n
        || env.get_array_length(&curve).ok() != Some(50)
        || env.get_array_length(&history).ok() != Some(size as i32) { return 0; }
    let (Ok(a), Ok(b)) = (env.get_direct_buffer_address(&src), env.get_direct_buffer_address(&dst)) else {return 0};
    if (a as usize) + end > b as usize && (b as usize) + n > (a as usize) + offset as usize {return 0}
    let mut coeff = [0.0;50];
    let mut state = [0.0;320];
    if env.get_double_array_region(&curve,0,&mut coeff).is_err()
        || env.get_double_array_region(&history,0,&mut state[..size]).is_err() { return 0; }
    // SAFETY: direct buffers are live for the synchronous call, ranges checked and disjoint.
    unsafe {
        filter(std::slice::from_raw_parts(a.add(offset as usize), n),
               std::slice::from_raw_parts_mut(b,n),gain,&coeff,&mut state[..size]);
    }
    env.set_double_array_region(&history,0,&state[..size]).is_ok() as jboolean
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn stereo_matches_interleaved_across_curve_changes() {
        let mut reference = [0.; 80];
        let mut actual = reference;
        for n in [4usize, 1024, 4100] {
            let input: Vec<u8> = (0..n).map(|i| (i * 53 + 17) as u8).collect();
            let mut expected = vec![0; n];
            let mut out = vec![0; n];
            let mut curve = [0.; 50];
            for k in curve.chunks_exact_mut(5) {
                k.copy_from_slice(&[0.94, n as f64 / 100000., -0.01, -0.08, 0.02]);
            }
            filter_interleaved(&input, &mut expected, 0.82, &curve, &mut reference);
            filter(&input, &mut out, 0.82, &curve, &mut actual);
            assert_eq!(expected, out);
            assert_eq!(reference, actual);
        }
    }
    #[test]
    fn stereo_history_survives_blocks_without_bleed() {
        let mut k = [0.;50];
        for b in k.chunks_exact_mut(5) { b[0]=1.; }
        k[1] = 0.5;
        let mut s = [0.;80];
        let mut out = [0;4];
        filter(&[100,0,0,0], &mut out, 1., &k, &mut s);
        assert_eq!(out,[100,0,0,0]);
        filter(&[0;4], &mut out, 1., &k, &mut s);
        assert_eq!(out,[50,0,0,0]);
    }
    #[test]
    fn saturates_both_polarities() {
        let mut k = [0.;50];
        for b in k.chunks_exact_mut(5) { b[0]=1.; }
        let mut out = [0;4];
        filter(&[255,127,0,128], &mut out, 2., &k, &mut [0.;40]);
        assert_eq!(out,[255,127,0,128]);
    }
}

// Positive energy changes at 100 Hz. Reject silence and weak periodicity.
fn tempo(pcm: &[u8]) -> i32 {
    if pcm.len() != 256000 { return 0; }
    let mut onset = [0.0_f64; 800];
    let mut previous = 0.0;
    for (i, frame) in pcm.chunks_exact(320).enumerate() {
        let level = (frame.chunks_exact(2).map(|b| {
            let x = i16::from_le_bytes([b[0], b[1]]) as f64;
            x*x
        }).sum::<f64>() / 160.0).sqrt();
        onset[i] = (level - previous).max(0.0);
        previous = level;
    }
    let energy = onset.iter().map(|x| x*x).sum::<f64>();
    if energy < 10000.0 { return 0; }
    let mut best = 0.32;
    let mut beat = 0;
    for lag in 33..=100 {
        let score = onset[lag..].iter().zip(onset.iter()).map(|(a,b)| a*b).sum::<f64>() / energy;
        if score > best { best = score; beat = lag; }
    }
    if beat == 0 { 0 } else { (6000.0 / beat as f64).round() as i32 }
}

#[no_mangle]
pub extern "system" fn Java_com_kaspercito_makadimi_ui_screen_home_PulseTempo_measure(
    env: JNIEnv, _: JObject, samples: jni::objects::JByteArray,
) -> i32 {
    if env.get_array_length(&samples).ok() != Some(256000) { return 0; }
    env.convert_byte_array(&samples).map(|data| tempo(&data)).unwrap_or(0)
}

#[test]
fn silence_and_clicks() {
    let mut pcm = vec![0u8;256000];
    assert_eq!(tempo(&pcm),0);
    for i in (0..pcm.len()).step_by(16000) { pcm[i+1] = 64; }
    assert_eq!(tempo(&pcm),120);
}
