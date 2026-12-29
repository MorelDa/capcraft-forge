struct Params { mode: f32, span: f32, perspective: f32, pivot_x: f32, pivot_y: f32 }

// A title or caption turned in 3D about its own centre. Every pixel of the
// layer is traced back through a camera with perspective onto a card that
// turns about the upright (Y) and across (X) axes and spins in its own
// plane; the card is two-sided so its lettering stays readable as it turns
// past edge-on, and it is shaded less as it turns away. Modes 0-7 enter and
// settle upright, 8-15 leave, 16-20 loop for the clip's whole length.

const PI: f32 = 3.14159265;

fn ease_out(p: f32) -> f32 {
    let q = clamp(p, 0.0, 1.0);
    return 1.0 - (1.0 - q) * (1.0 - q) * (1.0 - q);
}

fn back_out(p: f32) -> f32 {
    let q = clamp(p, 0.0, 1.0);
    let t = q - 1.0;
    return 1.0 + 2.70158 * t * t * t + 1.70158 * t * t;
}

fn smooth(p: f32) -> f32 {
    let q = clamp(p, 0.0, 1.0);
    return q * q * (3.0 - 2.0 * q);
}

fn effect(uv: vec2<f32>) -> vec4<f32> {
    let mode = i32(params.mode + 0.5);
    let span = max(params.span, 0.05);
    let c = 6.0 * 100.0 / clamp(params.perspective, 25.0, 400.0);
    let pivot = vec2<f32>(params.pivot_x, params.pivot_y);
    let aspect = max(frame.size.x / frame.size.y, 0.1);
    let t_in = clamp(frame.clip_time / span, 0.0, 1.0);
    let t_out = clamp(1.0 - (frame.clip_length - frame.clip_time) / span, 0.0, 1.0);
    let lap = fract(max(frame.clip_time, 0.0) / span);
    var ay = 0.0;
    var ax = 0.0;
    var az = 0.0;
    var zoom = 1.0;
    var shift = 0.0;
    var fade = 1.0;

    if (mode == 0) {
        let e = ease_out(t_in);
        ay = -1.5 * (1.0 - e);
        zoom = 0.88 + 0.12 * e;
        fade = smooth(t_in / 0.22);
    } else if (mode == 1) {
        let e = ease_out(t_in);
        ax = 1.5 * (1.0 - e);
        zoom = 0.9 + 0.1 * e;
        shift = 0.06 * (1.0 - e);
        fade = smooth(t_in / 0.22);
    } else if (mode == 2) {
        let e = ease_out(t_in);
        ay = -1.75 * (1.0 - e);
        az = -0.18 * (1.0 - e);
        zoom = 0.78 + 0.22 * e;
        fade = smooth(t_in / 0.18);
    } else if (mode == 3) {
        let e = ease_out(t_in);
        ay = -1.5 * (1.0 - e);
        ax = 0.35 * (1.0 - e);
        az = -0.5 * (1.0 - e);
        zoom = 0.88 + 0.12 * e;
        fade = smooth(t_in / 0.22);
    } else if (mode == 4) {
        let b = back_out(t_in);
        let e = ease_out(t_in);
        zoom = 0.28 + 0.72 * b;
        ax = 0.5 * (1.0 - e);
        fade = smooth(t_in / 0.35);
    } else if (mode == 5) {
        let b = back_out(t_in);
        let e = ease_out(t_in);
        ay = 1.15 * (1.0 - b);
        zoom = 0.9 + 0.1 * e;
        fade = smooth(t_in / 0.22);
    } else if (mode == 6) {
        let b = back_out(t_in);
        let e = ease_out(t_in);
        zoom = 0.35 + 0.65 * b;
        ax = 0.35 * (1.0 - e);
        fade = smooth(t_in / 0.16);
    } else if (mode == 7) {
        let e = ease_out(t_in);
        ax = -1.3 * (1.0 - e);
        shift = -0.28 * (1.0 - e);
        fade = smooth(t_in / 0.22);
    } else if (mode == 8) {
        let e = smooth(t_out);
        ay = 1.45 * e;
        zoom = 1.0 - 0.12 * e;
        fade = 1.0 - smooth((t_out - 0.7) / 0.3);
    } else if (mode == 9) {
        let e = smooth(t_out);
        ax = -1.45 * e;
        shift = 0.05 * e;
        zoom = 1.0 - 0.08 * e;
        fade = 1.0 - smooth((t_out - 0.7) / 0.3);
    } else if (mode == 10) {
        let e = smooth(t_out);
        ay = 1.75 * e;
        az = 0.18 * e;
        zoom = 1.0 - 0.22 * e;
        fade = 1.0 - smooth((t_out - 0.65) / 0.35);
    } else if (mode == 11) {
        let e = smooth(t_out);
        ay = 1.5 * e;
        ax = -0.35 * e;
        az = 0.5 * e;
        zoom = 1.0 - 0.12 * e;
        fade = 1.0 - smooth((t_out - 0.65) / 0.35);
    } else if (mode == 12) {
        let e = smooth(t_out);
        zoom = 1.0 - 0.72 * e;
        ax = 0.5 * e;
        fade = 1.0 - smooth((t_out - 0.5) / 0.5);
    } else if (mode == 13) {
        let e = smooth(t_out);
        ay = -1.15 * e;
        zoom = 1.0 - 0.1 * e;
        fade = 1.0 - smooth((t_out - 0.65) / 0.35);
    } else if (mode == 14) {
        let e = smooth(t_out);
        zoom = 1.0 - 0.65 * e;
        ax = -0.35 * e;
        fade = 1.0 - smooth((t_out - 0.45) / 0.55);
    } else if (mode == 15) {
        let e = smooth(t_out);
        ax = 1.35 * e;
        shift = 0.22 * e * e;
        fade = 1.0 - smooth((t_out - 0.6) / 0.4);
    } else if (mode == 16) {
        ay = 2.0 * PI * lap;
    } else if (mode == 17) {
        ax = 2.0 * PI * lap;
    } else if (mode == 18) {
        let ph = 2.0 * PI * lap;
        shift = 0.022 * sin(ph);
        ax = 0.1 * sin(ph + 0.7);
    } else if (mode == 19) {
        let ph = 2.0 * PI * lap;
        ay = 0.32 * sin(ph);
        az = 0.025 * sin(ph);
    } else if (mode == 20) {
        zoom = 1.0 + 0.07 * sin(2.0 * PI * lap);
    }

    // The screen point, in half-frame-heights about the pivot, un-zoomed and
    // un-spun in the picture plane.
    let moved = vec2<f32>(uv.x, uv.y - shift);
    let u0 = (moved.x - pivot.x) * 2.0 * aspect / max(zoom, 0.02);
    let v0 = (moved.y - pivot.y) * 2.0 / max(zoom, 0.02);
    let cz = cos(az);
    let sz = sin(az);
    let u = u0 * cz + v0 * sz;
    let v = -u0 * sz + v0 * cz;

    // The camera sits `c` half-heights in front of the card. The ray through
    // (u, v) is (t*u, t*v, c*(1-t)) in world space; un-turning it by X then
    // Y and asking where its card-local z is zero gives t, and with it the
    // card point that shows at this pixel.
    let sx = sin(ax);
    let cx = cos(ax);
    let sy = sin(ay);
    let cy = cos(ay);
    let den = c * cy * cx - sy * u + cy * sx * v;
    if (abs(den) < 0.0001) {
        return vec4<f32>(0.0);
    }
    let t = c * cy * cx / den;
    let wx = t * u;
    let wy = t * v;
    let wz = c * (1.0 - t);
    let w1y = wy * cx + wz * sx;
    let w1z = -wy * sx + wz * cx;
    let xl = cy * wx - sy * w1z;
    let yl = w1y;

    let src = vec2<f32>(pivot.x + xl / (2.0 * aspect), pivot.y + yl / 2.0);
    if (src.x < 0.0 || src.x > 1.0 || src.y < 0.0 || src.y > 1.0) {
        return vec4<f32>(0.0);
    }
    let sampled = sample(src);
    let shade = 0.55 + 0.45 * abs(cy * cx);
    return vec4<f32>(sampled.rgb * shade, sampled.a * clamp(fade, 0.0, 1.0));
}
